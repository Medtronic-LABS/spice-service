package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;

import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.exception.DataConflictException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.spiceservice.common.ConfigVersionService;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowRulesDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowRulesEditDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.ClinicalWorkflowManifest;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ClinicalWorkflowManifestRepository;

/**
 * UHIS-3410: admin read and save of the {@code rules} block of a workflow manifest (visit gaps and care windows).
 * The block rides in the manifest the handset already receives, so there is no new payload. Access, audit and write
 * order follow {@link ClinicalFormAdminService}: SUPER_ADMIN or a super user only; save then
 * {@link ConfigVersionService#bump()}; a save that changes nothing does neither.
 * <p>
 * While the Workflow Builder V1 is on, a save is refused (409): the follow-up schedule is outside V1 (PRD 4.2), and this
 * save reaches phones without a draft, the edit policy or a History entry (UHIS-3820). Reading stays open to whoever
 * may view workflows ({@link WorkflowPermissionService#VIEW}): the builder screen shows these values read-only, and the
 * builder belongs to the Program Administrator, not SUPER_ADMIN. While the builder is off it works as Phase 3 built it.
 */
@Service
public class WorkflowRulesAdminService {

    static final String RULES = "rules";
    private static final String SLUG = "slug";
    private static final int ERROR_CODE = 23200;

    private final ClinicalWorkflowManifestRepository manifestRepository;
    private final ConfigVersionService configVersionService;
    private final WorkflowBuilderFeature workflowBuilder;
    private final WorkflowPermissionService permissions;

    public WorkflowRulesAdminService(ClinicalWorkflowManifestRepository manifestRepository,
                                     ConfigVersionService configVersionService, WorkflowBuilderFeature workflowBuilder,
                                     WorkflowPermissionService permissions) {
        this.manifestRepository = manifestRepository;
        this.configVersionService = configVersionService;
        this.workflowBuilder = workflowBuilder;
        this.permissions = permissions;
    }

    /** One entry per editable workflow that has a manifest row. */
    public List<WorkflowRulesDTO> list() {
        if (workflowBuilder.isEnabled()) {
            permissions.require(WorkflowPermissionService.VIEW);
        } else {
            MenuAdminService.requireAdmin();
        }
        List<ClinicalWorkflowManifest> rows = manifestRepository.findByIsDeletedFalseAndIsActiveTrue();
        return new TreeSet<>(WorkflowRulesValidator.workflows()).stream()
                .map(workflow -> rows.stream().filter(row -> workflow.equals(slugOf(row))).findFirst()
                        .map(row -> toDto(workflow, row)).orElse(null))
                .filter(Objects::nonNull)
                .toList();
    }

    public WorkflowRulesDTO update(String workflow, WorkflowRulesEditDTO request) {
        MenuAdminService.requireAdmin();
        if (workflowBuilder.isEnabled()) {
            throw new DataConflictException(ERROR_CODE, "The follow-up schedule cannot be changed while the Workflow Builder is on");
        }
        WorkflowRulesValidator.validate(workflow, Objects.isNull(request) ? null : request.getRules());
        ClinicalWorkflowManifest row = manifestRepository.findByIsDeletedFalseAndIsActiveTrue().stream()
                .filter(candidate -> workflow.equals(slugOf(candidate))).findFirst()
                .orElseThrow(() -> new DataNotFoundException(ERROR_CODE, "No manifest for workflow " + workflow));
        Map<String, Object> next = request.getRules();
        if (next.equals(storedRules(row))) {
            return toDto(workflow, row);
        }
        Map<String, Object> manifest = new LinkedHashMap<>(row.getManifest());
        manifest.put(RULES, new LinkedHashMap<>(next));
        row.setManifest(manifest);
        row.setManifestVersion(Objects.isNull(row.getManifestVersion()) ? 1 : row.getManifestVersion() + 1);
        ClinicalWorkflowManifest saved = manifestRepository.save(row);
        configVersionService.bump();
        return toDto(workflow, saved);
    }

    private static String slugOf(ClinicalWorkflowManifest row) {
        return Objects.isNull(row.getManifest()) ? null : Objects.toString(row.getManifest().get(SLUG), null);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> storedRules(ClinicalWorkflowManifest row) {
        Object rules = Objects.isNull(row.getManifest()) ? null : row.getManifest().get(RULES);
        return rules instanceof Map<?, ?> ? (Map<String, Object>) rules : Map.of();
    }

    private static WorkflowRulesDTO toDto(String workflow, ClinicalWorkflowManifest row) {
        return new WorkflowRulesDTO(workflow, storedRules(row), WorkflowRulesValidator.defaults(workflow));
    }
}
