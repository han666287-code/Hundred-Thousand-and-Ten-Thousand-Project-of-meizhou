package com.yunshangdongshi.wallet.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.regex.Pattern;

@Component
public class WalletCommandValidator {
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("9999999999.99");
    private static final Pattern BUSINESS_TYPE =
            Pattern.compile("^[A-Z][A-Z0-9_]{0,31}$");

    public ValidatedCommand validate(
            TeacherWalletService.WalletCommand command
    ) {
        if (command == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "虚拟币命令不能为空");
        }
        return new ValidatedCommand(
                amount(command.amount()),
                businessType(command.businessType()),
                businessNo(command.businessNo()),
                reason(command.reason()),
                command.operatorUserId()
        );
    }

    public BigDecimal amount(BigDecimal amount) {
        if (amount == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "虚拟币金额不能为空");
        }
        if (amount.signum() <= 0 || amount.scale() > 2 || amount.compareTo(MAX_AMOUNT) > 0) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST, "虚拟币金额必须为正数且最多两位小数"
            );
        }
        return amount.setScale(2);
    }

    public String businessType(String value) {
        String normalized = required(value, "业务类型", 32);
        if (!BUSINESS_TYPE.matcher(normalized).matches()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "业务类型格式不合法");
        }
        return normalized;
    }

    public String businessNo(String value) {
        return required(value, "业务编号", 100);
    }

    public String reason(String value) {
        return required(value, "变动原因", 500);
    }

    private String required(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, fieldName + "不能为空");
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, fieldName + "过长");
        }
        return normalized;
    }

    public record ValidatedCommand(
            BigDecimal amount,
            String businessType,
            String businessNo,
            String reason,
            Long operatorUserId
    ) {
    }
}
