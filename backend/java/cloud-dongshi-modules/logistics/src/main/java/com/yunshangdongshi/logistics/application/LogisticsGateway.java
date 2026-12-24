package com.yunshangdongshi.logistics.application;

public interface LogisticsGateway {
    TrackingResult query(String carrierCode, String trackingNo);
    record TrackingResult(String status, String summary) {}
}
