package com.mdtlabs.coreplatform.spiceservice.common;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.audit.AuditChangeset;
import com.mdtlabs.coreplatform.commonservice.common.audit.AuditColumnDenylist;
import com.mdtlabs.coreplatform.commonservice.common.audit.AuditLogWriter;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.AuditLog;

/**
 * UHIS-3203: explicit {@code audit_log} row for config changes the Hibernate {@code AuditLogListener} cannot see:
 * collection associations and join tables (it skips them), and anything written through Redis or native SQL.
 * One call writes one row, in the same shape the listener uses ({@code field -> {old, new}}), so history reads the same.
 * <p>
 * Rows go through {@link AuditLogWriter}: written after the business transaction commits, an audit failure never
 * rolls the change back, and a rolled-back change leaves no row. Nothing calls this until the E2 write paths.
 */
@Service
public class ConfigAuditService {

    public static final String CREATE = "CREATE";
    public static final String UPDATE = "UPDATE";
    public static final String DELETE = "DELETE";

    private static final String OLD = "old";
    private static final String NEW = "new";

    private final AuditLogWriter auditLogWriter;

    @Autowired
    public ConfigAuditService(AuditLogWriter auditLogWriter) {
        this.auditLogWriter = auditLogWriter;
    }

    /**
     * @param entity simple entity name, e.g. {@code Menu}
     * @param id     the entity's numeric id
     * @param action {@link #CREATE}, {@link #UPDATE} or {@link #DELETE}
     * @param before field -> value before the change (null for CREATE)
     * @param after  field -> value after the change (null for DELETE)
     */
    public void recordChange(String entity, Long id, String action, Map<String, Object> before, Map<String, Object> after) {
        try {
            Map<String, Map<String, Object>> changes = diff(before, after);
            // As the listener does: CREATE and DELETE are lifecycle events, always recorded; an UPDATE with no change is not.
            if (changes.isEmpty() && UPDATE.equals(action)) {
                return;
            }
            AuditLog auditLog = new AuditLog();
            auditLog.setEntity(entity);
            auditLog.setEntityId(id);
            auditLog.setAction(action);
            auditLog.setChanges(changes);
            auditLog.setChangesetId(AuditChangeset.currentId());
            UserContextDTO user = UserContextHolder.getUserDto();
            if (user != null) {
                auditLog.setChangedBy(user.getId());
                auditLog.setTenantId(AuditLogWriter.tenantOrNull(user.getTenantId()));
            }
            auditLogWriter.submit(auditLog);
        } catch (Exception exception) {
            Logger.logError(String.format("config audit failed for %s %s id=%s", action, entity, id), exception);
        }
    }

    private static Map<String, Map<String, Object>> diff(Map<String, Object> before, Map<String, Object> after) {
        Set<String> fields = new LinkedHashSet<>();
        if (before != null) {
            fields.addAll(before.keySet());
        }
        if (after != null) {
            fields.addAll(after.keySet());
        }
        Map<String, Map<String, Object>> changes = new LinkedHashMap<>();
        for (String field : fields) {
            Object oldValue = before == null ? null : before.get(field);
            Object newValue = after == null ? null : after.get(field);
            if (AuditColumnDenylist.isDenied(field) || Objects.equals(oldValue, newValue)) {
                continue;
            }
            Map<String, Object> change = new LinkedHashMap<>();
            change.put(OLD, oldValue);
            change.put(NEW, newValue);
            changes.put(field, change);
        }
        return changes;
    }
}
