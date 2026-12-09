package com.smartwms.wms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.smartwms.wms.common.WmsStatus;
import com.smartwms.wms.common.exception.BizException;
import com.smartwms.wms.common.page.PageQuery;
import com.smartwms.wms.config.SseEventPublisher;
import com.smartwms.wms.dto.WaveCreateDTO;
import com.smartwms.wms.entity.WmsDock;
import com.smartwms.wms.entity.WmsLocation;
import com.smartwms.wms.entity.WmsOutboundDetail;
import com.smartwms.wms.entity.WmsOutboundOrder;
import com.smartwms.wms.entity.WmsPickTask;
import com.smartwms.wms.entity.WmsSku;
import com.smartwms.wms.entity.WmsWave;
import com.smartwms.wms.mapper.WmsDockMapper;
import com.smartwms.wms.mapper.WmsLocationMapper;
import com.smartwms.wms.mapper.WmsOutboundDetailMapper;
import com.smartwms.wms.mapper.WmsOutboundOrderMapper;
import com.smartwms.wms.mapper.WmsPickTaskMapper;
import com.smartwms.wms.mapper.WmsSkuMapper;
import com.smartwms.wms.mapper.WmsWaveMapper;
import com.smartwms.wms.util.WmsUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 波次与拣货：多张出库单合并为一个波次，按出库明细生成拣货任务，
 * 拣货确认时从库位条件扣减库存，全部任务关闭后出库单进入待打包。
 */
@Service
@RequiredArgsConstructor
public class WaveService extends ServiceImpl<WmsWaveMapper, WmsWave> {

    private final WmsPickTaskMapper taskMapper;
    private final WmsOutboundOrderMapper outboundMapper;
    private final WmsOutboundDetailMapper outboundDetailMapper;
    private final WmsSkuMapper skuMapper;
    private final WmsLocationMapper locationMapper;
    private final WmsDockMapper dockMapper;
    private final StockLedger ledger;
    private final WmsUtil wmsUtil;
    private final RedisLockService redisLockService;
    private final SseEventPublisher ssePublisher;

    public IPage<WmsWave> pageQuery(PageQuery page, Integer status, String waveNo) {
        LambdaQueryWrapper<WmsWave> wrapper = new LambdaQueryWrapper<WmsWave>()
                .eq(status != null, WmsWave::getStatus, status)
                .like(StringUtils.hasText(waveNo), WmsWave::getWaveNo, waveNo)
                .orderByDesc(WmsWave::getId);
        return page(new Page<>(page.getPageNum(), page.getPageSize()), wrapper);
    }

    /** 波次详情：波次头 + 发货口岸 + 按拣货顺序排列的任务明细 */
    public Map<String, Object> getDetail(Long id) {
        WmsWave wave = requireWave(id);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", wave.getId());
        result.put("waveNo", wave.getWaveNo());
        result.put("status", wave.getStatus());
        result.put("orderCount", wave.getOrderCount());
        result.put("totalQty", wave.getTotalQty());
        result.put("remark", wave.getRemark());
        result.put("createTime", wave.getCreateTime());
        WmsDock dock = wave.getDockId() == null ? null : dockMapper.selectById(wave.getDockId());
        result.put("dockId", wave.getDockId());
        result.put("dockName", dock == null ? null : dock.getDockName());
        result.put("tasks", listTasks(id, null));
        return result;
    }

    /** 波次内拣货任务；status 为空返回全部 */
    public List<Map<String, Object>> listTasks(Long waveId, Integer status) {
        List<WmsPickTask> tasks = taskMapper.selectList(new LambdaQueryWrapper<WmsPickTask>()
                .eq(WmsPickTask::getWaveId, waveId)
                .eq(status != null, WmsPickTask::getStatus, status));
        return decorate(tasks);
    }

    /** 当前待拣任务：只取「拣货中」波次里的待拣任务，按拣货顺序排列 */
    public List<Map<String, Object>> listPendingTasks() {
        List<WmsPickTask> tasks = taskMapper.selectList(new LambdaQueryWrapper<WmsPickTask>()
                .eq(WmsPickTask::getStatus, WmsStatus.TASK_PENDING));
        if (tasks.isEmpty()) {
            return List.of();
        }
        List<Long> waveIds = tasks.stream().map(WmsPickTask::getWaveId).distinct().toList();
        Map<Long, WmsWave> waveMap = listByIds(waveIds).stream().collect(Collectors.toMap(WmsWave::getId, w -> w));
        List<WmsPickTask> pending = tasks.stream()
                .filter(t -> {
                    WmsWave w = waveMap.get(t.getWaveId());
                    return w != null && w.getStatus() == WmsStatus.WAVE_PICKING;
                })
                .toList();
        return decorate(pending);
    }

