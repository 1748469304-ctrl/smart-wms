package com.xingchen.wms.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

/**
 * AI 对话入参：本轮消息 + 前端 localStorage 保存的最近历史
 */
@Data
public class ChatDTO {

    @NotBlank(message = "消息内容不能为空")
    private String message;

    private List<HistoryMessage> history;

    @Data
    public static class HistoryMessage {
        /** user / assistant */
        private String role;
        private String content;
    }
}
