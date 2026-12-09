package com.smartwms.wms.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.smartwms.wms.common.result.R;
import com.smartwms.wms.dto.SkuQueryDTO;
import com.smartwms.wms.entity.WmsSku;
import com.smartwms.wms.service.WmsSkuService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "商品主档")
@RestController
@RequestMapping("/sku")
@RequiredArgsConstructor
public class WmsSkuController {

    private final WmsSkuService skuService;

    @Operation(summary = "分页查询商品")
    @GetMapping("/page")
    public R<IPage<WmsSku>> page(SkuQueryDTO query) {
        return R.ok(skuService.pageQuery(query));
    }

    @Operation(summary = "启用商品下拉列表")
    @GetMapping("/list")
    public R<List<WmsSku>> list() {
        return R.ok(skuService.listEnabled());
    }

    @Operation(summary = "新增商品")
    @SaCheckRole("ADMIN")
    @PostMapping
    public R<Void> add(@Valid @RequestBody WmsSku sku) {
        sku.setId(null);
        skuService.addSku(sku);
        return R.ok();
    }

    @Operation(summary = "修改商品")
    @SaCheckRole("ADMIN")
    @PutMapping
    public R<Void> update(@Valid @RequestBody WmsSku sku) {
        skuService.updateSku(sku);
        return R.ok();
    }

    @Operation(summary = "启用/停用商品")
    @SaCheckRole("ADMIN")
    @PutMapping("/{id}/status/{status}")
    public R<Void> changeStatus(@PathVariable Long id, @PathVariable Integer status) {
        skuService.changeStatus(id, status);
        return R.ok();
    }

    @Operation(summary = "删除商品")
    @SaCheckRole("ADMIN")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        skuService.removeById(id);
        return R.ok();
    }
}
