package com.yunshangdongshi.logistics.application;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

@Component
@ConditionalOnProperty(name = "app.logistics.provider", havingValue = "kdniao")
public class KuaidiNiaoLogisticsGateway implements LogisticsGateway {
    private static final String REQUEST_TYPE = "1002";
    private static final int SUMMARY_LIMIT = 1000;

    private final String endpoint;
    private final String eBusinessId;
    private final String apiKey;
    private final Duration timeout;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public KuaidiNiaoLogisticsGateway(
            @Value("${app.logistics.kdniao.endpoint:}") String endpoint,
            @Value("${app.logistics.kdniao.e-business-id:}") String eBusinessId,
            @Value("${app.logistics.kdniao.api-key:}") String apiKey,
            @Value("${app.logistics.kdniao.timeout:PT5S}") Duration timeout,
            ObjectMapper objectMapper
    ) {
        this.endpoint = endpoint;
        this.eBusinessId = eBusinessId;
        this.apiKey = apiKey;
        this.timeout = timeout;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(timeout)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    @Override
    public TrackingResult query(String carrierCode, String trackingNo) {
        requireConfigured();
        try {
            Map<String, String> requestData = new LinkedHashMap<>();
            requestData.put("ShipperCode", carrierCode.trim());
            requestData.put("LogisticCode", trackingNo.trim());
            String json = objectMapper.writeValueAsString(requestData);
            String form = formBody(json);
            HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint.trim()))
                    .timeout(timeout)
                    .header("Content-Type", "application/x-www-form-urlencoded;charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(form, StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw failure("快递鸟查询失败，HTTP " + response.statusCode());
            }
            KdniaoResponse result = objectMapper.readValue(
                    response.body(), KdniaoResponse.class
            );
            if (!Boolean.TRUE.equals(result.Success())) {
                throw failure(
                        "快递鸟查询失败：" + safeReason(result.Reason())
                );
            }
            return new TrackingResult(
                    status(result.State()),
                    summary(result.Traces(), result.Reason())
            );
        } catch (BusinessException exception) {
            throw exception;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw failure("快递鸟查询超时");
        } catch (Exception exception) {
            throw failure("快递鸟查询失败，请稍后重试");
        }
    }

    private void requireConfigured() {
        if (blank(endpoint) || blank(eBusinessId) || blank(apiKey)) {
            throw failure("快递鸟配置不完整");
        }
        if (timeout == null || timeout.isZero() || timeout.isNegative()) {
            throw failure("快递鸟超时配置不合法");
        }
    }

    private String formBody(String requestData) throws Exception {
        return "EBusinessID=" + encode(eBusinessId)
                + "&RequestType=" + REQUEST_TYPE
                + "&RequestData=" + encode(requestData)
                + "&DataSign=" + encode(sign(requestData))
                + "&DataType=2";
    }

    private String sign(String requestData) throws Exception {
        byte[] digest = MessageDigest.getInstance("MD5").digest(
                (requestData + apiKey).getBytes(StandardCharsets.UTF_8)
        );
        return Base64.getEncoder().encodeToString(digest);
    }

    private String status(String state) {
        if (state == null) {
            return "UNKNOWN";
        }
        return switch (state.trim()) {
            case "0" -> "PENDING";
            case "1" -> "COLLECTED";
            case "2" -> "IN_TRANSIT";
            case "3" -> "DELIVERED";
            case "4" -> "EXCEPTION";
            case "5" -> "FORWARDED";
            case "6" -> "CUSTOMS";
            case "7" -> "REJECTED";
            default -> "UNKNOWN";
        };
    }

    private String summary(List<Trace> traces, String reason) {
        if (traces == null || traces.isEmpty()) {
            return truncate(blank(reason) ? "暂无物流轨迹" : reason.trim(), SUMMARY_LIMIT);
        }
        StringJoiner joiner = new StringJoiner(" | ");
        for (Trace trace : traces) {
            if (trace == null || blank(trace.AcceptStation())) {
                continue;
            }
            String item = (blank(trace.AcceptTime()) ? "" : trace.AcceptTime().trim() + " ")
                    + trace.AcceptStation().trim();
            if (joiner.length() + item.length() + 3 > SUMMARY_LIMIT) {
                break;
            }
            joiner.add(item);
        }
        return joiner.length() == 0 ? "暂无物流轨迹" : joiner.toString();
    }

    private String safeReason(String reason) {
        if (blank(reason)) {
            return "渠道未返回原因";
        }
        return truncate(reason.trim(), 200);
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private BusinessException failure(String message) {
        return new BusinessException(ErrorCode.CONFLICT, message);
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private String truncate(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record KdniaoResponse(
            @JsonProperty("Success") Boolean Success,
            @JsonProperty("State") String State,
            @JsonProperty("Reason") String Reason,
            @JsonProperty("Traces") List<Trace> Traces
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Trace(
            @JsonProperty("AcceptTime") String AcceptTime,
            @JsonProperty("AcceptStation") String AcceptStation
    ) {
    }
}
