package com.mdtlabs.coreplatform.spiceservice.household.service.impl;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.RoleDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.PublishedFormVersions;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.GeneralMedicalReviewSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MemberFhirLookupDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.spiceservice.household.service.HouseholdService;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * <p>
 * This class is a service class to perform operation on Household
 * operations.
 * </p>
 *
 * @author Nandhakumar karthikeyan created on Jan 04, 2024
 */
@Service
public class HouseholdServiceImpl implements HouseholdService {

    private final FhirServiceApiInterface fhirServiceApiInterface;

    private final FollowUpService followUpService;

    private final CallRegisterRepository callRegisterRepository;

    private PublishedFormVersions publishedFormVersions;

    public HouseholdServiceImpl(FhirServiceApiInterface fhirServiceApiInterface, FollowUpService followUpService, CallRegisterRepository callRegisterRepository) {
        this.fhirServiceApiInterface = fhirServiceApiInterface;
        this.followUpService = followUpService;
        this.callRegisterRepository = callRegisterRepository;
    }

    /** UHIS-3826 (PRD UC-07): records which registration form version the phone captured the record on. */
    @Autowired(required = false)
    void setPublishedFormVersions(PublishedFormVersions publishedFormVersions) {
        this.publishedFormVersions = publishedFormVersions;
    }

    private void resolveFormVersions(HouseholdDTO household) {
        if (Objects.nonNull(publishedFormVersions)) {
            publishedFormVersions.resolve(household);
        }
    }

