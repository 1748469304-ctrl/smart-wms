package com.smartwms.wms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.smartwms.wms.common.result.R;
import com.smartwms.wms.dto.OutboundOrderDTO;
import com.smartwms.wms.dto.OutboundQueryDTO;
import com.smartwms.wms.entity.WmsOutboundOrder;
import com.smartwms.wms.service.OutboundOrderService;
import com.smartwms.wms.vo.OutboundOrderVO;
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

@Tag(name = "出库管理")
@RestController
@RequestMapping("/outbound")
@RequiredArgsConstructor
public class OutboundOrderController {

    private final OutboundOrderService outboundOrderService;

    @Operation(summary = "分页查询出库单")
    @GetMapping("/page")
    public R<IPage<WmsOutboundOrder>> page(OutboundQueryDTO query) {
        return R.ok(outboundOrderService.pageQuery(query));
    }

    @Operation(summary = "出库单详情（含明细）")
    @GetMapping("/{id}")
    public R<OutboundOrderVO> detail(@PathVariable Long id) {
        return R.ok(outboundOrderService.getDetail(id));
    }

    @Operation(summary = "创建出库单")
    @PostMapping
    public R<Long> create(@Valid @RequestBody OutboundOrderDTO dto) {
        return R.ok(outboundOrderService.createOrder(dto));
    }

    @Operation(summary = "发货：待拣货的单据按计划数量快速拣货发货；已打包的单据做发货确认")
    @PostMapping("/{id}/ship")
    public R<Void> ship(@PathVariable Long id) {
        outboundOrderService.ship(id);
        return R.ok();
    }

    @Operation(summary = "打包：登记包裹、承运商与运单号，出库单进入待发货")
    @PostMapping("/{id}/pack")
    public R<Void> pack(@PathVariable Long id, @Valid @RequestBody com.smartwms.wms.dto.PackageDTO dto) {
        outboundOrderService.pack(id, dto);
        return R.ok();
    }

    @Operation(summary = "取消出库单")
    @PostMapping("/{id}/cancel")
    public R<Void> cancel(@PathVariable Long id) {
        outboundOrderService.cancel(id);
        return R.ok();
    }

    @Operation(summary = "删除待发货出库单")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        outboundOrderService.deleteOrder(id);
        return R.ok();
    }
}
