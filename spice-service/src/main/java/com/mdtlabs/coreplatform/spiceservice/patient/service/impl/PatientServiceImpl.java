package com.mdtlabs.coreplatform.spiceservice.patient.service.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.apache.commons.lang3.StringUtils;
import static com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_PROGRAM_ORGANIZER;
import static com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_FIELD_ORGANIZER;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.util.DateUtil;
import com.mdtlabs.coreplatform.commonservice.common.annotations.ConfigureAppType;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.SelectedAppTypeContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.MetaDataDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.RoleDTO;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserFhirSummaryDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.PatientTransfer;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.WgsData;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.CallRegisterUtil;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ConfirmDiagnosisDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DiagnosisDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DiagnosisDTO.DiseaseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpListDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.GeneralMedicalReviewSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HealthFacilityDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientFilterRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentHistoryItemDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MemberDetailsResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PregnancyDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PregnancyInfo;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ReferralDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EnrollmentResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ScreeningLogRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.StaticMetaDataResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.TreatmentDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.UnselectedDiagnosisDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WgsDataDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.CallStatus;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.DaysSinceLastCallOperator;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.InteractionMode;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegisterDetail;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterDetailRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import com.mdtlabs.coreplatform.spiceservice.patient.repository.WgsDataRepository;
import com.mdtlabs.coreplatform.spiceservice.patient.service.CommunityChiefdomVillageResolver;
import com.mdtlabs.coreplatform.spiceservice.patient.service.PatientService;
import com.mdtlabs.coreplatform.spiceservice.patient.service.PatientStatusService;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.StaticDataService;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.TeleSupportFacilityFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import com.mdtlabs.coreplatform.spiceservice.patienttransfer.repository.PatientTransferRepository;
import com.mdtlabs.coreplatform.spiceservice.rxbuddy.service.impl.RxBuddyServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ReferralTicketDTO;

/**
 * <p>
 * This class is a service class to perform operation on Patient
 * operations.
 * </p>
 *
 * @author Nanthinee sugumar created on Feb 28, 2024
 */
@Service
public class PatientServiceImpl implements PatientService {

    private static final List<String> USER_LINKED_VILLAGE_ROLES = List.of(ROLE_PROGRAM_ORGANIZER, ROLE_FIELD_ORGANIZER);

    /** Page size when the client sends none; matches fhir-mapper's follow-up default. */
    private static final int FOLLOW_UP_DEFAULT_LIMIT = 15;

    /** Backstops for refetching when call-register rules remove many follow-up rows. */
    private static final int FOLLOW_UP_MAX_FETCH_ATTEMPTS = 6;
    private static final int FOLLOW_UP_MAX_FETCH_LIMIT = 2000;

    private final FhirServiceApiInterface fhirServiceApiInterface;

    private final AdminServiceApiInterface adminServiceApiInterface;

    private final FollowUpService followUpService;

    private final PatientStatusService patientStatusService;

    private final CallRegisterRepository callRegisterRepository;

    private final CallRegisterDetailRepository callRegisterDetailRepository;

    private final PatientTransferRepository patientTransferRepository;

    private final WgsDataRepository wgsDataRepository;

    private final RxBuddyServiceImpl rxBuddyService;

    private final UserServiceApiInterface userServiceApiInterface;

    private final StaticDataService staticDataService;

    private final CommunityChiefdomVillageResolver communityChiefdomVillageResolver;

    @Value("${app.followup-call-attempts:5}")
    private int followUpCallAttempts;

    @Value("${app.followup.retry-attempts.overdue:3}")
    private int overdueRetryAttempts;

    @Value("${app.followup.retry-attempts.missed-visit:3}")
    private int missedVisitRetryAttempts;

    @Value("${app.followup.retry-attempts.lost-to:3}")
    private int lostToRetryAttempts;

    @Value("${app.followup.retry-attempts.screening:3}")
    private int screeningRetryAttempts;

    @Value("${app.followup-referral-in-days:2}")
    private int followupReferralInDays;

    public PatientServiceImpl(FhirServiceApiInterface fhirServiceApiInterface, AdminServiceApiInterface adminServiceApiInterface, FollowUpService followUpService, CallRegisterRepository callRegisterRepository, CallRegisterDetailRepository callRegisterDetailRepository, WgsDataRepository wgsDataRepository,
                              PatientTransferRepository patientTransferRepository, PatientStatusService patientStatusService,
                              RxBuddyServiceImpl rxBuddyService, UserServiceApiInterface userServiceApiInterface,
                              StaticDataService staticDataService,
                              CommunityChiefdomVillageResolver communityChiefdomVillageResolver) {
        this.fhirServiceApiInterface = fhirServiceApiInterface;
        this.adminServiceApiInterface = adminServiceApiInterface;
        this.followUpService = followUpService;
        this.callRegisterRepository = callRegisterRepository;
        this.callRegisterDetailRepository = callRegisterDetailRepository;
        this.wgsDataRepository = wgsDataRepository;
        this.patientTransferRepository = patientTransferRepository;
        this.rxBuddyService = rxBuddyService;
        this.patientStatusService = patientStatusService;
        this.userServiceApiInterface = userServiceApiInterface;
        this.staticDataService = staticDataService;
        this.communityChiefdomVillageResolver = communityChiefdomVillageResolver;
    }

    /** Tele support on or off per facility (PRD UC-09); absent in tests that do not need it. */
    private TeleSupportFacilityFilter teleSupportFilter;

    @Autowired(required = false)
    void setTeleSupportFilter(TeleSupportFacilityFilter teleSupportFilter) {
        this.teleSupportFilter = teleSupportFilter;
    }

    /**
     * search a patientRequestDTO form FHIR DB.
     *
     * @param patientRequestDTO - patientRequestDTO dto
     * @return success response of patientDTO Entity
     */
    @Override
    public Map<String, Object> searchPatient(PatientRequestDTO patientRequestDTO) {
        if (isAppTypeBlank(patientRequestDTO.getAppType())) {
            patientRequestDTO.setAppType(isNonCommunityRole() ? Constants.NON_COMMUNITY : Constants.COMMUNITY);
        }
        if (Constants.NON_COMMUNITY.equalsIgnoreCase(patientRequestDTO.getAppType())) {
            return searchNonCommunityPatient(patientRequestDTO);
        }
        if (isUserLinkedVillageRole()) {
            // PO/FO are scoped to the villages they themselves are individually linked to (user_village).
            // Fail closed: an empty scope must not reach FHIR (empty villageIds drops the filter).
            List<Long> userLinkedVillageIds = getUserLinkedVillageIds();
            if (userLinkedVillageIds.isEmpty()) {
                throw new SpiceValidation(1007);
            }
            patientRequestDTO.setVillageIds(userLinkedVillageIds);
        } else {
            // Other community roles (e.g. CHCP) are scoped to the villages linked to their health facility.
            patientRequestDTO.setVillageIds(getCommunityUserVillageIds(patientRequestDTO.getTenantId()));
        }
        return fhirServiceApiInterface.searchPatient(CommonUtil.getAuthToken(), CommonUtil.getClient(), patientRequestDTO);
    }

    /**
     * Determines whether the logged-in user belongs to a non-community (facility) role.
     * Used to decide the QR search target (Patient vs RelatedPerson) independently of the
     * app type sent from mobile, which is unreliable for misconfigured users.
     *
     * @return true if the user has a non-community/facility role (e.g. NURSE)
     */
    private boolean isAppTypeBlank(String appType) {
        return Objects.isNull(appType) || appType.isBlank();
    }

    /**
     * Facility (non-community) search, scoped by upazila (chiefdom).
     * <p>
     * The request tenant's health-facility chiefdom is the user's own upazila. For a Nurse
     * (UHIS-3524):
     * <ul>
     *     <li>QR search ({@code searchQRValue}) ignores the selected upazila and any other filter and
     *     searches the whole district: own upazila with the requested status, other upazilas
     *     enrolled-only.</li>
     *     <li>No selected upazila ({@code patientFilter.upazilaIds}, first element) or the own upazila:
     *     own upazila, enrolled and non-enrolled, as before.</li>
     *     <li>Another upazila: must be in the same district; searched enrolled-only, and a union filter
     *     ({@code patientFilter.villageId}) must belong to it.</li>
     * </ul>
     * Any other user sending {@code appType=NON_COMMUNITY} keeps the original own-upazila scope.
     * </p>
     *
     * @param request the search request
     * @return the fhir-mapper search response
     * @throws SpiceValidation 1007 when the own upazila cannot be determined, 1016 when the selected
     *                         upazila is not in the user's district, 1017 when the union filter is
     *                         outside the selected upazila
     */
    private Map<String, Object> searchNonCommunityPatient(PatientRequestDTO request) {
        Chiefdom ownChiefdom = getRequestTenantChiefdom(request);
        if (!isNonCommunityRole()) {
            request.setVillageIds(getChiefdomUnionIds(ownChiefdom.getId()));
            return searchPatientInFhir(request);
        }
        Long selectedUpazilaId = extractSelectedUpazilaId(request);
        if (StringUtils.isNotBlank(request.getSearchQRValue())) {
            return searchPatientByQrInDistrict(request, ownChiefdom);
        }
        if (Objects.isNull(selectedUpazilaId) || selectedUpazilaId.equals(ownChiefdom.getId())) {
            request.setVillageIds(getChiefdomUnionIds(ownChiefdom.getId()));
            return searchPatientInFhir(request);
        }
        validateUpazilaInSameDistrict(selectedUpazilaId, ownChiefdom);
        List<Long> unionIds = getChiefdomUnionIds(selectedUpazilaId);
        validateUnionFilterInUpazila(request, unionIds);
        if (unionIds.isEmpty()) {
            // An empty union list would drop the scope filter in fhir-mapper and search the whole partition.
            return emptySearchResult();
        }
        request.setVillageIds(unionIds);
        forceEnrolledOnly(request);
        return searchPatientInFhir(request);
    }

    /**
     * Resolves the chiefdom (upazila) of the request tenant's health facility.
     *
     * @throws SpiceValidation 1007 when it cannot be determined
     */
    private Chiefdom getRequestTenantChiefdom(PatientRequestDTO request) {
        if (Objects.nonNull(request.getTenantId())) {
            HealthFacility healthFacility = adminServiceApiInterface.getHealthFacilitiy(CommonUtil.getAuthToken(),
                    CommonUtil.getTenantId(), request.getTenantId());
            if (Objects.nonNull(healthFacility) && Objects.nonNull(healthFacility.getChiefdom())
                    && Objects.nonNull(healthFacility.getChiefdom().getId())) {
                return healthFacility.getChiefdom();
            }
        }
        throw new SpiceValidation(1007);
    }

