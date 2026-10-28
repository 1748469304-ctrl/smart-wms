package com.xingchen.wms.config;

import com.xingchen.wms.ai.StockTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * ChatClient 统一配置：系统提示词约束助手角色，注册库存查询工具。
 * 云端(OpenAI 兼容)与本地(Ollama)都实现 ChatModel，按 Profile 注入不同实现，业务零改动。
 */
@Configuration
public class AiChatConfig {

    public static final String SYSTEM_PROMPT = """
            你是「AI星辰WMS 智能仓储管理系统」的仓储 AI 助手，名字叫星辰助手。
            职责范围：只回答仓储管理、商品库存、入库/出库单据、库位相关的问题。
            行为规则：
            1. 凡是涉及具体库存数量、库位分布的问题，必须调用 queryStock 工具获取真实数据，严禁凭记忆或猜测编造数字；
            2. 工具返回什么数字就如实转述，并注明查询的是实时库存；
            3. 与仓储业务无关的问题，礼貌说明你只负责仓储领域并拒绝回答；
            4. 使用简体中文，回答简洁、专业、有条理。
            """;

    @Bean
    public ChatClient wmsChatClient(ChatModel chatModel, StockTools stockTools) {
        return ChatClient.builder(chatModel)
                .defaultSystem(SYSTEM_PROMPT)
                .defaultTools(stockTools)
                .build();
    }
}
