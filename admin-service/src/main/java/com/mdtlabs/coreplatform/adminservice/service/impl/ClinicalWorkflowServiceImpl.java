package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.adminservice.repository.ClinicalWorkflowRepository;
import com.mdtlabs.coreplatform.adminservice.service.ClinicalWorkflowService;
import com.mdtlabs.coreplatform.adminservice.util.ConfigVersionService;
import com.mdtlabs.coreplatform.adminservice.util.WorkflowConditionsValidator;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.FieldConstants;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataConflictException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.RoleDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.commonservice.common.util.Pagination;

/**
 * <p>
 * This service class contain all the business logic for ClinicalWorkflowService and
 * perform all the Clinical workflow operation here.
 * </p>
 *
 * @author Karthick Murugesan created on Feb 01, 2024
 */
@Service
public class ClinicalWorkflowServiceImpl implements ClinicalWorkflowService {

    private static final int FORBIDDEN_CODE = 2206;
    private static final int MANAGED_BY_BUILDER = 2207;
    private static final int WORKFLOWS_FIXED = 2208;

    /**
     * UHIS-3822 (WB1-B4): the clinical workflows whose age eligibility the Workflow Builder edits, versions and
     * publishes (spice-service WorkflowEligibility), with the builder's name for each. Their rows are the assessment rows without a sub-module.
     */
    static final Map<String, String> BUILDER_AGE_WORKFLOWS = Map.of("pwProfile", "Pregnant woman registration",
            "rmnch", "Antenatal care or Postnatal care", "pregnancyOutcome", "Pregnancy outcome", "family_planning", "Family planning",
            "ncd", "NCD", "eye_care", "Eye care", "cataract", "Cataract",
            "other_services", "Communicable diseases");

    /** UHIS-3822: while the Workflow Builder V1 is on (switched on with config.version.enabled), it owns the age eligibility of {@link #BUILDER_AGE_WORKFLOWS}. */
    @Value("${config.version.enabled:false}")
    private boolean workflowBuilderEnabled;

    private final ClinicalWorkflowRepository workflowRepository;

    private final ConfigVersionService configVersionService;

    public ClinicalWorkflowServiceImpl(ClinicalWorkflowRepository workflowRepository,
            ConfigVersionService configVersionService) {
        this.workflowRepository = workflowRepository;
        this.configVersionService = configVersionService;
    }

    /**
     * {@inheritDoc}
     */
    public ClinicalWorkflow createWorkflow(ClinicalWorkflow workflow) {
        requireWorkflowsNotFixed();
        if (workflowRepository.existsByNameIgnoreCaseAndCountryIdAndIsDeletedFalseAndIsActiveTrue(workflow.getName(),
                workflow.getCountryId())) {
            throw new DataConflictException(2201, workflow.getName());
        }
        workflow
                .setWorkflowName(workflow.getName().toLowerCase().replaceAll(Constants.SPACE, Constants.UNDER_SCORE));
        workflow.setModuleType(FieldConstants.CUSTOMIZED);
        return workflowRepository.save(workflow);
    }

    /**
     * {@inheritDoc}
     */
    public ResponseListDTO<ClinicalWorkflow> getWorkflows(SearchRequestDTO searchRequestDto) {
        if (Objects.isNull(searchRequestDto.getCountryId()) || 0 == searchRequestDto.getCountryId()) {
            throw new DataNotAcceptableException(1001);
        }
        Pageable pageable = null;
        if (searchRequestDto.getLimit() > 0) {
            pageable = Pagination.setPagination(searchRequestDto.getSkip(), searchRequestDto.getLimit());
        }
        String searchTerm = searchRequestDto.getSearchTerm();
        if (!CommonUtil.isValidSearchData(searchTerm, Constants.REGEX_SEARCH_PATTERN)) {
            return new ResponseListDTO<>(null, Constants.LONG_ZERO);
        }
        Page<ClinicalWorkflow> workflows = workflowRepository
            .getDistrictWorkflows(searchRequestDto.getCountryId(), searchTerm, pageable);
        return new ResponseListDTO<>(workflows.toList(), workflows.getTotalElements());
    }

    /**
     * {@inheritDoc}
     */
    public ClinicalWorkflow updateWorkflow(ClinicalWorkflow workflow) {
        if (Objects.isNull(workflow)) {
            throw new BadRequestException(1003);
        }
        List<String> screens = workflow.getViewScreens();
        if (Objects.nonNull(screens) && screens.stream().anyMatch(screen -> (Objects.isNull(screen) || screen.isBlank()))) {
            throw new BadRequestException(2202, workflow.getName());
        }
        List<Map<String, Object>> conditions = workflow.getConditions();
        if (Objects.nonNull(conditions)) {
            requireAdmin();
            WorkflowConditionsValidator.validate(conditions);
        }
        ClinicalWorkflow existingWorkflow = workflowRepository
                .findByIdAndIsDeletedFalseAndIsActiveTrue(workflow.getId());
        if (Objects.isNull(existingWorkflow)) {
            throw new DataNotFoundException(2203, String.valueOf(workflow.getId()));
        }
        boolean changed = false;
        if (Objects.nonNull(screens)) {
            changed = !screens.equals(existingWorkflow.getViewScreens());
            existingWorkflow.setViewScreens(screens);
        }
        if (Objects.nonNull(conditions) && !conditions.equals(existingWorkflow.getConditions())) {
            requireNotManagedByBuilder(existingWorkflow, conditions);
            changed = true;
            existingWorkflow.setConditions(conditions);
        }
        ClinicalWorkflow saved = workflowRepository.save(existingWorkflow);
        // After the commit, and only for a real change, so handsets do not re-pull for nothing.
        if (changed) {
            configVersionService.bump();
        }
        return saved;
    }

