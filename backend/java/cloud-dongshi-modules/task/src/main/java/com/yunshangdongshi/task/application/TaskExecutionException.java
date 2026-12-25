package com.yunshangdongshi.task.application;

public class TaskExecutionException extends RuntimeException {
    private final TaskFailureCategory category;
    private final String errorType;

    public TaskExecutionException(
            TaskFailureCategory category,
            String errorType,
            String message
    ) {
        super(message);
        this.category = category;
        this.errorType = errorType;
    }

    public TaskExecutionException(
            TaskFailureCategory category,
            String errorType,
            String message,
            Throwable cause
    ) {
        super(message, cause);
        this.category = category;
        this.errorType = errorType;
    }

    public TaskFailureCategory category() {
        return category;
    }

    public String errorType() {
        return errorType;
    }
}
