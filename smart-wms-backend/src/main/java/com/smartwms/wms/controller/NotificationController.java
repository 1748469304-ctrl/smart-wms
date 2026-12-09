package com.smartwms.wms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.smartwms.wms.common.page.PageQuery;
import com.smartwms.wms.common.result.R;
import com.smartwms.wms.entity.SysNotification;
import com.smartwms.wms.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "站内通知")
@RestController
@RequestMapping("/notification")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @Operation(summary = "通知列表")
    @GetMapping("/page")
    public R<IPage<SysNotification>> page(PageQuery page, @RequestParam(required = false) Integer isRead) {
        return R.ok(notificationService.page(page, isRead));
    }

    @Operation(summary = "未读数量")
    @GetMapping("/unread-count")
    public R<Map<String, Object>> unreadCount() {
        return R.ok(notificationService.unreadCount());
    }

    @Operation(summary = "标记已读（支持批量）")
    @PutMapping("/read")
    public R<Void> read(@RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<Number> ids = (List<Number>) body.get("ids");
        notificationService.markRead(ids == null ? List.of() : ids.stream().map(Number::longValue).toList());
        return R.ok();
    }

    @Operation(summary = "全部标记已读")
    @PutMapping("/read-all")
    public R<Void> readAll() {
        notificationService.markAllRead();
        return R.ok();
    }
}
