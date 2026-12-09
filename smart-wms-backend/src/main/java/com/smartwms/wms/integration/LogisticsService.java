package com.smartwms.wms.integration;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartwms.wms.entity.WmsPackage;
import com.smartwms.wms.mapper.WmsPackageMapper;
import com.smartwms.wms.util.WmsUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.client.RestClient;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 物流适配器：发货后生成运单号，并把物流信息回调给 OMS。
 * - 未配置顺丰沙箱账号（wms.sf.partner-id / wms.sf.key）时使用「模拟承运商」生成运单号，发货流程不受影响；
 * - OMS 回调地址 wms.oms.callback-url 为空时不回调；回调失败只记录日志，不回滚发货。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LogisticsService {

    private final WmsPackageMapper packageMapper;
    private final WmsUtil wmsUtil;
    private final ObjectMapper objectMapper;
    private final RestClient.Builder restClientBuilder;

    @Value("${wms.sf.sandbox-url:https://sfapi-sbox.sf-express.com}")
    private String sfSandboxUrl;
    @Value("${wms.sf.partner-id:}")
    private String sfPartnerId;
    @Value("${wms.sf.key:}")
    private String sfKey;
    @Value("${wms.oms.callback-url:}")
    private String omsCallbackUrl;

    /** 发货事务提交后（同步执行，失败不影响发货）：补运单号、没有包裹记录的补一条默认包裹，再回调 OMS */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onShipped(OutboundShippedEvent event) {
        try {
            List<WmsPackage> packages = packageMapper.selectList(new LambdaQueryWrapper<WmsPackage>()
                    .eq(WmsPackage::getOutboundId, event.getOutboundId()));
            if (packages.isEmpty()) {
                WmsPackage pkg = new WmsPackage();
                pkg.setOutboundId(event.getOutboundId());
                pkg.setPackageNo(wmsUtil.genNo("PKG"));
                pkg.setCarrier("顺丰速运");
                pkg.setStatus(1);
                packages.add(pkg);
            }
            for (WmsPackage pkg : packages) {
                boolean changed = false;
                if (pkg.getTrackingNo() == null || pkg.getTrackingNo().isBlank()) {
                    pkg.setTrackingNo(createTrackingNo(pkg.getCarrier()));
                    changed = true;
                }
                if (pkg.getStatus() == null || pkg.getStatus() != 1) {
                    pkg.setStatus(1);
                    changed = true;
                }
                if (pkg.getId() == null) {
                    // 快速发货没有包裹记录：补一条默认包裹
                    pkg.setTrackingNo(createTrackingNo(pkg.getCarrier()));
                    pkg.setStatus(1);
                    packageMapper.insert(pkg);
                } else if (changed) {
                    packageMapper.updateById(pkg);
                }
            }
            packages = packageMapper.selectList(new LambdaQueryWrapper<WmsPackage>()
                    .eq(WmsPackage::getOutboundId, event.getOutboundId()));
            callbackOms(event.getOrderNo(), packages);
        } catch (Exception e) {
            log.error("发货后处理物流信息失败，出库单 {}：{}", event.getOrderNo(), String.valueOf(e));
        }
    }

    /** 向承运商下单并返回运单号 */
    public String createTrackingNo(String carrier) {
        if (sfPartnerId.isBlank() || sfKey.isBlank()) {
            // 模拟承运商：本地无沙箱账号时生成可辨识的模拟运单号
            return "SFMOCK" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + randomDigits(8);
        }
        try {
            // 顺丰沙箱下单（需在开放平台申请的沙箱 partnerId / key；此处只做下单取运单号）
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("partnerId", sfPartnerId);
            body.put("requestId", wmsUtil.genNo("SFREQ"));
            body.put("carrier", carrier);
            body.put("timestamp", System.currentTimeMillis());
            body.put("sign", sign(sfPartnerId, sfKey, String.valueOf(body.get("requestId"))));
            String resp = restClientBuilder.build().post().uri(sfSandboxUrl + "/api/open/createOrder")
                    .contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(String.class);
            Map<?, ?> map = objectMapper.readValue(resp == null ? "{}" : resp, Map.class);
            Object no = map == null ? null : map.get("trackingNo");
            if (no == null || no.toString().isBlank()) {
                throw new IllegalStateException("承运商未返回运单号：" + resp);
            }
            return no.toString();
        } catch (Exception e) {
            log.error("顺丰沙箱下单失败，改用模拟运单号：{}", String.valueOf(e));
            return "SFMOCK" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + randomDigits(8);
        }
    }

    /** 回调 OMS：推送订单已发货与物流单号；失败不重试、不影响发货 */
    public void callbackOms(String orderNo, List<WmsPackage> packages) {
        if (omsCallbackUrl == null || omsCallbackUrl.isBlank()) {
            return;
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("orderNo", orderNo);
        body.put("status", "SHIPPED");
        List<Map<String, Object>> list = new ArrayList<>();
        for (WmsPackage p : packages) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("packageNo", p.getPackageNo());
            m.put("carrier", p.getCarrier());
            m.put("trackingNo", p.getTrackingNo());
            list.add(m);
        }
        body.put("packages", list);
        try {
            // 以带明确长度的字符串发送：部分轻量接收端不接受分块请求体
            String resp = restClientBuilder.build().post().uri(omsCallbackUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(objectMapper.writeValueAsString(body)).retrieve().body(String.class);
            log.info("已回调 OMS：{} -> {}", orderNo, resp);
        } catch (Exception e) {
            log.error("回调 OMS 失败，出库单 " + orderNo, e);
        }
    }

    /** 顺丰开放平台签名：MD5(参数拼接 + key) 转大写（沙箱按平台文档替换为实际算法） */
    private String sign(String partnerId, String key, String requestId) {
        String raw = partnerId + requestId + key;
        try {
            byte[] bytes = java.security.MessageDigest.getInstance("MD5").digest(raw.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02X", b));
            }
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private String randomDigits(int n) {
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }
}
