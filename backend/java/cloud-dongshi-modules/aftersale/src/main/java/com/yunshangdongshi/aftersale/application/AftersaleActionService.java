package com.yunshangdongshi.aftersale.application;

import com.yunshangdongshi.aftersale.domain.AftersaleActionRecord;
import com.yunshangdongshi.aftersale.domain.AftersaleRecord;
import com.yunshangdongshi.aftersale.persistence.AftersaleActionMapper;
import com.yunshangdongshi.audit.application.AuditService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class AftersaleActionService {
    private final AftersaleActionMapper mapper;
    private final AuditService auditService;

    public AftersaleActionService(AftersaleActionMapper mapper, AuditService auditService) {
        this.mapper = mapper;
        this.auditService = auditService;
    }

    public void record(
            AftersaleRecord aftersale,
            long actorUserId,
            String actionType,
            String fromStatus,
            String toStatus,
            String reason
    ) {
        AftersaleActionRecord action = new AftersaleActionRecord();
        action.setActionNo("AFA-" + UUID.randomUUID());
        action.setAftersaleNo(aftersale.getAftersaleNo());
        action.setVillageId(aftersale.getVillageId());
        action.setActorUserId(actorUserId);
        action.setActionType(actionType);
        action.setFromStatus(fromStatus);
        action.setToStatus(toStatus);
        action.setReason(reason);
        mapper.insert(action);
        auditService.record(
                actorUserId, null, aftersale.getVillageId(), "AFTERSALE",
                actionType, "AFTERSALE", aftersale.getAftersaleNo(), "SUCCESS", reason
        );
    }

    public List<AftersaleActionRecord> list(String aftersaleNo) {
        return mapper.list(aftersaleNo);
    }
}