    private void resolveFormVersions(HouseholdMemberDTO member) {
        if (Objects.nonNull(publishedFormVersions)) {
            publishedFormVersions.resolve(member);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public HouseholdDTO createHousehold(HouseholdDTO householdDTO) {
        resolveFormVersions(householdDTO);
        return fhirServiceApiInterface.createHouseHold(CommonUtil.getAuthToken(), CommonUtil.getClient(), householdDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public HouseholdDTO updateHousehold(HouseholdDTO householdDTO) {
        resolveFormVersions(householdDTO);
        return fhirServiceApiInterface.updateHouseHold(CommonUtil.getAuthToken(), CommonUtil.getClient(), householdDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public HouseholdDTO getHousehold(String householdId) {
        return fhirServiceApiInterface.getHouseHold(CommonUtil.getAuthToken(), CommonUtil.getClient(), householdId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public HouseholdMemberDTO createHouseholdMember(HouseholdMemberDTO householdMemberDTO) {
        enrichHouseholdMemberCreatorFromContext(householdMemberDTO);
        resolveFormVersions(householdMemberDTO);
        // fhir-mapper's createHouseholdMember already creates the household_member_link row
        // when householdId is null (see its HouseholdServiceImpl) - do not duplicate it here (UHIS-2713).
        HouseholdMemberDTO householdMemberDTOResponse = fhirServiceApiInterface.createHouseHoldMember(CommonUtil.getAuthToken(), CommonUtil.getClient(), householdMemberDTO);
        createContactTracingFollowUp(householdMemberDTOResponse);
        return householdMemberDTOResponse;
    }

    private void enrichHouseholdMemberCreatorFromContext(HouseholdMemberDTO dto) {
        ProvenanceDTO provenance = dto.getProvenance();
        if (provenance != null) {
            if (dto.getCreatedBySpiceUserId() == null && provenance.getSpiceUserId() != null) {
                dto.setCreatedBySpiceUserId(provenance.getSpiceUserId());
            }
            if ((dto.getCreatedByRoleName() == null || dto.getCreatedByRoleName().isBlank())
                    && provenance.getSpiceRole() != null && !provenance.getSpiceRole().isBlank()) {
                dto.setCreatedByRoleName(provenance.getSpiceRole());
            }
        }
        if (dto.getCreatedBySpiceUserId() != null
                && dto.getCreatedByRoleName() != null && !dto.getCreatedByRoleName().isBlank()) {
            return;
        }
        UserContextDTO ctx = UserContextHolder.getUserDto();
        if (ctx == null || Boolean.TRUE.equals(ctx.getIsJobUser())) {
            return;
        }
        if (dto.getCreatedBySpiceUserId() == null) {
            dto.setCreatedBySpiceUserId(ctx.getId());
        }
        if (dto.getCreatedByRoleName() == null || dto.getCreatedByRoleName().isBlank()) {
            resolveCreatorRoleNameForMember(ctx).ifPresent(dto::setCreatedByRoleName);
        }
    }

    /**
     * Picks one role name to persist: first match among SK, PO, FO; otherwise first role in context.
     */
    private Optional<String> resolveCreatorRoleNameForMember(UserContextDTO ctx) {
        if (ctx.getRoles() == null || ctx.getRoles().isEmpty()) {
            return Optional.empty();
        }
        List<String> names = ctx.getRoles().stream()
                .map(RoleDTO::getName)
                .filter(Objects::nonNull)
                .toList();
        if (names.isEmpty()) {
            return Optional.empty();
        }
        List<String> priority = List.of(
                com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_SHASTIYA_KORMI,
                com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_PROGRAM_ORGANIZER,
                com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_FIELD_ORGANIZER);
        for (String role : priority) {
            if (names.contains(role)) {
                return Optional.of(role);
            }
        }
        return Optional.of(names.get(0));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public HouseholdMemberDTO updateHouseholdMember(HouseholdMemberDTO householdMemberDTO) {
        resolveFormVersions(householdMemberDTO);
        HouseholdMemberDTO householdMemberDTOResponse = fhirServiceApiInterface.updateHouseHoldMember(CommonUtil.getAuthToken(), CommonUtil.getClient(), householdMemberDTO);
        createContactTracingFollowUp(householdMemberDTOResponse);
        return householdMemberDTOResponse;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<HouseholdDTO> getHouseholdList(RequestDTO request) {
        List<HouseholdDTO> householdList = new ArrayList<>();
        List<HouseholdDTO> householdResponseList;
        int skip = Constants.OFFLINE_RESOURCE_LIST_SKIP;
        int limit = Constants.OFFLINE_RESOURCE_LIST_LIMIT;
        do {
            request.setSkip(skip);
            request.setLimit(limit);
            householdResponseList = fhirServiceApiInterface.getHouseholdList(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
            if (householdResponseList == null || householdResponseList.isEmpty()) {
                break;
            }
            householdList.addAll(householdResponseList);
            // NOTE: do NOT break on size<limit. FHIR _count is a hint and HAPI can return
            // fewer matches than _count on non-last pages. Only the empty-page check above
            // is a correct termination signal.
            skip += limit;
        } while (true);
        return householdList;
    }

    /**
     * V2 variant of {@link #getHouseholdList}: fhir-mapper's
     * {@code /household/list/v2} walks every FHIR page internally and returns the
     * complete result in one response, so this doesn't need the cross-service page loop above.
     * Used only by {@code /offline-sync/households}; {@link #getHouseholdList} (and
     * {@code /fetch-synced-data}, which calls it) is unaffected.
     */
    @Override
    public List<HouseholdDTO> getHouseholdListV2(RequestDTO request) {
        request.setSkip(Constants.OFFLINE_RESOURCE_LIST_SKIP);
        request.setLimit(Constants.OFFLINE_RESOURCE_LIST_LIMIT);
        List<HouseholdDTO> householdResponseList = fhirServiceApiInterface.getHouseholdListV2(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
        return householdResponseList == null ? new ArrayList<>() : householdResponseList;
    }

    /**
     * {@inheritDoc}
     */
    public List<HouseholdMemberDTO> getHouseholdMemberList(RequestDTO request) {
        List<HouseholdMemberDTO> householdMemberList = new ArrayList<>();
        List<HouseholdMemberDTO> householdMemberResponseList;
        int skip = Constants.OFFLINE_RESOURCE_LIST_SKIP;
        int limit = Constants.OFFLINE_RESOURCE_LIST_LIMIT;
        do {
            request.setSkip(skip);
            request.setLimit(limit);
            householdMemberResponseList = fhirServiceApiInterface.getHouseholdMemberList(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
            if (householdMemberResponseList == null || householdMemberResponseList.isEmpty()) {
                break;
            }
            householdMemberList.addAll(householdMemberResponseList);
            // NOTE: do NOT break on size<limit. FHIR _count is a hint and HAPI can return
            // fewer matches than _count on non-last pages. Only the empty-page check above
            // is a correct termination signal.
            skip += limit;
        } while (true);
        if (isChcpRole(request.getRoleName())) {
            mergeFollowUpMembersForChcp(householdMemberList, request);
        }
        return householdMemberList;
    }

    /**
     * V2 variant of {@link #getHouseholdMemberList}: fhir-mapper's
     * {@code /household/member/list/v2} returns the complete result in one response, so
     * this doesn't need the cross-service page loop above. Used only by
     * {@code /offline-sync/members}; {@link #getHouseholdMemberList} (and
     * {@code /fetch-synced-data}, which calls it) is unaffected.
     */
    public List<HouseholdMemberDTO> getHouseholdMemberListV2(RequestDTO request) {
        request.setSkip(Constants.OFFLINE_RESOURCE_LIST_SKIP);
        request.setLimit(Constants.OFFLINE_RESOURCE_LIST_LIMIT);
        List<HouseholdMemberDTO> householdMemberResponseList = fhirServiceApiInterface.getHouseholdMemberListV2(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
        // Always a fresh mutable ArrayList: mergeFollowUpMembersForChcp below calls addAll() on it,
        // and Feign's returned list implementation isn't guaranteed mutable.
        List<HouseholdMemberDTO> householdMemberList = new ArrayList<>(
                householdMemberResponseList == null ? List.of() : householdMemberResponseList);
        if (isChcpRole(request.getRoleName())) {
            mergeFollowUpMembersForChcp(householdMemberList, request);
        }
        return householdMemberList;
    }

    /**
     * For CHCP offline sync, also include members referenced by follow-ups the user created
     * (they may not have been created by the CHCP themselves).
     */
    private void mergeFollowUpMembersForChcp(List<HouseholdMemberDTO> householdMemberList, RequestDTO request) {
        List<FollowUpDTO> followUps = followUpService.getFollowUpList(request);
        if (Objects.isNull(followUps) || followUps.isEmpty()) {
            return;
        }
        Set<String> existingMemberIds = householdMemberList.stream()
                .map(HouseholdMemberDTO::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(HashSet::new));
        List<String> missingMemberIds = followUps.stream()
                .map(FollowUpDTO::getMemberId)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(memberId -> !memberId.isEmpty() && !existingMemberIds.contains(memberId))
                .distinct()
                .toList();
        if (missingMemberIds.isEmpty()) {
            return;
        }
        List<HouseholdMemberDTO> followUpMembers = fhirServiceApiInterface.getHouseholdMemberByIds(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), missingMemberIds);
        if (Objects.nonNull(followUpMembers) && !followUpMembers.isEmpty()) {
            householdMemberList.addAll(followUpMembers);
        }
    }

    private boolean isChcpRole(String roleName) {
        return com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_CHCP.equals(roleName);
    }

    /**
     * {@inheritDoc}
     */
    public HouseholdMemberDTO updateSignature(RequestDTO request) {
        return fhirServiceApiInterface.updateSignature(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), request);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, MemberFhirLookupDTO> getMemberFhirIdsByNationalIds(RequestDTO request) {
        return fhirServiceApiInterface.getMemberFhirIdsByNationalIds(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
    }

    /**
     * Create FollowUp for contact tracing
     *
     * @param householdMemberDTO household member Details
     */
    public void createContactTracingFollowUp(HouseholdMemberDTO householdMemberDTO) {
        if (Boolean.TRUE.equals(householdMemberDTO.getHasTbContactTracing())) {
            List<CallRegister> values = callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(householdMemberDTO.getId(),
                    List.of(Constants.CONTACT_TRACING), List.of(AppointmentType.HH_VISIT), Boolean.FALSE);
            if (Objects.isNull(values) || values.isEmpty()) {
                GeneralMedicalReviewSummaryDTO summaryDTO = new GeneralMedicalReviewSummaryDTO();
                summaryDTO.setPatientId(householdMemberDTO.getPatientId());
                summaryDTO.setMemberId(householdMemberDTO.getId());
                summaryDTO.setHouseholdId(householdMemberDTO.getHouseholdId());
                summaryDTO.setVillageId(householdMemberDTO.getVillageId());
                summaryDTO.setProvenance(householdMemberDTO.getProvenance());
                FollowUpDTO followUpDTO = constructFollowUpDetails(summaryDTO, Constants.CONTACT_TRACING, Constants.CONTACT_TRACING, Constants.REASON_CONTACT_TRACING,
                        householdMemberDTO.getId(), householdMemberDTO.getPatientId());
                followUpService.createFollowUp(followUpDTO);
            }
        }

    }

    /**
     * Constructs a FollowUpDTO object with the provided patient and visit details.
     *
     * @param summaryDTO  GeneralMedicalReviewSummaryDTO object
     * @param encounterType Encounter type of the followup
     * @param encounterName Encounter name of the followup
     * @param reason Reason for the followup
     * @return the constructed FollowUpDTO with all required details populated
     */
    private FollowUpDTO constructFollowUpDetails(GeneralMedicalReviewSummaryDTO summaryDTO, String encounterType, String encounterName, String reason,
                                                 String memberId, String patientId) {
        FollowUpDTO followUpDTO = new FollowUpDTO();
        followUpDTO.setAppType(Constants.COMMUNITY);
        followUpDTO.setPatientId(patientId);
        followUpDTO.setEncounterType(encounterType);
        followUpDTO.setEncounterName(encounterName);
        followUpDTO.setPatientStatus(Constants.ON_TREATMENT);
        followUpDTO.setNextVisitDate(new Date(summaryDTO.getProvenance().getModifiedDate().getTime() + (2 * 86_400_000)));
        followUpDTO.setHouseholdId(summaryDTO.getHouseholdId());
        followUpDTO.setMemberId(memberId);
        followUpDTO.setEncounterDate(summaryDTO.getProvenance().getModifiedDate());
        followUpDTO.setType(AppointmentType.HH_VISIT);
        followUpDTO.setReason(reason);
        followUpDTO.setVillageId(summaryDTO.getVillageId());
        followUpDTO.setProvenance(summaryDTO.getProvenance());
        return followUpDTO;
    }

}
