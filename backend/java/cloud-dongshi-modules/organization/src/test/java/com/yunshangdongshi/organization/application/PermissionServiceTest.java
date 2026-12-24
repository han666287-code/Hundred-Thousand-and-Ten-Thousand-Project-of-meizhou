package com.yunshangdongshi.organization.application;

import com.yunshangdongshi.organization.domain.DataScopeRow;
import com.yunshangdongshi.organization.persistence.AccessQueryMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PermissionServiceTest {
    @Test
    void allowsOnlyMatchingVillageScope() {
        AccessQueryMapper mapper = mock(AccessQueryMapper.class);
        when(mapper.selectPermissionCodes(7L)).thenReturn(List.of("village:read"));
        when(mapper.selectScopes(7L)).thenReturn(List.of(scope("VILLAGE", 10L, null)));
        PermissionService service = new PermissionService(mapper);

        assertTrue(service.canAccess(7L, "village:read", null, 10L, null));
        assertFalse(service.canAccess(7L, "village:read", null, 11L, null));
    }

    @Test
    void denyScopeOverridesPlatformAllow() {
        AccessQueryMapper mapper = mock(AccessQueryMapper.class);
        when(mapper.selectPermissionCodes(7L)).thenReturn(List.of("village:read"));
        when(mapper.selectScopes(7L)).thenReturn(List.of(
                scope("PLATFORM", null, "ALLOW"),
                scope("VILLAGE", 11L, "DENY")
        ));
        PermissionService service = new PermissionService(mapper);

        assertTrue(service.canAccess(7L, "village:read", null, 10L, null));
        assertFalse(service.canAccess(7L, "village:read", null, 11L, null));
    }

    @Test
    void selfScopeRequiresMatchingOwner() {
        AccessQueryMapper mapper = mock(AccessQueryMapper.class);
        when(mapper.selectPermissionCodes(7L)).thenReturn(List.of("file:read"));
        when(mapper.selectScopes(7L)).thenReturn(List.of(scope("SELF", null, "ALLOW")));
        PermissionService service = new PermissionService(mapper);

        assertTrue(service.canAccess(7L, "file:read", null, null, 7L));
        assertFalse(service.canAccess(7L, "file:read", null, null, 8L));
    }

    private DataScopeRow scope(String type, Long villageId, String effect) {
        DataScopeRow row = new DataScopeRow();
        row.setScopeType(type);
        row.setTargetVillageId(villageId);
        row.setEffect(effect == null ? "ALLOW" : effect);
        return row;
    }
}
