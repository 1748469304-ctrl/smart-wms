package com.smartwms.wms.controller;

import com.smartwms.wms.common.result.R;
import com.smartwms.wms.entity.WmsDock;
import com.smartwms.wms.service.WmsDockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "口岸查询")
@RestController
@RequestMapping("/dock")
@RequiredArgsConstructor
public class WmsDockController {

    private final WmsDockService dockService;

    @Operation(summary = "启用口岸列表；dockType 1收货口 2发货口，不传返回全部")
    @GetMapping("/list")
    public R<List<WmsDock>> list(@RequestParam(required = false) Integer dockType) {
        return R.ok(dockService.listEnabled(dockType));
    }
}
