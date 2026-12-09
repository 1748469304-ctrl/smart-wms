package com.smartwms.wms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.smartwms.wms.common.page.PageQuery;
import com.smartwms.wms.common.result.R;
import com.smartwms.wms.dto.PickConfirmDTO;
import com.smartwms.wms.dto.WaveCreateDTO;
import com.smartwms.wms.entity.WmsWave;
import com.smartwms.wms.service.WaveService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "波次与拣货")
@RestController
@RequestMapping("/wave")
@RequiredArgsConstructor
public class WaveController {

    private final WaveService waveService;

    @Operation(summary = "分页查询波次")
    @GetMapping("/page")
    public R<IPage<WmsWave>> page(PageQuery page, @RequestParam(required = false) Integer status,
                                  @RequestParam(required = false) String waveNo) {
        return R.ok(waveService.pageQuery(page, status, waveNo));
    }

    @Operation(summary = "波次详情（含按拣货顺序排列的任务）")
    @GetMapping("/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        return R.ok(waveService.getDetail(id));
    }

    @Operation(summary = "波次内拣货任务")
    @GetMapping("/{id}/tasks")
    public R<List<Map<String, Object>>> tasks(@PathVariable Long id, @RequestParam(required = false) Integer status) {
        return R.ok(waveService.listTasks(id, status));
    }

    @Operation(summary = "创建波次：所选待拣货出库单合并生成拣货任务")
    @PostMapping
    public R<Long> create(@Valid @RequestBody WaveCreateDTO dto) {
        return R.ok(waveService.create(dto));
    }

    @Operation(summary = "开始拣货")
    @PostMapping("/{id}/start")
    public R<Void> start(@PathVariable Long id) {
        waveService.start(id);
        return R.ok();
    }

    @Operation(summary = "取消波次（仅未开始拣货时）")
    @PostMapping("/{id}/cancel")
    public R<Void> cancel(@PathVariable Long id) {
        waveService.cancel(id);
        return R.ok();
    }

    @Operation(summary = "当前待拣任务列表（仅拣货中的波次）")
    @GetMapping("/pending-tasks")
    public R<List<Map<String, Object>>> pendingTasks() {
        return R.ok(waveService.listPendingTasks());
    }

    @Operation(summary = "拣货确认：按实拣数量扣减库位库存，实拣 0 记为缺货")
    @PostMapping("/tasks/{taskId}/confirm")
    public R<Void> confirm(@PathVariable Long taskId, @Valid @RequestBody PickConfirmDTO dto) {
        waveService.confirmTask(taskId, dto.getPickedQty());
        return R.ok();
    }
}