    /**
     * 创建波次：出库单必须是「待拣货」，通过条件更新占用，防止并发下同一张单被两次加入波次。
     */
    /**
     * 创建波次。按出库单 ID 升序逐把加分布式锁后再执行，既避免同一张单并发加入两个波次，
     * 也避免两个请求以不同顺序加锁造成互相等待；数据库层仍有「待拣货」状态条件更新兜底。
     */
    @Transactional(rollbackFor = Exception.class)
    public Long create(WaveCreateDTO dto) {
        List<Long> ids = dto.getOutboundIds().stream().distinct().sorted().toList();
        return withLocks(ids, 0, () -> doCreate(dto));
    }

    private Long withLocks(List<Long> ids, int index, java.util.function.Supplier<Long> action) {
        if (index >= ids.size()) {
            return action.get();
        }
        return redisLockService.withLock("wms:lock:outbound:wave:" + ids.get(index), 10,
                () -> withLocks(ids, index + 1, action));
    }

    private Long doCreate(WaveCreateDTO dto) {
        if (dto.getDockId() != null) {
            WmsDock dock = dockMapper.selectById(dto.getDockId());
            if (dock == null || dock.getStatus() == null || dock.getStatus() != 1) {
                throw new BizException("发货口岸不存在或已停用");
            }
            if (dock.getDockType() != null && dock.getDockType() == 1) {
                throw new BizException("口岸 " + dock.getDockName() + " 是收货口，不能作为发货口岸");
            }
        }
        List<Long> ids = dto.getOutboundIds().stream().distinct().toList();
        List<WmsOutboundOrder> orders = outboundMapper.selectBatchIds(ids);
        if (orders.size() != ids.size()) {
            throw new BizException("存在不有效的出库单");
        }
        for (WmsOutboundOrder o : orders) {
            if (o.getStatus() != WmsStatus.OUTBOUND_PENDING_PICK) {
                throw new BizException("出库单 " + o.getOrderNo() + " 不是待拣货状态，不能加入波次");
            }
        }

        WmsWave wave = new WmsWave();
        wave.setWaveNo(wmsUtil.genNo("WV"));
        wave.setDockId(dto.getDockId());
        wave.setStatus(WmsStatus.WAVE_PENDING);
        wave.setRemark(dto.getRemark());
        wave.setOrderCount(orders.size());
        save(wave);

        int totalQty = 0;
        List<WmsPickTask> tasks = new ArrayList<>();
        for (WmsOutboundOrder order : orders) {
            // 条件更新占用出库单：影响行数 0 说明已被其他波次占用
            int affected = outboundMapper.update(null, new LambdaUpdateWrapper<WmsOutboundOrder>()
                    .eq(WmsOutboundOrder::getId, order.getId())
                    .eq(WmsOutboundOrder::getStatus, WmsStatus.OUTBOUND_PENDING_PICK)
                    .set(WmsOutboundOrder::getStatus, WmsStatus.OUTBOUND_PICKING)
                    .set(WmsOutboundOrder::getWaveId, wave.getId())
                    .set(WmsOutboundOrder::getDockId, dto.getDockId()));
            if (affected == 0) {
                throw new BizException("出库单 " + order.getOrderNo() + " 已被其他波次占用，请刷新后重试");
            }
            List<WmsOutboundDetail> details = outboundDetailMapper.selectList(
                    new LambdaQueryWrapper<WmsOutboundDetail>().eq(WmsOutboundDetail::getOrderId, order.getId()));
            for (WmsOutboundDetail d : details) {
                WmsPickTask task = new WmsPickTask();
                task.setWaveId(wave.getId());
                task.setOutboundId(order.getId());
                task.setDetailId(d.getId());
                task.setSkuId(d.getSkuId());
                task.setLocationId(d.getLocationId());
                task.setPickQty(d.getPlanQty() - nvl(d.getPickedQty()));
                task.setPickSeq(pickSeqOf(d.getLocationId()));
                task.setStatus(WmsStatus.TASK_PENDING);
                tasks.add(task);
                totalQty += task.getPickQty();
            }
        }
        if (tasks.isEmpty()) {
            throw new BizException("所选出库单没有明细，无法生成拣货任务");
        }
        tasks.forEach(taskMapper::insert);

        wave.setTotalQty(totalQty);
        updateById(wave);
        return wave.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void start(Long id) {
        WmsWave wave = requireWave(id);
        if (wave.getStatus() != WmsStatus.WAVE_PENDING) {
            throw new BizException("只有待拣货的波次才能开始拣货");
        }
        wave.setStatus(WmsStatus.WAVE_PICKING);
        updateById(wave);
    }

    /** 取消波次：仅在未开始拣货时允许，释放出库单并删除任务 */
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long id) {
        WmsWave wave = requireWave(id);
        if (wave.getStatus() != WmsStatus.WAVE_PENDING) {
            throw new BizException("波次已开始拣货，不能取消");
        }
        wave.setStatus(WmsStatus.WAVE_CANCELLED);
        updateById(wave);

        outboundMapper.update(null, new LambdaUpdateWrapper<WmsOutboundOrder>()
                .eq(WmsOutboundOrder::getWaveId, id)
                .eq(WmsOutboundOrder::getStatus, WmsStatus.OUTBOUND_PICKING)
                .set(WmsOutboundOrder::getStatus, WmsStatus.OUTBOUND_PENDING_PICK)
                .set(WmsOutboundOrder::getWaveId, null));
        taskMapper.delete(new LambdaQueryWrapper<WmsPickTask>().eq(WmsPickTask::getWaveId, id));
    }

