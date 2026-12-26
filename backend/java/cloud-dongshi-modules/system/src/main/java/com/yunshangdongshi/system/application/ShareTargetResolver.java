package com.yunshangdongshi.system.application;

public interface ShareTargetResolver {
    String targetType();

    ShareTarget resolvePublic(long targetId);

    record ShareTarget(
            Long targetId,
            String targetNo,
            String targetName,
            Long villageId
    ) {
    }
}
