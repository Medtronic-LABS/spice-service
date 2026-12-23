package com.mdtlabs.coreplatform.adminservice.util;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.commonservice.common.audit.AuditChangeset;
import com.mdtlabs.coreplatform.commonservice.common.audit.AuditLogWriter;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.AuditLog;

/**
 * <p>
 * Writes a health facility's clinical workflow changes to {@code audit_log} (UHIS-3825, PRD UC-09: facility selections are
 * audited). The workflows are a link table, which the automatic audit listener skips, so the change is written here:
 * entity {@code HealthFacility}, action UPDATE, {@code {"clinicalWorkflowIds": {"old": [...], "new": [...]}}}. It goes
 * through {@link AuditLogWriter}, so it is written after the save commits and can never fail the save.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 15, 2026
 */
@Component
public class FacilityWorkflowAuditLogger {

    static final String ENTITY = "HealthFacility";
    static final String ACTION_UPDATE = "UPDATE";
    static final String FIELD = "clinicalWorkflowIds";

    private final AuditLogWriter auditLogWriter;

    public FacilityWorkflowAuditLogger(AuditLogWriter auditLogWriter) {
        this.auditLogWriter = auditLogWriter;
    }

    /** Records the facility's workflow ids before and after a save; nothing when they are the same or there is no id. */
    public void workflowsChanged(Long healthFacilityId, Collection<Long> before, Collection<Long> after) {
        if (healthFacilityId == null) {
            return;
        }
        var oldIds = before.stream().sorted().toList();
        var newIds = after.stream().sorted().toList();
        if (oldIds.equals(newIds)) {
            return;
        }
        Map<String, Object> change = new LinkedHashMap<>();
        change.put("old", oldIds);
        change.put("new", newIds);
        Map<String, Map<String, Object>> changes = new LinkedHashMap<>();
        changes.put(FIELD, change);

        UserContextDTO user = UserContextHolder.getUserDto();
        AuditLog row = new AuditLog();
        row.setEntity(ENTITY);
        row.setEntityId(healthFacilityId);
        row.setAction(ACTION_UPDATE);
        row.setChangedBy(user == null ? null : user.getId());
        row.setChangesetId(AuditChangeset.currentId());
        row.setChanges(changes);
        auditLogWriter.submit(row);
    }
}
