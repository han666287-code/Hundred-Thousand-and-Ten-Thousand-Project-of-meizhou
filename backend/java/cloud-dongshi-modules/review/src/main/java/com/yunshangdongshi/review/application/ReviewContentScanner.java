package com.yunshangdongshi.review.application;

import com.yunshangdongshi.system.domain.ConfigRecord;
import com.yunshangdongshi.system.persistence.ConfigMapper;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

@Component
public class ReviewContentScanner {
    private final ConfigMapper configMapper;

    public ReviewContentScanner(ConfigMapper configMapper) {
        this.configMapper = configMapper;
    }

    public ScanResult scan(String content) {
        List<ConfigRecord> configs = configMapper.select("PLATFORM", null);
        if (matches(content, configValue(configs, "review.blocked_words"))) {
            return ScanResult.BLOCKED;
        }
        if (matches(content, configValue(configs, "review.suspicious_words"))) {
            return ScanResult.SUSPICIOUS;
        }
        return ScanResult.PASS;
    }

    private String configValue(List<ConfigRecord> configs, String key) {
        return configs.stream()
                .filter(config -> key.equals(config.configKey()))
                .map(ConfigRecord::configValue)
                .findFirst()
                .orElse(null);
    }

    private boolean matches(String content, String words) {
        if (words == null || words.isBlank()) {
            return false;
        }
        String normalized = content.toLowerCase(Locale.ROOT);
        for (String word : words.split("[,，]")) {
            String candidate = word.trim().toLowerCase(Locale.ROOT);
            if (!candidate.isEmpty() && normalized.contains(candidate)) {
                return true;
            }
        }
        return false;
    }

    public enum ScanResult {
        PASS,
        SUSPICIOUS,
        BLOCKED
    }
}
