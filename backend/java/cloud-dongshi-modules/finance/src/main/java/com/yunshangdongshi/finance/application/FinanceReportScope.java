package com.yunshangdongshi.finance.application;

import java.util.List;

public record FinanceReportScope(
        boolean allVillages,
        List<Long> allowedVillageIds,
        List<Long> deniedVillageIds,
        Long requestedVillageId
) {
    public FinanceReportScope {
        allowedVillageIds = List.copyOf(allowedVillageIds);
        deniedVillageIds = List.copyOf(deniedVillageIds);
    }

    public String scopeType() {
        if (requestedVillageId != null) {
            return "VILLAGE";
        }
        return allVillages ? "PLATFORM" : "VILLAGES";
    }

    public String effectiveDescription() {
        if (requestedVillageId != null) {
            return "VILLAGE:" + requestedVillageId;
        }
        if (!allVillages) {
            return "VILLAGES:" + join(allowedVillageIds);
        }
        if (deniedVillageIds.isEmpty()) {
            return "ALL";
        }
        return "ALL_EXCEPT:" + join(deniedVillageIds);
    }

    public List<Long> effectiveVillageIds() {
        return allVillages ? List.of() : allowedVillageIds;
    }

    private String join(List<Long> values) {
        return values.stream().map(String::valueOf).reduce((left, right) ->
                left + "," + right).orElse("NONE");
    }
}
