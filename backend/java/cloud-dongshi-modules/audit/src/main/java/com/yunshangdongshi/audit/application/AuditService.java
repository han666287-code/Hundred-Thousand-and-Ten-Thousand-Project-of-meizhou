package com.yunshangdongshi.audit.application;

import com.yunshangdongshi.audit.domain.AuditEventView;
import com.yunshangdongshi.audit.persistence.AuditEventMapper;
import com.yunshangdongshi.common.request.RequestContext;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class AuditService {
    private final AuditEventMapper mapper;

    public AuditService(AuditEventMapper mapper) {
        this.mapper = mapper;
    }

    public void record(
            Long operatorUserId,
            Long organizationId,
            Long villageId,
            String moduleCode,
            String actionCode,
            String objectType,
            String objectId,
            String result,
            String reason
    ) {
        AuditEventView event = new AuditEventView();
        event.setEventNo("AUD-" + UUID.randomUUID());
        event.setOperatorUserId(operatorUserId);
        event.setOrganizationId(organizationId);
        event.setVillageId(villageId);
        event.setModuleCode(moduleCode);
        event.setActionCode(actionCode);
        event.setObjectType(objectType);
        event.setObjectId(objectId);
        event.setResult(result);
        event.setReason(reason);
        event.setRequestId(RequestContext.currentRequestId());
        mapper.insert(event);
    }

    public List<AuditEventView> recent(Long organizationId, Long villageId, int limit) {
        return mapper.selectRecent(organizationId, villageId, Math.min(Math.max(limit, 1), 200));
    }
}
