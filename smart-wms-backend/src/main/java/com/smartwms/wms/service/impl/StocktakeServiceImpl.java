package com.smartwms.wms.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.smartwms.wms.common.exception.BizException;
import com.smartwms.wms.config.SseEventPublisher;
import com.smartwms.wms.dto.StocktakeCountDTO;
import com.smartwms.wms.dto.StocktakeCreateDTO;
import com.smartwms.wms.dto.StocktakeQueryDTO;
import com.smartwms.wms.entity.SysUser;
import com.smartwms.wms.entity.WmsInventory;
import com.smartwms.wms.entity.WmsLocation;
import com.smartwms.wms.entity.WmsSku;
import com.smartwms.wms.entity.WmsStockRecord;
import com.smartwms.wms.entity.WmsStocktake;
import com.smartwms.wms.entity.WmsStocktakeDetail;
import com.smartwms.wms.mapper.SysUserMapper;
import com.smartwms.wms.mapper.WmsInventoryMapper;
import com.smartwms.wms.mapper.WmsLocationMapper;
import com.smartwms.wms.mapper.WmsSkuMapper;
import com.smartwms.wms.mapper.WmsStockRecordMapper;
import com.smartwms.wms.mapper.WmsStocktakeDetailMapper;
import com.smartwms.wms.mapper.WmsStocktakeMapper;
import com.smartwms.wms.service.StocktakeService;
import com.smartwms.wms.vo.StocktakeDetailVO;
import com.smartwms.wms.vo.StocktakeVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StocktakeServiceImpl extends ServiceImpl<WmsStocktakeMapper, WmsStocktake>
        implements StocktakeService {

    private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final WmsStocktakeDetailMapper detailMapper;
    private final WmsInventoryMapper inventoryMapper;
    private final WmsStockRecordMapper stockRecordMapper;
    private final WmsSkuMapper skuMapper;
    private final WmsLocationMapper locationMapper;
    private final SseEventPublisher ssePublisher;
    private final SysUserMapper sysUserMapper;

    @Override
    public IPage<WmsStocktake> pageQuery(StocktakeQueryDTO q) {
        LambdaQueryWrapper<WmsStocktake> wrapper = new LambdaQueryWrapper<WmsStocktake>()
                .like(StringUtils.hasText(q.getStocktakeNo()), WmsStocktake::getStocktakeNo, q.getStocktakeNo())
                .eq(q.getStatus() != null, WmsStocktake::getStatus, q.getStatus())
                .orderByDesc(WmsStocktake::getId);
        return page(new Page<>(q.getPageNum(), q.getPageSize()), wrapper);
    }

    @Override
    public StocktakeVO getDetail(Long id) {
        WmsStocktake st = getById(id);
        if (st == null) {
            throw new BizException("盘点单不存在");
        }
        List<WmsStocktakeDetail> details = detailMapper.selectList(
                new LambdaQueryWrapper<WmsStocktakeDetail>().eq(WmsStocktakeDetail::getStocktakeId, id));
        if (details.isEmpty()) {
            throw new BizException("盘点单明细缺失");
        }

        Map<Long, WmsSku> skuMap = skuMapper.selectBatchIds(
                        details.stream().map(WmsStocktakeDetail::getSkuId).distinct().toList())
                .stream().collect(Collectors.toMap(WmsSku::getId, s -> s));
        Map<Long, WmsLocation> locMap = locationMapper.selectBatchIds(
                        details.stream().map(WmsStocktakeDetail::getLocationId).distinct().toList())
                .stream().collect(Collectors.toMap(WmsLocation::getId, l -> l));

        List<StocktakeDetailVO> detailVOS = details.stream().map(d -> {
            StocktakeDetailVO vo = new StocktakeDetailVO();
            vo.setDetailId(d.getId());
            vo.setSkuId(d.getSkuId());
            vo.setLocationId(d.getLocationId());
            vo.setBookQty(d.getBookQty());
            vo.setCountQty(d.getCountQty());
            vo.setDiffQty(d.getDiffQty());
            WmsSku sku = skuMap.get(d.getSkuId());
            if (sku != null) {
                vo.setSkuCode(sku.getSkuCode());
                vo.setSkuName(sku.getSkuName());
                vo.setUnit(sku.getUnit());
            }
            WmsLocation loc = locMap.get(d.getLocationId());
            if (loc != null) {
                vo.setLocationCode(loc.getLocationCode());
            }
            return vo;
        }).toList();

        StocktakeVO vo = new StocktakeVO();
        vo.setId(st.getId());
        vo.setStocktakeNo(st.getStocktakeNo());
        vo.setWarehouseId(st.getWarehouseId());
        vo.setStatus(st.getStatus());
        vo.setTotalDiffQty(st.getTotalDiffQty());
        vo.setRemark(st.getRemark());
        vo.setCreateBy(st.getCreateBy());
        vo.setCreateTime(st.getCreateTime());
        vo.setAuditTime(st.getAuditTime());
        vo.setAuditBy(st.getAuditBy());
        vo.setDetails(detailVOS);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createStocktake(StocktakeCreateDTO dto) {
        // 1. 校验商品/库位/库存行，去重 商品+库位
        Map<String, StocktakeCreateDTO.Line> merged = new LinkedHashMap<>();
        for (StocktakeCreateDTO.Line line : dto.getLines()) {
            WmsSku sku = skuMapper.selectById(line.getSkuId());
            if (sku == null || sku.getStatus() == null || sku.getStatus() != 1) {
                throw new BizException("商品不存在或已停用，id=" + line.getSkuId());
            }
            WmsLocation location = locationMapper.selectById(line.getLocationId());
            if (location == null || location.getStatus() == null || location.getStatus() != 1) {
                throw new BizException("库位不存在或已停用，id=" + line.getLocationId());
            }
            WmsInventory inv = inventoryMapper.selectOne(new LambdaQueryWrapper<WmsInventory>()
                    .eq(WmsInventory::getSkuId, line.getSkuId())
                    .eq(WmsInventory::getLocationId, line.getLocationId()));
            if (inv == null) {
                throw new BizException(String.format("该商品+库位无库存记录，无法盘点：%s(%s)",
                        sku.getSkuName(), location.getLocationCode()));
            }
            merged.putIfAbsent(line.getSkuId() + "_" + line.getLocationId(), line);
        }
        if (merged.isEmpty()) {
            throw new BizException("盘点明细不能为空");
        }

        // 2. 落主表
        WmsStocktake st = new WmsStocktake();
        st.setStocktakeNo(generateStocktakeNo());
        st.setWarehouseId(dto.getWarehouseId() == null ? 1L : dto.getWarehouseId());
        st.setStatus(0);
        st.setTotalDiffQty(0);
        st.setRemark(dto.getRemark());
        save(st);

        // 3. 落明细：快照账面数量
        for (StocktakeCreateDTO.Line line : merged.values()) {
            WmsInventory inv = inventoryMapper.selectOne(new LambdaQueryWrapper<WmsInventory>()
                    .eq(WmsInventory::getSkuId, line.getSkuId())
                    .eq(WmsInventory::getLocationId, line.getLocationId()));
            WmsStocktakeDetail d = new WmsStocktakeDetail();
            d.setStocktakeId(st.getId());
            d.setSkuId(line.getSkuId());
            d.setLocationId(line.getLocationId());
            d.setBookQty(inv == null ? 0 : inv.getQuantity());
            d.setCountQty(null);
            d.setDiffQty(0);
            detailMapper.insert(d);
        }
        return st.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recordCount(Long id, StocktakeCountDTO dto) {
        WmsStocktake st = getById(id);
        if (st == null) {
            throw new BizException("盘点单不存在");
        }
        if (st.getStatus() != 0) {
            throw new BizException("只有待盘点状态的单据才能录入实盘数");
        }
        for (StocktakeCountDTO.Line line : dto.getLines()) {
            if (line.getCountQty() == null || line.getCountQty() < 0) {
                throw new BizException("实盘数量不能为空且不能为负数，detailId=" + line.getDetailId());
            }
            WmsStocktakeDetail d = detailMapper.selectById(line.getDetailId());
            if (d == null || !d.getStocktakeId().equals(id)) {
                throw new BizException("明细不存在或不属于该盘点单，detailId=" + line.getDetailId());
            }
            d.setCountQty(line.getCountQty());
            d.setDiffQty(line.getCountQty() - d.getBookQty());
            detailMapper.updateById(d);
        }
        refreshTotalDiff(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submit(Long id) {
        WmsStocktake st = getById(id);
        if (st == null) {
            throw new BizException("盘点单不存在");
        }
        if (st.getStatus() != 0) {
            throw new BizException("只有待盘点状态的单据才能提交审核");
        }
        List<WmsStocktakeDetail> details = detailMapper.selectList(
                new LambdaQueryWrapper<WmsStocktakeDetail>().eq(WmsStocktakeDetail::getStocktakeId, id));
        boolean allCounted = details.stream().allMatch(d -> d.getCountQty() != null);
        if (!allCounted) {
            throw new BizException("存在未录入实盘数的明细，无法提交");
        }
        st.setStatus(1);
        st.setTotalDiffQty(details.stream().mapToInt(WmsStocktakeDetail::getDiffQty).sum());
        updateById(st);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id) {
        WmsStocktake st = getById(id);
        if (st == null) {
            throw new BizException("盘点单不存在");
        }
        if (st.getStatus() != 1) {
            throw new BizException("只有已盘点待审核的单据才能审核");
        }
        List<WmsStocktakeDetail> details = detailMapper.selectList(
                new LambdaQueryWrapper<WmsStocktakeDetail>().eq(WmsStocktakeDetail::getStocktakeId, id));

        String operator = currentOperator();
        LocalDateTime now = LocalDateTime.now();

        // 审核时以"当前库存"为准重算差异：盘点期间该库位可能已发生入库/出库，
        // 若仍按建单时的账面快照调整，会把期间的正常变动叠加错调（如期间已入库的货被重复盘亏）。
        for (WmsStocktakeDetail d : details) {
            if (d.getCountQty() == null) {
                throw new BizException("存在未录入实盘数的明细，无法审核");
            }
            WmsInventory inv = inventoryMapper.selectOne(new LambdaQueryWrapper<WmsInventory>()
                    .eq(WmsInventory::getSkuId, d.getSkuId())
                    .eq(WmsInventory::getLocationId, d.getLocationId()));
            int currentQty = inv == null || inv.getQuantity() == null ? 0 : inv.getQuantity();
            int diff = d.getCountQty() - currentQty;

            // 同步明细差异为最终调整值，便于详情页与流水核对一致
            d.setDiffQty(diff);
            detailMapper.updateById(d);

            if (diff == 0) {
                continue;
            }

            // 数据库条件保证调整后不为负，影响行数 0 即库存行不存在或不足，整单回滚
            int affected = inventoryMapper.adjustWithCheck(d.getSkuId(), d.getLocationId(), diff, operator);
            if (affected == 0) {
                WmsSku sku = skuMapper.selectById(d.getSkuId());
                WmsLocation loc = locationMapper.selectById(d.getLocationId());
                throw new BizException(String.format(
                        "盘点调整失败，库存不足以盘亏或库存行不存在，整单回滚：%s 在库位 %s 实盘 %d、当前 %d、差异 %d",
                        sku == null ? String.valueOf(d.getSkuId()) : sku.getSkuName(),
                        loc == null ? String.valueOf(d.getLocationId()) : loc.getLocationCode(),
                        d.getCountQty(), currentQty, diff));
            }

            // 取调整后余额写流水
            WmsInventory after = inventoryMapper.selectOne(new LambdaQueryWrapper<WmsInventory>()
                    .eq(WmsInventory::getSkuId, d.getSkuId())
                    .eq(WmsInventory::getLocationId, d.getLocationId()));
            WmsStockRecord record = new WmsStockRecord();
            record.setBizType("PD");
            record.setOrderNo(st.getStocktakeNo());
            record.setSkuId(d.getSkuId());
            record.setLocationId(d.getLocationId());
            record.setChangeQty(diff);
            record.setBalanceQty(after == null ? 0 : after.getQuantity());
            record.setOperator(operator);
            record.setCreateTime(now);
            stockRecordMapper.insert(record);
        }

        st.setStatus(2);
        st.setAuditTime(now);
        st.setAuditBy(operator);
        st.setTotalDiffQty(details.stream().mapToInt(WmsStocktakeDetail::getDiffQty).sum());
        updateById(st);

        // 通知工作台实时刷新
        ssePublisher.publish("stock-change",
                "{\"type\":\"stocktake\",\"orderNo\":\"" + st.getStocktakeNo() + "\"}");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long id) {
        WmsStocktake st = getById(id);
        if (st == null) {
            throw new BizException("盘点单不存在");
        }
        if (st.getStatus() == 2) {
            throw new BizException("已审核的盘点单不能取消");
        }
        st.setStatus(3);
        updateById(st);
    }

    private void refreshTotalDiff(Long stocktakeId) {
        List<WmsStocktakeDetail> details = detailMapper.selectList(
                new LambdaQueryWrapper<WmsStocktakeDetail>().eq(WmsStocktakeDetail::getStocktakeId, stocktakeId));
        WmsStocktake st = getById(stocktakeId);
        st.setTotalDiffQty(details.stream().mapToInt(WmsStocktakeDetail::getDiffQty).sum());
        updateById(st);
    }

    private String generateStocktakeNo() {
        return "PD" + LocalDateTime.now().format(NO_FMT) + ThreadLocalRandom.current().nextInt(100, 1000);
    }

    private String currentOperator() {
        try {
            Long uid = StpUtil.getLoginIdAsLong();
            SysUser u = sysUserMapper.selectById(uid);
            return u != null ? u.getUsername() : String.valueOf(uid);
        } catch (Exception e) {
            return "system";
        }
    }
}
