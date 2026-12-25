package com.yunshangdongshi.payment.domain;

import java.util.List;

public record PaymentPlanView(
        PaymentPlanRecord plan,
        List<PaymentPlanComponentRecord> components
) {
}
