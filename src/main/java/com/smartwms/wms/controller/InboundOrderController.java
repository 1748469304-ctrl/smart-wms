package com.smartwms.wms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.smartwms.wms.common.result.R;
import com.smartwms.wms.dto.InboundOrderDTO;
import com.smartwms.wms.dto.InboundQueryDTO;
import com.smartwms.wms.entity.WmsInboundOrder;
import com.smartwms.wms.service.InboundOrderService;
import com.smartwms.wms.vo.InboundOrderVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "入库管理")
@RestController
@RequestMapping("/inbound")
@RequiredArgsConstructor
public class InboundOrderController {

    private final InboundOrderService inboundOrderService;

    @Operation(summary = "分页查询入库单")
    @GetMapping("/page")
    public R<IPage<WmsInboundOrder>> page(InboundQueryDTO query) {
        return R.ok(inboundOrderService.pageQuery(query));
    }

    @Operation(summary = "入库单详情（含明细）")
    @GetMapping("/{id}")
    public R<InboundOrderVO> detail(@PathVariable Long id) {
        return R.ok(inboundOrderService.getDetail(id));
    }

    @Operation(summary = "创建入库单")
    @PostMapping
    public R<Long> create(@Valid @RequestBody InboundOrderDTO dto) {
        return R.ok(inboundOrderService.createOrder(dto));
    }

    @Operation(summary = "收货上架")
    @PostMapping("/{id}/receive")
    public R<Void> receive(@PathVariable Long id) {
        inboundOrderService.receive(id);
        return R.ok();
    }

    @Operation(summary = "取消入库单")
    @PostMapping("/{id}/cancel")
    public R<Void> cancel(@PathVariable Long id) {
        inboundOrderService.cancel(id);
        return R.ok();
    }

    @Operation(summary = "删除待上架入库单")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        inboundOrderService.deleteOrder(id);
        return R.ok();
    }

    @Operation(summary = "仅收货：商品进入收货暂存区，单据转为待上架")
    @PostMapping("/{id}/receive-to-staging")
    public R<Void> receiveToStaging(@PathVariable Long id) {
        inboundOrderService.receiveToStaging(id);
        return R.ok();
    }

    @Operation(summary = "上架：暂存区商品移入目标库位，可逐行指定库位与数量")
    @PostMapping("/{id}/put-away")
    public R<Void> putAway(@PathVariable Long id, @Valid @RequestBody com.smartwms.wms.dto.PutAwayDTO dto) {
        inboundOrderService.putAway(id, dto);
        return R.ok();
    }
}
