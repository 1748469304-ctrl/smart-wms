package com.smartwms.wms.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.smartwms.wms.common.exception.BizException;
import com.smartwms.wms.common.result.R;
import com.smartwms.wms.config.SseEventPublisher;
import com.smartwms.wms.service.DashboardService;
import com.smartwms.wms.vo.DashboardStatsVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Tag(name = "工作台看板")
@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;
    private final SseEventPublisher ssePublisher;

    @Operation(summary = "看板统计（卡片指标+近7天趋势+分类占比+库存TOP+低库存预警）")
    @GetMapping("/stats")
    public R<DashboardStatsVO> stats() {
        return R.ok(dashboardService.getStats());
    }

    @Operation(summary = "工作台实时刷新事件流(SSE)")
    @GetMapping("/events")
    public SseEmitter events(@RequestParam(required = false) String token) {
        // 该端点被 SaInterceptor 放行，必须在内部校验登录态（token 来自查询参数）；
        // 注意：getLoginIdByToken 对无效 token 返回 null 而非抛异常，必须判空
        if (!StringUtils.hasText(token) || StpUtil.getLoginIdByToken(token) == null) {
            throw new BizException(401, "未登录或登录已过期，请重新登录");
        }
        return ssePublisher.subscribe();
    }
}
