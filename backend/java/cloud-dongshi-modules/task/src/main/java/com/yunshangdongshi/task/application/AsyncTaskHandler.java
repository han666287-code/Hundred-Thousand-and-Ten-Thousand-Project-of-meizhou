package com.yunshangdongshi.task.application;

import com.yunshangdongshi.task.domain.AsyncTaskRecord;

public interface AsyncTaskHandler {
    String taskType();

    String handle(AsyncTaskRecord task);
}
