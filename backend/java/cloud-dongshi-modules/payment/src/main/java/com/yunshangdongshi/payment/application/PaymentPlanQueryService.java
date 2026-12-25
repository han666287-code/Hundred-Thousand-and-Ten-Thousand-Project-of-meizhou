package com.yunshangdongshi.payment.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.payment.domain.PaymentPlanRecord;
import com.yunshangdongshi.payment.domain.PaymentPlanView;
import com.yunshangdongshi.payment.persistence.PaymentMapper;
import org.springframework.stereotype.Service;

@Service
public class PaymentPlanQueryService {
    private final PaymentMapper mapper;
    private final PermissionService permissionService;

    public PaymentPlanQueryService(
            PaymentMapper mapper,
            PermissionService permissionService
    ) {
        this.mapper = mapper;
        this.permissionService = permissionService;
    }

    public PaymentPlanView getForUser(long userId, String paymentPlanNo) {
        PaymentPlanRecord plan = mapper.selectPlan(paymentPlanNo);
        if (plan == null || plan.userId() == null || plan.userId() != userId) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return view(plan);
    }

    public PaymentPlanView getForAdmin(long operatorUserId, String paymentPlanNo) {
        PaymentPlanRecord plan = mapper.selectPlan(paymentPlanNo);
        if (plan == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        permissionService.requireAccess(
                operatorUserId, "payment:manage", null, plan.villageId(), null
        );
        return view(plan);
    }

    private PaymentPlanView view(PaymentPlanRecord plan) {
        return new PaymentPlanView(
                plan,
                mapper.selectComponents(plan.paymentPlanNo())
        );
    }
}
