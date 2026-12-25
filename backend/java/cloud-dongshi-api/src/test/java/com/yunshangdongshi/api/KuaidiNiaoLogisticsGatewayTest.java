package com.yunshangdongshi.api;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.logistics.application.KuaidiNiaoLogisticsGateway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Arrays;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KuaidiNiaoLogisticsGatewayTest {
    private HttpServer server;
    private final AtomicReference<String> capturedBody = new AtomicReference<>();

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/query", exchange -> {
            capturedBody.set(readBody(exchange));
            respond(exchange, """
                    {
                      "EBusinessID":"123",
                      "Success":true,
                      "State":"3",
                      "Reason":"",
                      "Traces":[
                        {"AcceptTime":"2026-12-25 10:00:00","AcceptStation":"已签收"},
                        {"AcceptTime":"2026-12-24 18:00:00","AcceptStation":"运输中"}
                      ]
                    }
                    """);
        });
        server.createContext("/fail", exchange -> {
            readBody(exchange);
            respond(exchange, """
                    {"Success":false,"Reason":"快递单号不存在"}
                    """);
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void queriesKuaidiNiaoWithSignedFormAndMapsTraces() throws Exception {
        KuaidiNiaoLogisticsGateway gateway = gateway("/query");
        var result = gateway.query("SF", "SF-NO-001");

        assertEquals("DELIVERED", result.status());
        assertTrue(result.summary().contains("2026-12-25 10:00:00 已签收"));
        assertTrue(result.summary().contains("运输中"));
        Map<String, String> form = parseForm(capturedBody.get());
        assertEquals("123", form.get("EBusinessID"));
        assertEquals("1002", form.get("RequestType"));
        assertEquals("2", form.get("DataType"));
        assertTrue(form.get("RequestData").contains("\"ShipperCode\":\"SF\""));
        assertTrue(form.get("RequestData").contains("\"LogisticCode\":\"SF-NO-001\""));
        assertEquals(expectedSign(form.get("RequestData"), "secret-key"), form.get("DataSign"));
    }

    @Test
    void channelRejectionBecomesBusinessConflictWithoutFakeTracking() {
        KuaidiNiaoLogisticsGateway gateway = gateway("/fail");
        BusinessException error = assertThrows(BusinessException.class,
                () -> gateway.query("SF", "SF-NOT-FOUND"));
        assertEquals(ErrorCode.CONFLICT, error.errorCode());
        assertTrue(error.getMessage().contains("快递单号不存在"));
    }

    private KuaidiNiaoLogisticsGateway gateway(String path) {
        return new KuaidiNiaoLogisticsGateway(
                "http://127.0.0.1:" + server.getAddress().getPort() + path,
                "123",
                "secret-key",
                Duration.ofSeconds(2),
                new ObjectMapper()
        );
    }

    private String readBody(HttpExchange exchange) throws IOException {
        return new String(
                exchange.getRequestBody().readAllBytes(),
                StandardCharsets.UTF_8
        );
    }

    private void respond(HttpExchange exchange, String body) throws IOException {
        byte[] content = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json;charset=UTF-8");
        exchange.sendResponseHeaders(200, content.length);
        exchange.getResponseBody().write(content);
        exchange.close();
    }

    private Map<String, String> parseForm(String body) {
        return Arrays.stream(body.split("&"))
                .map(part -> part.split("=", 2))
                .collect(Collectors.toMap(
                        pair -> decode(pair[0]),
                        pair -> decode(pair.length > 1 ? pair[1] : "")
                ));
    }

    private String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private String expectedSign(String requestData, String apiKey) throws Exception {
        byte[] digest = MessageDigest.getInstance("MD5").digest(
                (requestData + apiKey).getBytes(StandardCharsets.UTF_8)
        );
        return Base64.getEncoder().encodeToString(digest);
    }
}
