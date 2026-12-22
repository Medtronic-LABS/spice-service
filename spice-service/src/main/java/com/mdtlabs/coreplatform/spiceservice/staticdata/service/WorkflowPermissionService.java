package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.RoleDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.WorkflowPermissionRepository;

/**
 * UHIS-3824 (WB1-B6, PRD 6.2): Workflow Builder access is checked by permission key, not by role name. The keys come
 * from the Phase 1 table {@code api_role_permission}: a role holds a key when it may call that key's API
 * ({@link #KEY_APIS}), so giving a role an API in the existing permission rows is all it takes. A super user holds
 * every builder key. Every builder API checks the key it needs, so hiding a control in the portal is never the only
 * guard.
 */
@Service
public class WorkflowPermissionService {

    public static final String VIEW = "workflow.view";
    public static final String EDIT = "workflow.edit";
    public static final String TRANSLATE = "workflow.translate";
    public static final String PUBLISH = "workflow.publish";
    /** Filling published workflows in the app; the app keeps using each workflow's tile roles. */
    public static final String RUN = "workflow.run";
    /** The keys the builder checks. */
    public static final List<String> BUILDER_KEYS = List.of(VIEW, EDIT, TRANSLATE, PUBLISH);
    /**
     * The API that grants each key. A translator role is given the translations API (and, for the Bangla display
     * name, the details draft API) without the form draft API, so it does not hold {@link #EDIT}.
     */
    public static final Map<String, String> KEY_APIS = Map.of(
            VIEW, "GET /workflow-builder/workflows",
            EDIT, "PUT /workflow-builder/workflows/{key}/forms/{formType}/draft",
            TRANSLATE, "PUT /workflow-builder/workflows/{key}/translations",
            PUBLISH, "POST /workflow-builder/workflows/{key}/publish");

    private static final int FORBIDDEN = 23200;

    private final WorkflowPermissionRepository repository;

    public WorkflowPermissionService(WorkflowPermissionRepository repository) {
        this.repository = repository;
    }

    /** The signed-in user's keys, sorted; empty when not signed in. */
    public Set<String> keys() {
        UserContextDTO user = UserContextHolder.getUserDto();
        if (Objects.isNull(user)) {
            return Set.of();
        }
        if (Boolean.TRUE.equals(user.getIsSuperUser())) {
            return new TreeSet<>(BUILDER_KEYS);
        }
        Set<String> roles = new LinkedHashSet<>();
        if (Objects.nonNull(user.getRoles())) {
            user.getRoles().stream().map(RoleDTO::getName).filter(Objects::nonNull).forEach(roles::add);
        }
        if (roles.isEmpty()) {
            return Set.of();
        }
        Set<String> apis = new LinkedHashSet<>(repository.apisOfRoles(roles));
        Set<String> keys = new TreeSet<>();
        KEY_APIS.forEach((key, api) -> {
            if (apis.contains(api)) {
                keys.add(key);
            }
        });
        return keys;
    }

    /** Refuses with 403 unless the user holds {@code key}. */
    public void require(String key) {
        if (!keys().contains(key)) {
            throw new ForbiddenException(FORBIDDEN, "You need the permission " + key + " for this");
        }
    }

    /** Refuses with 403 unless the user holds at least one of {@code keys}. */
    public void requireAny(String... keys) {
        Set<String> held = keys();
        for (String key : keys) {
            if (held.contains(key)) {
                return;
            }
        }
        throw new ForbiddenException(FORBIDDEN, "You need one of the permissions " + String.join(", ", keys) + " for this");
    }
}
