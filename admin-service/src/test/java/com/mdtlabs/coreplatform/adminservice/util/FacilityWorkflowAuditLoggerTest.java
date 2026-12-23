package com.mdtlabs.coreplatform.adminservice.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.mdtlabs.coreplatform.commonservice.common.audit.AuditLogWriter;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.AuditLog;

class FacilityWorkflowAuditLoggerTest {

    private final AuditLogWriter writer = mock(AuditLogWriter.class);
    private final FacilityWorkflowAuditLogger logger = new FacilityWorkflowAuditLogger(writer);

    @Test
    void aChangedWorkflowSetIsWrittenWithOldAndNewIds() {
        logger.workflowsChanged(3L, Set.of(23L, 4L, 21L), Set.of(21L, 4L));

        ArgumentCaptor<AuditLog> row = ArgumentCaptor.forClass(AuditLog.class);
        verify(writer).submit(row.capture());
        assertEquals("HealthFacility", row.getValue().getEntity());
        assertEquals(3L, row.getValue().getEntityId());
        assertEquals("UPDATE", row.getValue().getAction());
        assertEquals(Map.of("clinicalWorkflowIds", Map.of("old", List.of(4L, 21L, 23L), "new", List.of(4L, 21L))),
                row.getValue().getChanges());
    }

    @Test
    void theSameSetWritesNothing() {
        logger.workflowsChanged(3L, Set.of(4L, 21L), List.of(21L, 4L));

        verify(writer, never()).submit(org.mockito.ArgumentMatchers.any(AuditLog.class));
    }
}
