package com.mdtlabs.coreplatform.spiceservice.staticdata.repository;

import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import com.mdtlabs.coreplatform.spiceservice.common.model.FormMeta;

/**
 * UHIS-3422: when an admin last saved each clinical form, read from the audit log. A migration changes a form without
 * writing an audit row, so a form no admin has saved has no entry here.
 */
public interface FormAuditRepository extends Repository<FormMeta, Long> {

    /** One row per edited form: the form id and the time of its latest audited update. */
    @Query(value = "select entity_id, max(changed_at) from audit_log where entity = 'FormMeta' and action = 'UPDATE' "
            + "group by entity_id", nativeQuery = true)
    List<Object[]> lastEdits();
}
