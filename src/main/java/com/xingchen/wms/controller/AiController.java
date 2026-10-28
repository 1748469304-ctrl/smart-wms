package com.xingchen.wms.controller;

import com.xingchen.wms.common.exception.BizException;
import com.xingchen.wms.common.result.R;
import com.xingchen.wms.dto.ChatDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Tag(name = "AI 智能助手")
@RestController
@RequestMapping("/ai")
@RequiredArgsConstructor
public class AiController {

    private final ChatClient wmsChatClient;

    @Operation(summary = "智能问答（支持函数调用查库存）")
    @PostMapping("/chat")
    public R<String> chat(@Valid @RequestBody ChatDTO dto) {
        try {
            List<Message> messages = new ArrayList<>();
            if (!CollectionUtils.isEmpty(dto.getHistory())) {
                for (ChatDTO.HistoryMessage h : dto.getHistory()) {
                    if (h.getContent() == null || h.getRole() == null) {
                        continue;
                    }
                    if ("assistant".equals(h.getRole())) {
                        messages.add(new AssistantMessage(h.getContent()));
                    } else {
                        messages.add(new UserMessage(h.getContent()));
                    }
                }
            }
            String answer = wmsChatClient.prompt()
                    .messages(messages)
                    .user(dto.getMessage())
                    .call()
                    .content();
            return R.ok(answer);
        } catch (Exception e) {
            log.error("AI 对话失败", e);
            throw new BizException("AI 服务暂时不可用：" + e.getMessage());
        }
    }
}
