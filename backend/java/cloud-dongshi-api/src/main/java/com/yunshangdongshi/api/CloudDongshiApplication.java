package com.yunshangdongshi.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication(
        scanBasePackages = "com.yunshangdongshi",
        exclude = UserDetailsServiceAutoConfiguration.class
)
@MapperScan({
        "com.yunshangdongshi.identity.persistence",
        "com.yunshangdongshi.organization.persistence",
        "com.yunshangdongshi.village.persistence",
        "com.yunshangdongshi.system.persistence",
        "com.yunshangdongshi.audit.persistence",
        "com.yunshangdongshi.task.persistence",
        "com.yunshangdongshi.product.persistence",
        "com.yunshangdongshi.inventory.persistence",
        "com.yunshangdongshi.order.persistence",
        "com.yunshangdongshi.payment.persistence",
        "com.yunshangdongshi.aftersale.persistence",
        "com.yunshangdongshi.logistics.persistence",
        "com.yunshangdongshi.review.persistence",
        "com.yunshangdongshi.wallet.persistence",
        "com.yunshangdongshi.finance.persistence",
        "com.yunshangdongshi.automobile.persistence",
        "com.yunshangdongshi.tourism.persistence",
        "com.yunshangdongshi.infrastructure.idempotency"
})
public class CloudDongshiApplication {
    public static void main(String[] args) {
        SpringApplication.run(CloudDongshiApplication.class, args);
    }
}