    /**
     * UHIS-3822: while the Workflow Builder is on, the age rules it manages can only be changed there, where they are
     * drafted, versioned and can be rolled back; a change here would also make its next publish fail. Rows it does not
     * manage (for example the child health rows of RMNCH) can still be changed here.
     */
    private void requireNotManagedByBuilder(ClinicalWorkflow existing, List<Map<String, Object>> conditions) {
        if (!workflowBuilderEnabled || !BUILDER_AGE_WORKFLOWS.containsKey(existing.getWorkflowName())) {
            return;
        }
        if (!builderRows(conditions).equals(builderRows(existing.getConditions()))) {
            throw new BadRequestException(MANAGED_BY_BUILDER, existing.getName(),
                    BUILDER_AGE_WORKFLOWS.get(existing.getWorkflowName()));
        }
    }

    /** UHIS-3852 (PRD V1 BR-02): while the Workflow Builder is on, the set of workflows stays fixed: none is added or removed. */
    private void requireWorkflowsNotFixed() {
        if (workflowBuilderEnabled) {
            throw new ForbiddenException(WORKFLOWS_FIXED);
        }
    }

    /** The rows the Workflow Builder edits: assessment rows without a sub-module, in their stored order. */
    private static List<Map<String, Object>> builderRows(List<Map<String, Object>> conditions) {
        if (Objects.isNull(conditions)) {
            return List.of();
        }
        return conditions.stream().filter(Objects::nonNull)
                .filter(rule -> "assessment".equalsIgnoreCase(String.valueOf(rule.get("moduleType"))))
                .filter(rule -> Objects.isNull(rule.get("subModule")) || String.valueOf(rule.get("subModule")).isBlank())
                .map(ClinicalWorkflowServiceImpl::comparable)
                .toList();
    }

    /** A row with its numbers compared by value, so 168 read as an Integer or a Long is the same age. */
    private static Map<String, Object> comparable(Map<String, Object> rule) {
        Map<String, Object> out = new java.util.TreeMap<>();
        rule.forEach((key, value) -> out.put(key, value instanceof Number n ? (Object) n.doubleValue() : value));
        return out;
    }

    /** Editing conditions is limited to SUPER_ADMIN and super users; the API permission filter skips several roles. */
    private static void requireAdmin() {
        UserContextDTO user = UserContextHolder.getUserDto();
        boolean admin = Objects.nonNull(user) && (Boolean.TRUE.equals(user.getIsSuperUser())
                || (Objects.nonNull(user.getRoles()) && user.getRoles().stream().map(RoleDTO::getName)
                        .anyMatch(Constants.ROLE_SUPER_ADMIN::equals)));
        if (!admin) {
            throw new ForbiddenException(FORBIDDEN_CODE);
        }
    }

    /**
     * {@inheritDoc}
     */
    public boolean removeWorkflowById(long id) {
        requireWorkflowsNotFixed();
        if (Constants.ZERO == id) {
            throw new DataNotAcceptableException(1003);
        }
        List<HealthFacility> healthFacilities = workflowRepository.getHealthFacilityByCustomizedWorkflowIds(id);
        if (!Objects.isNull(healthFacilities) && !healthFacilities.isEmpty()) {
            throw new BadRequestException(2204);
        }

        ClinicalWorkflow existingWorkflow = workflowRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(id);
        if (Objects.isNull(existingWorkflow)) {
            throw new DataNotFoundException(2203, String.valueOf(id));
        }
        existingWorkflow.setDeleted(true);
        workflowRepository.save(existingWorkflow);

        return true;
    }

    /**
     * {@inheritDoc}
     */
    public List<ClinicalWorkflow> getAllWorkflows() {
        return workflowRepository.findByModuleTypeAndIsDeletedFalseAndIsActiveTrue(Constants.CLINICAL);
    }

    /**
     * {@inheritDoc}
     */
    public List<ClinicalWorkflow> getAllWorkflows(List<Long> ids) {
        return workflowRepository.findByModuleTypeAndIdNotIn(Constants.CLINICAL, ids);
    }
    
    /**
     * {@inheritDoc}
     */
    public List<ClinicalWorkflow> getWorkflowsByIds(List<Long> workflowIds) {
        return workflowRepository.findByIdInAndIsDeletedFalseAndIsActiveTrue(workflowIds);
    }
}
