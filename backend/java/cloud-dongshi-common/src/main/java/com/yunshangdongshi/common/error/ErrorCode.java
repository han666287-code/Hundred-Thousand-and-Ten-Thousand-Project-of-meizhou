package com.yunshangdongshi.common.error;

public enum ErrorCode {
    BAD_REQUEST("COMMON_400", "请求参数或业务状态不正确"),
    UNAUTHORIZED("COMMON_401", "身份认证失败"),
    FORBIDDEN("COMMON_403", "无权访问当前资源"),
    NOT_FOUND("COMMON_404", "请求的资源不存在"),
    METHOD_NOT_ALLOWED("COMMON_405", "请求方法不受支持"),
    CONFLICT("COMMON_409", "资源状态发生冲突"),
    INTERNAL_ERROR("COMMON_500", "系统内部错误");

    private final String code;
    private final String message;

    ErrorCode(String code, String message) {
        this.code = code;
        this.message = message;
    }

    public String code() {
        return code;
    }

    public String message() {
        return message;
    }
}
