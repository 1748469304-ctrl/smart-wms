package com.xingchen.wms.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.xingchen.wms.common.result.R;
import com.xingchen.wms.dto.LocationQueryDTO;
import com.xingchen.wms.entity.WmsLocation;
import com.xingchen.wms.service.WmsLocationService;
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

@Tag(name = "库位主档")
@RestController
@RequestMapping("/location")
@RequiredArgsConstructor
public class WmsLocationController {

    private final WmsLocationService locationService;

    @Operation(summary = "分页查询库位")
    @GetMapping("/page")
    public R<IPage<WmsLocation>> page(LocationQueryDTO query) {
        return R.ok(locationService.pageQuery(query));
    }

    @Operation(summary = "启用库位下拉列表")
    @GetMapping("/list")
    public R<List<WmsLocation>> list() {
        return R.ok(locationService.listEnabled());
    }

    @Operation(summary = "库位详情")
    @GetMapping("/{id}")
    public R<WmsLocation> detail(@PathVariable Long id) {
        return R.ok(locationService.getById(id));
    }

    @Operation(summary = "新增库位")
    @SaCheckRole("ADMIN")
    @PostMapping
    public R<Void> add(@Valid @RequestBody WmsLocation location) {
        location.setId(null);
        locationService.addLocation(location);
        return R.ok();
    }

    @Operation(summary = "修改库位")
    @SaCheckRole("ADMIN")
    @PutMapping
    public R<Void> update(@Valid @RequestBody WmsLocation location) {
        locationService.updateLocation(location);
        return R.ok();
    }

    @Operation(summary = "启用/停用库位")
    @SaCheckRole("ADMIN")
    @PutMapping("/{id}/status/{status}")
    public R<Void> changeStatus(@PathVariable Long id, @PathVariable Integer status) {
        locationService.changeStatus(id, status);
        return R.ok();
    }

    @Operation(summary = "删除库位")
    @SaCheckRole("ADMIN")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        locationService.removeById(id);
        return R.ok();
    }
}