    private List<Long> getChiefdomUnionIds(Long chiefdomId) {
        return toVillageIds(adminServiceApiInterface.getVillageByDistrict(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), Map.of(Constants.CHIEFDOM_ID, chiefdomId)));
    }

    private List<Long> toVillageIds(List<VillageDTO> villages) {
        return Objects.isNull(villages) ? List.of() : villages.stream()
                .filter(Objects::nonNull)
                .map(VillageDTO::getId)
                .filter(Objects::nonNull)
                .toList();
    }

    /**
     * Reads the selected upazila (first non-null {@code patientFilter.upazilaIds} entry) and removes
     * it from the request. When the filter carried nothing but the upazila, the whole
     * {@code patientFilter} is dropped so fhir-mapper keeps using the all-members search instead of
     * switching to the Patient-only search. A filter without {@code upazilaIds} is left untouched.
     *
     * @return the selected upazila id, or {@code null} when none was sent
     */
    private Long extractSelectedUpazilaId(PatientRequestDTO request) {
        PatientFilterRequestDTO filter = request.getPatientFilter();
        if (Objects.isNull(filter) || Objects.isNull(filter.getUpazilaIds()) || filter.getUpazilaIds().isEmpty()) {
            return null;
        }
        Long selectedUpazilaId = filter.getUpazilaIds().stream().filter(Objects::nonNull).findFirst().orElse(null);
        filter.setUpazilaIds(null);
        if (filter.hasNoCriteria()) {
            request.setPatientFilter(null);
        }
        return selectedUpazilaId;
    }

    /**
     * @throws SpiceValidation 1016 when the upazila does not exist or is not in the own upazila's district
     */
    private void validateUpazilaInSameDistrict(Long upazilaId, Chiefdom ownChiefdom) {
        if (Objects.isNull(ownChiefdom.getDistrictId())) {
            throw new SpiceValidation(1016);
        }
        List<HealthFacilityDTO.ChiefdomDTO> chiefdoms = adminServiceApiInterface.getChiefdomsByIds(
                CommonUtil.getAuthToken(), CommonUtil.getTenantId(), ownChiefdom.getCountryId(), List.of(upazilaId));
        boolean sameDistrict = Objects.nonNull(chiefdoms) && chiefdoms.stream()
                .filter(Objects::nonNull)
                .anyMatch(chiefdom -> upazilaId.equals(chiefdom.getId())
                        && ownChiefdom.getDistrictId().equals(chiefdom.getDistrictId()));
        if (!sameDistrict) {
            throw new SpiceValidation(1016);
        }
    }

    /**
     * fhir-mapper replaces the union scope with {@code patientFilter.villageId} when present, so a
     * union outside the selected upazila would escape its scope.
     *
     * @throws SpiceValidation 1017 when the union filter is not one of the upazila's unions
     */
    private void validateUnionFilterInUpazila(PatientRequestDTO request, List<Long> unionIds) {
        PatientFilterRequestDTO filter = request.getPatientFilter();
        if (Objects.nonNull(filter) && Objects.nonNull(filter.getVillageId())
                && !unionIds.contains(filter.getVillageId())) {
            throw new SpiceValidation(1017);
        }
    }

    /**
     * Restricts the search to enrolled patients on whichever path fhir-mapper takes:
     * {@code status} drives the all-members (RelatedPerson) search, {@code patientFilter.patientStatus}
     * drives the Patient-only search used when {@code filter} or {@code patientFilter} is present.
     */
    private void forceEnrolledOnly(PatientRequestDTO request) {
        request.setStatus(Constants.ENROLLED);
        if (Objects.nonNull(request.getPatientFilter()) || Objects.nonNull(request.getFilter())) {
            if (Objects.isNull(request.getPatientFilter())) {
                request.setPatientFilter(new PatientFilterRequestDTO());
            }
            request.getPatientFilter().setPatientStatus(Constants.ENROLLED);
        }
    }

    /**
     * A QR code identifies a single person, so the Nurse's QR search covers the whole district
     * regardless of the selected upazila: the own upazila with the requested status (as before),
     * plus the district's other upazilas enrolled-only. Other filters are ignored because
     * fhir-mapper's Patient-only search (used whenever a filter is present) does not apply the QR
     * value at all. Both result sets are merged.
     */
    private Map<String, Object> searchPatientByQrInDistrict(PatientRequestDTO request, Chiefdom ownChiefdom) {
        request.setPatientFilter(null);
        request.setFilter(null);
        Map<String, Long> geoFilter = Objects.isNull(ownChiefdom.getDistrictId())
                ? Map.of(Constants.CHIEFDOM_ID, ownChiefdom.getId())
                : Map.of(Constants.DISTRICT_ID, ownChiefdom.getDistrictId());
        List<VillageDTO> districtUnions = adminServiceApiInterface.getVillageByDistrict(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), geoFilter);
        Map<Boolean, List<VillageDTO>> unionsByOwnUpazila = (Objects.isNull(districtUnions) ? List.<VillageDTO>of()
                : districtUnions).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.partitioningBy(union -> ownChiefdom.getId().equals(union.getChiefdomId())));
        List<Long> ownUnionIds = toVillageIds(unionsByOwnUpazila.get(Boolean.TRUE));
        List<Long> otherUnionIds = toVillageIds(unionsByOwnUpazila.get(Boolean.FALSE));

        // Empty union lists are skipped: fhir-mapper would otherwise drop the scope filter entirely.
        Map<String, Object> ownResult = emptySearchResult();
        if (!ownUnionIds.isEmpty()) {
            request.setVillageIds(ownUnionIds);
            ownResult = searchPatientInFhir(request);
        }
        if (otherUnionIds.isEmpty() || Constants.NOT_ENROLLED.equalsIgnoreCase(request.getStatus())) {
            return ownResult;
        }
        request.setVillageIds(otherUnionIds);
        request.setStatus(Constants.ENROLLED);
        return mergeSearchResults(ownResult, searchPatientInFhir(request));
    }

    private Map<String, Object> searchPatientInFhir(PatientRequestDTO request) {
        return fhirServiceApiInterface.searchPatient(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
    }

    private Map<String, Object> emptySearchResult() {
        Map<String, Object> result = new HashMap<>();
        result.put(Constants.TOTAL_COUNT, 0);
        result.put(Constants.PATIENT_LIST, List.of());
        result.put(Constants.REFERENCE_PATIENT_ID, null);
        return result;
    }

    /**
     * Concatenates two fhir-mapper search responses: lists appended, counts summed, and the
     * reference id taken from the last non-empty page.
     */
    private Map<String, Object> mergeSearchResults(Map<String, Object> first, Map<String, Object> second) {
        Map<String, Object> firstResult = Objects.isNull(first) ? emptySearchResult() : first;
        Map<String, Object> secondResult = Objects.isNull(second) ? emptySearchResult() : second;
        List<Object> secondList = toObjectList(secondResult.get(Constants.PATIENT_LIST));
        List<Object> patients = new ArrayList<>(toObjectList(firstResult.get(Constants.PATIENT_LIST)));
        patients.addAll(secondList);

        Map<String, Object> merged = new HashMap<>();
        merged.put(Constants.TOTAL_COUNT, toCount(firstResult.get(Constants.TOTAL_COUNT))
                + toCount(secondResult.get(Constants.TOTAL_COUNT)));
        merged.put(Constants.PATIENT_LIST, patients);
        merged.put(Constants.REFERENCE_PATIENT_ID, secondList.isEmpty()
                ? firstResult.get(Constants.REFERENCE_PATIENT_ID)
                : secondResult.get(Constants.REFERENCE_PATIENT_ID));
        return merged;
    }

    private List<Object> toObjectList(Object value) {
        return value instanceof List<?> list ? new ArrayList<>(list) : List.of();
    }

    private long toCount(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    /**
     * Resolves the village ids linked to the community user's health facility so the
     * search is scoped to the facility's directly-associated villages (health_facility_village).
     *
     * @param tenantId the health facility tenant id from the search request
     * @return the facility's linked village ids, or an empty list when tenantId is absent
     */
    private List<Long> getCommunityUserVillageIds(Long tenantId) {
        if (Objects.isNull(tenantId)) {
            return List.of();
        }
        List<Long> villageIds = adminServiceApiInterface
                .getFacilityVillagesByTenantId(CommonUtil.getAuthToken(), CommonUtil.getClient(), tenantId);
        return Objects.isNull(villageIds) ? List.of() : villageIds;
    }

    private boolean isNonCommunityRole() {
        UserContextDTO user = UserContextHolder.getUserDto();
        if (Objects.isNull(user) || Objects.isNull(user.getRoles())) {
            return false;
        }
        return user.getRoles().stream().anyMatch(RoleDTO::isNonCommunity);
    }

    /**
     * PO/FO are scoped to the villages they are individually linked to (user_village),
     * not their facility's villages — unlike other community roles (e.g. CHCP).
     *
     * @return true if the logged-in user holds the PO or FO role
     */
    private boolean isUserLinkedVillageRole() {
        UserContextDTO user = UserContextHolder.getUserDto();
        if (Objects.isNull(user) || Objects.isNull(user.getRoles())) {
            return false;
        }
        return user.getRoles().stream()
                .map(RoleDTO::getName)
                .filter(Objects::nonNull)
                .anyMatch(USER_LINKED_VILLAGE_ROLES::contains);
    }

    /**
     * Resolves the village ids linked directly to the logged-in user (user_village),
     * for PO/FO search scoping.
     *
     * @return the logged-in user's linked village ids, or an empty list when unavailable
     */
    private List<Long> getUserLinkedVillageIds() {
        UserContextDTO user = UserContextHolder.getUserDto();
        if (Objects.isNull(user) || Objects.isNull(user.getId())) {
            return List.of();
        }
        ResponseEntity<UserResponseDTO> response = userServiceApiInterface
                .getUserVillages(CommonUtil.getAuthToken(), CommonUtil.getClient(), user.getId());
        UserResponseDTO userResponseDTO = Objects.nonNull(response) ? response.getBody() : null;
        if (Objects.isNull(userResponseDTO) || Objects.isNull(userResponseDTO.getVillages())) {
            return List.of();
        }
        return userResponseDTO.getVillages().stream().map(VillageDTO::getId).toList();
    }

    /**
     * Get Patient details
     *
     * @param patientDTO
     * @return PatientRequest Object
     */
    @Override
    public PatientDetailsDTO getPatientDetails(PatientDTO patientDTO) {
        PatientDetailsDTO patientDetailsDTO = fhirServiceApiInterface.getPatientDetails(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), patientDTO);
        if (Objects.nonNull(patientDetailsDTO)) {
            patientDetailsDTO.setUnselectedDiagnosis(buildUnselectedDiagnosis(patientDetailsDTO));
            patientDetailsDTO.setConfirmDiagnosis(null);
        }
        return patientDetailsDTO;
    }

    /**
     * Get a patientRequestDTO form FHIR DB.
     *
     * @param patientRequestDTO - patientRequestDTO dto
     * @return patientRequestDTO Entity
     */
    @Override
    @ConfigureAppType
    public Map<String, Object> getPatientList(PatientRequestDTO patientRequestDTO) {
        if (Constants.NON_COMMUNITY.equalsIgnoreCase(SelectedAppTypeContextHolder.get())) {
            return fhirServiceApiInterface.getPatientNcdList(CommonUtil.getAuthToken(), CommonUtil.getClient(), patientRequestDTO);
        }
        List<Long> villageIds = communityChiefdomVillageResolver.resolveVillageIds(patientRequestDTO.getTenantId());
        if (villageIds.isEmpty()) {
            throw new SpiceValidation(1007);
        }
        patientRequestDTO.setVillageIds(villageIds);
        return fhirServiceApiInterface.getPatientList(CommonUtil.getAuthToken(), CommonUtil.getClient(), patientRequestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ResponseListDTO<FollowUpListDTO> getFollowUpListByUnionIds(PatientRequestDTO patientRequestDTO) {
        if (!isTeleSupportListOnForUser(patientRequestDTO.getFollowUpType())) {
            // The user's own facility has this tele support list unchecked (PRD UC-09): nothing to show, FHIR is not asked.
            return new ResponseListDTO<>(new ArrayList<>(), 0L);
        }
        applyFollowUpGeographicScope(patientRequestDTO);
        parseDaysSinceLastCallFilter(daysSinceLastCallFrom(patientRequestDTO));

        int skip = Math.max(patientRequestDTO.getSkip(), Constants.ZERO);
        int limit = patientRequestDTO.getLimit() > Constants.ZERO
                ? patientRequestDTO.getLimit() : FOLLOW_UP_DEFAULT_LIMIT;
        FilteredFollowUps filtered = fetchFilteredFollowUps(patientRequestDTO, skip, limit);
        if (Objects.isNull(filtered)) {
            return null;
        }

        List<FollowUpListDTO> rows = filtered.rows();
        int fromIndex = Math.min(skip, rows.size());
        int toIndex = Math.min(skip + limit, rows.size());
        List<FollowUpListDTO> page = new ArrayList<>(rows.subList(fromIndex, toIndex));
        applyReferredDateSince(page, patientRequestDTO.getFollowUpType());
        applyListedUpazilaId(page, patientRequestDTO);

        // Same "one past the page" contract as fhir-mapper: +1 tells the client another page exists.
        boolean hasMore = rows.size() > skip + limit || filtered.upstreamHasMore();
        long totalCount = (long) skip + page.size() + (hasMore ? Constants.ONE : Constants.ZERO);
        return new ResponseListDTO<>(page, totalCount);
    }

    /**
     * Rows left after the call-register exclusion and the call filters, and whether fhir-mapper had
     * more rows than it returned.
     */
    private record FilteredFollowUps(List<FollowUpListDTO> rows, boolean upstreamHasMore) {
    }

    /**
     * Fetches follow-ups from the start of the list and applies the call-register exclusion and the
     * call filters, until more than {@code skip + limit} rows are left or the list ends.
     * <p>
     * Rows are removed here, after fhir-mapper has paged the list. The client sends {@code skip}
     * as the number of rows it has already shown, which counts rows after this removal. Passing
     * that {@code skip} through to fhir-mapper, which counts rows before the removal, made each
     * page start early and repeat rows the client already had (UHIS-3676). Paging over the
     * filtered list here keeps the client's {@code skip} correct. fhir-mapper already rescans from
     * the first row on every call, so asking it for {@code skip = 0} costs about the same FHIR work.
     * </p>
     */
    private FilteredFollowUps fetchFilteredFollowUps(PatientRequestDTO patientRequestDTO, int skip, int limit) {
        int requestedSkip = patientRequestDTO.getSkip();
        int requestedLimit = patientRequestDTO.getLimit();
        int needed = skip + limit + Constants.ONE;
        int fetchLimit = needed;
        try {
            for (int attempt = 1; ; attempt++) {
                patientRequestDTO.setSkip(Constants.ZERO);
                patientRequestDTO.setLimit(fetchLimit);
                ResponseListDTO<FollowUpListDTO> response = fhirServiceApiInterface.getFollowUpListByUnionIds(
                        CommonUtil.getAuthToken(), CommonUtil.getClient(), patientRequestDTO);
                if (Objects.isNull(response)) {
                    return null;
                }
                List<FollowUpListDTO> rawRows = Objects.isNull(response.getData())
                        ? List.of() : response.getData();
                boolean upstreamHasMore = rawRows.size() >= fetchLimit
                        && Objects.nonNull(response.getTotalCount())
                        && response.getTotalCount() > rawRows.size();
                if (!rawRows.isEmpty()) {
                    response.setData(new ArrayList<>(rawRows));
                    response.getData().forEach(this::ensureEncounterIdOnFollowUp);
                    enrichFollowUpListWithCallRegister(response, patientRequestDTO.getFollowUpType());
                    applyCallRegisterFilters(response, patientRequestDTO);
                }
                List<FollowUpListDTO> rows = Objects.isNull(response.getData()) ? List.of() : response.getData();
                if (rows.size() >= needed || !upstreamHasMore) {
                    return new FilteredFollowUps(rows, upstreamHasMore);
                }
                if (attempt >= FOLLOW_UP_MAX_FETCH_ATTEMPTS || fetchLimit >= FOLLOW_UP_MAX_FETCH_LIMIT) {
                    Logger.logWarn(StringUtil.concatString(
                            "[getFollowUpListByUnionIds] Stopped refetching after ", String.valueOf(attempt),
                            " attempts, fetchLimit=", String.valueOf(fetchLimit),
                            ", filteredRows=", String.valueOf(rows.size()),
                            ", needed=", String.valueOf(needed),
                            ", followUpType=", patientRequestDTO.getFollowUpType(),
                            " - ending the list here"));
                    // Ending the list is safer than "+1" here: an empty page that still reports
                    // more rows would make the client ask for the same skip again.
                    return new FilteredFollowUps(rows, false);
                }
                fetchLimit = Math.min(fetchLimit * 2, FOLLOW_UP_MAX_FETCH_LIMIT);
            }
        } finally {
            patientRequestDTO.setSkip(requestedSkip);
            patientRequestDTO.setLimit(requestedLimit);
        }
    }

    /**
     * Stamps each row with the single Upazila the list was requested for (HE / TC), or for a Nurse with the
     * logged-in facility's Upazila, so the client can pass it on to
     * {@code /tele-support/patient-record}. Deliberately the request's Upazila, not the patient's home
     * village: FHIR data is partitioned by the district of the facility that wrote it, and that is the
     * district this list was scoped to.
     */
    private void applyListedUpazilaId(List<FollowUpListDTO> followUpList, PatientRequestDTO patientRequestDTO) {
        if (followUpList.isEmpty()) {
            return;
        }
        List<Long> upazilaIds = extractUpazilaIds(patientRequestDTO);
        Long upazilaId;
        if (upazilaIds.size() == 1) {
            upazilaId = upazilaIds.getFirst();
        } else if (upazilaIds.isEmpty() && isNurse()) {
            upazilaId = resolveLoggedInFacilityUpazilaId();
        } else {
            return;
        }
        if (Objects.nonNull(upazilaId)) {
            followUpList.forEach(followUp -> followUp.setUpazilaId(upazilaId));
        }
    }

    private boolean isNurse() {
        UserContextDTO user = UserContextHolder.getUserDto();
        return Objects.nonNull(user) && Objects.nonNull(user.getRoles()) && user.getRoles().stream()
                .anyMatch(role -> Objects.nonNull(role)
                        && com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_NURSE
                        .equalsIgnoreCase(role.getName()));
    }

    /**
     * Nurse lists are scoped to the logged-in facility, not to a requested Upazila, so the Upazila is the
     * one (chiefdom) the logged-in facility sits in. Returns null rather than failing the list when it
     * cannot be resolved.
     */
    private Long resolveLoggedInFacilityUpazilaId() {
        Long tenantId = resolveTenantId();
        if (Objects.isNull(tenantId)) {
            return null;
        }
        try {
            HealthFacility healthFacility = adminServiceApiInterface.getHealthFacilitiy(
                    CommonUtil.getAuthToken(), tenantId, tenantId);
            return (Objects.isNull(healthFacility) || Objects.isNull(healthFacility.getChiefdom()))
                    ? null : healthFacility.getChiefdom().getId();
        } catch (Exception exception) {
            Logger.logError("Failed to resolve the logged-in facility's upazila for tenantId=" + tenantId, exception);
            return null;
        }
    }

    /**
     * Sets {@code referredDateSince} for follow-up list rows:
     * <ul>
     *   <li>SCREENED → {@code screeningDateTime + followupReferralInDays}</li>
     *   <li>OVERDUE / MISSED_VISIT / LTF → {@code nextMedicalReviewDate}</li>
     * </ul>
     */
    private void applyReferredDateSince(List<FollowUpListDTO> followUpList, String followUpType) {
        if (Constants.SCREENED.equalsIgnoreCase(followUpType)) {
            followUpList.stream()
                    .filter(followUp -> Objects.nonNull(followUp.getScreeningDateTime()))
                    .forEach(followUp -> followUp.setReferredDateSince(DateUtil.ConvertDateToString(
                            DateUtil.addDate(followUp.getScreeningDateTime(), followupReferralInDays))));
            return;
        }
        if (isMemberBasedCallRegisterFollowUp(followUpType)) {
            followUpList.stream()
                    .filter(followUp -> Objects.nonNull(followUp.getNextMedicalReviewDate()))
                    .forEach(followUp -> followUp.setReferredDateSince(
                            DateUtil.ConvertDateToString(followUp.getNextMedicalReviewDate())));
        }
    }

    /**
     * Resolves HE upazila (chiefdom) filters into FHIR geography before the mapper call.
     * <ul>
     *   <li>SCREENED / REFERRED → villages (union ids) under the upazilas</li>
     *   <li>OVERDUE / MISSED_VISIT / LTF → health-facility FHIR org ids under the upazilas;
     *       when no upazila filter is sent, falls back to the logged-in tenant facility</li>
     * </ul>
     */
    private void applyFollowUpGeographicScope(PatientRequestDTO patientRequestDTO) {
        List<Long> upazilaIds = extractUpazilaIds(patientRequestDTO);
        if (isMemberBasedCallRegisterFollowUp(patientRequestDTO.getFollowUpType())) {
            if (!upazilaIds.isEmpty()) {
                applyUpazilaFacilityScopeForTeleSupport(patientRequestDTO, upazilaIds);
            } else {
                applyLoggedInFacilityScopeForTeleSupport(patientRequestDTO);
            }
            return;
        }
        if (!upazilaIds.isEmpty() && isUnionBasedFollowUp(patientRequestDTO.getFollowUpType())) {
            applyUpazilaUnionScope(patientRequestDTO, upazilaIds);
        }
    }

    /**
     * PRD UC-09 (Selva, 16 Dec 2026): a facility's tele support choice is about the users of that facility, never about
     * which patients they see. So a list is off for a user whose own facility has no active item covering it; the
     * patients in the list are chosen exactly as without the Workflow Builder. A user who is not under a facility
     * (a country or region level telecounselor) has no facility choice, so nothing is hidden for them.
     */
    private boolean isTeleSupportListOnForUser(String followUpType) {
        if (Objects.isNull(teleSupportFilter)) {
            return true;
        }
        List<TeleSupportFacilityFilter.Item> items = teleSupportFilter.itemsCovering(followUpType);
        if (items.isEmpty()) {
            return true;
        }
        Long tenantId = resolveTenantId();
        if (Objects.isNull(tenantId)) {
            return true;
        }
        HealthFacility healthFacility;
        try {
            healthFacility = adminServiceApiInterface.getHealthFacilitiy(CommonUtil.getAuthToken(), tenantId, tenantId);
        } catch (RuntimeException _) {
            // the user's tenant is not a health facility (country or region level user)
            return true;
        }
        return Objects.isNull(healthFacility) || !teleSupportFilter.isListOff(items, healthFacility.getId());
    }

    private boolean isUnionBasedFollowUp(String followUpType) {
        return Constants.SCREENED.equalsIgnoreCase(followUpType)
                || Constants.REFERRED.equalsIgnoreCase(followUpType);
    }

    private List<Long> extractUpazilaIds(PatientRequestDTO patientRequestDTO) {
        if (Objects.isNull(patientRequestDTO.getPatientFilter())
                || Objects.isNull(patientRequestDTO.getPatientFilter().getUpazilaIds())) {
            return List.of();
        }
        return patientRequestDTO.getPatientFilter().getUpazilaIds().stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    /**
     * Resolves upazila (chiefdom) ids to village/union ids for SCREENED / REFERRED lists.
     */
    private void applyUpazilaUnionScope(PatientRequestDTO patientRequestDTO, List<Long> upazilaIds) {
        Long countryId = resolveCountryId();
        Long tenantId = resolveTenantId();
        if (Objects.isNull(countryId) || Objects.isNull(tenantId)) {
            throw new BadRequestException(1010);
        }
        List<VillageDTO> villages = adminServiceApiInterface.getVillagesByChiefdomIds(
                CommonUtil.getAuthToken(), tenantId, countryId, upazilaIds);
        if (Objects.isNull(villages) || villages.isEmpty()) {
            throw new BadRequestException(1010);
        }
        List<Long> unionIds = villages.stream()
                .map(VillageDTO::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (unionIds.isEmpty()) {
            throw new BadRequestException(1010);
        }
        patientRequestDTO.setUnionId(unionIds);
    }

    /**
     * Scopes OVERDUE / MISSED_VISIT / LTF lists to health facilities in the given upazilas.
     */
    private void applyUpazilaFacilityScopeForTeleSupport(PatientRequestDTO patientRequestDTO,
            List<Long> upazilaIds) {
        List<HealthFacilityDTO> healthFacilities = adminServiceApiInterface.getHealthFacilitiesByChiefdomIds(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), upazilaIds);
        applySiteIdsFromFacilities(patientRequestDTO, healthFacilities);
    }

    /**
     * Scopes OVERDUE / MISSED_VISIT / LTF lists to the logged-in user's health facility
     * (FHIR organization id), clearing client-supplied union ids.
     * Uses the tenant's own facility only — not all facilities in the district.
     */
    private void applyLoggedInFacilityScopeForTeleSupport(PatientRequestDTO patientRequestDTO) {
        Long tenantId = resolveTenantId();
        if (Objects.isNull(tenantId)) {
            throw new BadRequestException(1010);
        }
        HealthFacility healthFacility = adminServiceApiInterface.getHealthFacilitiy(
                CommonUtil.getAuthToken(), tenantId, tenantId);
        if (Objects.isNull(healthFacility) || Objects.isNull(healthFacility.getFhirId())
                || healthFacility.getFhirId().isBlank()) {
            throw new BadRequestException(1010);
        }
        patientRequestDTO.setSiteId(healthFacility.getFhirId().trim());
        patientRequestDTO.setUnionId(null);
    }

    private void applySiteIdsFromFacilities(PatientRequestDTO patientRequestDTO,
            List<HealthFacilityDTO> healthFacilities) {
        if (Objects.isNull(healthFacilities) || healthFacilities.isEmpty()) {
            throw new BadRequestException(1010);
        }
        String siteIds = healthFacilities.stream()
                .map(HealthFacilityDTO::getFhirId)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(fhirId -> !fhirId.isEmpty())
                .collect(Collectors.joining(Constants.COMMA));
        if (siteIds.isEmpty()) {
            throw new BadRequestException(1010);
        }
        patientRequestDTO.setSiteId(siteIds);
        patientRequestDTO.setUnionId(null);
    }

    private Long resolveTenantId() {
        Long tenantId = UserSelectedTenantContextHolder.get();
        if (Objects.isNull(tenantId)) {
            UserContextDTO user = UserContextHolder.getUserDto();
            if (Objects.nonNull(user)) {
                tenantId = user.getTenantId();
            }
        }
        return tenantId;
    }

    private Long resolveCountryId() {
        UserContextDTO user = UserContextHolder.getUserDto();
        if (Objects.isNull(user) || Objects.isNull(user.getCountry())) {
            return null;
        }
        return user.getCountry().getId();
    }

    private void ensureEncounterIdOnFollowUp(FollowUpListDTO followUp) {
        if (Objects.nonNull(followUp.getEncounterId()) && !followUp.getEncounterId().isBlank()) {
            return;
        }
        if (Objects.nonNull(followUp.getScreeningLogId())) {
            followUp.setEncounterId(String.valueOf(followUp.getScreeningLogId()));
        }
    }

    private static final List<AppointmentType> SCREENED_REFERRED_CALL_TYPES =
            List.of(AppointmentType.REFERRED, AppointmentType.SCREENED);

    private void enrichFollowUpListWithCallRegister(ResponseListDTO<FollowUpListDTO> response,
            String followUpType) {
        AppointmentType appointmentType = resolveCallRegisterAppointmentType(followUpType);
        if (isMemberBasedCallRegisterFollowUp(followUpType)) {
            enrichAndExcludeTeleSupportCallRegister(response, followUpType, appointmentType);
            return;
        }
        enrichAndExcludeScreenedOrReferredCallRegister(response, followUpType);
    }

    private boolean isMemberBasedCallRegisterFollowUp(String followUpType) {
        return Constants.OVERDUE.equalsIgnoreCase(followUpType)
                || Constants.MISSED_VISIT.equalsIgnoreCase(followUpType)
                || Constants.LTF.equalsIgnoreCase(followUpType);
    }

    private AppointmentType resolveCallRegisterAppointmentType(String followUpType) {
        if (Constants.OVERDUE.equalsIgnoreCase(followUpType)
                || Constants.MISSED_VISIT.equalsIgnoreCase(followUpType)
                || Constants.LTF.equalsIgnoreCase(followUpType)) {
            return AppointmentType.MEDICAL_REVIEW;
        }
        return AppointmentType.REFERRED;
    }

    /**
     * Links OVERDUE / MISSED_VISIT / LTF rows to MEDICAL_REVIEW call registers by encounterId
     * (with memberId fallback when either side lacks encounterId). Completed registers normally
     * exclude only the same encounter so a later medical-review encounter can reappear. Terminal
     * completions ({@link InteractionMode#MEMBER_DECEASED}, {@link InteractionMode#MEMBER_MIGRATED})
     * exclude every tele-support row for that member until a new incomplete register exists.
     */
    private void enrichAndExcludeTeleSupportCallRegister(ResponseListDTO<FollowUpListDTO> response,
            String followUpType, AppointmentType appointmentType) {
        List<FollowUpListDTO> followUpList = response.getData();
        List<String> encounterIds = followUpList.stream()
                .map(FollowUpListDTO::getEncounterId)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(encounterId -> !encounterId.isEmpty())
                .distinct()
                .toList();
        List<String> memberIds = followUpList.stream()
                .map(FollowUpListDTO::getMemberId)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(memberId -> !memberId.isEmpty())
                .distinct()
                .toList();

        List<CallRegister> candidates = new ArrayList<>();
        if (!encounterIds.isEmpty()) {
            candidates.addAll(callRegisterRepository
                    .findByEncounterIdInAndTypeAndIsDeletedFalse(encounterIds, appointmentType));
        }
        if (!memberIds.isEmpty()) {
            candidates.addAll(callRegisterRepository
                    .findByMemberIdInAndTypeAndIsDeletedFalseAndIsCompletedFalse(memberIds, appointmentType));
            candidates.addAll(callRegisterRepository
                    .findByMemberIdInAndTypeAndIsDeletedFalseAndIsCompletedTrue(memberIds, appointmentType));
        }
        if (!candidates.isEmpty()) {
            Map<Long, CallRegister> uniqueById = new LinkedHashMap<>();
            candidates.forEach(callRegister -> {
                if (Objects.nonNull(callRegister.getId())) {
                    uniqueById.putIfAbsent(callRegister.getId(), callRegister);
                }
            });
            List<CallRegister> uniqueCandidates = new ArrayList<>(uniqueById.values());
            List<CallRegister> incompleteCandidates = uniqueCandidates.stream()
                    .filter(callRegister -> !Boolean.TRUE.equals(callRegister.getIsCompleted()))
                    .toList();
            List<CallRegister> completedCandidates = uniqueCandidates.stream()
                    .filter(callRegister -> Boolean.TRUE.equals(callRegister.getIsCompleted()))
                    .toList();

            followUpList.forEach(followUp -> {
                CallRegister callRegister = pickBestTeleSupportCallRegister(followUp, incompleteCandidates);
                if (Objects.nonNull(callRegister)) {
                    applyCallRegisterToFollowUp(followUp, callRegister, followUpType);
                }
            });

            if (!completedCandidates.isEmpty()) {
                Set<Long> terminalCompletedRegisterIds =
                        resolveTerminalCompletedRegisterIds(completedCandidates);
                applyFollowUpExclusion(response, followUp -> {
                    boolean hasIncomplete = incompleteCandidates.stream()
                            .anyMatch(callRegister -> matchesTeleSupportCallRegister(followUp, callRegister));
                    if (hasIncomplete) {
                        return true;
                    }
                    return completedCandidates.stream()
                            .noneMatch(callRegister -> excludesTeleSupportFollowUp(
                                    followUp, callRegister, terminalCompletedRegisterIds));
                });
            }
        }

        applyDefaultRetryAttempts(followUpList, followUpType);
    }

    /**
     * Completed call registers exclude a tele-support row when the encounter matches, or when the
     * register is a terminal member-level close (deceased / migrated) for the same member.
     */
    private boolean excludesTeleSupportFollowUp(FollowUpListDTO followUp, CallRegister callRegister,
            Set<Long> terminalCompletedRegisterIds) {
        if (matchesTeleSupportEncounter(followUp, callRegister)) {
            return true;
        }
        boolean isTerminal = Objects.nonNull(callRegister.getId())
                && terminalCompletedRegisterIds.contains(callRegister.getId());
        if (!isTerminal) {
            return false;
        }
        return Objects.nonNull(followUp.getMemberId()) && !followUp.getMemberId().isBlank()
                && followUp.getMemberId().equals(callRegister.getMemberId());
    }

    /**
     * Terminal completions are marked on the register via {@link InteractionMode}, or inferred from
     * the latest call-detail reason for rows completed before that mode was persisted.
     */
    private Set<Long> resolveTerminalCompletedRegisterIds(List<CallRegister> completedCandidates) {
        Set<Long> terminalIds = new HashSet<>();
        List<Long> needsDetailLookup = new ArrayList<>();
        completedCandidates.forEach(callRegister -> {
            if (Objects.isNull(callRegister.getId())) {
                return;
            }
            if (isTerminalTeleSupportCompletion(callRegister)) {
                terminalIds.add(callRegister.getId());
            } else {
                needsDetailLookup.add(callRegister.getId());
            }
        });
        if (needsDetailLookup.isEmpty()) {
            return terminalIds;
        }
        List<CallRegisterDetail> details = callRegisterDetailRepository
                .findByCallRegisterIdInAndIsDeletedFalse(needsDetailLookup);
        if (Objects.isNull(details) || details.isEmpty()) {
            return terminalIds;
        }
        Map<Long, CallRegisterDetail> latestDetailByRegisterId = new HashMap<>();
        details.forEach(detail -> {
            CallRegisterDetail existing = latestDetailByRegisterId.get(detail.getCallRegisterId());
            if (Objects.isNull(existing) || isNewerCallRegisterDetail(detail, existing)) {
                latestDetailByRegisterId.put(detail.getCallRegisterId(), detail);
            }
        });
        latestDetailByRegisterId.forEach((registerId, detail) -> {
            if (isMigratedCallDetailReason(detail.getReason())) {
                terminalIds.add(registerId);
            }
        });
        return terminalIds;
    }

    private boolean isTerminalTeleSupportCompletion(CallRegister callRegister) {
        InteractionMode mode = callRegister.getLastInteractionMode();
        return InteractionMode.MEMBER_DECEASED.equals(mode)
                || InteractionMode.MEMBER_MIGRATED.equals(mode);
    }

    private boolean isMigratedCallDetailReason(String reason) {
        return CallRegisterUtil.isPatientMigratedOrOtherFacilityReason(reason);
    }

    /**
     * Links community SCREENED/REFERRED follow-ups to open CallRegister rows, and drops rows
     * whose only matching register is already completed.
     */
    private void enrichAndExcludeScreenedOrReferredCallRegister(ResponseListDTO<FollowUpListDTO> response,
            String followUpType) {
        List<FollowUpListDTO> followUpList = response.getData();
        List<String> encounterIds = followUpList.stream()
                .map(FollowUpListDTO::getEncounterId)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(encounterId -> !encounterId.isEmpty())
                .distinct()
                .toList();
        List<String> memberIds = followUpList.stream()
                .map(FollowUpListDTO::getMemberId)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(memberId -> !memberId.isEmpty())
                .distinct()
                .toList();

        List<CallRegister> candidates = new ArrayList<>();
        if (!encounterIds.isEmpty()) {
            candidates.addAll(callRegisterRepository
                    .findByEncounterIdInAndTypeInAndIsDeletedFalse(encounterIds, SCREENED_REFERRED_CALL_TYPES));
        }
        if (!memberIds.isEmpty()) {
            candidates.addAll(callRegisterRepository
                    .findByMemberIdInAndTypeInAndIsDeletedFalse(memberIds, SCREENED_REFERRED_CALL_TYPES));
        }
        if (!candidates.isEmpty()) {
            Map<Long, CallRegister> uniqueById = new LinkedHashMap<>();
            candidates.forEach(callRegister -> {
                if (Objects.nonNull(callRegister.getId())) {
                    uniqueById.putIfAbsent(callRegister.getId(), callRegister);
                }
            });
            List<CallRegister> uniqueCandidates = new ArrayList<>(uniqueById.values());
            List<CallRegister> incompleteCandidates = uniqueCandidates.stream()
                    .filter(callRegister -> !Boolean.TRUE.equals(callRegister.getIsCompleted()))
                    .toList();
            List<CallRegister> completedCandidates = uniqueCandidates.stream()
                    .filter(callRegister -> Boolean.TRUE.equals(callRegister.getIsCompleted()))
                    .toList();

            followUpList.forEach(followUp -> {
                CallRegister callRegister = pickBestCallRegister(followUp, incompleteCandidates);
                if (Objects.nonNull(callRegister)) {
                    applyCallRegisterToFollowUp(followUp, callRegister, followUpType);
                }
            });

            if (!completedCandidates.isEmpty()) {
                applyFollowUpExclusion(response, followUp -> {
                    boolean hasIncomplete = incompleteCandidates.stream()
                            .anyMatch(callRegister -> matchesFollowUpMemberOrEncounter(followUp, callRegister));
                    if (hasIncomplete) {
                        return true;
                    }
                    return completedCandidates.stream()
                            .noneMatch(callRegister -> matchesFollowUpMemberOrEncounter(followUp, callRegister));
                });
            }
        }

        applyDefaultRetryAttempts(followUpList, followUpType);
    }

    private CallRegister pickBestTeleSupportCallRegister(FollowUpListDTO followUp,
            List<CallRegister> candidates) {
        return candidates.stream()
                .filter(callRegister -> matchesTeleSupportCallRegister(followUp, callRegister))
                .max(this::compareCallRegistersForEnrichment)
                .orElse(null);
    }

    /**
     * Prefer encounterId match; fall back to memberId only when either side lacks encounterId
     * (legacy initiate / missing FHIR encounter).
     */
    private boolean matchesTeleSupportCallRegister(FollowUpListDTO followUp, CallRegister callRegister) {
        if (matchesTeleSupportEncounter(followUp, callRegister)) {
            return true;
        }
        boolean followUpLacksEncounter = Objects.isNull(followUp.getEncounterId())
                || followUp.getEncounterId().isBlank();
        boolean registerLacksEncounter = Objects.isNull(callRegister.getEncounterId())
                || callRegister.getEncounterId().isBlank();
        if (!followUpLacksEncounter && !registerLacksEncounter) {
            return false;
        }
        return Objects.nonNull(followUp.getMemberId()) && !followUp.getMemberId().isBlank()
                && followUp.getMemberId().equals(callRegister.getMemberId());
    }

    private boolean matchesTeleSupportEncounter(FollowUpListDTO followUp, CallRegister callRegister) {
        return Objects.nonNull(followUp.getEncounterId()) && !followUp.getEncounterId().isBlank()
                && Objects.nonNull(callRegister.getEncounterId()) && !callRegister.getEncounterId().isBlank()
                && followUp.getEncounterId().equals(callRegister.getEncounterId());
    }

    private void applyFollowUpExclusion(ResponseListDTO<FollowUpListDTO> response,
            Predicate<FollowUpListDTO> keep) {
        // totalCount is set once, after paging, in getFollowUpListByUnionIds.
        List<FollowUpListDTO> filtered = response.getData().stream().filter(keep).toList();
        if (filtered.size() != response.getData().size()) {
            response.setData(filtered);
        }
    }

    private CallRegister pickBestCallRegister(FollowUpListDTO followUp, List<CallRegister> candidates) {
        return candidates.stream()
                .filter(callRegister -> matchesFollowUpMemberOrEncounter(followUp, callRegister))
                .max(this::compareCallRegistersForEnrichment)
                .orElse(null);
    }

    private boolean matchesFollowUpMemberOrEncounter(FollowUpListDTO followUp, CallRegister callRegister) {
        boolean encounterMatch = Objects.nonNull(followUp.getEncounterId()) && !followUp.getEncounterId().isBlank()
                && followUp.getEncounterId().equals(callRegister.getEncounterId());
        boolean memberMatch = Objects.nonNull(followUp.getMemberId()) && !followUp.getMemberId().isBlank()
                && followUp.getMemberId().equals(callRegister.getMemberId());
        return encounterMatch || memberMatch;
    }

    private int compareCallRegistersForEnrichment(CallRegister left, CallRegister right) {
        int attemptsCompare = Integer.compare(left.getAttempts(), right.getAttempts());
        if (attemptsCompare != 0) {
            return attemptsCompare;
        }
        boolean leftInitiated = Boolean.TRUE.equals(left.getIsInitiated());
        boolean rightInitiated = Boolean.TRUE.equals(right.getIsInitiated());
        if (leftInitiated != rightInitiated) {
            return leftInitiated ? 1 : -1;
        }
        return isNewerCallRegister(left, right) ? 1 : -1;
    }

    private boolean isNewerCallRegister(CallRegister candidate, CallRegister existing) {
        if (Objects.nonNull(candidate.getUpdatedAt()) && Objects.nonNull(existing.getUpdatedAt())) {
            return candidate.getUpdatedAt().after(existing.getUpdatedAt());
        }
        return Objects.nonNull(candidate.getId()) && Objects.nonNull(existing.getId())
                && candidate.getId() > existing.getId();
    }

    private void applyCallRegisterToFollowUp(FollowUpListDTO followUp, CallRegister callRegister,
            String followUpType) {
        followUp.setCallRegisterId(callRegister.getId());
        followUp.setCallInitiated(Boolean.TRUE.equals(callRegister.getIsInitiated()));
        followUp.setCallCompleted(Boolean.TRUE.equals(callRegister.getIsCompleted()));
        int maxAttempts = resolveMaxRetryAttemptsForCallRegister(callRegister, followUpType);
        followUp.setRetryAttempts(maxAttempts - callRegister.getAttempts());
        if ((Objects.isNull(followUp.getEncounterId()) || followUp.getEncounterId().isBlank())
                && Objects.nonNull(callRegister.getEncounterId()) && !callRegister.getEncounterId().isBlank()) {
            followUp.setEncounterId(callRegister.getEncounterId());
        }
    }

    private void applyDefaultRetryAttempts(List<FollowUpListDTO> followUpList, String followUpType) {
        followUpList.stream()
                .filter(followUp -> Objects.isNull(followUp.getRetryAttempts()))
                .forEach(followUp -> followUp.setRetryAttempts(resolveMaxRetryAttemptsForFollowUpType(followUpType)));
    }

    private int resolveMaxRetryAttemptsForCallRegister(CallRegister callRegister, String followUpType) {
        if (Objects.nonNull(callRegister.getCallType()) && !callRegister.getCallType().isBlank()) {
            return resolveMaxRetryAttemptsForFollowUpType(callRegister.getCallType());
        }
        if (Objects.nonNull(callRegister.getType())) {
            return switch (callRegister.getType()) {
                case SCREENED -> screeningRetryAttempts;
                case ASSESSMENT -> overdueRetryAttempts;
                case LOST_TO_FOLLOW_UP -> lostToRetryAttempts;
                case MEDICAL_REVIEW -> missedVisitRetryAttempts;
                default -> followUpCallAttempts;
            };
        }
        return resolveMaxRetryAttemptsForFollowUpType(followUpType);
    }

    private int resolveMaxRetryAttemptsForFollowUpType(String followUpType) {
        if (Objects.isNull(followUpType) || followUpType.isBlank()) {
            return followUpCallAttempts;
        }
        if (Constants.OVERDUE.equalsIgnoreCase(followUpType)) {
            return overdueRetryAttempts;
        }
        if (Constants.MISSED_VISIT.equalsIgnoreCase(followUpType)) {
            return missedVisitRetryAttempts;
        }
        if (Constants.LTF.equalsIgnoreCase(followUpType)) {
            return lostToRetryAttempts;
        }
        if (Constants.SCREENED.equalsIgnoreCase(followUpType)) {
            return screeningRetryAttempts;
        }
        if (Constants.REFERRED.equalsIgnoreCase(followUpType)) {
            return followUpCallAttempts;
        }
        return followUpCallAttempts;
    }

    private void applyCallRegisterFilters(ResponseListDTO<FollowUpListDTO> response,
            PatientRequestDTO patientRequestDTO) {
        if (Objects.isNull(response) || Objects.isNull(response.getData()) || response.getData().isEmpty()) {
            return;
        }
        enrichFollowUpListWithLatestCallStatus(response.getData());
        DaysSinceLastCallFilter daysSinceLastCallFilter = parseDaysSinceLastCallFilter(
                daysSinceLastCallFrom(patientRequestDTO));
        boolean filterByCallStatus = Objects.nonNull(patientRequestDTO.getCallStatus())
                && !patientRequestDTO.getCallStatus().isBlank();
        boolean filterByRemainingAttempts = Objects.nonNull(patientRequestDTO.getRemainingAttempts())
                && !patientRequestDTO.getRemainingAttempts().isEmpty();
        boolean filterByDaysSinceLastCall = Objects.nonNull(daysSinceLastCallFilter);
        if (!filterByCallStatus && !filterByRemainingAttempts && !filterByDaysSinceLastCall) {
            return;
        }
        List<FollowUpListDTO> filtered = response.getData().stream()
                .filter(followUp -> matchesCallStatusFilter(followUp, patientRequestDTO.getCallStatus()))
                .filter(followUp -> matchesRemainingAttemptsFilter(followUp, patientRequestDTO.getRemainingAttempts()))
                .filter(followUp -> matchesDaysSinceLastCallFilter(followUp, daysSinceLastCallFilter))
                .toList();
        response.setData(filtered);
    }

    private void enrichFollowUpListWithLatestCallStatus(List<FollowUpListDTO> followUpList) {
        List<Long> callRegisterIds = followUpList.stream()
                .map(FollowUpListDTO::getCallRegisterId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (callRegisterIds.isEmpty()) {
            return;
        }
        List<CallRegisterDetail> details = callRegisterDetailRepository
                .findByCallRegisterIdInAndIsDeletedFalse(callRegisterIds);
        if (Objects.isNull(details) || details.isEmpty()) {
            return;
        }
        Map<Long, CallRegisterDetail> latestDetailByRegisterId = new HashMap<>();
        details.forEach(detail -> {
            CallRegisterDetail existing = latestDetailByRegisterId.get(detail.getCallRegisterId());
            if (Objects.isNull(existing) || isNewerCallRegisterDetail(detail, existing)) {
                latestDetailByRegisterId.put(detail.getCallRegisterId(), detail);
            }
        });
        followUpList.forEach(followUp -> {
            if (Objects.isNull(followUp.getCallRegisterId())) {
                return;
            }
            CallRegisterDetail detail = latestDetailByRegisterId.get(followUp.getCallRegisterId());
            if (Objects.isNull(detail)) {
                return;
            }
            if (Objects.nonNull(detail.getStatus())) {
                followUp.setCallStatus(detail.getStatus().name());
            }
            if (Objects.nonNull(detail.getCallDate())) {
                followUp.setLastCallDate(detail.getCallDate());
            }
        });
    }

    private boolean isNewerCallRegisterDetail(CallRegisterDetail candidate, CallRegisterDetail existing) {
        if (candidate.getAttempts() != existing.getAttempts()) {
            return candidate.getAttempts() > existing.getAttempts();
        }
        if (Objects.nonNull(candidate.getUpdatedAt()) && Objects.nonNull(existing.getUpdatedAt())) {
            return candidate.getUpdatedAt().after(existing.getUpdatedAt());
        }
        return Objects.nonNull(candidate.getId()) && Objects.nonNull(existing.getId())
                && candidate.getId() > existing.getId();
    }

    private boolean matchesCallStatusFilter(FollowUpListDTO followUp, String callStatus) {
        if (Objects.isNull(callStatus) || callStatus.isBlank()) {
            return true;
        }
        if (Objects.isNull(followUp.getCallStatus()) || followUp.getCallStatus().isBlank()) {
            return false;
        }
        String normalizedFilter = normalizeCallStatus(callStatus);
        return normalizedFilter.equalsIgnoreCase(normalizeCallStatus(followUp.getCallStatus()));
    }

    private String normalizeCallStatus(String callStatus) {
        if (Objects.isNull(callStatus)) {
            return Constants.EMPTY_STRING;
        }
        String normalized = callStatus.trim().replace("_", Constants.EMPTY_STRING);
        if (Constants.UN_SUCCESSFUL.replace("_", Constants.EMPTY_STRING)
                .equalsIgnoreCase(normalized)
                || CallStatus.UNSUCCESSFUL.name().equalsIgnoreCase(normalized)) {
            return CallStatus.UNSUCCESSFUL.name();
        }
        if (Constants.SUCCESSFUL.equalsIgnoreCase(normalized)
                || CallStatus.SUCCESSFUL.name().equalsIgnoreCase(normalized)) {
            return CallStatus.SUCCESSFUL.name();
        }
        return callStatus.trim().toUpperCase();
    }

    private boolean matchesRemainingAttemptsFilter(FollowUpListDTO followUp, List<Integer> remainingAttempts) {
        if (Objects.isNull(remainingAttempts) || remainingAttempts.isEmpty()) {
            return true;
        }
        if (Objects.isNull(followUp.getRetryAttempts())) {
            return false;
        }
        return remainingAttempts.contains(followUp.getRetryAttempts());
    }

    /**
     * Matches the Tele Support "Days Since Last Call" filter against days since
     * {@link FollowUpListDTO#getLastCallDate()}. A null filter (field absent/blank)
     * does not restrict rows. Members with no last-call date never match.
     */
    private boolean matchesDaysSinceLastCallFilter(FollowUpListDTO followUp,
            DaysSinceLastCallFilter daysSinceLastCallFilter) {
        if (Objects.isNull(daysSinceLastCallFilter)) {
            return true;
        }
        if (Objects.isNull(followUp.getLastCallDate())) {
            return false;
        }
        return daysSinceLastCallFilter.operator()
                .matches(DateUtil.daysSincePast(followUp.getLastCallDate()), daysSinceLastCallFilter.days());
    }

    private static String daysSinceLastCallFrom(PatientRequestDTO patientRequestDTO) {
        if (Objects.isNull(patientRequestDTO) || Objects.isNull(patientRequestDTO.getPatientFilter())) {
            return null;
        }
        return patientRequestDTO.getPatientFilter().getDaysSinceLastCall();
    }

    /**
     * Parses {@code OPERATOR_DAYS} (e.g. {@code EQ_10}). Returns {@code null} when the
     * field is absent or blank. Rejects unknown operators, a missing days suffix,
     * non-integers, and negative days.
     */
    private static DaysSinceLastCallFilter parseDaysSinceLastCallFilter(String daysSinceLastCall) {
        if (Objects.isNull(daysSinceLastCall) || daysSinceLastCall.isBlank()) {
            return null;
        }
        String[] parts = daysSinceLastCall.trim().toUpperCase().split("_", 2);
        if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) {
            throw new BadRequestException(1015);
        }
        DaysSinceLastCallOperator operator;
        try {
            operator = DaysSinceLastCallOperator.valueOf(parts[0]);
        } catch (IllegalArgumentException _) {
            throw new BadRequestException(1015);
        }
        int days;
        try {
            days = Integer.parseInt(parts[1]);
        } catch (NumberFormatException _) {
            throw new BadRequestException(1015);
        }
        if (days < 0) {
            throw new BadRequestException(1015);
        }
        return new DaysSinceLastCallFilter(operator, days);
    }

    private record DaysSinceLastCallFilter(DaysSinceLastCallOperator operator, int days) {
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Boolean updateStatusOfServiceRequest(RequestDTO requestDTO) {
        fhirServiceApiInterface.updatePatientStatus(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
        return Boolean.TRUE;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ReferralDetailsDTO createReferralTicket(ReferralDetailsDTO referralTicketDTO) {
        PatientDTO patientDTO = getPatientById(new RequestDTO(referralTicketDTO.getPatientReference()));
        referralTicketDTO.setPreviousTbStatus(patientDTO.getTbConfirmationStatus());
        ReferralDetailsDTO referralResponse = fhirServiceApiInterface.createReferralTicket(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), referralTicketDTO);
        if (!Objects.isNull(referralTicketDTO.getCategory()) && !referralTicketDTO.getCategory().equalsIgnoreCase(Constants.HIV)) {
            createReferralFollowUp(referralTicketDTO);
        }
        if (Constants.NO.equals(patientDTO.getTbConfirmationStatus()) && Constants.YES.equals(referralResponse.getTbConfirmationStatus())) {
            rxBuddyService.createFollowUp(referralTicketDTO);
            GeneralMedicalReviewSummaryDTO summaryDTO = new GeneralMedicalReviewSummaryDTO();
            summaryDTO.setPatientId(referralTicketDTO.getPatientId());
            summaryDTO.setMemberId(referralTicketDTO.getMemberId());
            summaryDTO.setHouseholdId(referralTicketDTO.getHouseholdId());
            summaryDTO.setVillageId(referralTicketDTO.getVillageId());
            summaryDTO.setProvenance(referralTicketDTO.getProvenance());
            createContactTracingFollowup(summaryDTO);
        }
        if (Constants.NA.equals(referralResponse.getContactTracingStatus())) {
            closeFollowUps(referralTicketDTO, List.of(Constants.CONTACT_TRACING), List.of(AppointmentType.HH_VISIT));
        }
        return referralResponse;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String createPatientByPatientId(RequestDTO request) {
        return fhirServiceApiInterface.createPatientByPatientId(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
    }

    public EnrollmentResponseDTO updatePatient(EnrollmentRequestDTO enrollmentRequestDto) {
        enrollmentRequestDto.setQrCode(Objects.nonNull(enrollmentRequestDto.getQrCard())
                && Objects.nonNull(enrollmentRequestDto.getQrCard().get("qrCode"))
                ? enrollmentRequestDto.getQrCard().get("qrCode").toString() : null);
        return fhirServiceApiInterface.updatePatient(CommonUtil.getAuthToken(), CommonUtil.getClient(), enrollmentRequestDto);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void createDiagnosis(DiagnosisDTO diagnosis) {
        fhirServiceApiInterface.updatePatientDiagnosis(CommonUtil.getAuthToken(), CommonUtil.getClient(), diagnosis);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<DiseaseDTO> getPatientDiagnosis(RequestDTO request) {
        return fhirServiceApiInterface.getPatientDiagnosis(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ConfirmDiagnosisDTO getPatientDiagnosisDetails(RequestDTO request) {
        return fhirServiceApiInterface.getPatientDiagnosisDetails(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<PregnancyInfo> getPregnancyInfoByVillages(RequestDTO request) {
        Set<PregnancyInfo> pregnancyInfoList = new HashSet<>();
        List<PregnancyInfo> pregnancyInfoResponseList;
        int skip = Constants.OFFLINE_RESOURCE_LIST_SKIP;
        int limit = Constants.OFFLINE_RESOURCE_LIST_LIMIT;
        do {
            request.setSkip(skip);
            request.setLimit(limit);
            pregnancyInfoResponseList = fhirServiceApiInterface.getPregnancyInfoByVillages(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
            if (pregnancyInfoResponseList == null || pregnancyInfoResponseList.isEmpty()) {
                break;
            }
            pregnancyInfoList.addAll(pregnancyInfoResponseList);
            // NOTE: do NOT break on size<limit here. fhir-mapper paginates by unique member
            // (getHouseholdMemberByVillagesWithPatientVitals applies skip/limit to member ids)
            // but returns 0..N PregnancyInfo rows per member, so response size is rarely
            // equal to limit even when more member pages remain. Only the empty-page
            // check above is a correct termination signal.
            skip += limit;
        } while (true);
        return pregnancyInfoList.stream().toList();
    }

    /**
     * V2 variant of {@link #getPregnancyInfoByVillages}: dedups by
     * (householdMemberId, pregnancyEpisodeId) instead of full DTO equality. The Set-based dedup
     * above uses Lombok @Data equals/hashCode, but fields like ancWeight,
     * pncIllness/highRiskMother/gapsInPnc, and ancVisitNo are populated by separate enrichment
     * passes inside fhir-mapper, so the same episode fetched across different pages could produce
     * two "different" DTOs and slip through the Set. Keying on episode identity also preserves
     * insertion order — mirrors the same fix already applied to getMemberAssessmentHistory above.
     * Used only by {@code /offline-sync/pregnancy-info}; {@link #getPregnancyInfoByVillages} (and
     * {@code /fetch-synced-data}, which calls it) is unaffected.
     */
    @Override
    public List<PregnancyInfo> getPregnancyInfoByVillagesV2(RequestDTO request) {
        Map<String, PregnancyInfo> pregnancyInfoByMemberEpisode = new LinkedHashMap<>();
        List<PregnancyInfo> pregnancyInfoResponseList;
        int skip = Constants.OFFLINE_RESOURCE_LIST_SKIP;
        int limit = Constants.OFFLINE_RESOURCE_LIST_LIMIT;
        do {
            request.setSkip(skip);
            request.setLimit(limit);
            pregnancyInfoResponseList = fhirServiceApiInterface.getPregnancyInfoByVillages(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
            if (pregnancyInfoResponseList == null || pregnancyInfoResponseList.isEmpty()) {
                break;
            }
            for (PregnancyInfo pregnancyInfo : pregnancyInfoResponseList) {
                if (pregnancyInfo == null) {
                    continue;
                }
                pregnancyInfoByMemberEpisode.putIfAbsent(pregnancyEpisodeKey(pregnancyInfo), pregnancyInfo);
            }
            // NOTE: do NOT break on size<limit here. fhir-mapper paginates by unique member
            // (getHouseholdMemberByVillagesWithPatientVitals applies skip/limit to member ids)
            // but returns 0..N PregnancyInfo rows per member, so response size is rarely
            // equal to limit even when more member pages remain. Only the empty-page
            // check above is a correct termination signal.
            skip += limit;
        } while (true);
        return new ArrayList<>(pregnancyInfoByMemberEpisode.values());
    }

    /**
     * Dedup key for a {@link PregnancyInfo}: (householdMemberId, pregnancyEpisodeId). Falls back to
     * object identity when both are blank so a malformed entry isn't silently dropped, but doesn't
     * collide with real ids.
     */
    private String pregnancyEpisodeKey(PregnancyInfo pregnancyInfo) {
        String memberId = pregnancyInfo.getHouseholdMemberId();
        String episodeId = pregnancyInfo.getPregnancyEpisodeId();
        if ((memberId == null || memberId.isBlank()) && (episodeId == null || episodeId.isBlank())) {
            return "__no_id__" + System.identityHashCode(pregnancyInfo);
        }
        return memberId + "::" + episodeId;
    }

    /**
     * {@inheritDoc}
     */
    public PregnancyDetailsDTO getLatestPregnancyDetails(@RequestBody RequestDTO request) {
        return fhirServiceApiInterface.getLatestPregnancyDetails(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
    }

    @Override
    public List<AssessmentHistoryItemDTO> getMemberAssessmentHistory(RequestDTO request) {
        // Dedup by encounterId, not by full DTO equality. Previously a Set<AssessmentHistoryItemDTO>
        // with Lombok @Data equals/hashCode was used, but the isLatestVisit flag is computed
        // page-local inside fhir-mapper, so the same encounter fetched across different pages
        // could produce two "different" DTOs and slip through the Set. Keying on encounterId
        // also preserves insertion order (relevant for latest-visit semantics on the client).
        Map<String, AssessmentHistoryItemDTO> itemsByEncounterId = new LinkedHashMap<>();
        List<AssessmentHistoryItemDTO> responseList;
        int skip = Constants.OFFLINE_RESOURCE_LIST_SKIP;
        int limit = Constants.MEMBER_ASSESSMENT_HISTORY_PAGE_LIMIT;
        do {
            request.setSkip(skip);
            request.setLimit(limit);
            responseList = fhirServiceApiInterface.getMemberAssessmentHistory(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
            if (responseList == null || responseList.isEmpty()) {
                break;
            }
            for (AssessmentHistoryItemDTO item : responseList) {
                if (item == null) {
                    continue;
                }
                String key = item.getEncounterId();
                if (key == null || key.isBlank()) {
                    // Rare: malformed entry with no encounterId. Fall back to identity so we
                    // don't drop it, but avoid collisions with real ids.
                    key = "__no_id__" + System.identityHashCode(item);
                }
                itemsByEncounterId.putIfAbsent(key, item);
            }
            // NOTE: do NOT break on size<limit. FHIR _count is a hint and HAPI can return
            // fewer matches than _count on non-last pages, and fhir-mapper may also filter
            // or deduplicate entries before returning. Only the empty-page check above is
            // a correct termination signal.
            skip += limit;
        } while (true);
        List<AssessmentHistoryItemDTO> items = new ArrayList<>(itemsByEncounterId.values());
        recomputeLatestVisitAcrossAllPages(items);
        enrichServiceProviderDetails(items);
        return items;
    }

    /**
     * Overwrites the per-page {@code latestVisit} flag fhir-mapper set with a correct,
     * globally-computed one. fhir-mapper computes it per (memberId, serviceProvided) within a
     * single page only (fresh state per {@code getMemberAssessmentHistory} call); a member+
     * serviceProvided pair whose encounters straddle a page boundary gets flagged latest on more
     * than one page, and the per-encounter-id dedup above does nothing to fix that since both
     * copies have distinct encounterIds. {@code items} is safe to treat as already sorted globally
     * newest-first: each page comes back sorted by the FHIR search's {@code _sort=-date}, and pages
     * are windows of one globally-sorted result advanced in order, so appending page 1's items then
     * page 2's (etc.) in insertion order into {@code itemsByEncounterId} preserves that global order.
     * Confirmed against real prod-scale data: of 983 (memberId, serviceProvided) pairs with 2+
     * encounters, the page-local flag left 611 pairs with more than one encounter flagged latest
     * (and, before a separate fix to fhir-mapper's per-page keying, 156 with none at all) - this
     * closes both failure modes by construction, since each key can only win once here.
     */
    private void recomputeLatestVisitAcrossAllPages(List<AssessmentHistoryItemDTO> items) {
        Set<String> seenMemberServiceKeys = new HashSet<>();
        for (AssessmentHistoryItemDTO item : items) {
            String memberId = item.getHouseholdMemberId();
            String key = memberId + "|" + item.getServiceProvided();
            item.setLatestVisit(StringUtils.isNotBlank(memberId) && seenMemberServiceKeys.add(key));
        }
    }

    private void enrichServiceProviderDetails(List<AssessmentHistoryItemDTO> items) {
        List<String> practitionerIds = items.stream()
                .map(AssessmentHistoryItemDTO::getPractitionerId)
                .filter(id -> Objects.nonNull(id) && !id.isBlank())
                .distinct()
                .toList();
        if (practitionerIds.isEmpty()) {
            return;
        }
        ResponseEntity<List<UserFhirSummaryDTO>> response = userServiceApiInterface.getUsersByFhirIds(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), practitionerIds);
        if (Objects.isNull(response)) {
            return;
        }
        List<UserFhirSummaryDTO> users = response.getBody();
        if (Objects.isNull(users) || users.isEmpty()) {
            return;
        }
        Map<String, UserFhirSummaryDTO> usersByFhirId = users.stream()
                .filter(user -> Objects.nonNull(user.getFhirId()))
                .collect(Collectors.toMap(UserFhirSummaryDTO::getFhirId, user -> user, (left, right) -> left));
        for (AssessmentHistoryItemDTO item : items) {
            UserFhirSummaryDTO user = usersByFhirId.get(item.getPractitionerId());
            if (Objects.nonNull(user)) {
                item.setServiceProvidedByName(buildServiceProviderName(user));
                item.setServiceProvidedByRole(user.getRoleName());
            }
        }
    }

    private String buildServiceProviderName(UserFhirSummaryDTO user) {
        return Stream.of(user.getFirstName(), user.getLastName())
                .filter(name -> Objects.nonNull(name) && !name.isBlank())
                .collect(Collectors.joining(" "));
    }

    @Override
    public MemberDetailsResponseDTO getMemberDetails(RequestDTO request) {
        String memberId = requireMemberId(request);
        HouseholdMemberDTO member = fetchMemberById(memberId);
        MemberDetailsResponseDTO response = new MemberDetailsResponseDTO();
        response.setMember(member);
        response.setFollowUps(followUpService.getFollowUpsByMemberId(memberId));
        response.setPregnancyInfos(fetchPregnancyInfosByMember(memberId));
        RequestDTO historyRequest = new RequestDTO();
        historyRequest.setMemberId(memberId);
        response.setAssessmentHistory(getMemberAssessmentHistory(historyRequest));
        return response;
    }

    private String requireMemberId(RequestDTO request) {
        if (Objects.isNull(request) || Objects.isNull(request.getMemberId()) || request.getMemberId().isBlank()) {
            throw new BadRequestException(3000);
        }
        return request.getMemberId();
    }

    private HouseholdMemberDTO fetchMemberById(String memberId) {
        RequestDTO memberRequest = new RequestDTO();
        memberRequest.setMemberId(memberId);
        HouseholdMemberDTO member = fhirServiceApiInterface.getHouseholdMemberById(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), memberRequest);
        if (Objects.isNull(member)) {
            throw new DataNotFoundException(1007);
        }
        return member;
    }

    private List<PregnancyInfo> fetchPregnancyInfosByMember(String memberId) {
        RequestDTO pregnancyRequest = new RequestDTO();
        pregnancyRequest.setMemberId(memberId);
        List<PregnancyInfo> pregnancyInfos = fhirServiceApiInterface.getPregnancyInfoByMember(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), pregnancyRequest);
        return Objects.nonNull(pregnancyInfos) ? pregnancyInfos : List.of();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, Object> getPatientStatus(RequestDTO request) {
        return patientStatusService.getPatientStatus(request);
    }

    /**
     * Creates referral follow-up activities if the patient was referred.
     *
     * @param referralDetailsDTO - Referral details object containing category, member ID, etc.
     */
    private void createReferralFollowUp(ReferralDetailsDTO referralDetailsDTO) {
        if (referralDetailsDTO.isReferred()) {
            String category = referralDetailsDTO.getCategory();

            switch (category) {
                case Constants.ICCM -> handleICCMReferral(referralDetailsDTO);
                case Constants.RMNCH -> handleRMNCHReferral(referralDetailsDTO);
                case Constants.TB -> handleTBReferral(referralDetailsDTO);
                case Constants.FAMILY_PLANNING -> handleFamilyPlanningReferral(referralDetailsDTO);
                default -> {
                    // No special handling needed for other categories
                }
            }

            // Common logic for all referred categories
            createFollowUp(referralDetailsDTO);
            patientStatusService.savePatientStatus(referralDetailsDTO);
        }
    }

    /**
     * Handles referral follow-up logic for ICCM category.
     */
    private void handleICCMReferral(ReferralDetailsDTO dto) {
        // Close referred appointments
        closeFollowUps(dto, List.of(Constants.RMNCH, Constants.ICCM, Constants.CHILDHOOD_VISIT), List.of(AppointmentType.REFERRED));
        patientStatusService.closePatientStatus(dto.getMemberId(), null,
                List.of(Constants.RMNCH, Constants.ICCM, Constants.CHILDHOOD_VISIT),
                List.of(Constants.REFERRED), null, null);

        // Close medical review appointments
        closeFollowUps(dto, List.of(Constants.ICCM, Constants.CHILDHOOD_VISIT), List.of(AppointmentType.MEDICAL_REVIEW));
        patientStatusService.closePatientStatus(dto.getMemberId(), null,
                List.of(Constants.ICCM, Constants.CHILDHOOD_VISIT),
                List.of(Constants.ON_TREATMENT), null, null);
    }

    /**
     * Handles referral follow-up logic for RMNCH category.
     */
    private void handleRMNCHReferral(ReferralDetailsDTO dto) {
        // Close referred appointments
        closeFollowUps(dto, List.of(Constants.RMNCH, Constants.ICCM, Constants.CHILDHOOD_VISIT), List.of(AppointmentType.REFERRED));
        patientStatusService.closePatientStatus(dto.getMemberId(), null,
                List.of(Constants.RMNCH, Constants.ICCM, Constants.CHILDHOOD_VISIT),
                List.of(Constants.REFERRED), null, null);

        // Close medical review appointments
        closeFollowUps(dto, List.of(Constants.RMNCH, Constants.ICCM, Constants.CHILDHOOD_VISIT), List.of(AppointmentType.MEDICAL_REVIEW));
        patientStatusService.closePatientStatus(dto.getMemberId(), null,
                List.of(Constants.RMNCH, Constants.ICCM, Constants.CHILDHOOD_VISIT),
                List.of(Constants.ON_TREATMENT), null, null);
    }

    /**
     * Handles referral follow-up logic for TB category.
     */
    private void handleTBReferral(ReferralDetailsDTO dto) {
        closeFollowUps(dto, List.of(Constants.TB), List.of(AppointmentType.MEDICAL_REVIEW, AppointmentType.REFERRED));
        patientStatusService.closePatientStatus(dto.getMemberId(), null,
                List.of(Constants.TB), List.of(Constants.ON_TREATMENT, Constants.REFERRED), null, null);
    }

    /**
     * Handles referral follow-up logic for Family Planning category.
     */
    private void handleFamilyPlanningReferral(ReferralDetailsDTO dto) {
        closeFollowUps(dto, List.of(Constants.FAMILY_PLANNING), List.of(AppointmentType.MEDICAL_REVIEW, AppointmentType.REFERRED));
        patientStatusService.closePatientStatus(dto.getMemberId(), null,
                List.of(Constants.FAMILY_PLANNING), List.of(Constants.REFERRED), null, null);
    }

    /**
     * Close followups
     *
     * @param referralDetailsDTO  - referralDetailsDTO object
     * @param referralTicketTypes - referral ticket types
     * @param appointmentTypes    - appointment types
     */
    private void closeFollowUps(ReferralDetailsDTO referralDetailsDTO, List<String> referralTicketTypes,
                                List<AppointmentType> appointmentTypes) {
        List<CallRegister> callRegisters = callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(
                referralDetailsDTO.getMemberId(), referralTicketTypes, appointmentTypes, Boolean.FALSE);
        callRegisters.forEach(callRegister -> {
            callRegister.setIsCompleted(Boolean.TRUE);
            callRegister.setLastInteractionMode(InteractionMode.MEDICAL_REVIEW);
        });
        callRegisterRepository.saveAll(callRegisters);
    }

    /**
     * Close followups with last interaction mode
     *
     * @param referralDetailsDTO  - referralDetailsDTO object
     * @param referralTicketTypes - referral ticket types
     * @param appointmentTypes    - appointment types
     * @param interactionMode     - InteractionMode
     */
    private void closeFollowUps(ReferralDetailsDTO referralDetailsDTO, List<String> referralTicketTypes,
                                List<AppointmentType> appointmentTypes, InteractionMode interactionMode) {
        List<CallRegister> callRegisters = callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(
                referralDetailsDTO.getMemberId(), referralTicketTypes, appointmentTypes, Boolean.FALSE);
        callRegisters.forEach(callRegister -> {
            callRegister.setIsCompleted(Boolean.TRUE);
            callRegister.setLastInteractionMode(interactionMode);
        });
        callRegisterRepository.saveAll(callRegisters);
    }

    /**
     * Create followup
     *
     * @param referralDetailsDTO - Referral details object
     */
    private void createFollowUp(ReferralDetailsDTO referralDetailsDTO) {
        FollowUpDTO followUpDTO = constructReferralFollowUpDetails(referralDetailsDTO);
        followUpService.createFollowUp(followUpDTO);
    }

    /**
     * Construct Referral followup details
     *
     * @param referralDetailsDTO - Referral details object
     * @return FollowUpDTO
     */
    private FollowUpDTO constructReferralFollowUpDetails(ReferralDetailsDTO referralDetailsDTO) {
        FollowUpDTO followUpDTO = new FollowUpDTO();
        followUpDTO.setPatientId(referralDetailsDTO.getPatientId());
        followUpDTO.setEncounterType(referralDetailsDTO.getCategory());
        followUpDTO.setReason(referralDetailsDTO.getReferredReason());
        followUpDTO.setReferredSiteId(referralDetailsDTO.getReferredSiteId());
        followUpDTO.setEncounterName(referralDetailsDTO.getAssessmentName());
        followUpDTO.setPatientStatus(Constants.REFERRED);
        followUpDTO.setHouseholdId(referralDetailsDTO.getHouseholdId());
        followUpDTO.setEncounterDate(referralDetailsDTO.getProvenance().getModifiedDate());
        followUpDTO.setMemberId(referralDetailsDTO.getMemberId());
        followUpDTO.setType(AppointmentType.REFERRED);
        followUpDTO.setEncounterId(referralDetailsDTO.getEncounterId());
        followUpDTO.setVillageId(referralDetailsDTO.getVillageId());
        followUpDTO.setFirstInteractionMode(InteractionMode.MEDICAL_REVIEW);
        followUpDTO.setProvenance(referralDetailsDTO.getProvenance());
        return followUpDTO;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, Object> searchPatients(PatientRequestDTO requestDTO) {
        if (Objects.nonNull(requestDTO.getType())) {
            if ((Constants.ASSESSMENT.equalsIgnoreCase(requestDTO.getType())
                    || Constants.MY_PATIENTS.equalsIgnoreCase(requestDTO.getType())
                    || Constants.INVESTIGATION.equalsIgnoreCase(requestDTO.getType())
                    || Constants.DISPENSE.equalsIgnoreCase(requestDTO.getType())
                    || Constants.NUTRITION_LIFESTYLE.equalsIgnoreCase(requestDTO.getType()))
                    && Objects.nonNull(requestDTO.getTenantId())) {
                List<HealthFacilityDTO> healthFacilities = adminServiceApiInterface.getAllHealthFacilitiesByTenantId(
                        CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO.getTenantId());
                requestDTO.setSiteId(healthFacilities.stream().map(HealthFacilityDTO::getFhirId).collect(
                        Collectors.joining(Constants.COMMA)));
            }
        }
        return fhirServiceApiInterface.searchPatients(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Boolean validateQRCode(String qrCode) {
        if (Objects.isNull(qrCode) || qrCode.trim().isEmpty()) {
            throw new DataNotAcceptableException(2006);
        }
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setIdentityType(Constants.PATIENT_QR_CODE_SYSTEM_URL);
        requestDTO.setIdentityValue(qrCode);
        return Boolean.TRUE.equals(fhirServiceApiInterface.validateIdentifier(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PatientDetailsDTO validateDuplicateNudge(BioDataDTO bioData, String memberId) {
        if (Objects.isNull(bioData)) {
            return null;
        }
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setBioData(bioData);
        requestDTO.setId(memberId);
        return fhirServiceApiInterface.validateDuplicateNudge(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    public PatientDetailsDTO searchPatientDetails(PatientDTO patientDTO) {
        PatientDetailsDTO patientDetailsDTO = fhirServiceApiInterface.searchPatientDetails(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), patientDTO);
        if (Objects.nonNull(patientDetailsDTO)) {
            patientDetailsDTO.setUnselectedDiagnosis(buildUnselectedDiagnosis(patientDetailsDTO));
            patientDetailsDTO.setConfirmDiagnosis(null);
        }
        return patientDetailsDTO;
    }

    /**
     * <p>
     * Builds the {@code unselectedDiagnosis} list per product spec: Hypertension
     * ({@code Pre-Hypertension}, {@code Hypertension}) and Diabetes ({@code Diabetes
     * Mellitus Type 1/2}, {@code Gestational Diabetes(GDM)}) are each treated as one
     * mutually-exclusive group. Confirming any diagnosis in a group excludes every
     * option in that group from the list; unconfirmed groups contribute all their
     * options. {@code None} is always offered last. The diagnosis master and its
     * culture values live in spice-service (the FHIR layer has neither), so the
     * enrichment is done here after the fhir-mapper call returns the base details.
     * </p>
     *
     * @param patientDetailsDTO patient details returned by the FHIR layer
     * @return list of selectable (not-yet-confirmed) diagnoses for the dropdown
     */
    private List<UnselectedDiagnosisDTO> buildUnselectedDiagnosis(PatientDetailsDTO patientDetailsDTO) {
        Set<String> confirmed = collectConfirmedDiagnosisNames(patientDetailsDTO);
        List<MetaDataDTO> diagnosisMaster = getDiagnosisMasterList();
        Map<String, String> cultureByName = new HashMap<>();
        for (MetaDataDTO diagnosis : diagnosisMaster) {
            if (Objects.nonNull(diagnosis.getName())) {
                cultureByName.put(diagnosis.getName(), diagnosis.getDisplayValue());
            }
        }

        List<UnselectedDiagnosisDTO> unselectedDiagnosis = new ArrayList<>();
        for (String type : List.of(Constants.HYPERTENSION, Constants.DIABETES)) {
            List<MetaDataDTO> group = diagnosisMaster.stream()
                    .filter(diagnosis -> type.equalsIgnoreCase(diagnosis.getType()))
                    .toList();
            if (!isDiagnosisGroupConfirmed(type, group, confirmed)) {
                group.forEach(diagnosis -> unselectedDiagnosis.add(toUnselectedDiagnosis(diagnosis.getName(), cultureByName)));
            }
        }
        unselectedDiagnosis.add(toUnselectedDiagnosis(Constants.NONE, cultureByName));
        return unselectedDiagnosis;
    }

    /**
     * Fetches the full diagnosis master list (name/type/value per option) cached
     * behind {@link Constants#META_DIAGNOSIS}.
     *
     * @return diagnosis master entries, or an empty list if unavailable
     */
    private List<MetaDataDTO> getDiagnosisMasterList() {
        StaticMetaDataResponseDTO metaData = staticDataService.getMetadata(List.of(Constants.META_DIAGNOSIS));
        return (Objects.nonNull(metaData) && Objects.nonNull(metaData.getDiagnosis()))
                ? metaData.getDiagnosis() : List.of();
    }

    /**
     * A diagnosis group ({@code Hypertension}/{@code Diabetes}) is confirmed when
     * either the legacy coarse group label itself was confirmed (self-reported
     * patient-status flow), or any individual option in the group matches a
     * confirmed diagnosis by name or by its master {@code value} (e.g. "dmType2",
     * "prehypertension" - the raw category values written by confirm-diagnosis/update).
     *
     * @param type      group label ({@code Constants.HYPERTENSION} or {@code Constants.DIABETES})
     * @param group     diagnosis master entries belonging to this group
     * @param confirmed confirmed diagnosis labels/values
     * @return {@code true} when the group is already confirmed
     */
    private boolean isDiagnosisGroupConfirmed(String type, List<MetaDataDTO> group, Set<String> confirmed) {
        if (confirmed.stream().anyMatch(type::equalsIgnoreCase)) {
            return true;
        }
        return group.stream().anyMatch(diagnosis -> confirmed.stream().anyMatch(value ->
                value.equalsIgnoreCase(diagnosis.getName())
                        || (Objects.nonNull(diagnosis.getValue()) && value.equalsIgnoreCase(String.valueOf(diagnosis.getValue())))));
    }

    /**
     * Collects the patient's confirmed diagnosis labels from both representations
     * the FHIR layer may populate: the flat {@code patientConfirmDiagnosis} list and
     * the structured {@code confirmDiagnosis.diagnosis} maps.
     *
     * @param patientDetailsDTO patient details
     * @return distinct confirmed diagnosis labels
     */
    private Set<String> collectConfirmedDiagnosisNames(PatientDetailsDTO patientDetailsDTO) {
        Set<String> confirmed = new HashSet<>();
        if (Objects.nonNull(patientDetailsDTO.getPatientConfirmDiagnosis())) {
            patientDetailsDTO.getPatientConfirmDiagnosis().stream()
                    .filter(Objects::nonNull)
                    .forEach(confirmed::add);
        }
        ConfirmDiagnosisDTO confirmDiagnosis = patientDetailsDTO.getConfirmDiagnosis();
        if (Objects.nonNull(confirmDiagnosis) && Objects.nonNull(confirmDiagnosis.getDiagnosis())) {
            confirmDiagnosis.getDiagnosis().forEach(diagnosis -> {
                addIfPresent(confirmed, diagnosis.get(Constants.NAME));
                addIfPresent(confirmed, diagnosis.get(Constants.VALUE));
            });
        }
        return confirmed;
    }

    private void addIfPresent(Set<String> values, String value) {
        if (Objects.nonNull(value)) {
            values.add(value);
        }
    }

    private UnselectedDiagnosisDTO toUnselectedDiagnosis(String name, Map<String, String> cultureByName) {
        UnselectedDiagnosisDTO unselectedDiagnosis = new UnselectedDiagnosisDTO();
        unselectedDiagnosis.setName(name);
        String cultureValue = cultureByName.get(name);
        unselectedDiagnosis.setCultureValue(Objects.nonNull(cultureValue) ? cultureValue : name);
        return unselectedDiagnosis;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void deletePatientByPatientId(RequestDTO requestData) {
        Logger.logInfo(("To delete patient details for patient fhir id - ")
                .concat(requestData.getPatientId()));
        if (Objects.isNull(requestData.getPatientId())) {
            throw new BadRequestException(3000);
        }
        fhirServiceApiInterface.deletePatientByPatientId(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                requestData);
        removeFollowUps(requestData);
        removeTransfer(requestData);
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public Boolean updatePregnancyANCRisk(PregnancyDetailsDTO pregnancyDetailsDTO) {
        return fhirServiceApiInterface.updatePregnancyANCRisk(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                pregnancyDetailsDTO);
    }

    /**
     * {@inheritDoc}
     */
    public void updateReferredSite(ScreeningLogRequestDTO requestDTO) {
        fhirServiceApiInterface.updateReferredSite(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                requestDTO);
    }

    @Override
    public Map<String, Object> getPatientWgsData(WgsDataDTO wgsDataDTO) {
        Map<String, Object> responseMap = new HashMap<>();

        if (validateInput(wgsDataDTO)) {
            throw new DataNotAcceptableException(3002);
        }
        List<String> indicators = new ArrayList<>();
        Optional.ofNullable(wgsDataDTO.getHeight()).ifPresent(height -> wgsDataDTO.setHeight(Math.round(height * Constants.TEN) / Constants.DOUBLE_TEN));
        Optional.ofNullable(wgsDataDTO.getAgeInMonths()).ifPresent(age -> indicators.add(Constants.WFA));
        Optional.ofNullable(wgsDataDTO.getHeight()).ifPresent(height -> indicators.add(Constants.WFH));

        indicators.forEach(indicator -> {
            List<WgsData> wgsDataList = wgsDataRepository.findBySexAndGivenAndIndicator(wgsDataDTO.getGender().equals(Constants.MALE)
                    ? Constants.ONE : Constants.TWO, indicator.equals(Constants.WFA) ? wgsDataDTO.getAgeInMonths() : wgsDataDTO.getHeight(), indicator);

            if (wgsDataList.isEmpty()) {
                throw new DataNotFoundException(3003);
            }
            wgsDataList.forEach(wgsData -> calculateZIndex(wgsDataDTO.getWeight(), wgsData, responseMap));
        });
        return responseMap;
    }

    /**
     * Method used to validate the input params for WGS calculation.
     *
     * @param wgsDataDTO - Contains the input params to get WGS data.
     * @return - Returns true if any of the input fields are invalid.
     */
    private boolean validateInput(WgsDataDTO wgsDataDTO) {
        return Objects.isNull(wgsDataDTO.getGender()) || Objects.isNull(wgsDataDTO.getWeight())
                || (Objects.isNull(wgsDataDTO.getHeight()) && Objects.isNull(wgsDataDTO.getAgeInMonths()))
                || isInValidAge(wgsDataDTO.getAgeInMonths()) || isInValidHeight(wgsDataDTO.getHeight());
    }

    /**
     * Validates the age in months to ensure it falls within acceptable bounds.
     *
     * @param ageInMonths - Age in months value to check.
     * @return - Returns true if age is invalid.
     */
    private boolean isInValidAge(Double ageInMonths) {
        return Objects.nonNull(ageInMonths) && (ageInMonths < Constants.ZERO || ageInMonths > Constants.SIXTY);
    }

    /**
     * Validates the height to ensure it falls within acceptable bounds.
     *
     * @param height - height The height value to check.
     * @return - Returns true if height is invalid.
     */
    private boolean isInValidHeight(Double height) {
        return Objects.nonNull(height) && (height < Constants.FORTY_FIVE || height > Constants.ONE_HUNDRED_TWENTY);
    }

    /**
     * Method calculates the Z-index based on the provided weight and WGS data, adjusting it if necessary.
     *
     * @param weight      - Weight of the patient.
     * @param wgsData     - WGS data containing parameters m, l, and s.
     * @param responseMap - A map to store the calculated Z-index with the corresponding indicator.
     */
    private void calculateZIndex(double weight, WgsData wgsData, Map<String, Object> responseMap) {
        double m = wgsData.getM();
        double l = wgsData.getL();
        double s = wgsData.getS();

        double z = (Math.pow((weight / m), l) - Constants.ONE) / (l * s);

        double sd3pos = m * Math.pow((Constants.ONE + l * s * Constants.THREE), (Constants.ONE / l));
        double sd2pos = m * Math.pow((Constants.ONE + l * s * Constants.TWO), (Constants.ONE / l));
        double sd23pos = sd3pos - sd2pos;

        double sd3neg = m * Math.pow((Constants.ONE + l * s * Constants.NEGATIVE_THREE), (Constants.ONE / l));
        double sd2neg = m * Math.pow((Constants.ONE + l * s * Constants.NEGATIVE_TWO), (Constants.ONE / l));
        double sd23neg = sd2neg - sd3neg;

        double zAdjusted = z;

        // Adjust z-score if it exceeds bounds
        if (z > 3) {
            zAdjusted = Constants.THREE + ((weight - sd3pos) / sd23pos);
        } else if (z < Constants.NEGATIVE_THREE) {
            zAdjusted = Constants.NEGATIVE_THREE + ((weight - sd3neg) / sd23neg);
        }
        responseMap.put(wgsData.getIndicator(), Math.round(zAdjusted * Constants.ONE_HUNDRED) / Constants.ONE_HUNDRED_IN_DOUBLE);
    }

    /**
     * This function removes the call registers associated with the patient.
     *
     * @param requestDTO the request containing the member id.
     */
    private void removeFollowUps(RequestDTO requestDTO) {
        if (Objects.isNull(requestDTO.getMemberId())) {
            throw new BadRequestException(3000);
        }
        List<CallRegister> callRegisters = callRegisterRepository.findByMemberIdAndIsDeletedFalse(
                requestDTO.getMemberId());
        callRegisters.forEach(callRegister -> {
            callRegister.setIsCompleted(Boolean.TRUE);
            callRegister.setDeleted(Boolean.TRUE);
            callRegister.setActive(Boolean.FALSE);
        });
        callRegisterRepository.saveAll(callRegisters);
    }

    /**
     * This function removes the transfer.
     *
     * @param requestDTO the request containing the patient id.
     */
    private void removeTransfer(RequestDTO requestDTO) {
        List<PatientTransfer> patientTransfers = patientTransferRepository.findByPatientFhirId(requestDTO.getPatientId());
        patientTransfers.forEach(callRegister -> {
            callRegister.setDeleted(Boolean.TRUE);
            callRegister.setActive(Boolean.FALSE);
        });
        patientTransferRepository.saveAll(patientTransfers);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<PatientDetailsDTO> getPatientDetailsByVillageIds(RequestDTO request) {
        List<PatientDetailsDTO> patientDetails = new ArrayList<>();
        if (Objects.isNull(request.getVillageIds()) || request.getVillageIds().isEmpty()) {
            return patientDetails;
        }
        List<PatientDetailsDTO> tempPatientDetails;
        request.setVillageId(String.join(Constants.COMMA, request.getVillageIds()));
        int skip = Constants.OFFLINE_RESOURCE_LIST_SKIP;
        int limit = Constants.OFFLINE_RESOURCE_LIST_LIMIT;
        do {
            request.setSkip(skip);
            request.setLimit(limit);
            tempPatientDetails = fhirServiceApiInterface.listPatientDetails(CommonUtil.getAuthToken(),
                    CommonUtil.getClient(), request);
            if (tempPatientDetails == null || tempPatientDetails.isEmpty()) {
                break;
            }
            patientDetails.addAll(tempPatientDetails);
            // NOTE: do NOT break on size<limit. FHIR _count is a hint and fhir-mapper
            // may filter entries before returning, so a partial page mid-stream is legal.
            // Only the empty-page check above is a correct termination signal.
            skip += limit;
        } while (true);
        return patientDetails;
    }

    @Override
    public void updatePatientDeceased(HouseholdMemberDTO householdMemberDTO) {
        fhirServiceApiInterface.updatePatientDeceased(CommonUtil.getAuthToken(), CommonUtil.getClient(), householdMemberDTO);
        ReferralDetailsDTO referralDetailsDTO = new ReferralDetailsDTO();
        referralDetailsDTO.setMemberId(householdMemberDTO.getId());
        // Close every open call register for the member (Tele Support MEDICAL_REVIEW rows often have
        // null encounterType and would be missed by the encounter-type filter below).
        List<CallRegister> openCallRegisters = callRegisterRepository
                .findByMemberIdAndIsCompletedAndIsDeletedFalse(householdMemberDTO.getId(), Boolean.FALSE);
        openCallRegisters.forEach(callRegister -> {
            callRegister.setIsCompleted(Boolean.TRUE);
            callRegister.setLastInteractionMode(InteractionMode.MEMBER_DECEASED);
        });
        callRegisterRepository.saveAll(openCallRegisters);
        closeFollowUps(referralDetailsDTO, List.of(Constants.RMNCH, Constants.ICCM, Constants.CHILDHOOD_VISIT, Constants.TB),
                List.of(AppointmentType.HH_VISIT, AppointmentType.REFERRED, AppointmentType.MEDICAL_REVIEW), InteractionMode.MEMBER_DECEASED);
        patientStatusService.closePatientStatus(referralDetailsDTO.getMemberId(), null,
                List.of(Constants.ICCM, Constants.RMNCH, Constants.CHILDHOOD_VISIT, Constants.TB),
                List.of(Constants.REFERRED, Constants.ON_TREATMENT), null, null);
    }

    /**
     * {@inheritDoc}
     */
    public List<TreatmentDetailsDTO> getTreatmentDetails(RequestDTO request) {
        List<TreatmentDetailsDTO> treatmentDetails = new ArrayList<>();
        List<TreatmentDetailsDTO> treatmentDetailsResponse;
        int skip = Constants.OFFLINE_RESOURCE_LIST_SKIP;
        int limit = Constants.OFFLINE_RESOURCE_LIST_LIMIT;
        do {
            request.setSkip(skip);
            request.setLimit(limit);
            treatmentDetailsResponse = fhirServiceApiInterface.getTreatmentDetails(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
            if (treatmentDetailsResponse == null || treatmentDetailsResponse.isEmpty()) {
                break;
            }
            treatmentDetails.addAll(treatmentDetailsResponse);
            // NOTE: do NOT break on size<limit. FHIR _count is a hint and fhir-mapper
            // may filter entries (e.g., TB confirmation gating) before returning, so a
            // partial page mid-stream is legal. Only the empty-page check above is a
            // correct termination signal.
            skip += limit;
        } while (true);
        return treatmentDetails;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PatientDTO getPatientById(RequestDTO request) {
        return fhirServiceApiInterface.getPatientById(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
    }

    /**
     * {@inheritDoc}
     */
    public void createContactTracingFollowup(GeneralMedicalReviewSummaryDTO summaryDTO) {
        if (!Objects.isNull(summaryDTO.getHouseholdId())) {
            RequestDTO requestDTO = new RequestDTO();
            requestDTO.setId(summaryDTO.getHouseholdId());
            List<PatientDTO> patientDTOS = fhirServiceApiInterface.getMembersByHouserHoldId(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
            List<FollowUpDTO> contactTracingFollowUps = new ArrayList<>();
            if (!patientDTOS.isEmpty()) {
                List<String> unCompletedContactTracingFollowUpMemberIds = getContactTracingFollowUpMembers(summaryDTO.getHouseholdId());
                for (PatientDTO patientDTO : patientDTOS) {
                    if (!summaryDTO.getMemberId().equals(patientDTO.getMemberId()) && !unCompletedContactTracingFollowUpMemberIds.contains(patientDTO.getMemberId())
                            && !Constants.YES.equals(patientDTO.getTbConfirmationStatus())) {
                        contactTracingFollowUps.add(constructFollowUpDetails(summaryDTO, Constants.CONTACT_TRACING, Constants.CONTACT_TRACING, Constants.REASON_CONTACT_TRACING,
                                    patientDTO.getMemberId(), patientDTO.getPatientId()));
                    }
                }
            }
            followUpService.createFollowUps(contactTracingFollowUps);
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

    
    /**
     * This method used to  get a Contact tracing follow-up members.
     * 
     * @param houseHoldId Househole id
     * @return List<String> A list of member ids
     */
    private List<String> getContactTracingFollowUpMembers(String houseHoldId) {
        List<CallRegister> callRegisters = callRegisterRepository.findByHouseholdIdAndEncounterTypeAndTypeAndIsCompletedAndIsDeleted(houseHoldId, 
                Constants.CONTACT_TRACING, AppointmentType.HH_VISIT, false, false);
        List<String> contactTracingFollowUpMemberIds = new ArrayList<>();
        for (CallRegister callRegister : callRegisters) {
            contactTracingFollowUpMemberIds.add(callRegister.getMemberId());
        }
        return contactTracingFollowUpMemberIds;
    }

    /**
     * {@inheritDoc}
     */
    public void createContactTracingFollowUpForChild(HouseholdMemberDTO householdMemberDTO) {
        if (Boolean.TRUE.equals(householdMemberDTO.getHasTbContactTracing())) {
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

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ReferralTicketDTO> getReferralTickets(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getReferralTickets(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    public PregnancyDetailsDTO createPregnancyDetails(PregnancyDetailsDTO pregnancyDetailsDTO) {
        Logger.logInfo(("To create pregnancy details for patient related person fhir id - ")
                .concat(pregnancyDetailsDTO.getMemberReference()));
        if (Objects.isNull(pregnancyDetailsDTO.getMemberReference())) {
            throw new BadRequestException(3000);
        }
        pregnancyDetailsDTO.setType(Constants.PREGNANCY);
        pregnancyDetailsDTO = fhirServiceApiInterface.createPregnancyDetails(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), pregnancyDetailsDTO);
        return pregnancyDetailsDTO;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PregnancyDetailsDTO getPregnancyDetails(RequestDTO requestData) {
        Logger.logInfo("To create pregnancy details for patient related person fhir id - "
                .concat(requestData.getId()));
        if (Objects.isNull(requestData.getId())) {
            throw new BadRequestException(3000);
        }
        return fhirServiceApiInterface.getPregnancyDetails(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                requestData);
    }
}