    /**
     * 拣货确认：实拣数量从库位条件扣减并写 OUT 流水；
     * 实拣 0 记为缺货，不扣库存。一张出库单的全部任务关闭后进入待打包，波次全部任务关闭后完成。
     */
    @Transactional(rollbackFor = Exception.class)
    public void confirmTask(Long taskId, Integer pickedQty) {
        WmsPickTask task = taskMapper.selectById(taskId);
        if (task == null) {
            throw new BizException("拣货任务不存在");
        }
        if (task.getStatus() != WmsStatus.TASK_PENDING) {
            throw new BizException("该任务已处理，请勿重复提交");
        }
        WmsWave wave = requireWave(task.getWaveId());
        if (wave.getStatus() != WmsStatus.WAVE_PICKING) {
            throw new BizException("波次尚未开始拣货，请先开始拣货");
        }
        if (pickedQty > task.getPickQty()) {
            throw new BizException("实拣数量不能超过应拣数量 " + task.getPickQty());
        }

        String operator = wmsUtil.operator();
        LocalDateTime now = LocalDateTime.now();
        if (pickedQty > 0) {
            WmsOutboundOrder order = outboundMapper.selectById(task.getOutboundId());
            int balance = ledger.deduct(task.getSkuId(), task.getLocationId(), pickedQty,
                    StockLedger.OUT, order == null ? String.valueOf(task.getOutboundId()) : order.getOrderNo(), operator);
            if (balance < 0) {
                WmsSku sku = skuMapper.selectById(task.getSkuId());
                WmsLocation loc = locationMapper.selectById(task.getLocationId());
                throw new BizException(String.format("库存不足：%s 在库位 %s 的可用数量小于 %d，请按实际数量拣货或记为缺货",
                        sku == null ? task.getSkuId() : sku.getSkuName(),
                        loc == null ? task.getLocationId() : loc.getLocationCode(),
                        pickedQty));
            }
            task.setStatus(WmsStatus.TASK_PICKED);
        } else {
            task.setStatus(WmsStatus.TASK_SHORTAGE);
        }
        task.setPickedQty(pickedQty);
        task.setPicker(operator);
        task.setPickTime(now);
        taskMapper.updateById(task);

        outboundDetailMapper.update(null, new LambdaUpdateWrapper<WmsOutboundDetail>()
                .eq(WmsOutboundDetail::getId, task.getDetailId())
                .set(WmsOutboundDetail::getPickedQty, pickedQty)
                .set(WmsOutboundDetail::getActualQty, pickedQty));

        refreshOrder(task.getOutboundId(), now);
        refreshWave(task.getWaveId());

        if (pickedQty > 0) {
            ssePublisher.publish("stock-change",
                    "{\"type\":\"pick\",\"waveNo\":\"" + wave.getWaveNo() + "\"}");
        }
    }

