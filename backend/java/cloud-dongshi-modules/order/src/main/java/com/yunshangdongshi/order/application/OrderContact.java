package com.yunshangdongshi.order.application;

public record OrderContact(
        String receiverName,
        String receiverMobile,
        String province,
        String city,
        String district,
        String detailAddress
) {
    public String fullAddress() {
        return province + city + district + detailAddress;
    }
}
