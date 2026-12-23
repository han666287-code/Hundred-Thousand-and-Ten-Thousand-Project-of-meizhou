package com.yunshangdongshi.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(
        scanBasePackages = "com.yunshangdongshi",
        exclude = UserDetailsServiceAutoConfiguration.class
)
public class CloudDongshiApplication {
    public static void main(String[] args) {
        SpringApplication.run(CloudDongshiApplication.class, args);
    }
}
