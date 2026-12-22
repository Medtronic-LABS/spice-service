package com.mdtlabs.coreplatform.spiceservice.staticdata.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.mdtlabs.coreplatform.spiceservice.common.model.FormDefinition;

/**
 * UHIS-3824 (WB1-B6): which Workflow Builder APIs a set of roles may call, read from the Phase 1 table
 * {@code api_role_permission} (the same rows the request filter checks), so builder access needs no table of its own.
 */
@org.springframework.stereotype.Repository
public interface WorkflowPermissionRepository extends Repository<FormDefinition, Long> {

    /** {@code "METHOD api"} of each builder API that any of these roles (e.g. SUPER_ADMIN) may call. */
    @Query(value = "select distinct p.method || ' ' || p.api from api_role_permission p "
            + "where p.service_name = 'SPICE_SERVICE' and p.type = 'API_PERMISSION' and p.api like '/workflow-builder/%' "
            + "and p.is_deleted = false and p.is_active = true and p.roles && cast(array[:roles] as varchar[])",
            nativeQuery = true)
    List<String> apisOfRoles(@Param("roles") Collection<String> roles);
}