    /** 出库单的全部任务均已关闭（已拣或缺货）时，由「拣货中」进入「待打包」 */
    private void refreshOrder(Long outboundId, LocalDateTime now) {
        Long open = taskMapper.selectCount(new LambdaQueryWrapper<WmsPickTask>()
                .eq(WmsPickTask::getOutboundId, outboundId)
                .eq(WmsPickTask::getStatus, WmsStatus.TASK_PENDING));
        if (open != null && open > 0) {
            return;
        }
        outboundMapper.update(null, new LambdaUpdateWrapper<WmsOutboundOrder>()
                .eq(WmsOutboundOrder::getId, outboundId)
                .eq(WmsOutboundOrder::getStatus, WmsStatus.OUTBOUND_PICKING)
                .set(WmsOutboundOrder::getStatus, WmsStatus.OUTBOUND_PENDING_PACK));
    }

    /** 波次的全部任务均已关闭时，由「拣货中」进入「已完成」 */
    private void refreshWave(Long waveId) {
        Long open = taskMapper.selectCount(new LambdaQueryWrapper<WmsPickTask>()
                .eq(WmsPickTask::getWaveId, waveId)
                .eq(WmsPickTask::getStatus, WmsStatus.TASK_PENDING));
        if (open != null && open > 0) {
            return;
        }
        update(new LambdaUpdateWrapper<WmsWave>()
                .eq(WmsWave::getId, waveId)
                .eq(WmsWave::getStatus, WmsStatus.WAVE_PICKING)
                .set(WmsWave::getStatus, WmsStatus.WAVE_DONE));
    }

    private int pickSeqOf(Long locationId) {
        WmsLocation location = locationMapper.selectById(locationId);
        return location == null || location.getPickSeq() == null ? 0 : location.getPickSeq();
    }

    private WmsWave requireWave(Long id) {
        WmsWave wave = getById(id);
        if (wave == null) {
            throw new BizException("波次不存在");
        }
        return wave;
    }

    /** 任务列表补充商品、库位、出库单号，并按拣货顺序排序 */
    private List<Map<String, Object>> decorate(List<WmsPickTask> tasks) {
        if (tasks.isEmpty()) {
            return List.of();
        }
        Map<Long, WmsSku> skuMap = skuMapper.selectBatchIds(
                        tasks.stream().map(WmsPickTask::getSkuId).distinct().toList())
                .stream().collect(Collectors.toMap(WmsSku::getId, s -> s, (a, b) -> a));
        Map<Long, WmsLocation> locMap = locationMapper.selectBatchIds(
                        tasks.stream().map(WmsPickTask::getLocationId).distinct().toList())
                .stream().collect(Collectors.toMap(WmsLocation::getId, l -> l, (a, b) -> a));
        Map<Long, WmsOutboundOrder> orderMap = outboundMapper.selectBatchIds(
                        tasks.stream().map(WmsPickTask::getOutboundId).distinct().toList())
                .stream().collect(Collectors.toMap(WmsOutboundOrder::getId, o -> o, (a, b) -> a));
        return tasks.stream()
                .sorted(Comparator.comparingInt((WmsPickTask t) -> nvl(t.getPickSeq()))
                        .thenComparing(t -> name(locMap, t.getLocationId(), WmsLocation::getLocationCode))
                        .thenComparing(t -> name(orderMap, t.getOutboundId(), WmsOutboundOrder::getOrderNo)))
                .map(t -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", t.getId());
                    m.put("waveId", t.getWaveId());
                    m.put("outboundId", t.getOutboundId());
                    m.put("detailId", t.getDetailId());
                    m.put("orderNo", name(orderMap, t.getOutboundId(), WmsOutboundOrder::getOrderNo));
                    m.put("skuId", t.getSkuId());
                    WmsSku sku = skuMap.get(t.getSkuId());
                    m.put("skuCode", sku == null ? null : sku.getSkuCode());
                    m.put("skuName", sku == null ? null : sku.getSkuName());
                    m.put("unit", sku == null ? null : sku.getUnit());
                    m.put("locationId", t.getLocationId());
                    m.put("locationCode", name(locMap, t.getLocationId(), WmsLocation::getLocationCode));
                    m.put("pickQty", t.getPickQty());
                    m.put("pickedQty", t.getPickedQty());
                    m.put("pickSeq", t.getPickSeq());
                    m.put("status", t.getStatus());
                    m.put("picker", t.getPicker());
                    m.put("pickTime", t.getPickTime());
                    return m;
                }).toList();
    }

    private int nvl(Integer v) {
        return v == null ? 0 : v;
    }

    private <T> String name(Map<Long, T> map, Long id, Function<T, String> getter) {
        T value = map.get(id);
        return value == null ? String.valueOf(id) : getter.apply(value);
    }
}
