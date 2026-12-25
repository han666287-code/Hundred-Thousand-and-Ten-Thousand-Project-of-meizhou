package com.yunshangdongshi.payment.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class PaymentCompositionService {
    public Composition compose(BigDecimal orderPayAmount) {
        if (orderPayAmount == null || orderPayAmount.signum() <= 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "支付金额不合法");
        }
        // 教师虚拟币构成在 P4 接入；当前普通消费交易只生成微信支付构成。
        return new Composition(
                1,
                orderPayAmount,
                BigDecimal.ZERO,
                List.of(new PlannedComponent(1, "WECHAT", orderPayAmount))
        );
    }

    public record PlannedComponent(
            int componentNo,
            String channelType,
            BigDecimal amount
    ) {
    }

    public record Composition(
            int version,
            BigDecimal wechatAmount,
            BigDecimal virtualCurrencyAmount,
            List<PlannedComponent> components
    ) {
    }
}
