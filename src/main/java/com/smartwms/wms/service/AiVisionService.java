package com.smartwms.wms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartwms.wms.common.exception.BizException;
import com.smartwms.wms.entity.WmsSku;
import com.smartwms.wms.mapper.WmsSkuMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.content.Media;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeTypeUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 视觉模型能力：上传入库单据图片，识别成可人工确认的入库单草稿。
 * 识别结果不会直接写库存。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiVisionService {

    private final ChatModel chatModel;
    private final ObjectMapper objectMapper;
    private final WmsSkuMapper skuMapper;

    private static final String INBOUND_PROMPT = """
            你是仓储入库单据识别助手。请识别图片中的到货单或送货单，只输出一个 JSON 对象，不要输出任何解释或 Markdown 代码块。
            格式：{"supplier":"供应商名称，没有则为空字符串","remark":"单据编号或备注，没有则为空字符串",
                   "items":[{"skuName":"商品名称","skuCode":"商品编码，没有则为空字符串","qty":数量整数}]}
            数量必须是整数；无法确定的字段填空字符串，数量无法确定填 0。
            """;

    /** 图片识别为入库单草稿，并把识别到的商品与系统商品档案匹配 */
    public Map<String, Object> parseInboundNote(MultipartFile file) {
        Map<String, Object> draft = readJson(ask(INBOUND_PROMPT, file));
        List<Map<String, Object>> items = new ArrayList<>();
        if (draft.get("items") instanceof List<?> list) {
            for (Object o : list) {
                if (o instanceof Map<?, ?> m) {
                    String name = text(m.get("skuName"));
                    String code = text(m.get("skuCode"));
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("skuName", name);
                    item.put("skuCode", code);
                    item.put("qty", toInt(m.get("qty")));
                    WmsSku sku = matchSku(code, name);
                    item.put("skuId", sku == null ? null : sku.getId());
                    item.put("matched", sku != null);
                    items.add(item);
                }
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("supplier", text(draft.get("supplier")));
        out.put("remark", text(draft.get("remark")));
        out.put("items", items);
        out.put("notice", "识别结果为草稿，请核对商品与数量后再生成入库单");
        return out;
    }

    /** 先按编码精确匹配，再按名称精确匹配，再按名称包含匹配；都找不到返回 null（由用户手工选择） */
    private WmsSku matchSku(String code, String name) {
        LambdaQueryWrapper<WmsSku> q = new LambdaQueryWrapper<>();
        if (!code.isBlank()) {
            WmsSku sku = skuMapper.selectOne(q.eq(WmsSku::getSkuCode, code.trim()).last("LIMIT 1"));
            if (sku != null) {
                return sku;
            }
            q.clear();
        }
        if (!name.isBlank()) {
            WmsSku sku = skuMapper.selectOne(q.eq(WmsSku::getSkuName, name.trim()).last("LIMIT 1"));
            if (sku != null) {
                return sku;
            }
            q.clear();
            return skuMapper.selectOne(q.like(WmsSku::getSkuName, name.trim()).last("LIMIT 1"));
        }
        return null;
    }

    /** 调用视觉模型：单张图片 + 指令，返回模型文本中的 JSON 片段 */
    private String ask(String prompt, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException("请上传入库单据图片");
        }
        String mime = file.getContentType() == null ? MimeTypeUtils.IMAGE_JPEG_VALUE : file.getContentType();
        String content;
        try {
            ByteArrayResource bytes = new ByteArrayResource(file.getBytes()) {
                @Override
                public String getFilename() {
                    return file.getOriginalFilename();
                }
            };
            Media media = new Media(MimeTypeUtils.parseMimeType(mime), bytes);
            Prompt p = new Prompt(List.of(new SystemMessage(prompt),
                    UserMessage.builder().text("请识别这张图片").media(List.of(media)).build()));
            content = chatModel.call(p).getResult().getOutput().getText();
        } catch (IOException e) {
            throw new BizException("图片读取失败：" + e.getMessage());
        } catch (Exception e) {
            log.error("视觉模型调用失败", e);
            throw new BizException("视觉识别暂时不可用，请确认已配置支持识图的大模型服务");
        }
        if (content == null) {
            throw new BizException("模型未返回识别结果，请重试");
        }
        int start = content.indexOf('{');
        int end = content.lastIndexOf('}');
        return start >= 0 && end > start ? content.substring(start, end + 1) : content.trim();
    }

    private Map<String, Object> readJson(String json) {
        try {
            Map<String, Object> m = objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {
            });
            if (m == null) {
                throw new IllegalArgumentException("empty");
            }
            return m;
        } catch (Exception e) {
            throw new BizException("模型返回的内容不是有效 JSON，请换一张更清晰的照片重试");
        }
    }

    private String text(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    private int toInt(Object o) {
        if (o instanceof Number n) {
            return Math.max(0, n.intValue());
        }
        try {
            return Math.max(0, (int) Double.parseDouble(text(o).replaceAll("[^0-9.]", "")));
        } catch (Exception e) {
            return 0;
        }
    }
}
