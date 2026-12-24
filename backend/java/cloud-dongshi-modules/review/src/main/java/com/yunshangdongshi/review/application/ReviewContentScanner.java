package com.yunshangdongshi.review.application;

import com.yunshangdongshi.system.application.SensitiveWordService;
import org.springframework.stereotype.Component;

@Component
public class ReviewContentScanner {
    private final SensitiveWordService sensitiveWordService;

    public ReviewContentScanner(SensitiveWordService sensitiveWordService) {
        this.sensitiveWordService = sensitiveWordService;
    }

    public ScanResult scan(String content) {
        String result = sensitiveWordService.evaluate(content);
        return switch (result) {
            case "BLOCKED" -> ScanResult.BLOCKED;
            case "SUSPICIOUS" -> ScanResult.SUSPICIOUS;
            default -> ScanResult.PASS;
        };
    }

    public enum ScanResult {
        PASS,
        SUSPICIOUS,
        BLOCKED
    }
}
