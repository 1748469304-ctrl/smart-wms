package com.smartwms.wms.controller;

import com.smartwms.wms.common.result.R;
import com.smartwms.wms.entity.WmsOwner;
import com.smartwms.wms.service.WmsOwnerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "货主查询")
@RestController
@RequestMapping("/owner")
@RequiredArgsConstructor
public class WmsOwnerController {

    private final WmsOwnerService ownerService;

    @Operation(summary = "启用货主下拉列表")
    @GetMapping("/list")
    public R<List<WmsOwner>> list() {
        return R.ok(ownerService.listEnabled());
    }
}
