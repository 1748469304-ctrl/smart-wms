package com.smartwms.wms.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.smartwms.wms.common.result.R;
import com.smartwms.wms.dto.StocktakeCountDTO;
import com.smartwms.wms.dto.StocktakeCreateDTO;
import com.smartwms.wms.dto.StocktakeQueryDTO;
import com.smartwms.wms.entity.WmsStocktake;
import com.smartwms.wms.service.StocktakeService;
import com.smartwms.wms.vo.StocktakeVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "盘点管理")
@RestController
@RequestMapping("/stocktake")
@RequiredArgsConstructor
public class StocktakeController {

    private final StocktakeService stocktakeService;

    @Operation(summary = "盘点单分页查询")
    @GetMapping("/page")
    public R<IPage<WmsStocktake>> page(StocktakeQueryDTO query) {
        return R.ok(stocktakeService.pageQuery(query));
    }

    @Operation(summary = "盘点单详情（含明细）")
    @GetMapping("/{id}")
    public R<StocktakeVO> detail(@PathVariable Long id) {
        return R.ok(stocktakeService.getDetail(id));
    }

    @Operation(summary = "新建盘点单")
    @PostMapping
    public R<Long> create(@Valid @RequestBody StocktakeCreateDTO dto) {
        return R.ok(stocktakeService.createStocktake(dto));
    }

    @Operation(summary = "录入实盘数")
    @PutMapping("/{id}/count")
    public R<Void> recordCount(@PathVariable Long id, @Valid @RequestBody StocktakeCountDTO dto) {
        stocktakeService.recordCount(id, dto);
        return R.ok();
    }

    @Operation(summary = "提交审核")
    @PutMapping("/{id}/submit")
    public R<Void> submit(@PathVariable Long id) {
        stocktakeService.submit(id);
        return R.ok();
    }

    @Operation(summary = "审核通过（调整库存并写流水，仅管理员）")
    @SaCheckRole("ADMIN")
    @PutMapping("/{id}/audit")
    public R<Void> audit(@PathVariable Long id) {
        stocktakeService.audit(id);
        return R.ok();
    }

    @Operation(summary = "取消盘点单")
    @PutMapping("/{id}/cancel")
    public R<Void> cancel(@PathVariable Long id) {
        stocktakeService.cancel(id);
        return R.ok();
    }
}
