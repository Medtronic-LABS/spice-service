package com.mdtlabs.coreplatform.spiceservice.common;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.mdtlabs.coreplatform.commonservice.common.audit.AuditLogWriter;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.AuditLog;

class ConfigAuditServiceTest {

    private final AuditLogWriter writer = mock(AuditLogWriter.class);
    private final ConfigAuditService service = new ConfigAuditService(writer);

    @AfterEach
    void clear() {
        UserContextHolder.clear();
    }

    private AuditLog written() {
        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(writer, times(1)).submit(captor.capture());
        return captor.getValue();
    }

    /** A join-table change (collection of ids) is invisible to the Hibernate listener; one call = one row. */
    @Test
    void joinTableChangeWritesOneRow() {
        service.recordChange("Menu", 7L, ConfigAuditService.UPDATE,
                Map.of("workflowIds", List.of(1L, 2L)), Map.of("workflowIds", List.of(1L, 2L, 3L)));
        AuditLog row = written();
        assertEquals("Menu", row.getEntity());
        assertEquals(7L, row.getEntityId());
        assertEquals("UPDATE", row.getAction());
        assertEquals(List.of(1L, 2L), row.getChanges().get("workflowIds").get("old"));
        assertEquals(List.of(1L, 2L, 3L), row.getChanges().get("workflowIds").get("new"));
    }

    @Test
    void onlyChangedFieldsAreRecordedAndDeniedFieldsNever() {
        service.recordChange("Meta", 3L, ConfigAuditService.UPDATE,
                Map.of("name", "a", "isActive", true, "updatedAt", "x"),
                Map.of("name", "a", "isActive", false, "updatedAt", "y"));
        assertEquals(List.of("isActive"), List.copyOf(written().getChanges().keySet()));
    }

    @Test
    void unchangedUpdateWritesNothing() {
        service.recordChange("Meta", 3L, ConfigAuditService.UPDATE, Map.of("name", "a"), Map.of("name", "a"));
        verify(writer, never()).submit(any(AuditLog.class));
    }

    @Test
    void createAndDeleteAreAlwaysRecordedEvenWhenEmpty() {
        service.recordChange("Menu", 1L, ConfigAuditService.CREATE, null, Map.of("roleName", "SK"));
        assertEquals("SK", written().getChanges().get("roleName").get("new"));
        assertNull(written().getChanges().get("roleName").get("old"));
    }

    @Test
    void deleteWithEmptySnapshotStillWritesARow() {
        service.recordChange("Menu", 1L, ConfigAuditService.DELETE, null, null);
        assertEquals("DELETE", written().getAction());
        assertFalse(written().getChanges().containsKey("x"));
    }

    @Test
    void recordsActingUserWhenPresent() {
        UserContextDTO user = new UserContextDTO();
        user.setId(42L);
        user.setTenantId(10L);
        UserContextHolder.setUserDto(user);
        service.recordChange("Menu", 1L, ConfigAuditService.CREATE, null, Map.of("a", 1));
        assertEquals(42L, written().getChangedBy());
        assertEquals(10L, written().getTenantId());
    }

    @Test
    void auditFailureNeverPropagates() {
        doThrow(new RuntimeException("db down")).when(writer).submit(any(AuditLog.class));
        Map<String, Object> after = Map.of("a", 1);
        assertDoesNotThrow(() -> service.recordChange("Menu", 1L, ConfigAuditService.CREATE, null, after));
    }
}
