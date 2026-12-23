package com.mdtlabs.coreplatform.spiceservice.patient.service;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.MetaDataDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserFhirSummaryDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.PatientTransfer;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.WgsData;
import com.mdtlabs.coreplatform.spiceservice.common.dto.*;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegisterDetail;
import com.mdtlabs.coreplatform.spiceservice.patient.repository.WgsDataRepository;
import com.mdtlabs.coreplatform.spiceservice.patienttransfer.repository.PatientTransferRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.ResponseEntity;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.CallStatus;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.InteractionMode;
import org.springframework.test.util.ReflectionTestUtils;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.util.DateUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.TeleSupportFacilityFilter;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import com.mdtlabs.coreplatform.commonservice.common.contexts.SelectedAppTypeContextHolder;
import com.mdtlabs.coreplatform.spiceservice.patient.service.impl.PatientServiceImpl;

/**
 * <p>
 * HouseholdServiceTest class used to test all possible positive
 * and negative cases for all methods and conditions used in HouseholdService class.
 * </p>
 *
 * @author Tamilarasi Shanmugasundaram created on july 03 2024
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PatientServiceTest {

    @InjectMocks
    PatientServiceImpl patientService;

    @Mock
    private FhirServiceApiInterface fhirServiceApiInterface;

    @Mock
    private AdminServiceApiInterface adminServiceApiInterface;

    @Mock
    private CommunityChiefdomVillageResolver communityChiefdomVillageResolver;

    @Mock
    private FollowUpService followUpService;

    @Mock
    private CallRegisterRepository callRegisterRepository;

    @Mock
    private com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterDetailRepository callRegisterDetailRepository;

    @Mock
    private WgsDataRepository wgsDataRepository;

    @Mock
    private PatientTransferRepository patientTransferRepository;

    @Mock
    private PatientStatusService patientStatusService;

    @Mock
    private UserServiceApiInterface userServiceApiInterface;

    @Mock
    private com.mdtlabs.coreplatform.spiceservice.staticdata.service.StaticDataService staticDataService;

    @Test
    void searchPatient() {
        //given
        TestDataProvider.init();
        PatientRequestDTO patientRequestDTO = new PatientRequestDTO();
        patientRequestDTO.setAppType(Constants.NON_COMMUNITY);
        patientRequestDTO.setTenantId(TestConstants.ONE);
        HealthFacility healthFacility = TestDataProvider.getHealthFacility();
        healthFacility.getChiefdom().setId(TestConstants.ONE);
        Long chiefdomId = healthFacility.getChiefdom().getId();

        //when
        TestDataProvider.getStaticMock();
        when(adminServiceApiInterface.getHealthFacilitiy(CommonUtil.getAuthToken(), CommonUtil.getTenantId(), TestConstants.ONE)).thenReturn(healthFacility);
        when(adminServiceApiInterface.getVillageByDistrict(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                Map.of(Constants.CHIEFDOM_ID, chiefdomId))).thenReturn(List.of(TestDataProvider.getVillage()));
        when(fhirServiceApiInterface.searchPatient(CommonUtil.getAuthToken(), CommonUtil.getClient(), patientRequestDTO)).thenReturn(new HashMap<String, Object>());

        //then
        Map<String, Object> response = patientService.searchPatient(patientRequestDTO);
        Assertions.assertNotNull(response);
        when(adminServiceApiInterface.getHealthFacilitiy(CommonUtil.getAuthToken(), CommonUtil.getTenantId(), TestConstants.ONE)).thenReturn(null);
        Assertions.assertThrows(SpiceValidation.class, () -> patientService.searchPatient(patientRequestDTO));
        TestDataProvider.cleanUp();
    }

    @Test
    void searchPatientForCommunityUsesFacilityVillages() {
        TestDataProvider.init();
        PatientRequestDTO patientRequestDTO = new PatientRequestDTO();
        patientRequestDTO.setAppType(Constants.COMMUNITY);
        patientRequestDTO.setTenantId(TestConstants.ONE);  // required now
    
        TestDataProvider.getStaticMock();
        when(adminServiceApiInterface.getFacilityVillagesByTenantId(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), TestConstants.ONE))
                .thenReturn(List.of(TestDataProvider.getVillage().getId()));
        when(fhirServiceApiInterface.searchPatient(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), patientRequestDTO))
                .thenReturn(new HashMap<>());
    
        Map<String, Object> response = patientService.searchPatient(patientRequestDTO);
    
        Assertions.assertNotNull(response);
        Assertions.assertEquals(List.of(TestDataProvider.getVillage().getId()), patientRequestDTO.getVillageIds());
        verify(userServiceApiInterface, never()).getUserVillages(anyString(), anyString(), any());
        verify(adminServiceApiInterface, never()).getVillageByDistrict(anyString(), anyString(), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void searchPatientForProgramOrganizerUsesLinkedVillages() {
        TestDataProvider.init();
        PatientRequestDTO patientRequestDTO = new PatientRequestDTO();
        patientRequestDTO.setAppType(Constants.COMMUNITY);
        patientRequestDTO.setTenantId(TestConstants.ONE);

        TestDataProvider.getStaticMock(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_PROGRAM_ORGANIZER);
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO userResponse =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO();
        userResponse.setVillages(List.of(TestDataProvider.getVillage()));
        when(userServiceApiInterface.getUserVillages(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), TestConstants.ONE))
                .thenReturn(ResponseEntity.ok(userResponse));
        when(fhirServiceApiInterface.searchPatient(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), patientRequestDTO))
                .thenReturn(new HashMap<>());

        Map<String, Object> response = patientService.searchPatient(patientRequestDTO);

        Assertions.assertNotNull(response);
        Assertions.assertEquals(List.of(TestDataProvider.getVillage().getId()), patientRequestDTO.getVillageIds());
        verify(adminServiceApiInterface, never()).getFacilityVillagesByTenantId(anyString(), anyString(), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void searchPatientForProgramOrganizerWithNoLinkedVillagesFailsClosed() {
        TestDataProvider.init();
        PatientRequestDTO patientRequestDTO = new PatientRequestDTO();
        patientRequestDTO.setAppType(Constants.COMMUNITY);
        patientRequestDTO.setTenantId(TestConstants.ONE);

        TestDataProvider.getStaticMock(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_PROGRAM_ORGANIZER);
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO userResponse =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO();
        userResponse.setVillages(Collections.emptyList());
        when(userServiceApiInterface.getUserVillages(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), TestConstants.ONE))
                .thenReturn(ResponseEntity.ok(userResponse));

        Assertions.assertThrows(SpiceValidation.class, () -> patientService.searchPatient(patientRequestDTO));
        verify(fhirServiceApiInterface, never()).searchPatient(anyString(), anyString(), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void searchPatientForFieldOrganizerWithNullVillagesFailsClosed() {
        TestDataProvider.init();
        PatientRequestDTO patientRequestDTO = new PatientRequestDTO();
        patientRequestDTO.setAppType(Constants.COMMUNITY);
        patientRequestDTO.setTenantId(TestConstants.ONE);

        TestDataProvider.getStaticMock(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_FIELD_ORGANIZER);
        when(userServiceApiInterface.getUserVillages(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), TestConstants.ONE))
                .thenReturn(ResponseEntity.ok(null));

        Assertions.assertThrows(SpiceValidation.class, () -> patientService.searchPatient(patientRequestDTO));
        verify(fhirServiceApiInterface, never()).searchPatient(anyString(), anyString(), any());
        TestDataProvider.cleanUp();
    }

    // ---- UHIS-3524: Nurse My Patient search across upazilas of the same district ----

    private static final long OWN_UPAZILA_ID = 1L;
    private static final long OTHER_UPAZILA_ID = 2L;
    private static final long DISTRICT_ID = 10L;
    private static final long OWN_UNION_ID = 100L;
    private static final long OTHER_UNION_ID = 200L;

    /** Snapshot of the fields sent to fhir-mapper on one call (the request object is reused across calls). */
    private record FhirSearchCall(List<Long> villageIds, String status, PatientFilterRequestDTO patientFilter,
            PatientFilterDTO filter) {
    }

    private void mockNurseContext() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_NURSE);
        HealthFacility healthFacility = TestDataProvider.getHealthFacility();
        healthFacility.getChiefdom().setId(OWN_UPAZILA_ID);
        healthFacility.getChiefdom().setDistrictId(DISTRICT_ID);
        healthFacility.getChiefdom().setCountryId(TestConstants.ONE);
        when(adminServiceApiInterface.getHealthFacilitiy(any(), any(), eq(TestConstants.ONE))).thenReturn(healthFacility);
        when(adminServiceApiInterface.getVillageByDistrict(any(), any(), eq(Map.of(Constants.CHIEFDOM_ID, OWN_UPAZILA_ID))))
                .thenReturn(List.of(union(OWN_UNION_ID, OWN_UPAZILA_ID)));
        when(adminServiceApiInterface.getVillageByDistrict(any(), any(), eq(Map.of(Constants.CHIEFDOM_ID, OTHER_UPAZILA_ID))))
                .thenReturn(List.of(union(OTHER_UNION_ID, OTHER_UPAZILA_ID)));
        when(adminServiceApiInterface.getVillageByDistrict(any(), any(), eq(Map.of(Constants.DISTRICT_ID, DISTRICT_ID))))
                .thenReturn(List.of(union(OWN_UNION_ID, OWN_UPAZILA_ID), union(OTHER_UNION_ID, OTHER_UPAZILA_ID)));
        when(adminServiceApiInterface.getChiefdomsByIds(any(), any(), eq(TestConstants.ONE), eq(List.of(OTHER_UPAZILA_ID))))
                .thenReturn(List.of(chiefdomDTO(OTHER_UPAZILA_ID, DISTRICT_ID)));
    }

    private static VillageDTO union(long id, long chiefdomId) {
        VillageDTO village = new VillageDTO();
        village.setId(id);
        village.setChiefdomId(chiefdomId);
        village.setDistrictId(DISTRICT_ID);
        return village;
    }

    private static HealthFacilityDTO.ChiefdomDTO chiefdomDTO(long id, long districtId) {
        HealthFacilityDTO.ChiefdomDTO chiefdom = new HealthFacilityDTO.ChiefdomDTO();
        chiefdom.setId(id);
        chiefdom.setDistrictId(districtId);
        return chiefdom;
    }

    private static PatientRequestDTO nurseSearchRequest(Long... upazilaIds) {
        PatientRequestDTO request = new PatientRequestDTO();
        request.setTenantId(TestConstants.ONE);
        request.setSearchText("rahim");
        if (upazilaIds.length > 0) {
            PatientFilterRequestDTO filter = new PatientFilterRequestDTO();
            filter.setUpazilaIds(List.of(upazilaIds));
            request.setPatientFilter(filter);
        }
        return request;
    }

    /** Records every fhir-mapper search call and answers each with the next queued response (or an empty map). */
    private List<FhirSearchCall> recordFhirSearchCalls(List<Map<String, Object>> responses) {
        List<FhirSearchCall> calls = new ArrayList<>();
        when(fhirServiceApiInterface.searchPatient(any(), any(), any())).thenAnswer(invocation -> {
            PatientRequestDTO sent = invocation.getArgument(2);
            PatientFilterRequestDTO filterCopy = null;
            if (Objects.nonNull(sent.getPatientFilter())) {
                filterCopy = new PatientFilterRequestDTO();
                filterCopy.setUpazilaIds(sent.getPatientFilter().getUpazilaIds());
                filterCopy.setVillageId(sent.getPatientFilter().getVillageId());
                filterCopy.setPatientStatus(sent.getPatientFilter().getPatientStatus());
            }
            calls.add(new FhirSearchCall(sent.getVillageIds() == null ? null : new ArrayList<>(sent.getVillageIds()),
                    sent.getStatus(), filterCopy, sent.getFilter()));
            return calls.size() <= responses.size() ? responses.get(calls.size() - 1) : new HashMap<>();
        });
        return calls;
    }

    private static Map<String, Object> searchResponse(String referenceId, int totalCount, Object... patients) {
        Map<String, Object> response = new HashMap<>();
        response.put(Constants.TOTAL_COUNT, totalCount);
        response.put(Constants.PATIENT_LIST, List.of(patients));
        response.put(Constants.REFERENCE_PATIENT_ID, referenceId);
        return response;
    }

    @Test
    void nurseSearchWithoutUpazilaSearchesOwnUpazilaAsBefore() {
        mockNurseContext();
        List<FhirSearchCall> calls = recordFhirSearchCalls(List.of());

        patientService.searchPatient(nurseSearchRequest());

        Assertions.assertEquals(1, calls.size());
        Assertions.assertEquals(List.of(OWN_UNION_ID), calls.getFirst().villageIds());
        Assertions.assertNull(calls.getFirst().status());
        Assertions.assertNull(calls.getFirst().patientFilter());
        verify(adminServiceApiInterface, never()).getChiefdomsByIds(any(), any(), any(), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void nurseSearchOwnUpazilaDropsUpazilaOnlyFilterSoAllMembersAreSearched() {
        mockNurseContext();
        List<FhirSearchCall> calls = recordFhirSearchCalls(List.of());

        patientService.searchPatient(nurseSearchRequest(OWN_UPAZILA_ID));

        Assertions.assertEquals(1, calls.size());
        Assertions.assertEquals(List.of(OWN_UNION_ID), calls.getFirst().villageIds());
        Assertions.assertNull(calls.getFirst().status());
        Assertions.assertNull(calls.getFirst().patientFilter(), "upazila-only filter must not switch fhir-mapper to the Patient-only search");
        TestDataProvider.cleanUp();
    }

    @Test
    void nurseSearchOwnUpazilaKeepsOtherFilterCriteriaWithoutForcingStatus() {
        mockNurseContext();
        List<FhirSearchCall> calls = recordFhirSearchCalls(List.of());
        PatientRequestDTO request = nurseSearchRequest(OWN_UPAZILA_ID);
        request.getPatientFilter().setVillageId(OWN_UNION_ID);

        patientService.searchPatient(request);

        Assertions.assertNotNull(calls.getFirst().patientFilter());
        Assertions.assertNull(calls.getFirst().patientFilter().getUpazilaIds());
        Assertions.assertEquals(OWN_UNION_ID, calls.getFirst().patientFilter().getVillageId());
        Assertions.assertNull(calls.getFirst().patientFilter().getPatientStatus());
        Assertions.assertNull(calls.getFirst().status());
        TestDataProvider.cleanUp();
    }

    @Test
    void nurseSearchOtherUpazilaReturnsEnrolledOnlyEvenWhenNotEnrolledRequested() {
        mockNurseContext();
        List<FhirSearchCall> calls = recordFhirSearchCalls(List.of());
        PatientRequestDTO request = nurseSearchRequest(OTHER_UPAZILA_ID);
        request.setStatus(Constants.NOT_ENROLLED);

        patientService.searchPatient(request);

        Assertions.assertEquals(1, calls.size());
        Assertions.assertEquals(List.of(OTHER_UNION_ID), calls.getFirst().villageIds());
        Assertions.assertEquals(Constants.ENROLLED, calls.getFirst().status());
        Assertions.assertNull(calls.getFirst().patientFilter());
        TestDataProvider.cleanUp();
    }

    @Test
    void nurseSearchOtherUpazilaWithUnionFilterForcesEnrolledOnPatientOnlySearch() {
        mockNurseContext();
        List<FhirSearchCall> calls = recordFhirSearchCalls(List.of());
        PatientRequestDTO request = nurseSearchRequest(OTHER_UPAZILA_ID);
        request.getPatientFilter().setVillageId(OTHER_UNION_ID);
        request.getPatientFilter().setPatientStatus(Constants.NOT_ENROLLED);

        patientService.searchPatient(request);

        Assertions.assertEquals(Constants.ENROLLED, calls.getFirst().status());
        Assertions.assertEquals(Constants.ENROLLED, calls.getFirst().patientFilter().getPatientStatus());
        Assertions.assertEquals(OTHER_UNION_ID, calls.getFirst().patientFilter().getVillageId());
        TestDataProvider.cleanUp();
    }

    @Test
    void nurseSearchOtherUpazilaWithLegacyFilterAddsEnrolledPatientFilter() {
        mockNurseContext();
        List<FhirSearchCall> calls = recordFhirSearchCalls(List.of());
        PatientRequestDTO request = nurseSearchRequest(OTHER_UPAZILA_ID);
        request.setFilter(new PatientFilterDTO());

        patientService.searchPatient(request);

        Assertions.assertNotNull(calls.getFirst().filter());
        Assertions.assertEquals(Constants.ENROLLED, calls.getFirst().patientFilter().getPatientStatus());
        TestDataProvider.cleanUp();
    }

    @Test
    void nurseSearchUpazilaOfAnotherDistrictIsRejected() {
        mockNurseContext();
        when(adminServiceApiInterface.getChiefdomsByIds(any(), any(), eq(TestConstants.ONE), eq(List.of(OTHER_UPAZILA_ID))))
                .thenReturn(List.of(chiefdomDTO(OTHER_UPAZILA_ID, 99L)));

        PatientRequestDTO request = nurseSearchRequest(OTHER_UPAZILA_ID);

        SpiceValidation exception = Assertions.assertThrows(SpiceValidation.class,
                () -> patientService.searchPatient(request));

        Assertions.assertEquals(1016, exception.getCode());
        verify(fhirServiceApiInterface, never()).searchPatient(any(), any(), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void nurseSearchUnknownUpazilaIsRejected() {
        mockNurseContext();
        when(adminServiceApiInterface.getChiefdomsByIds(any(), any(), any(), any())).thenReturn(List.of());

        PatientRequestDTO request = nurseSearchRequest(OTHER_UPAZILA_ID);

        SpiceValidation exception = Assertions.assertThrows(SpiceValidation.class,
                () -> patientService.searchPatient(request));

        Assertions.assertEquals(1016, exception.getCode());
        verify(fhirServiceApiInterface, never()).searchPatient(any(), any(), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void nurseSearchUnionOutsideSelectedUpazilaIsRejected() {
        mockNurseContext();
        PatientRequestDTO request = nurseSearchRequest(OTHER_UPAZILA_ID);
        request.getPatientFilter().setVillageId(OWN_UNION_ID);

        SpiceValidation exception = Assertions.assertThrows(SpiceValidation.class,
                () -> patientService.searchPatient(request));

        Assertions.assertEquals(1017, exception.getCode());
        verify(fhirServiceApiInterface, never()).searchPatient(any(), any(), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void nurseSearchOtherUpazilaWithoutUnionsReturnsEmptyWithoutUnscopedSearch() {
        mockNurseContext();
        when(adminServiceApiInterface.getVillageByDistrict(any(), any(), eq(Map.of(Constants.CHIEFDOM_ID, OTHER_UPAZILA_ID))))
                .thenReturn(List.of());

        Map<String, Object> response = patientService.searchPatient(nurseSearchRequest(OTHER_UPAZILA_ID));

        Assertions.assertEquals(0, response.get(Constants.TOTAL_COUNT));
        Assertions.assertEquals(List.of(), response.get(Constants.PATIENT_LIST));
        verify(fhirServiceApiInterface, never()).searchPatient(any(), any(), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void nurseQrSearchCoversWholeDistrictIgnoringSelectorAndFilters() {
        mockNurseContext();
        List<FhirSearchCall> calls = recordFhirSearchCalls(List.of(
                searchResponse("own-member", 1, "own-patient"),
                searchResponse("other-member", 1, "other-patient")));
        PatientRequestDTO request = new PatientRequestDTO();
        request.setTenantId(TestConstants.ONE);
        request.setSearchQRValue("https://example.com");
        PatientFilterRequestDTO filter = new PatientFilterRequestDTO();
        filter.setUpazilaIds(List.of(OTHER_UPAZILA_ID));
        filter.setVillageId(OTHER_UNION_ID);
        request.setPatientFilter(filter);

        Map<String, Object> response = patientService.searchPatient(request);

        Assertions.assertEquals(2, calls.size());
        Assertions.assertEquals(List.of(OWN_UNION_ID), calls.get(0).villageIds());
        Assertions.assertNull(calls.get(0).status());
        Assertions.assertNull(calls.get(0).patientFilter());
        Assertions.assertEquals(List.of(OTHER_UNION_ID), calls.get(1).villageIds());
        Assertions.assertEquals(Constants.ENROLLED, calls.get(1).status());
        Assertions.assertNull(calls.get(1).patientFilter());
        Assertions.assertEquals(2L, response.get(Constants.TOTAL_COUNT));
        Assertions.assertEquals(List.of("own-patient", "other-patient"), response.get(Constants.PATIENT_LIST));
        Assertions.assertEquals("other-member", response.get(Constants.REFERENCE_PATIENT_ID));
        verify(adminServiceApiInterface, never()).getChiefdomsByIds(any(), any(), any(), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void nurseQrSearchKeepsOwnResultReferenceWhenOtherUpazilasHaveNoMatch() {
        mockNurseContext();
        recordFhirSearchCalls(List.of(searchResponse("own-member", 1, "own-patient"), searchResponse(null, 0)));
        PatientRequestDTO request = new PatientRequestDTO();
        request.setTenantId(TestConstants.ONE);
        request.setSearchQRValue("https://example.com");

        Map<String, Object> response = patientService.searchPatient(request);

        Assertions.assertEquals(1L, response.get(Constants.TOTAL_COUNT));
        Assertions.assertEquals(List.of("own-patient"), response.get(Constants.PATIENT_LIST));
        Assertions.assertEquals("own-member", response.get(Constants.REFERENCE_PATIENT_ID));
        TestDataProvider.cleanUp();
    }

    @Test
    void nurseQrSearchForNotEnrolledSkipsOtherUpazilas() {
        mockNurseContext();
        List<FhirSearchCall> calls = recordFhirSearchCalls(List.of());
        PatientRequestDTO request = new PatientRequestDTO();
        request.setTenantId(TestConstants.ONE);
        request.setSearchQRValue("https://example.com");
        request.setStatus(Constants.NOT_ENROLLED);

        patientService.searchPatient(request);

        Assertions.assertEquals(1, calls.size());
        Assertions.assertEquals(List.of(OWN_UNION_ID), calls.getFirst().villageIds());
        Assertions.assertEquals(Constants.NOT_ENROLLED, calls.getFirst().status());
        TestDataProvider.cleanUp();
    }

    @Test
    void nonNurseNonCommunitySearchIgnoresUpazilaSelection() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        HealthFacility healthFacility = TestDataProvider.getHealthFacility();
        healthFacility.getChiefdom().setId(OWN_UPAZILA_ID);
        healthFacility.getChiefdom().setDistrictId(DISTRICT_ID);
        when(adminServiceApiInterface.getHealthFacilitiy(any(), any(), eq(TestConstants.ONE))).thenReturn(healthFacility);
        when(adminServiceApiInterface.getVillageByDistrict(any(), any(), eq(Map.of(Constants.CHIEFDOM_ID, OWN_UPAZILA_ID))))
                .thenReturn(List.of(union(OWN_UNION_ID, OWN_UPAZILA_ID)));
        List<FhirSearchCall> calls = recordFhirSearchCalls(List.of());
        PatientRequestDTO request = nurseSearchRequest(OTHER_UPAZILA_ID);
        request.setAppType(Constants.NON_COMMUNITY);

        patientService.searchPatient(request);

        Assertions.assertEquals(List.of(OWN_UNION_ID), calls.getFirst().villageIds());
        Assertions.assertEquals(List.of(OTHER_UPAZILA_ID), calls.getFirst().patientFilter().getUpazilaIds());
        Assertions.assertNull(calls.getFirst().status());
        verify(adminServiceApiInterface, never()).getChiefdomsByIds(any(), any(), any(), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void patientFilterHasNoCriteriaOnlyWhenEveryFieldIsUnset() {
        Assertions.assertTrue(new PatientFilterRequestDTO().hasNoCriteria());
        PatientFilterRequestDTO withBlankStrings = new PatientFilterRequestDTO();
        withBlankStrings.setPatientStatus(" ");
        withBlankStrings.setUpazilaIds(List.of());
        Assertions.assertTrue(withBlankStrings.hasNoCriteria());

        List<java.util.function.Consumer<PatientFilterRequestDTO>> setters = List.of(
                f -> f.setDefaultPcFilter(true),
                f -> f.setPatientStatus(Constants.ENROLLED),
                f -> f.setSubVillageId(1L),
                f -> f.setVillageId(1L),
                f -> f.setUpazilaIds(List.of(1L)),
                f -> f.setHealthCondition("x"),
                f -> f.setCustomRegistrationDate(Map.of("startDate", new Date())),
                f -> f.setRegistrationDate("today"),
                f -> f.setCvdRisk("x"),
                f -> f.setDiagnosisType("x"),
                f -> f.setRiskStatus("x"),
                f -> f.setPatientType("x"),
                f -> f.setDaysSinceLastCall("EQ_1"));
        for (java.util.function.Consumer<PatientFilterRequestDTO> setter : setters) {
            PatientFilterRequestDTO filter = new PatientFilterRequestDTO();
            setter.accept(filter);
            Assertions.assertFalse(filter.hasNoCriteria());
        }
        // Every declared field must be covered by hasNoCriteria (guards against new fields being silently dropped).
        Assertions.assertEquals(setters.size(), java.util.Arrays.stream(PatientFilterRequestDTO.class.getDeclaredFields())
                .filter(field -> !field.isSynthetic()).count());
    }

    @Test
    void getPatientDetails() {
        //given
        PatientDTO patientDTO = new PatientDTO();
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        //when
        when(fhirServiceApiInterface.getPatientDetails(CommonUtil.getAuthToken(), CommonUtil.getClient(), patientDTO)).thenReturn(new PatientDetailsDTO());

        //then
        PatientDetailsDTO response = patientService.getPatientDetails(patientDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void getPatientList() {
        //given
        TestDataProvider.init();
        SelectedAppTypeContextHolder.clear();
        PatientRequestDTO patientRequestDTO = new PatientRequestDTO();
        patientRequestDTO.setTenantId(TestConstants.ONE);
        TestDataProvider.getStaticMock();

        //when
        when(communityChiefdomVillageResolver.resolveVillageIds(TestConstants.ONE))
                .thenReturn(List.of(TestDataProvider.getVillage().getId()));
        when(fhirServiceApiInterface.getPatientList(CommonUtil.getAuthToken(), CommonUtil.getClient(), patientRequestDTO))
                .thenReturn(new HashMap<>());

        //then
        Map<String, Object> response = patientService.getPatientList(patientRequestDTO);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(List.of(TestDataProvider.getVillage().getId()), patientRequestDTO.getVillageIds());
        verify(fhirServiceApiInterface).getPatientList(CommonUtil.getAuthToken(), CommonUtil.getClient(), patientRequestDTO);
        TestDataProvider.cleanUp();
    }

    @Test
    void getPatientListDoesNotSearchWhenChiefdomScopeIsEmpty() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        SelectedAppTypeContextHolder.clear();
        PatientRequestDTO patientRequestDTO = new PatientRequestDTO();
        patientRequestDTO.setTenantId(TestConstants.ONE);
        when(communityChiefdomVillageResolver.resolveVillageIds(TestConstants.ONE)).thenReturn(List.of());

        SpiceValidation exception = Assertions.assertThrows(SpiceValidation.class,
                () -> patientService.getPatientList(patientRequestDTO));

        Assertions.assertEquals(1007, exception.getCode());
        verify(fhirServiceApiInterface, never()).getPatientList(anyString(), anyString(), any());
        verify(fhirServiceApiInterface, never()).getPatientNcdList(anyString(), anyString(), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void getPatientListForNonCommunityDoesNotUseTheCommunityVillageScope() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        PatientRequestDTO patientRequestDTO = new PatientRequestDTO();
        patientRequestDTO.setTenantId(TestConstants.ONE);
        SelectedAppTypeContextHolder.set(Constants.NON_COMMUNITY);
        when(fhirServiceApiInterface.getPatientNcdList(CommonUtil.getAuthToken(), CommonUtil.getClient(), patientRequestDTO))
                .thenReturn(new HashMap<>());
        try {
            Map<String, Object> response = patientService.getPatientList(patientRequestDTO);
            Assertions.assertNotNull(response);
            verify(communityChiefdomVillageResolver, never()).resolveVillageIds(any());
            verify(fhirServiceApiInterface, never()).getPatientList(anyString(), anyString(), any());
        } finally {
            SelectedAppTypeContextHolder.clear();
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void updateStatusOfServiceRequest() {
        //given
        RequestDTO patientRequestDTO = new RequestDTO();
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        //then
        Boolean response = patientService.updateStatusOfServiceRequest(patientRequestDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void createReferralTicket() {
        //given
        TestDataProvider.init();
        ReferralDetailsDTO referralDetailsDTO = TestDataProvider.getReferralDetailsDTO();
        referralDetailsDTO.setReferred(Boolean.TRUE);
        TestDataProvider.getStaticMock();

        //when
        when(fhirServiceApiInterface.createReferralTicket(anyString(), anyString(), any(ReferralDetailsDTO.class))).thenReturn(referralDetailsDTO);
        when(fhirServiceApiInterface.getPatientById(anyString(), anyString(), any(RequestDTO.class))).thenReturn(TestDataProvider.getPatientDTO());
        doNothing().when(patientStatusService).savePatientStatus(any(ReferralDetailsDTO.class));

        //then
        ReferralDetailsDTO response = patientService.createReferralTicket(referralDetailsDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void createPatientByPatientId() {
        //given
        TestDataProvider.init();
        RequestDTO patientRequestDTO = new RequestDTO();
        TestDataProvider.getStaticMock();

        //when
        when(fhirServiceApiInterface.createPatientByPatientId(CommonUtil.getAuthToken(), CommonUtil.getClient(), patientRequestDTO)).thenReturn(TestConstants.STRING_ONE);

        //then
        String response = patientService.createPatientByPatientId(patientRequestDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void createDiagnosis() {
        //given
        TestDataProvider.init();
        DiagnosisDTO patientRequestDTO = new DiagnosisDTO();
        TestDataProvider.getStaticMock();

        //then
        patientService.createDiagnosis(patientRequestDTO);
        verify(fhirServiceApiInterface, atLeastOnce()).updatePatientDiagnosis(any(), any(), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void getPatientDiagnosis() {
        //given
        TestDataProvider.init();
        RequestDTO patientRequestDTO = new RequestDTO();
        TestDataProvider.getStaticMock();

        //then
        List<DiagnosisDTO.DiseaseDTO> response = patientService.getPatientDiagnosis(patientRequestDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void getPatientDiagnosisDetails() {
        //given
        TestDataProvider.init();
        RequestDTO patientRequestDTO = new RequestDTO();
        TestDataProvider.getStaticMock();

        //then
        patientService.getPatientDiagnosisDetails(patientRequestDTO);
        verify(fhirServiceApiInterface, atLeastOnce()).getPatientDiagnosisDetails(any(), any(), any());
        TestDataProvider.cleanUp();
    }

   @Test
    void getPregnancyInfoByVillages() {
        //given
        TestDataProvider.init();
        RequestDTO patientRequestDTO = new RequestDTO();
        patientRequestDTO.setSkip(0);
        patientRequestDTO.setLimit(10);
        PregnancyInfo pregnancyInfo = new PregnancyInfo();
        pregnancyInfo.setPncVisitNo(1);

        //when
       TestDataProvider.getStaticMock();

        //then
        List<PregnancyInfo> response = patientService.getPregnancyInfoByVillages(patientRequestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertNotNull(response);
    }

    @Test
    void testNullGenderThrowsException() {
        WgsDataDTO dto = new WgsDataDTO();
        dto.setWeight(50.0);
        dto.setHeight(100.0);
        Assertions.assertThrows(DataNotAcceptableException.class, () -> patientService.getPatientWgsData(dto));
    }

    @Test
    void testNullWeightThrowsException() {
        WgsDataDTO dto = new WgsDataDTO();
        dto.setGender(Constants.MALE);
        dto.setHeight(100.0);
        Assertions.assertThrows(DataNotAcceptableException.class, () -> patientService.getPatientWgsData(dto));
    }

    @Test
    void testNullHeightAndAgeThrowsException() {
        WgsDataDTO dto = new WgsDataDTO();
        dto.setGender(Constants.MALE);
        dto.setWeight(50.0);
        Assertions.assertThrows(DataNotAcceptableException.class, () -> patientService.getPatientWgsData(dto));
    }

    @Test
    void testInvalidAgeThrowsException() {
        WgsDataDTO dto = new WgsDataDTO();
        dto.setGender(Constants.MALE);
        dto.setWeight(50.0);
        dto.setAgeInMonths(-1.0); // Invalid age
        Assertions.assertThrows(DataNotAcceptableException.class, () -> patientService.getPatientWgsData(dto));
    }

    @Test
    void testInvalidHeightThrowsException() {
        WgsDataDTO dto = new WgsDataDTO();
        dto.setGender(Constants.MALE);
        dto.setWeight(50.0);
        dto.setHeight(130.0); // Invalid height
        Assertions.assertThrows(DataNotAcceptableException.class, () -> patientService.getPatientWgsData(dto));
    }

    @Test
    void testNoMatchingWGSDataThrowsException() {
        WgsDataDTO dto = new WgsDataDTO();
        dto.setGender(Constants.MALE);
        dto.setWeight(50.0);
        dto.setHeight(100.0);
        when(wgsDataRepository.findBySexAndGivenAndIndicator(anyInt(), anyDouble(), anyString())).thenReturn(Collections.emptyList());
        Assertions.assertThrows(DataNotFoundException.class, () -> patientService.getPatientWgsData(dto));
    }

    @ParameterizedTest
    @CsvSource({"9.6479, 0.0644, 0.10925, Constants.WFA, Constants.MALE, 55.0, 100.0, 12.0, 33.66",
            "8.9481, -0.2024, 0.12268, Constants.WFA, Constants.FEMALE, 55.0, 100.0, 12.0, 29.04",
            "15.3576, -0.3521, 0.08229, Constants.WFH, Constants.MALE, 55.0, 100.0, 12.0, 23.8",
            "15.2246, -0.3833, 0.09088, Constants.WFH, Constants.MALE, 55.0, 100.0, 12.0, 21.03"})
    void testValidInputsReturnsResponseMap(double mValue, double lValue, double sValue, String indicator, String gender,
                                           double weight, double height, double ageInMonths, double expectedResult) {
        // Setup valid DTO and mock repository response...
        // Assume we have a valid list of WGS data.
        WgsData validWGSdata =new WgsData();
        validWGSdata.setM(mValue);
        validWGSdata.setL(lValue);
        validWGSdata.setS(sValue);
        validWGSdata.setIndicator(indicator);

        when(wgsDataRepository.findBySexAndGivenAndIndicator(anyInt(), anyDouble(), anyString())).thenReturn(Collections.singletonList(validWGSdata));

        // Create a valid DTO.
        WgsDataDTO wgsDataDTO = new WgsDataDTO();
        wgsDataDTO.setGender(gender);
        wgsDataDTO.setWeight(weight);
        wgsDataDTO.setHeight(height);
        wgsDataDTO.setAgeInMonths(ageInMonths);

        Map<String,Object> response = patientService.getPatientWgsData(wgsDataDTO);

        Assertions.assertEquals(1, response.size());
        Assertions.assertTrue(response.containsKey(indicator));
        Assertions.assertEquals(expectedResult, response.get(indicator));
    }

    @Test
    void testSearchPatients() {
        TestDataProvider.init();
        PatientRequestDTO requestDTO = new PatientRequestDTO();
        requestDTO.setType(Constants.ASSESSMENT);
        requestDTO.setTenantId(TestConstants.ONE);
        Map<String, Object> expected = Map.of("key", "value");
        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.searchPatients(TestConstants.BEARER_TEST,
                TestConstants.CLIENT, requestDTO)).thenReturn(expected);
        Map<String, Object> result = patientService.searchPatients(requestDTO);
        Assertions.assertNotNull(result);
        TestDataProvider.cleanUp();
    }

    @Test
    void testSearchPatientDetails() {
        TestDataProvider.init();
        PatientDTO patientDTO = new PatientDTO();
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.searchPatientDetails(TestConstants.BEARER_TEST,
                TestConstants.CLIENT, patientDTO)).thenReturn(new PatientDetailsDTO());
        when(staticDataService.getMetadata(List.of(Constants.META_DIAGNOSIS)))
                .thenReturn(buildDiagnosisMasterMetaData());

        PatientDetailsDTO result = patientService.searchPatientDetails(patientDTO);
        TestDataProvider.cleanUp();
        Assertions.assertNotNull(result);
        Assertions.assertNull(result.getConfirmDiagnosis());
        List<UnselectedDiagnosisDTO> unselected = result.getUnselectedDiagnosis();
        Assertions.assertNotNull(unselected);
        // Nothing confirmed yet -> every option from both mutually-exclusive
        // groups (Hypertension, Diabetes) is offered, with None last.
        Assertions.assertEquals(6, unselected.size());
        Assertions.assertEquals("Pre-Hypertension", unselected.get(0).getName());
        Assertions.assertEquals(Constants.HYPERTENSION, unselected.get(1).getName());
        Assertions.assertEquals("Diabetes Mellitus Type 1", unselected.get(2).getName());
        Assertions.assertEquals("Diabetes Mellitus Type 2", unselected.get(3).getName());
        Assertions.assertEquals("Gestational Diabetes(GDM)", unselected.get(4).getName());
        Assertions.assertEquals(Constants.NONE, unselected.get(5).getName());
        Assertions.assertEquals(Constants.NONE, unselected.get(5).getCultureValue());
    }

    /**
     * A representative diagnosis master list matching the production seed data
     * (Hypertension: Pre-Hypertension, Hypertension; Diabetes: Type 1, Type 2, GDM; None).
     */
    private StaticMetaDataResponseDTO buildDiagnosisMasterMetaData() {
        List<MetaDataDTO> diagnosis = new ArrayList<>();
        diagnosis.add(diagnosisMeta("Pre-Hypertension", Constants.HYPERTENSION));
        diagnosis.add(diagnosisMeta(Constants.HYPERTENSION, Constants.HYPERTENSION));
        diagnosis.add(diagnosisMeta("Diabetes Mellitus Type 1", Constants.DIABETES));
        diagnosis.add(diagnosisMeta("Diabetes Mellitus Type 2", Constants.DIABETES));
        diagnosis.add(diagnosisMeta("Gestational Diabetes(GDM)", Constants.DIABETES));
        diagnosis.add(diagnosisMeta(Constants.NONE, null));
        StaticMetaDataResponseDTO metaResponse = new StaticMetaDataResponseDTO();
        metaResponse.setDiagnosis(diagnosis);
        return metaResponse;
    }

    private MetaDataDTO diagnosisMeta(String name, String type) {
        MetaDataDTO meta = new MetaDataDTO();
        meta.setName(name);
        meta.setType(type);
        return meta;
    }

    @Test
    void testSearchPatientDetailsExcludesConfirmedDiagnosisWithCultureValue() {
        TestDataProvider.init();
        PatientDTO patientDTO = new PatientDTO();
        TestDataProvider.getStaticMock();

        PatientDetailsDTO patientDetails = new PatientDetailsDTO();
        patientDetails.setPatientConfirmDiagnosis(new ArrayList<>(List.of(Constants.HYPERTENSION)));
        ConfirmDiagnosisDTO confirmDiagnosisDTO = new ConfirmDiagnosisDTO();
        confirmDiagnosisDTO.setDiagnosis(List.of(
                Map.of(Constants.NAME, "Diabetes: Well-controlled", Constants.VALUE, Constants.DIABETES)));
        patientDetails.setConfirmDiagnosis(confirmDiagnosisDTO);
        when(fhirServiceApiInterface.searchPatientDetails(TestConstants.BEARER_TEST,
                TestConstants.CLIENT, patientDTO)).thenReturn(patientDetails);

        MetaDataDTO noneMeta = new MetaDataDTO();
        noneMeta.setName(Constants.NONE);
        StaticMetaDataResponseDTO metaResponse = new StaticMetaDataResponseDTO();
        metaResponse.setDiagnosis(List.of(noneMeta));
        when(staticDataService.getMetadata(List.of(Constants.META_DIAGNOSIS))).thenReturn(metaResponse);

        PatientDetailsDTO result = patientService.searchPatientDetails(patientDTO);
        TestDataProvider.cleanUp();

        List<UnselectedDiagnosisDTO> unselected = result.getUnselectedDiagnosis();
        Assertions.assertNotNull(unselected);
        Assertions.assertEquals(1, unselected.size());
        Assertions.assertEquals(Constants.NONE, unselected.get(0).getName());
        Assertions.assertEquals(Constants.NONE, unselected.get(0).getCultureValue());
    }

    @Test
    void updatePatient() {
        //given
        TestDataProvider.init();
        EnrollmentRequestDTO enrollmentRequestDTO = new EnrollmentRequestDTO();

        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.updatePatient("BearerTest", TestConstants.CLIENT, enrollmentRequestDTO)).thenReturn(new EnrollmentResponseDTO());
        //then
        EnrollmentResponseDTO enrollmentResponseDto = patientService.updatePatient(enrollmentRequestDTO);
        Assertions.assertNotNull(enrollmentResponseDto);
        TestDataProvider.cleanUp();
    }

    @Test
    void updatePatient_withQrCardPresent_extractsQrCodeOntoRequest() {
        //given
        TestDataProvider.init();
        EnrollmentRequestDTO enrollmentRequestDTO = new EnrollmentRequestDTO();
        Map<String, Object> qrCard = new HashMap<>();
        qrCard.put("qrCode", "01a04291-2ffb-7329-9499-4d2d127892df");
        enrollmentRequestDTO.setQrCard(qrCard);

        TestDataProvider.getStaticMock();
        ArgumentCaptor<EnrollmentRequestDTO> requestCaptor = ArgumentCaptor.forClass(EnrollmentRequestDTO.class);
        when(fhirServiceApiInterface.updatePatient(eq("BearerTest"), eq(TestConstants.CLIENT), requestCaptor.capture()))
                .thenReturn(new EnrollmentResponseDTO());
        //then
        EnrollmentResponseDTO enrollmentResponseDto = patientService.updatePatient(enrollmentRequestDTO);
        Assertions.assertNotNull(enrollmentResponseDto);
        Assertions.assertEquals("01a04291-2ffb-7329-9499-4d2d127892df", requestCaptor.getValue().getQrCode());
        TestDataProvider.cleanUp();
    }

    @Test
    void updatePatient_withoutQrCard_leavesQrCodeNull() {
        //given
        TestDataProvider.init();
        EnrollmentRequestDTO enrollmentRequestDTO = new EnrollmentRequestDTO();
        enrollmentRequestDTO.setQrCard(null);

        TestDataProvider.getStaticMock();
        ArgumentCaptor<EnrollmentRequestDTO> requestCaptor = ArgumentCaptor.forClass(EnrollmentRequestDTO.class);
        when(fhirServiceApiInterface.updatePatient(eq("BearerTest"), eq(TestConstants.CLIENT), requestCaptor.capture()))
                .thenReturn(new EnrollmentResponseDTO());
        //then
        EnrollmentResponseDTO enrollmentResponseDto = patientService.updatePatient(enrollmentRequestDTO);
        Assertions.assertNotNull(enrollmentResponseDto);
        Assertions.assertNull(requestCaptor.getValue().getQrCode());
        TestDataProvider.cleanUp();
    }

    @Test
    void deletePatientByPatientId() {
        //given
        TestDataProvider.init();
        RequestDTO requestData = new RequestDTO();
        requestData.setPatientId(TestConstants.PATIENT_ID);
        requestData.setMemberId(TestConstants.MEMBER_ID);
        List<CallRegister> callRegisters = List.of(TestDataProvider.getCallRegister());
        List<PatientTransfer> patientTransfers = List.of(TestDataProvider.getPatientTransfer());
        //when
        TestDataProvider.getStaticMock();
        doNothing().when(fhirServiceApiInterface).deletePatientByPatientId(TestConstants.BEARER_TEST,TestConstants.CLIENT,requestData);
        when(callRegisterRepository.findByMemberIdAndIsDeletedFalse(TestConstants.MEMBER_ID)).thenReturn(callRegisters);
        when(patientTransferRepository.findByPatientFhirId(requestData.getPatientId())).thenReturn(patientTransfers);
        //then
        patientService.deletePatientByPatientId(requestData);
        TestDataProvider.cleanUp();
        Mockito.verify(callRegisterRepository).findByMemberIdAndIsDeletedFalse(TestConstants.MEMBER_ID);
    }

    @Test
    void updatePregnancyANCRisk() {
        //given
        TestDataProvider.init();
        PregnancyDetailsDTO pregnancyDetailsDTO = new PregnancyDetailsDTO();
        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.updatePregnancyANCRisk(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                pregnancyDetailsDTO)).thenReturn(Boolean.TRUE);
        //then
        Boolean response = patientService.updatePregnancyANCRisk(pregnancyDetailsDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void updateReferredSite() {
        //given
        TestDataProvider.init();
        ScreeningLogRequestDTO requestDTO = new ScreeningLogRequestDTO();
        //when
        TestDataProvider.getStaticMock();
        doNothing().when(fhirServiceApiInterface).updateReferredSite(TestConstants.BEARER_TEST, TestConstants.CLIENT,
                requestDTO);
        //then
        patientService.updateReferredSite(requestDTO);
        TestDataProvider.cleanUp();
        Mockito.verify(fhirServiceApiInterface).updateReferredSite(TestConstants.BEARER_TEST, TestConstants.CLIENT,
                requestDTO);
    }

    @Test
    void getPatientDetailsByVillageIds() {
        TestDataProvider.init();
        RequestDTO request = new RequestDTO();
        request.setPatientId(TestConstants.PATIENT_ID);
        request.setVillageIds(List.of(TestConstants.STRING_ONE));
        //then
        TestDataProvider.getStaticMock();
        List<PatientDetailsDTO> response = patientService.getPatientDetailsByVillageIds(request);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void getMemberAssessmentHistory() {
        //given
        TestDataProvider.init();
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setSkip(0);
        requestDTO.setLimit(10);

        //when
        TestDataProvider.getStaticMock();

        //then
        List<AssessmentHistoryItemDTO> response = patientService.getMemberAssessmentHistory(requestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertNotNull(response);
    }

    @Test
    void validateDuplicateNudge_whenDuplicateExists_returnsTrue() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        PatientDetailsDTO patientDetailsDTO = new PatientDetailsDTO();
        when(fhirServiceApiInterface.validateDuplicateNudge(anyString(), anyString(), any(RequestDTO.class))).thenReturn(patientDetailsDTO);
        BioDataDTO bioDataDTO = new BioDataDTO();
        bioDataDTO.setFirstName("Tetrra");
        bioDataDTO.setLastName("Rao");
        bioDataDTO.setPhoneNumber("01349434694");
        bioDataDTO.setNationalId("0231512034931");

        PatientDetailsDTO result = patientService.validateDuplicateNudge(bioDataDTO, "11");

        Assertions.assertNotNull(result);
        verify(fhirServiceApiInterface, atLeastOnce()).validateDuplicateNudge(anyString(), anyString(),
                argThat(request -> "11".equals(request.getId()) && bioDataDTO == request.getBioData()));
        TestDataProvider.cleanUp();
    }

    @Test
    void validateDuplicateNudge_whenBioDataNull_returnsFalse() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        PatientDetailsDTO result = patientService.validateDuplicateNudge(null, "11");

        Assertions.assertNull(result);
        verify(fhirServiceApiInterface, never()).validateDuplicateNudge(anyString(), anyString(), any(RequestDTO.class));
        TestDataProvider.cleanUp();
    }

    @Test
    void getPregnancyInfoByVillages_withData() {
        //given
        TestDataProvider.init();
        RequestDTO request = new RequestDTO();
        PregnancyInfo pregnancyInfo = new PregnancyInfo();
        pregnancyInfo.setPncVisitNo(1);

        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getPregnancyInfoByVillages(anyString(), anyString(), any(RequestDTO.class)))
                .thenReturn(List.of(pregnancyInfo))
                .thenReturn(null);

        //then
        List<PregnancyInfo> response = patientService.getPregnancyInfoByVillages(request);
        TestDataProvider.cleanUp();
        Assertions.assertFalse(response.isEmpty());
    }

    @Test
    void getPregnancyInfoByVillagesV2_withData() {
        //given
        TestDataProvider.init();
        RequestDTO request = new RequestDTO();
        PregnancyInfo pregnancyInfo = new PregnancyInfo();
        pregnancyInfo.setHouseholdMemberId("member-1");
        pregnancyInfo.setPregnancyEpisodeId("episode-1");
        pregnancyInfo.setPncVisitNo(1);

        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getPregnancyInfoByVillages(anyString(), anyString(), any(RequestDTO.class)))
                .thenReturn(List.of(pregnancyInfo))
                .thenReturn(null);

        //then
        List<PregnancyInfo> response = patientService.getPregnancyInfoByVillagesV2(request);
        TestDataProvider.cleanUp();
        Assertions.assertEquals(1, response.size());
        Assertions.assertEquals(pregnancyInfo, response.get(0));
    }

    /**
     * Regression coverage for the getPregnancyInfoByVillagesV2 dedup fix: the same
     * (householdMemberId, pregnancyEpisodeId) episode returned with different mutable fields across
     * two pages (as separate enrichment passes populate them at different times) must collapse to
     * one entry, keeping the FIRST-seen values. A Lombok @Data-equality Set (the pre-fix approach)
     * would have treated these as two distinct entries since ancWeight differs.
     */
    @Test
    void getPregnancyInfoByVillagesV2_dedupsByMemberAndEpisode_notFullDtoEquality() {
        //given
        TestDataProvider.init();
        RequestDTO request = new RequestDTO();
        PregnancyInfo firstPage = new PregnancyInfo();
        firstPage.setHouseholdMemberId("member-1");
        firstPage.setPregnancyEpisodeId("episode-1");
        firstPage.setAncWeight(60.0);
        PregnancyInfo secondPage = new PregnancyInfo();
        secondPage.setHouseholdMemberId("member-1");
        secondPage.setPregnancyEpisodeId("episode-1");
        secondPage.setAncWeight(61.0);

        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getPregnancyInfoByVillages(anyString(), anyString(), any(RequestDTO.class)))
                .thenReturn(List.of(firstPage))
                .thenReturn(List.of(secondPage))
                .thenReturn(null);

        //then
        List<PregnancyInfo> response = patientService.getPregnancyInfoByVillagesV2(request);
        TestDataProvider.cleanUp();
        Assertions.assertEquals(1, response.size());
        Assertions.assertEquals(60.0, response.get(0).getAncWeight());
    }

    @Test
    void getPregnancyInfoByVillagesV2_malformedEntryWithNoIds_isNotDropped() {
        //given
        TestDataProvider.init();
        RequestDTO request = new RequestDTO();
        PregnancyInfo malformed = new PregnancyInfo();
        malformed.setPncVisitNo(1);

        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getPregnancyInfoByVillages(anyString(), anyString(), any(RequestDTO.class)))
                .thenReturn(List.of(malformed))
                .thenReturn(null);

        //then
        List<PregnancyInfo> response = patientService.getPregnancyInfoByVillagesV2(request);
        TestDataProvider.cleanUp();
        Assertions.assertEquals(1, response.size());
    }

    @Test
    void getMemberAssessmentHistory_withValidItems() {
        //given
        TestDataProvider.init();
        RequestDTO requestDTO = new RequestDTO();
        AssessmentHistoryItemDTO item = new AssessmentHistoryItemDTO();
        item.setEncounterId("encounter-1");

        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getMemberAssessmentHistory(anyString(), anyString(), any(RequestDTO.class)))
                .thenReturn(List.of(item))
                .thenReturn(Collections.emptyList());

        //then
        List<AssessmentHistoryItemDTO> response = patientService.getMemberAssessmentHistory(requestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertEquals(1, response.size());
        Assertions.assertEquals("encounter-1", response.get(0).getEncounterId());
    }

    @Test
    void getMemberAssessmentHistory_enrichesServiceProviderNameAndRole() {
        TestDataProvider.init();
        RequestDTO requestDTO = new RequestDTO();
        AssessmentHistoryItemDTO item = new AssessmentHistoryItemDTO();
        item.setEncounterId("encounter-1");
        item.setPractitionerId("496426");

        UserFhirSummaryDTO userSummary = new UserFhirSummaryDTO();
        userSummary.setFhirId("496426");
        userSummary.setFirstName("John");
        userSummary.setLastName("Doe");
        userSummary.setRoleName("Shasthya Kormi");

        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getMemberAssessmentHistory(anyString(), anyString(), any(RequestDTO.class)))
                .thenReturn(List.of(item))
                .thenReturn(Collections.emptyList());
        when(userServiceApiInterface.getUsersByFhirIds(anyString(), anyString(), any()))
                .thenReturn(ResponseEntity.ok(List.of(userSummary)));

        List<AssessmentHistoryItemDTO> response = patientService.getMemberAssessmentHistory(requestDTO);

        TestDataProvider.cleanUp();
        Assertions.assertEquals(1, response.size());
        Assertions.assertEquals("John Doe", response.get(0).getServiceProvidedByName());
        Assertions.assertEquals("Shasthya Kormi", response.get(0).getServiceProvidedByRole());
    }

    @Test
    void getMemberDetails() {
        TestDataProvider.init();
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId("member-1");
        HouseholdMemberDTO member = new HouseholdMemberDTO();
        member.setId("member-1");
        FollowUpDTO followUp = new FollowUpDTO();
        PregnancyInfo pregnancyInfo = new PregnancyInfo();
        pregnancyInfo.setHouseholdMemberId("member-1");
        AssessmentHistoryItemDTO historyItem = new AssessmentHistoryItemDTO();
        historyItem.setEncounterId("enc-1");

        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any(RequestDTO.class)))
                .thenReturn(member);
        when(followUpService.getFollowUpsByMemberId("member-1")).thenReturn(List.of(followUp));
        when(fhirServiceApiInterface.getPregnancyInfoByMember(anyString(), anyString(), any(RequestDTO.class)))
                .thenReturn(List.of(pregnancyInfo));
        when(fhirServiceApiInterface.getMemberAssessmentHistory(anyString(), anyString(), any(RequestDTO.class)))
                .thenReturn(List.of(historyItem))
                .thenReturn(Collections.emptyList());

        MemberDetailsResponseDTO response = patientService.getMemberDetails(requestDTO);

        TestDataProvider.cleanUp();
        Assertions.assertNotNull(response.getMember());
        Assertions.assertEquals(1, response.getFollowUps().size());
        Assertions.assertEquals(1, response.getPregnancyInfos().size());
        Assertions.assertEquals(1, response.getAssessmentHistory().size());
    }

    @Test
    void getMemberDetails_blankMemberId_throwsBadRequest() {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId(" ");
        Assertions.assertThrows(BadRequestException.class, () -> patientService.getMemberDetails(requestDTO));
    }

    @Test
    void getMemberDetails_memberNotFound_throwsDataNotFound() {
        TestDataProvider.init();
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId("missing");
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getHouseholdMemberById(anyString(), anyString(), any(RequestDTO.class)))
                .thenReturn(null);

        Assertions.assertThrows(DataNotFoundException.class, () -> patientService.getMemberDetails(requestDTO));
        TestDataProvider.cleanUp();
    }

    @Test
    void getMemberAssessmentHistory_withNullAndBlankItems() {
        //given
        TestDataProvider.init();
        RequestDTO requestDTO = new RequestDTO();
        AssessmentHistoryItemDTO itemWithBlankId = new AssessmentHistoryItemDTO();
        itemWithBlankId.setEncounterId("  ");
        List<AssessmentHistoryItemDTO> items = new ArrayList<>();
        items.add(null);
        items.add(itemWithBlankId);

        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getMemberAssessmentHistory(anyString(), anyString(), any(RequestDTO.class)))
                .thenReturn(items)
                .thenReturn(Collections.emptyList());

        //then
        List<AssessmentHistoryItemDTO> response = patientService.getMemberAssessmentHistory(requestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertEquals(1, response.size());
    }

    @Test
    void getTreatmentDetails_emptyResponse() {
        //given
        TestDataProvider.init();
        RequestDTO request = new RequestDTO();

        //when
        TestDataProvider.getStaticMock();

        //then
        List<TreatmentDetailsDTO> response = patientService.getTreatmentDetails(request);
        TestDataProvider.cleanUp();
        Assertions.assertNotNull(response);
        Assertions.assertTrue(response.isEmpty());
    }

    @Test
    void getTreatmentDetails_withData() {
        //given
        TestDataProvider.init();
        RequestDTO request = new RequestDTO();
        TreatmentDetailsDTO treatmentDetailsDTO = new TreatmentDetailsDTO();

        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getTreatmentDetails(anyString(), anyString(), any(RequestDTO.class)))
                .thenReturn(List.of(treatmentDetailsDTO))
                .thenReturn(Collections.emptyList());

        //then
        List<TreatmentDetailsDTO> response = patientService.getTreatmentDetails(request);
        TestDataProvider.cleanUp();
        Assertions.assertFalse(response.isEmpty());
    }

    @Test
    void getPatientDetailsByVillageIds_withData() {
        //given
        TestDataProvider.init();
        RequestDTO request = new RequestDTO();
        request.setVillageIds(List.of(TestConstants.STRING_ONE));
        PatientDetailsDTO patientDetailsDTO = new PatientDetailsDTO();

        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.listPatientDetails(anyString(), anyString(), any(RequestDTO.class)))
                .thenReturn(List.of(patientDetailsDTO))
                .thenReturn(Collections.emptyList());

        //then
        List<PatientDetailsDTO> response = patientService.getPatientDetailsByVillageIds(request);
        TestDataProvider.cleanUp();
        Assertions.assertFalse(response.isEmpty());
    }

    @Test
    void getFollowUpListByUnionIds_enrichesCallRegisterByEncounterId() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(patientService, "followUpCallAttempts", 5);

        PatientRequestDTO request = new PatientRequestDTO();
        request.setUnionId(List.of(41L));
        request.setFollowUpType(Constants.REFERRED);

        FollowUpListDTO followUp = new FollowUpListDTO();
        followUp.setEncounterId("498779");
        followUp.setMemberId("498764");
        ResponseListDTO<FollowUpListDTO> fhirResponse = new ResponseListDTO<>(List.of(followUp), 1L);

        CallRegister callRegister = new CallRegister();
        callRegister.setId(200L);
        callRegister.setEncounterId("498779");
        callRegister.setAttempts(2);
        callRegister.setIsCompleted(false);
        callRegister.setIsInitiated(null);

        when(fhirServiceApiInterface.getFollowUpListByUnionIds(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                request)).thenReturn(fhirResponse);
        when(callRegisterRepository.findByEncounterIdInAndTypeInAndIsDeletedFalse(eq(List.of("498779")),
                any())).thenReturn(List.of(callRegister));
        when(callRegisterRepository.findByMemberIdInAndTypeInAndIsDeletedFalse(eq(List.of("498764")),
                any())).thenReturn(Collections.emptyList());

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        FollowUpListDTO enriched = response.getData().get(0);
        Assertions.assertEquals(200L, enriched.getCallRegisterId());
        Assertions.assertFalse(enriched.getCallInitiated());
        Assertions.assertFalse(enriched.getCallCompleted());
        Assertions.assertEquals(3, enriched.getRetryAttempts());
        verify(callRegisterRepository).findByEncounterIdInAndTypeInAndIsDeletedFalse(eq(List.of("498779")), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void getFollowUpListByUnionIds_screenedFollowUpType_setsDefaultRetryAttemptsWhenNoCallRegister() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(patientService, "screeningRetryAttempts", 3);
        ReflectionTestUtils.setField(patientService, "followUpCallAttempts", 5);

        PatientRequestDTO request = new PatientRequestDTO();
        request.setUnionId(List.of(41L));
        request.setFollowUpType(Constants.SCREENED);

        FollowUpListDTO followUp = new FollowUpListDTO();
        followUp.setMemberId("498764");
        followUp.setEncounterId("enc-1");
        ResponseListDTO<FollowUpListDTO> fhirResponse = new ResponseListDTO<>(List.of(followUp), 1L);

        when(fhirServiceApiInterface.getFollowUpListByUnionIds(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                request)).thenReturn(fhirResponse);
        when(callRegisterRepository.findByEncounterIdInAndTypeInAndIsDeletedFalse(any(), any()))
                .thenReturn(Collections.emptyList());
        when(callRegisterRepository.findByMemberIdInAndTypeInAndIsDeletedFalse(any(), any()))
                .thenReturn(Collections.emptyList());

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        FollowUpListDTO enriched = response.getData().get(0);
        Assertions.assertNull(enriched.getCallRegisterId());
        Assertions.assertEquals(3, enriched.getRetryAttempts());
        TestDataProvider.cleanUp();
    }

    @Test
    void getFollowUpListByUnionIds_referredFollowUpType_setsDefaultRetryAttemptsWhenNoCallRegister() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(patientService, "followUpCallAttempts", 5);

        PatientRequestDTO request = new PatientRequestDTO();
        request.setUnionId(List.of(41L));
        request.setFollowUpType(Constants.REFERRED);

        FollowUpListDTO followUp = new FollowUpListDTO();
        followUp.setMemberId("498764");
        followUp.setEncounterId("enc-1");
        ResponseListDTO<FollowUpListDTO> fhirResponse = new ResponseListDTO<>(List.of(followUp), 1L);

        when(fhirServiceApiInterface.getFollowUpListByUnionIds(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                request)).thenReturn(fhirResponse);
        when(callRegisterRepository.findByEncounterIdInAndTypeInAndIsDeletedFalse(any(), any()))
                .thenReturn(Collections.emptyList());
        when(callRegisterRepository.findByMemberIdInAndTypeInAndIsDeletedFalse(any(), any()))
                .thenReturn(Collections.emptyList());

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        FollowUpListDTO enriched = response.getData().get(0);
        Assertions.assertNull(enriched.getCallRegisterId());
        Assertions.assertEquals(5, enriched.getRetryAttempts());
        TestDataProvider.cleanUp();
    }

    @Test
    void getFollowUpListByUnionIds_screenedFollowUpType_usesScreeningRetryAttemptsWhenRegisterExists() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(patientService, "screeningRetryAttempts", 3);
        ReflectionTestUtils.setField(patientService, "followUpCallAttempts", 5);

        PatientRequestDTO request = new PatientRequestDTO();
        request.setUnionId(List.of(41L));
        request.setFollowUpType(Constants.SCREENED);

        FollowUpListDTO followUp = new FollowUpListDTO();
        followUp.setEncounterId("enc-1");
        followUp.setMemberId("143");
        ResponseListDTO<FollowUpListDTO> fhirResponse = new ResponseListDTO<>(List.of(followUp), 1L);

        CallRegister nurseRegister = new CallRegister();
        nurseRegister.setId(99L);
        nurseRegister.setMemberId("143");
        nurseRegister.setType(AppointmentType.SCREENED);
        nurseRegister.setAttempts(2);
        nurseRegister.setIsInitiated(true);
        nurseRegister.setIsCompleted(false);

        when(fhirServiceApiInterface.getFollowUpListByUnionIds(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                request)).thenReturn(fhirResponse);
        when(callRegisterRepository.findByEncounterIdInAndTypeInAndIsDeletedFalse(eq(List.of("enc-1")), any()))
                .thenReturn(Collections.emptyList());
        when(callRegisterRepository.findByMemberIdInAndTypeInAndIsDeletedFalse(eq(List.of("143")), any()))
                .thenReturn(List.of(nurseRegister));

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        FollowUpListDTO enriched = response.getData().get(0);
        Assertions.assertEquals(99L, enriched.getCallRegisterId());
        Assertions.assertEquals(1, enriched.getRetryAttempts());
        TestDataProvider.cleanUp();
    }

    @Test
    void getFollowUpListByUnionIds_overdueFollowUpType_enrichesCallRegisterByEncounterId() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(patientService, "followUpCallAttempts", 5);
        ReflectionTestUtils.setField(patientService, "overdueRetryAttempts", 5);

        PatientRequestDTO request = new PatientRequestDTO();
        request.setUnionId(List.of(41L));
        request.setFollowUpType(Constants.OVERDUE);

        FollowUpListDTO followUp = new FollowUpListDTO();
        followUp.setMemberId("498764");
        followUp.setEncounterId("ncd-enc-42");
        ResponseListDTO<FollowUpListDTO> fhirResponse = new ResponseListDTO<>(List.of(followUp), 1L);

        CallRegister callRegister = new CallRegister();
        callRegister.setId(300L);
        callRegister.setMemberId("498764");
        callRegister.setEncounterId("ncd-enc-42");
        callRegister.setAttempts(1);
        callRegister.setIsCompleted(false);
        callRegister.setIsInitiated(true);

        HealthFacility healthFacility = new HealthFacility();
        healthFacility.setFhirId("14");
        when(adminServiceApiInterface.getHealthFacilitiy(anyString(), eq(TestConstants.ONE), eq(TestConstants.ONE)))
                .thenReturn(healthFacility);
        when(fhirServiceApiInterface.getFollowUpListByUnionIds(anyString(), anyString(),
                argThat(req -> "14".equals(req.getSiteId())
                        && Objects.isNull(req.getUnionId())
                        && Constants.OVERDUE.equals(req.getFollowUpType()))))
                .thenReturn(fhirResponse);
        when(callRegisterRepository.findByEncounterIdInAndTypeAndIsDeletedFalse(List.of("ncd-enc-42"),
                AppointmentType.MEDICAL_REVIEW)).thenReturn(List.of(callRegister));
        when(callRegisterRepository.findByMemberIdInAndTypeAndIsDeletedFalseAndIsCompletedFalse(List.of("498764"),
                AppointmentType.MEDICAL_REVIEW)).thenReturn(Collections.emptyList());

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        FollowUpListDTO enriched = response.getData().get(0);
        Assertions.assertEquals(300L, enriched.getCallRegisterId());
        Assertions.assertTrue(enriched.getCallInitiated());
        Assertions.assertEquals(4, enriched.getRetryAttempts());
        Assertions.assertEquals("ncd-enc-42", enriched.getEncounterId());
        Assertions.assertEquals("14", request.getSiteId());
        Assertions.assertNull(request.getUnionId());
        verify(callRegisterRepository).findByEncounterIdInAndTypeAndIsDeletedFalse(List.of("ncd-enc-42"),
                AppointmentType.MEDICAL_REVIEW);
        verify(callRegisterRepository).findByMemberIdInAndTypeAndIsDeletedFalseAndIsCompletedTrue(
                List.of("498764"), AppointmentType.MEDICAL_REVIEW);
        TestDataProvider.cleanUp();
    }

    @Test
    void getFollowUpListByUnionIds_overdueFollowUpType_setsDefaultRetryAttemptsWhenNoCallRegister() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(patientService, "overdueRetryAttempts", 3);
        ReflectionTestUtils.setField(patientService, "missedVisitRetryAttempts", 4);
        ReflectionTestUtils.setField(patientService, "lostToRetryAttempts", 5);

        PatientRequestDTO request = new PatientRequestDTO();
        request.setFollowUpType(Constants.OVERDUE);

        FollowUpListDTO followUp = new FollowUpListDTO();
        followUp.setMemberId("498764");
        followUp.setEncounterId("ncd-enc-42");
        ResponseListDTO<FollowUpListDTO> fhirResponse = new ResponseListDTO<>(List.of(followUp), 1L);

        HealthFacility healthFacility = new HealthFacility();
        healthFacility.setFhirId("14");
        when(adminServiceApiInterface.getHealthFacilitiy(anyString(), eq(TestConstants.ONE), eq(TestConstants.ONE)))
                .thenReturn(healthFacility);
        when(fhirServiceApiInterface.getFollowUpListByUnionIds(anyString(), anyString(), any()))
                .thenReturn(fhirResponse);
        when(callRegisterRepository.findByEncounterIdInAndTypeAndIsDeletedFalse(any(), any()))
                .thenReturn(Collections.emptyList());
        when(callRegisterRepository.findByMemberIdInAndTypeAndIsDeletedFalseAndIsCompletedFalse(any(), any()))
                .thenReturn(Collections.emptyList());

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        FollowUpListDTO enriched = response.getData().get(0);
        Assertions.assertNull(enriched.getCallRegisterId());
        Assertions.assertEquals(3, enriched.getRetryAttempts());
        TestDataProvider.cleanUp();
    }

    @Test
    void getFollowUpListByUnionIds_teleSupportFollowUpTypes_useTypeSpecificDefaultRetryAttempts() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(patientService, "overdueRetryAttempts", 3);
        ReflectionTestUtils.setField(patientService, "missedVisitRetryAttempts", 4);
        ReflectionTestUtils.setField(patientService, "lostToRetryAttempts", 5);

        HealthFacility healthFacility = new HealthFacility();
        healthFacility.setFhirId("14");
        when(adminServiceApiInterface.getHealthFacilitiy(anyString(), eq(TestConstants.ONE), eq(TestConstants.ONE)))
                .thenReturn(healthFacility);
        when(callRegisterRepository.findByEncounterIdInAndTypeAndIsDeletedFalse(any(), any()))
                .thenReturn(Collections.emptyList());
        when(callRegisterRepository.findByMemberIdInAndTypeAndIsDeletedFalseAndIsCompletedFalse(any(), any()))
                .thenReturn(Collections.emptyList());

        FollowUpListDTO overdueFollowUp = new FollowUpListDTO();
        overdueFollowUp.setMemberId("member-1");
        overdueFollowUp.setEncounterId("enc-1");

        PatientRequestDTO overdueRequest = new PatientRequestDTO();
        overdueRequest.setFollowUpType(Constants.OVERDUE);
        when(fhirServiceApiInterface.getFollowUpListByUnionIds(anyString(), anyString(), eq(overdueRequest)))
                .thenReturn(new ResponseListDTO<>(List.of(overdueFollowUp), 1L));
        Assertions.assertEquals(3,
                patientService.getFollowUpListByUnionIds(overdueRequest).getData().get(0).getRetryAttempts());

        FollowUpListDTO missedVisitFollowUp = new FollowUpListDTO();
        missedVisitFollowUp.setMemberId("member-2");
        missedVisitFollowUp.setEncounterId("enc-2");
        PatientRequestDTO missedVisitRequest = new PatientRequestDTO();
        missedVisitRequest.setFollowUpType(Constants.MISSED_VISIT);
        when(fhirServiceApiInterface.getFollowUpListByUnionIds(anyString(), anyString(), eq(missedVisitRequest)))
                .thenReturn(new ResponseListDTO<>(List.of(missedVisitFollowUp), 1L));
        Assertions.assertEquals(4,
                patientService.getFollowUpListByUnionIds(missedVisitRequest).getData().get(0).getRetryAttempts());

        FollowUpListDTO ltfFollowUp = new FollowUpListDTO();
        ltfFollowUp.setMemberId("member-3");
        ltfFollowUp.setEncounterId("enc-3");
        PatientRequestDTO ltfRequest = new PatientRequestDTO();
        ltfRequest.setFollowUpType(Constants.LTF);
        when(fhirServiceApiInterface.getFollowUpListByUnionIds(anyString(), anyString(), eq(ltfRequest)))
                .thenReturn(new ResponseListDTO<>(List.of(ltfFollowUp), 1L));
        Assertions.assertEquals(5,
                patientService.getFollowUpListByUnionIds(ltfRequest).getData().get(0).getRetryAttempts());

        TestDataProvider.cleanUp();
    }

    @Test
    void getFollowUpListByUnionIds_teleSupportFollowUpType_usesCallTypeWhenEnrichingExistingRegister() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(patientService, "overdueRetryAttempts", 3);
        ReflectionTestUtils.setField(patientService, "missedVisitRetryAttempts", 4);

        PatientRequestDTO request = new PatientRequestDTO();
        request.setFollowUpType(Constants.OVERDUE);

        FollowUpListDTO followUp = new FollowUpListDTO();
        followUp.setMemberId("498764");
        followUp.setEncounterId("ncd-enc-42");
        ResponseListDTO<FollowUpListDTO> fhirResponse = new ResponseListDTO<>(List.of(followUp), 1L);

        CallRegister callRegister = new CallRegister();
        callRegister.setId(300L);
        callRegister.setMemberId("498764");
        callRegister.setEncounterId("ncd-enc-42");
        callRegister.setCallType(Constants.MISSED_VISIT);
        callRegister.setAttempts(1);
        callRegister.setIsCompleted(false);
        callRegister.setIsInitiated(true);

        HealthFacility healthFacility = new HealthFacility();
        healthFacility.setFhirId("14");
        when(adminServiceApiInterface.getHealthFacilitiy(anyString(), eq(TestConstants.ONE), eq(TestConstants.ONE)))
                .thenReturn(healthFacility);
        when(fhirServiceApiInterface.getFollowUpListByUnionIds(anyString(), anyString(), any()))
                .thenReturn(fhirResponse);
        when(callRegisterRepository.findByEncounterIdInAndTypeAndIsDeletedFalse(List.of("ncd-enc-42"),
                AppointmentType.MEDICAL_REVIEW)).thenReturn(List.of(callRegister));
        when(callRegisterRepository.findByMemberIdInAndTypeAndIsDeletedFalseAndIsCompletedFalse(List.of("498764"),
                AppointmentType.MEDICAL_REVIEW)).thenReturn(Collections.emptyList());

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(3, response.getData().get(0).getRetryAttempts());
        TestDataProvider.cleanUp();
    }

    @Test
    void getFollowUpListByUnionIds_teleSupport_throwsWhenFacilityMissing() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        PatientRequestDTO request = new PatientRequestDTO();
        request.setFollowUpType(Constants.MISSED_VISIT);
        when(adminServiceApiInterface.getHealthFacilitiy(anyString(), eq(TestConstants.ONE), eq(TestConstants.ONE)))
                .thenReturn(null);

        Assertions.assertThrows(BadRequestException.class,
                () -> patientService.getFollowUpListByUnionIds(request));
        verify(fhirServiceApiInterface, never()).getFollowUpListByUnionIds(anyString(), anyString(), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void getFollowUpListByUnionIds_screened_resolvesUpazilaIdsToUnionIds() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        PatientRequestDTO request = new PatientRequestDTO();
        request.setFollowUpType(Constants.SCREENED);
        request.setUnionId(List.of());
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setUpazilaIds(List.of(2L));
        request.setPatientFilter(patientFilter);

        VillageDTO village = new VillageDTO();
        village.setId(41L);
        VillageDTO villageTwo = new VillageDTO();
        villageTwo.setId(42L);
        when(adminServiceApiInterface.getVillagesByChiefdomIds(anyString(), eq(TestConstants.ONE), eq(1L),
                eq(List.of(2L)))).thenReturn(List.of(village, villageTwo));
        when(fhirServiceApiInterface.getFollowUpListByUnionIds(anyString(), anyString(),
                argThat(req -> Objects.nonNull(req.getUnionId())
                        && req.getUnionId().containsAll(List.of(41L, 42L))
                        && Constants.SCREENED.equals(req.getFollowUpType()))))
                .thenReturn(new ResponseListDTO<>(List.of(), 0L));

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertNotNull(response);
        Assertions.assertEquals(List.of(41L, 42L), request.getUnionId());
        verify(adminServiceApiInterface).getVillagesByChiefdomIds(anyString(), eq(TestConstants.ONE), eq(1L),
                eq(List.of(2L)));
        verify(adminServiceApiInterface, never()).getHealthFacilitiesByChiefdomIds(anyString(), anyString(), any());
        TestDataProvider.cleanUp();
    }

    private ResponseListDTO<FollowUpListDTO> followUpListForUpazilas(List<Long> upazilaIds) {
        PatientRequestDTO request = new PatientRequestDTO();
        request.setFollowUpType(Constants.SCREENED);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setUpazilaIds(upazilaIds);
        request.setPatientFilter(patientFilter);
        VillageDTO village = new VillageDTO();
        village.setId(41L);
        when(adminServiceApiInterface.getVillagesByChiefdomIds(anyString(), eq(TestConstants.ONE), eq(1L),
                eq(upazilaIds))).thenReturn(List.of(village));
        FollowUpListDTO first = new FollowUpListDTO();
        first.setMemberId("884925");
        FollowUpListDTO second = new FollowUpListDTO();
        second.setMemberId("884926");
        when(fhirServiceApiInterface.getFollowUpListByUnionIds(anyString(), anyString(), any()))
                .thenReturn(new ResponseListDTO<>(new ArrayList<>(List.of(first, second)), 2L));
        return patientService.getFollowUpListByUnionIds(request);
    }

    @Test
    void getFollowUpListByUnionIds_singleUpazila_stampsItOnEveryRow() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        ResponseListDTO<FollowUpListDTO> response = followUpListForUpazilas(List.of(4L));

        Assertions.assertEquals(2, response.getData().size());
        response.getData().forEach(row -> Assertions.assertEquals(4L, row.getUpazilaId()));
        TestDataProvider.cleanUp();
    }

    @Test
    void getFollowUpListByUnionIds_nurseWithoutUpazila_stampsLoggedInFacilityUpazila() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_NURSE);
        HealthFacility healthFacility = TestDataProvider.getHealthFacility();
        healthFacility.getChiefdom().setId(7L);
        when(adminServiceApiInterface.getHealthFacilitiy(anyString(), eq(TestConstants.ONE), eq(TestConstants.ONE)))
                .thenReturn(healthFacility);
        PatientRequestDTO request = new PatientRequestDTO();
        request.setFollowUpType(Constants.SCREENED);
        request.setUnionId(List.of(41L));
        FollowUpListDTO first = new FollowUpListDTO();
        first.setMemberId("884925");
        FollowUpListDTO second = new FollowUpListDTO();
        second.setMemberId("884926");
        when(fhirServiceApiInterface.getFollowUpListByUnionIds(anyString(), anyString(), any()))
                .thenReturn(new ResponseListDTO<>(new ArrayList<>(List.of(first, second)), 2L));

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(2, response.getData().size());
        response.getData().forEach(row -> Assertions.assertEquals(7L, row.getUpazilaId()));
        TestDataProvider.cleanUp();
    }

    @Test
    void getFollowUpListByUnionIds_nonNurseWithoutUpazila_leavesRowUpazilaEmpty() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock("HEALTH_EDUCATOR");
        PatientRequestDTO request = new PatientRequestDTO();
        request.setFollowUpType(Constants.SCREENED);
        request.setUnionId(List.of(41L));
        FollowUpListDTO row = new FollowUpListDTO();
        row.setMemberId("884925");
        when(fhirServiceApiInterface.getFollowUpListByUnionIds(anyString(), anyString(), any()))
                .thenReturn(new ResponseListDTO<>(new ArrayList<>(List.of(row)), 1L));

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertNull(response.getData().getFirst().getUpazilaId());
        verify(adminServiceApiInterface, never()).getHealthFacilitiy(anyString(), any(), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void getFollowUpListByUnionIds_severalUpazilas_leavesRowUpazilaEmpty() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        ResponseListDTO<FollowUpListDTO> response = followUpListForUpazilas(List.of(4L, 5L));

        response.getData().forEach(row -> Assertions.assertNull(row.getUpazilaId()));
        TestDataProvider.cleanUp();
    }

    @Test
    void getFollowUpListByUnionIds_screened_throwsWhenUpazilaHasNoVillages() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        PatientRequestDTO request = new PatientRequestDTO();
        request.setFollowUpType(Constants.SCREENED);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setUpazilaIds(List.of(2L));
        request.setPatientFilter(patientFilter);
        when(adminServiceApiInterface.getVillagesByChiefdomIds(anyString(), eq(TestConstants.ONE), eq(1L),
                eq(List.of(2L)))).thenReturn(List.of());

        Assertions.assertThrows(BadRequestException.class,
                () -> patientService.getFollowUpListByUnionIds(request));
        verify(fhirServiceApiInterface, never()).getFollowUpListByUnionIds(anyString(), anyString(), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void getFollowUpListByUnionIds_overdue_resolvesUpazilaIdsToSiteIds() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        PatientRequestDTO request = new PatientRequestDTO();
        request.setFollowUpType(Constants.OVERDUE);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setUpazilaIds(List.of(2L));
        request.setPatientFilter(patientFilter);

        HealthFacilityDTO facilityOne = new HealthFacilityDTO();
        facilityOne.setFhirId("14");
        HealthFacilityDTO facilityTwo = new HealthFacilityDTO();
        facilityTwo.setFhirId("15");
        when(adminServiceApiInterface.getHealthFacilitiesByChiefdomIds(anyString(), anyString(), eq(List.of(2L))))
                .thenReturn(List.of(facilityOne, facilityTwo));
        when(fhirServiceApiInterface.getFollowUpListByUnionIds(anyString(), anyString(),
                argThat(req -> "14,15".equals(req.getSiteId())
                        && Objects.isNull(req.getUnionId())
                        && Constants.OVERDUE.equals(req.getFollowUpType()))))
                .thenReturn(new ResponseListDTO<>(List.of(), 0L));

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertNotNull(response);
        Assertions.assertEquals("14,15", request.getSiteId());
        Assertions.assertNull(request.getUnionId());
        verify(adminServiceApiInterface).getHealthFacilitiesByChiefdomIds(anyString(), anyString(), eq(List.of(2L)));
        verify(adminServiceApiInterface, never()).getHealthFacilitiy(anyString(), any(), any());
        TestDataProvider.cleanUp();
    }

    /** PRD UC-09: the NCD tele support item covers every list and is not active at these facilities. */
    private TeleSupportFacilityFilter teleSupportOffAt(Long... facilityIds) {
        TeleSupportFacilityFilter filter = mock(TeleSupportFacilityFilter.class);
        List<TeleSupportFacilityFilter.Item> items = List.of(new TeleSupportFacilityFilter.Item("ncd.telesupport", 21L, null));
        when(filter.itemsCovering(any())).thenReturn(items);
        when(filter.isListOff(eq(items), any())).thenAnswer(call -> Set.of(facilityIds).contains((Long) call.getArgument(1)));
        ReflectionTestUtils.setField(patientService, "teleSupportFilter", filter);
        return filter;
    }

    private static HealthFacilityDTO facilityDto(Long id, String fhirId) {
        HealthFacilityDTO facility = new HealthFacilityDTO();
        facility.setId(id);
        facility.setFhirId(fhirId);
        return facility;
    }

    /** The logged-in user (tenant 1) works at facility 1. */
    private void userAtFacility(Long facilityId) {
        HealthFacility own = new HealthFacility();
        own.setId(facilityId);
        own.setFhirId("14");
        when(adminServiceApiInterface.getHealthFacilitiy(anyString(), eq(TestConstants.ONE), eq(TestConstants.ONE)))
                .thenReturn(own);
    }

    private static PatientRequestDTO upazilaRequest(String followUpType) {
        PatientRequestDTO request = new PatientRequestDTO();
        request.setFollowUpType(followUpType);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setUpazilaIds(List.of(2L));
        request.setPatientFilter(patientFilter);
        return request;
    }

    @Test
    void getFollowUpListByUnionIds_uncheckedAtAnotherFacility_stillListsThatFacilitysPatients() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        teleSupportOffAt(2L);
        userAtFacility(1L);
        PatientRequestDTO request = upazilaRequest(Constants.OVERDUE);
        when(adminServiceApiInterface.getHealthFacilitiesByChiefdomIds(anyString(), anyString(), eq(List.of(2L))))
                .thenReturn(List.of(facilityDto(1L, "14"), facilityDto(2L, "15")));
        when(fhirServiceApiInterface.getFollowUpListByUnionIds(anyString(), anyString(), any()))
                .thenReturn(new ResponseListDTO<>(List.of(), 0L));

        patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals("14,15", request.getSiteId());
        TestDataProvider.cleanUp();
        ReflectionTestUtils.setField(patientService, "teleSupportFilter", null);
    }

    @Test
    void getFollowUpListByUnionIds_uncheckedAtTheUsersOwnFacility_isEmptyWithoutAskingFhir() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        teleSupportOffAt(1L);
        userAtFacility(1L);

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(
                upazilaRequest(Constants.MISSED_VISIT));

        Assertions.assertTrue(response.getData().isEmpty());
        Assertions.assertEquals(0L, response.getTotalCount());
        verify(fhirServiceApiInterface, never()).getFollowUpListByUnionIds(anyString(), anyString(), any());
        TestDataProvider.cleanUp();
        ReflectionTestUtils.setField(patientService, "teleSupportFilter", null);
    }

    @Test
    void getFollowUpListByUnionIds_userNotUnderAFacility_listsAsBefore() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        teleSupportOffAt(1L, 2L);
        when(adminServiceApiInterface.getHealthFacilitiy(anyString(), eq(TestConstants.ONE), eq(TestConstants.ONE)))
                .thenThrow(new RuntimeException("tenant is not a health facility"));
        PatientRequestDTO request = upazilaRequest(Constants.OVERDUE);
        when(adminServiceApiInterface.getHealthFacilitiesByChiefdomIds(anyString(), anyString(), eq(List.of(2L))))
                .thenReturn(List.of(facilityDto(1L, "14"), facilityDto(2L, "15")));
        when(fhirServiceApiInterface.getFollowUpListByUnionIds(anyString(), anyString(), any()))
                .thenReturn(new ResponseListDTO<>(List.of(), 0L));

        patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals("14,15", request.getSiteId());
        verify(fhirServiceApiInterface).getFollowUpListByUnionIds(anyString(), anyString(), any());
        TestDataProvider.cleanUp();
        ReflectionTestUtils.setField(patientService, "teleSupportFilter", null);
    }

    @Test
    void getFollowUpListByUnionIds_teleSupportUncheckedAtTheNursesFacility_isEmptyForEveryCoveredList() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        teleSupportOffAt(1L);
        HealthFacility own = new HealthFacility();
        own.setId(1L);
        own.setFhirId("14");
        when(adminServiceApiInterface.getHealthFacilitiy(anyString(), eq(TestConstants.ONE), eq(TestConstants.ONE)))
                .thenReturn(own);

        for (String type : List.of(Constants.LTF, "REFERRED")) {
            PatientRequestDTO request = new PatientRequestDTO();
            request.setFollowUpType(type);
            request.setUnionId(List.of(41L));
            Assertions.assertTrue(patientService.getFollowUpListByUnionIds(request).getData().isEmpty(), type);
        }
        verify(fhirServiceApiInterface, never()).getFollowUpListByUnionIds(anyString(), anyString(), any());
        TestDataProvider.cleanUp();
        ReflectionTestUtils.setField(patientService, "teleSupportFilter", null);
    }

    @Test
    void getFollowUpListByUnionIds_teleSupportCheckedAtTheNursesFacility_listsAsBefore() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        teleSupportOffAt(9L);
        HealthFacility own = new HealthFacility();
        own.setId(1L);
        own.setFhirId("14");
        when(adminServiceApiInterface.getHealthFacilitiy(anyString(), eq(TestConstants.ONE), eq(TestConstants.ONE)))
                .thenReturn(own);
        when(fhirServiceApiInterface.getFollowUpListByUnionIds(anyString(), anyString(), any()))
                .thenReturn(new ResponseListDTO<>(List.of(), 0L));
        PatientRequestDTO request = new PatientRequestDTO();
        request.setFollowUpType(Constants.OVERDUE);

        patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals("14", request.getSiteId());
        verify(fhirServiceApiInterface).getFollowUpListByUnionIds(anyString(), anyString(), any());
        TestDataProvider.cleanUp();
        ReflectionTestUtils.setField(patientService, "teleSupportFilter", null);
    }

    @Test
    void getFollowUpListByUnionIds_ltf_throwsWhenUpazilaHasNoFacilities() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        PatientRequestDTO request = new PatientRequestDTO();
        request.setFollowUpType(Constants.LTF);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setUpazilaIds(List.of(2L));
        request.setPatientFilter(patientFilter);
        when(adminServiceApiInterface.getHealthFacilitiesByChiefdomIds(anyString(), anyString(), eq(List.of(2L))))
                .thenReturn(List.of());

        Assertions.assertThrows(BadRequestException.class,
                () -> patientService.getFollowUpListByUnionIds(request));
        verify(fhirServiceApiInterface, never()).getFollowUpListByUnionIds(anyString(), anyString(), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void getFollowUpListByUnionIds_setsEncounterIdFromScreeningLogIdWhenMissing() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(patientService, "followUpCallAttempts", 5);

        PatientRequestDTO request = new PatientRequestDTO();
        request.setUnionId(List.of(41L));

        FollowUpListDTO followUp = new FollowUpListDTO();
        followUp.setScreeningLogId(498891L);
        ResponseListDTO<FollowUpListDTO> fhirResponse = new ResponseListDTO<>(List.of(followUp), 1L);

        CallRegister callRegister = new CallRegister();
        callRegister.setId(201L);
        callRegister.setEncounterId("498891");
        callRegister.setAttempts(0);
        callRegister.setIsCompleted(false);
        callRegister.setIsInitiated(true);

        when(fhirServiceApiInterface.getFollowUpListByUnionIds(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                request)).thenReturn(fhirResponse);
        when(callRegisterRepository.findByEncounterIdInAndTypeInAndIsDeletedFalse(eq(List.of("498891")),
                any())).thenReturn(List.of(callRegister));

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        FollowUpListDTO enriched = response.getData().get(0);
        Assertions.assertEquals("498891", enriched.getEncounterId());
        Assertions.assertTrue(enriched.getCallInitiated());
        Assertions.assertEquals(5, enriched.getRetryAttempts());
        TestDataProvider.cleanUp();
    }

    @Test
    void getFollowUpListByUnionIds_skipsCallRegisterLookupWhenEncounterIdMissing() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        PatientRequestDTO request = new PatientRequestDTO();
        request.setUnionId(List.of(41L));

        FollowUpListDTO followUp = new FollowUpListDTO();
        followUp.setMemberId("498764");
        ResponseListDTO<FollowUpListDTO> fhirResponse = new ResponseListDTO<>(List.of(followUp), 1L);

        when(fhirServiceApiInterface.getFollowUpListByUnionIds(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                request)).thenReturn(fhirResponse);
        when(callRegisterRepository.findByMemberIdInAndTypeInAndIsDeletedFalse(eq(List.of("498764")), any()))
                .thenReturn(Collections.emptyList());

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertNull(response.getData().get(0).getCallRegisterId());
        verify(callRegisterRepository, never()).findByEncounterIdInAndTypeInAndIsDeletedFalse(any(), any());
        verify(callRegisterRepository).findByMemberIdInAndTypeInAndIsDeletedFalse(eq(List.of("498764")), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void getFollowUpListByUnionIds_returnsFhirResponseWhenDataIsEmpty() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        PatientRequestDTO request = new PatientRequestDTO();
        request.setUnionId(List.of(41L));
        ResponseListDTO<FollowUpListDTO> fhirResponse = new ResponseListDTO<>(Collections.emptyList(), 0L);

        when(fhirServiceApiInterface.getFollowUpListByUnionIds(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                request)).thenReturn(fhirResponse);

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertTrue(response.getData().isEmpty());
        verify(callRegisterRepository, never()).findByEncounterIdInAndTypeInAndIsDeletedFalse(any(), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void getFollowUpListByUnionIds_filtersByCallStatusAndRemainingAttempts() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(patientService, "followUpCallAttempts", 5);

        PatientRequestDTO request = new PatientRequestDTO();
        request.setUnionId(List.of(41L));
        request.setFollowUpType(Constants.REFERRED);
        request.setCallStatus(Constants.UN_SUCCESSFUL);
        request.setRemainingAttempts(List.of(3));

        FollowUpListDTO match = new FollowUpListDTO();
        match.setEncounterId("100");
        match.setMemberId("m1");
        FollowUpListDTO otherStatus = new FollowUpListDTO();
        otherStatus.setEncounterId("200");
        otherStatus.setMemberId("m2");
        FollowUpListDTO otherAttempts = new FollowUpListDTO();
        otherAttempts.setEncounterId("300");
        otherAttempts.setMemberId("m3");
        ResponseListDTO<FollowUpListDTO> fhirResponse =
                new ResponseListDTO<>(List.of(match, otherStatus, otherAttempts), 10L);

        CallRegister matchRegister = new CallRegister();
        matchRegister.setId(1L);
        matchRegister.setEncounterId("100");
        matchRegister.setMemberId("m1");
        matchRegister.setAttempts(2);
        CallRegister otherStatusRegister = new CallRegister();
        otherStatusRegister.setId(2L);
        otherStatusRegister.setEncounterId("200");
        otherStatusRegister.setMemberId("m2");
        otherStatusRegister.setAttempts(2);
        CallRegister otherAttemptsRegister = new CallRegister();
        otherAttemptsRegister.setId(3L);
        otherAttemptsRegister.setEncounterId("300");
        otherAttemptsRegister.setMemberId("m3");
        otherAttemptsRegister.setAttempts(1);

        CallRegisterDetail unsuccessful = new CallRegisterDetail();
        unsuccessful.setCallRegisterId(1L);
        unsuccessful.setAttempts(2);
        unsuccessful.setStatus(com.mdtlabs.coreplatform.spiceservice.common.enumeration.CallStatus.UNSUCCESSFUL);
        CallRegisterDetail successful = new CallRegisterDetail();
        successful.setCallRegisterId(2L);
        successful.setAttempts(2);
        successful.setStatus(com.mdtlabs.coreplatform.spiceservice.common.enumeration.CallStatus.SUCCESSFUL);
        CallRegisterDetail unsuccessfulOtherAttempts = new CallRegisterDetail();
        unsuccessfulOtherAttempts.setCallRegisterId(3L);
        unsuccessfulOtherAttempts.setAttempts(1);
        unsuccessfulOtherAttempts.setStatus(
                com.mdtlabs.coreplatform.spiceservice.common.enumeration.CallStatus.UNSUCCESSFUL);

        when(fhirServiceApiInterface.getFollowUpListByUnionIds(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                request)).thenReturn(fhirResponse);
        when(callRegisterRepository.findByEncounterIdInAndTypeInAndIsDeletedFalse(
                eq(List.of("100", "200", "300")), any()))
                .thenReturn(List.of(matchRegister, otherStatusRegister, otherAttemptsRegister));
        when(callRegisterRepository.findByMemberIdInAndTypeInAndIsDeletedFalse(
                eq(List.of("m1", "m2", "m3")), any()))
                .thenReturn(Collections.emptyList());
        when(callRegisterDetailRepository.findByCallRegisterIdInAndIsDeletedFalse(any()))
                .thenReturn(List.of(unsuccessful, successful, unsuccessfulOtherAttempts));

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1, response.getData().size());
        // fhir-mapper returned fewer rows than asked, so the list ends: no "+1".
        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals(1L, response.getData().get(0).getCallRegisterId());
        Assertions.assertEquals(Constants.UN_SUCCESSFUL, response.getData().get(0).getCallStatus());
        Assertions.assertEquals(3, response.getData().get(0).getRetryAttempts());
        TestDataProvider.cleanUp();
    }

    @Test
    void getFollowUpListByUnionIds_filtersByDaysSinceLastCall() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(patientService, "followUpCallAttempts", 5);

        PatientRequestDTO request = new PatientRequestDTO();
        request.setUnionId(List.of(41L));
        request.setFollowUpType(Constants.REFERRED);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setDaysSinceLastCall("GT_10");
        request.setPatientFilter(patientFilter);

        FollowUpListDTO recentCall = new FollowUpListDTO();
        recentCall.setEncounterId("100");
        recentCall.setMemberId("m1");
        FollowUpListDTO oldCall = new FollowUpListDTO();
        oldCall.setEncounterId("200");
        oldCall.setMemberId("m2");
        ResponseListDTO<FollowUpListDTO> fhirResponse =
                new ResponseListDTO<>(List.of(recentCall, oldCall), 2L);

        CallRegister recentRegister = new CallRegister();
        recentRegister.setId(1L);
        recentRegister.setEncounterId("100");
        recentRegister.setMemberId("m1");
        recentRegister.setAttempts(1);
        CallRegister oldRegister = new CallRegister();
        oldRegister.setId(2L);
        oldRegister.setEncounterId("200");
        oldRegister.setMemberId("m2");
        oldRegister.setAttempts(1);

        Calendar fiveDaysAgo = Calendar.getInstance();
        fiveDaysAgo.add(Calendar.DAY_OF_MONTH, -5);
        Calendar fifteenDaysAgo = Calendar.getInstance();
        fifteenDaysAgo.add(Calendar.DAY_OF_MONTH, -15);

        CallRegisterDetail recentDetail = new CallRegisterDetail();
        recentDetail.setCallRegisterId(1L);
        recentDetail.setAttempts(1);
        recentDetail.setCallDate(fiveDaysAgo.getTime());
        CallRegisterDetail oldDetail = new CallRegisterDetail();
        oldDetail.setCallRegisterId(2L);
        oldDetail.setAttempts(1);
        oldDetail.setCallDate(fifteenDaysAgo.getTime());

        when(fhirServiceApiInterface.getFollowUpListByUnionIds(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                request)).thenReturn(fhirResponse);
        when(callRegisterRepository.findByEncounterIdInAndTypeInAndIsDeletedFalse(
                eq(List.of("100", "200")), any()))
                .thenReturn(List.of(recentRegister, oldRegister));
        when(callRegisterRepository.findByMemberIdInAndTypeInAndIsDeletedFalse(
                eq(List.of("m1", "m2")), any()))
                .thenReturn(Collections.emptyList());
        when(callRegisterDetailRepository.findByCallRegisterIdInAndIsDeletedFalse(any()))
                .thenReturn(List.of(recentDetail, oldDetail));

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals(2L, response.getData().get(0).getCallRegisterId());
        TestDataProvider.cleanUp();
    }

    @ParameterizedTest
    @CsvSource({
            "NOPE_10",
            "EQ",
            "EQ_",
            "_10",
            "EQ_x",
            "EQ_-1",
            "EQ_10.5",
            "GTE_10"
    })
    void getFollowUpListByUnionIds_invalidDaysSinceLastCall_throwsBadRequest(String daysSinceLastCall) {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        PatientRequestDTO request = new PatientRequestDTO();
        request.setUnionId(List.of(41L));
        request.setFollowUpType(Constants.REFERRED);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setDaysSinceLastCall(daysSinceLastCall);
        request.setPatientFilter(patientFilter);

        BadRequestException exception = Assertions.assertThrows(BadRequestException.class,
                () -> patientService.getFollowUpListByUnionIds(request));
        Assertions.assertEquals(1015, exception.getCode());
        verify(fhirServiceApiInterface, never()).getFollowUpListByUnionIds(any(), any(), any());
        TestDataProvider.cleanUp();
    }

    @Test
    void getFollowUpListByUnionIds_screenedCallUsesMemberScreenedRegisterAndFiltersLatestCallStatusOnly() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(patientService, "followUpCallAttempts", 5);

        PatientRequestDTO request = new PatientRequestDTO();
        request.setUnionId(List.of(41L));
        request.setFollowUpType(Constants.SCREENED);
        request.setCallStatus(Constants.UN_SUCCESSFUL);

        FollowUpListDTO followUp = new FollowUpListDTO();
        followUp.setEncounterId("enc-1");
        followUp.setMemberId("143");
        ResponseListDTO<FollowUpListDTO> fhirResponse = new ResponseListDTO<>(List.of(followUp), 1L);

        CallRegister assessmentRegister = new CallRegister();
        assessmentRegister.setId(6L);
        assessmentRegister.setEncounterId("enc-1");
        assessmentRegister.setMemberId("143");
        assessmentRegister.setType(AppointmentType.REFERRED);
        assessmentRegister.setAttempts(0);

        CallRegister nurseRegister = new CallRegister();
        nurseRegister.setId(99L);
        nurseRegister.setMemberId("143");
        nurseRegister.setType(AppointmentType.SCREENED);
        nurseRegister.setAttempts(2);
        nurseRegister.setIsInitiated(true);

        CallRegisterDetail unsuccessful = new CallRegisterDetail();
        unsuccessful.setCallRegisterId(99L);
        unsuccessful.setAttempts(1);
        unsuccessful.setStatus(CallStatus.UNSUCCESSFUL);
        CallRegisterDetail successful = new CallRegisterDetail();
        successful.setCallRegisterId(99L);
        successful.setAttempts(2);
        successful.setStatus(CallStatus.SUCCESSFUL);

        when(fhirServiceApiInterface.getFollowUpListByUnionIds(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                request)).thenReturn(fhirResponse);
        when(callRegisterRepository.findByEncounterIdInAndTypeInAndIsDeletedFalse(eq(List.of("enc-1")), any()))
                .thenReturn(List.of(assessmentRegister));
        when(callRegisterRepository.findByMemberIdInAndTypeInAndIsDeletedFalse(eq(List.of("143")), any()))
                .thenReturn(List.of(nurseRegister));
        when(callRegisterDetailRepository.findByCallRegisterIdInAndIsDeletedFalse(any()))
                .thenReturn(List.of(unsuccessful, successful));

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        // Latest detail is SUCCESSFUL, so UNSUCCESSFUL filter excludes the patient.
        Assertions.assertTrue(response.getData().isEmpty());
        Assertions.assertEquals(0L, response.getTotalCount());
        TestDataProvider.cleanUp();
    }

    @Test
    void getFollowUpListByUnionIds_overdue_excludesCompletedOnlyCallRegister() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(patientService, "followUpCallAttempts", 5);

        PatientRequestDTO request = new PatientRequestDTO();
        request.setFollowUpType(Constants.OVERDUE);

        FollowUpListDTO openFollowUp = new FollowUpListDTO();
        openFollowUp.setMemberId("open-member");
        openFollowUp.setEncounterId("enc-open");
        FollowUpListDTO completedFollowUp = new FollowUpListDTO();
        completedFollowUp.setMemberId("completed-member");
        completedFollowUp.setEncounterId("enc-done");
        FollowUpListDTO neverCalledFollowUp = new FollowUpListDTO();
        neverCalledFollowUp.setMemberId("never-called");
        neverCalledFollowUp.setEncounterId("enc-new");
        FollowUpListDTO newEncounterFollowUp = new FollowUpListDTO();
        newEncounterFollowUp.setMemberId("completed-member");
        newEncounterFollowUp.setEncounterId("enc-after-mr");
        ResponseListDTO<FollowUpListDTO> fhirResponse = new ResponseListDTO<>(
                List.of(openFollowUp, completedFollowUp, neverCalledFollowUp, newEncounterFollowUp), 4L);

        CallRegister openRegister = new CallRegister();
        openRegister.setId(1L);
        openRegister.setMemberId("open-member");
        openRegister.setEncounterId("enc-open");
        openRegister.setAttempts(1);
        openRegister.setIsCompleted(false);

        CallRegister completedRegister = new CallRegister();
        completedRegister.setId(2L);
        completedRegister.setMemberId("completed-member");
        completedRegister.setEncounterId("enc-done");
        completedRegister.setAttempts(3);
        completedRegister.setIsCompleted(true);

        HealthFacility healthFacility = new HealthFacility();
        healthFacility.setFhirId("14");
        when(adminServiceApiInterface.getHealthFacilitiy(anyString(), eq(TestConstants.ONE), eq(TestConstants.ONE)))
                .thenReturn(healthFacility);
        when(fhirServiceApiInterface.getFollowUpListByUnionIds(anyString(), anyString(), any()))
                .thenReturn(fhirResponse);
        when(callRegisterRepository.findByEncounterIdInAndTypeAndIsDeletedFalse(
                any(), eq(AppointmentType.MEDICAL_REVIEW)))
                .thenReturn(List.of(openRegister, completedRegister));
        when(callRegisterRepository.findByMemberIdInAndTypeAndIsDeletedFalseAndIsCompletedFalse(
                any(), eq(AppointmentType.MEDICAL_REVIEW)))
                .thenReturn(List.of(openRegister));
        when(callRegisterRepository.findByMemberIdInAndTypeAndIsDeletedFalseAndIsCompletedTrue(
                any(), eq(AppointmentType.MEDICAL_REVIEW)))
                .thenReturn(List.of(completedRegister));

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(3, response.getData().size());
        Assertions.assertEquals(3L, response.getTotalCount());
        Assertions.assertTrue(response.getData().stream()
                .anyMatch(followUp -> "enc-open".equals(followUp.getEncounterId())));
        Assertions.assertTrue(response.getData().stream()
                .anyMatch(followUp -> "enc-new".equals(followUp.getEncounterId())));
        Assertions.assertTrue(response.getData().stream()
                .anyMatch(followUp -> "enc-after-mr".equals(followUp.getEncounterId())));
        Assertions.assertTrue(response.getData().stream()
                .noneMatch(followUp -> "enc-done".equals(followUp.getEncounterId())));
        verify(callRegisterRepository).findByMemberIdInAndTypeAndIsDeletedFalseAndIsCompletedTrue(
                any(), eq(AppointmentType.MEDICAL_REVIEW));
        TestDataProvider.cleanUp();
    }

    @Test
    void getFollowUpListByUnionIds_overdue_excludesMigratedMemberFromCallDetailReasonWithoutMode() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(patientService, "followUpCallAttempts", 5);

        PatientRequestDTO request = new PatientRequestDTO();
        request.setFollowUpType(Constants.OVERDUE);

        FollowUpListDTO migratedFollowUp = new FollowUpListDTO();
        migratedFollowUp.setMemberId("migrated-member");
        migratedFollowUp.setEncounterId("enc-list-latest");
        ResponseListDTO<FollowUpListDTO> fhirResponse = new ResponseListDTO<>(List.of(migratedFollowUp), 1L);

        CallRegister migratedRegister = new CallRegister();
        migratedRegister.setId(50L);
        migratedRegister.setMemberId("migrated-member");
        migratedRegister.setEncounterId("enc-call-register");
        migratedRegister.setAttempts(1);
        migratedRegister.setIsCompleted(true);

        CallRegisterDetail migratedDetail = new CallRegisterDetail();
        migratedDetail.setId(501L);
        migratedDetail.setCallRegisterId(50L);
        migratedDetail.setAttempts(1);
        migratedDetail.setReason(Constants.PATIENT_TREATMENT_FROM_OTHER_FACILITY);

        HealthFacility healthFacility = new HealthFacility();
        healthFacility.setFhirId("14");
        when(adminServiceApiInterface.getHealthFacilitiy(anyString(), eq(TestConstants.ONE), eq(TestConstants.ONE)))
                .thenReturn(healthFacility);
        when(fhirServiceApiInterface.getFollowUpListByUnionIds(anyString(), anyString(), any()))
                .thenReturn(fhirResponse);
        when(callRegisterRepository.findByEncounterIdInAndTypeAndIsDeletedFalse(
                any(), eq(AppointmentType.MEDICAL_REVIEW)))
                .thenReturn(Collections.emptyList());
        when(callRegisterRepository.findByMemberIdInAndTypeAndIsDeletedFalseAndIsCompletedFalse(
                any(), eq(AppointmentType.MEDICAL_REVIEW)))
                .thenReturn(Collections.emptyList());
        when(callRegisterRepository.findByMemberIdInAndTypeAndIsDeletedFalseAndIsCompletedTrue(
                any(), eq(AppointmentType.MEDICAL_REVIEW)))
                .thenReturn(List.of(migratedRegister));
        when(callRegisterDetailRepository.findByCallRegisterIdInAndIsDeletedFalse(List.of(50L)))
                .thenReturn(List.of(migratedDetail));

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertTrue(response.getData().isEmpty());
        Assertions.assertEquals(0L, response.getTotalCount());
        TestDataProvider.cleanUp();
    }

    @Test
    void getFollowUpListByUnionIds_overdue_excludesMigratedMemberEvenWhenEncounterDiffers() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(patientService, "followUpCallAttempts", 5);

        PatientRequestDTO request = new PatientRequestDTO();
        request.setFollowUpType(Constants.OVERDUE);

        FollowUpListDTO migratedFollowUp = new FollowUpListDTO();
        migratedFollowUp.setMemberId("migrated-member");
        migratedFollowUp.setEncounterId("enc-list-latest");
        FollowUpListDTO otherFollowUp = new FollowUpListDTO();
        otherFollowUp.setMemberId("other-member");
        otherFollowUp.setEncounterId("enc-other");
        ResponseListDTO<FollowUpListDTO> fhirResponse = new ResponseListDTO<>(
                List.of(migratedFollowUp, otherFollowUp), 2L);

        CallRegister migratedRegister = new CallRegister();
        migratedRegister.setId(50L);
        migratedRegister.setMemberId("migrated-member");
        migratedRegister.setEncounterId("enc-call-register");
        migratedRegister.setAttempts(1);
        migratedRegister.setIsCompleted(true);
        migratedRegister.setLastInteractionMode(InteractionMode.MEMBER_MIGRATED);

        HealthFacility healthFacility = new HealthFacility();
        healthFacility.setFhirId("14");
        when(adminServiceApiInterface.getHealthFacilitiy(anyString(), eq(TestConstants.ONE), eq(TestConstants.ONE)))
                .thenReturn(healthFacility);
        when(fhirServiceApiInterface.getFollowUpListByUnionIds(anyString(), anyString(), any()))
                .thenReturn(fhirResponse);
        when(callRegisterRepository.findByEncounterIdInAndTypeAndIsDeletedFalse(
                any(), eq(AppointmentType.MEDICAL_REVIEW)))
                .thenReturn(Collections.emptyList());
        when(callRegisterRepository.findByMemberIdInAndTypeAndIsDeletedFalseAndIsCompletedFalse(
                any(), eq(AppointmentType.MEDICAL_REVIEW)))
                .thenReturn(Collections.emptyList());
        when(callRegisterRepository.findByMemberIdInAndTypeAndIsDeletedFalseAndIsCompletedTrue(
                any(), eq(AppointmentType.MEDICAL_REVIEW)))
                .thenReturn(List.of(migratedRegister));

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertEquals("other-member", response.getData().getFirst().getMemberId());
        Assertions.assertEquals(1L, response.getTotalCount());
        TestDataProvider.cleanUp();
    }

    @Test
    void getFollowUpListByUnionIds_referred_excludesCompletedOnlyCallRegister() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(patientService, "followUpCallAttempts", 5);

        PatientRequestDTO request = new PatientRequestDTO();
        request.setUnionId(List.of(41L));
        request.setFollowUpType(Constants.REFERRED);

        FollowUpListDTO openFollowUp = new FollowUpListDTO();
        openFollowUp.setEncounterId("enc-open");
        openFollowUp.setMemberId("m-open");
        FollowUpListDTO completedFollowUp = new FollowUpListDTO();
        completedFollowUp.setEncounterId("enc-done");
        completedFollowUp.setMemberId("m-done");
        FollowUpListDTO neverCalledFollowUp = new FollowUpListDTO();
        neverCalledFollowUp.setEncounterId("enc-new");
        neverCalledFollowUp.setMemberId("m-new");
        ResponseListDTO<FollowUpListDTO> fhirResponse = new ResponseListDTO<>(
                List.of(openFollowUp, completedFollowUp, neverCalledFollowUp), 3L);

        CallRegister openRegister = new CallRegister();
        openRegister.setId(10L);
        openRegister.setEncounterId("enc-open");
        openRegister.setMemberId("m-open");
        openRegister.setAttempts(1);
        openRegister.setIsCompleted(false);

        CallRegister completedRegister = new CallRegister();
        completedRegister.setId(11L);
        completedRegister.setEncounterId("enc-done");
        completedRegister.setMemberId("m-done");
        completedRegister.setAttempts(5);
        completedRegister.setIsCompleted(true);

        when(fhirServiceApiInterface.getFollowUpListByUnionIds(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                request)).thenReturn(fhirResponse);
        when(callRegisterRepository.findByEncounterIdInAndTypeInAndIsDeletedFalse(any(), any()))
                .thenReturn(List.of(openRegister, completedRegister));
        when(callRegisterRepository.findByMemberIdInAndTypeInAndIsDeletedFalse(any(), any()))
                .thenReturn(Collections.emptyList());

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(2, response.getData().size());
        Assertions.assertEquals(2L, response.getTotalCount());
        Assertions.assertTrue(response.getData().stream()
                .anyMatch(followUp -> "enc-open".equals(followUp.getEncounterId())));
        Assertions.assertTrue(response.getData().stream()
                .anyMatch(followUp -> "enc-new".equals(followUp.getEncounterId())));
        Assertions.assertTrue(response.getData().stream()
                .noneMatch(followUp -> "enc-done".equals(followUp.getEncounterId())));
        TestDataProvider.cleanUp();
    }

    @Test
    void getFollowUpListByUnionIds_referred_totalCountCountsOnlyRowsLeftAfterCompletedCallIsDropped() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(patientService, "followUpCallAttempts", 5);

        PatientRequestDTO request = new PatientRequestDTO();
        request.setUnionId(List.of(41L));
        request.setFollowUpType(Constants.REFERRED);

        FollowUpListDTO openFollowUp = new FollowUpListDTO();
        openFollowUp.setEncounterId("enc-open");
        openFollowUp.setMemberId("m-open");
        FollowUpListDTO completedFollowUp = new FollowUpListDTO();
        completedFollowUp.setEncounterId("enc-done");
        completedFollowUp.setMemberId("m-done");
        ResponseListDTO<FollowUpListDTO> fhirResponse = new ResponseListDTO<>(
                List.of(openFollowUp, completedFollowUp), 52L);

        CallRegister openRegister = new CallRegister();
        openRegister.setId(10L);
        openRegister.setEncounterId("enc-open");
        openRegister.setMemberId("m-open");
        openRegister.setAttempts(1);
        openRegister.setIsCompleted(false);

        CallRegister completedRegister = new CallRegister();
        completedRegister.setId(11L);
        completedRegister.setEncounterId("enc-done");
        completedRegister.setMemberId("m-done");
        completedRegister.setAttempts(5);
        completedRegister.setIsCompleted(true);

        when(fhirServiceApiInterface.getFollowUpListByUnionIds(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                request)).thenReturn(fhirResponse);
        when(callRegisterRepository.findByEncounterIdInAndTypeInAndIsDeletedFalse(any(), any()))
                .thenReturn(List.of(openRegister, completedRegister));
        when(callRegisterRepository.findByMemberIdInAndTypeInAndIsDeletedFalse(any(), any()))
                .thenReturn(Collections.emptyList());

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals("enc-open", response.getData().get(0).getEncounterId());
        TestDataProvider.cleanUp();
    }

    /**
     * UHIS-3676: walks the list the way the mobile app does ({@code skip} = rows received so far)
     * while completed call registers remove rows from fhir-mapper's pages. Every remaining patient
     * must appear exactly once.
     */
    @Test
    void getFollowUpListByUnionIds_overdue_pagingWithExcludedRowsReturnsEachPatientOnce() {
        Set<Integer> completed = Set.of(5, 14, 15, 29, 33);
        List<String> received = walkOverdueFollowUpList(40, completed);

        List<String> expected = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            if (!completed.contains(i)) {
                expected.add("m" + i);
            }
        }
        Assertions.assertEquals(expected, received);
    }

    /**
     * Every row in the first fhir-mapper window is removed, so spice-service must fetch further
     * instead of returning an empty page that still reports more rows.
     */
    @Test
    void getFollowUpListByUnionIds_overdue_refetchesWhenWholeWindowIsExcluded() {
        Set<Integer> completed = new HashSet<>();
        for (int i = 0; i < 25; i++) {
            completed.add(i);
        }
        List<String> received = walkOverdueFollowUpList(45, completed);

        List<String> expected = new ArrayList<>();
        for (int i = 25; i < 45; i++) {
            expected.add("m" + i);
        }
        Assertions.assertEquals(expected, received);
    }

    /**
     * Walks an OVERDUE list of {@code size} rows ({@code m0..}, encounters {@code enc-0..}) behind a
     * fake fhir-mapper that honours skip/limit and returns {@code skip + rows (+1 if more)} like the
     * real one. Rows whose index is in {@code completedIndexes} have a completed call register.
     */
    private List<String> walkOverdueFollowUpList(int size, Set<Integer> completedIndexes) {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(patientService, "overdueRetryAttempts", 3);
        try {
            List<CallRegister> completedRegisters = new ArrayList<>();
            for (int index : completedIndexes) {
                CallRegister register = new CallRegister();
                register.setId(1000L + index);
                register.setMemberId("m" + index);
                register.setEncounterId("enc-" + index);
                register.setAttempts(3);
                register.setIsCompleted(true);
                completedRegisters.add(register);
            }

            HealthFacility healthFacility = new HealthFacility();
            healthFacility.setFhirId("14");
            when(adminServiceApiInterface.getHealthFacilitiy(anyString(), eq(TestConstants.ONE),
                    eq(TestConstants.ONE))).thenReturn(healthFacility);
            when(fhirServiceApiInterface.getFollowUpListByUnionIds(anyString(), anyString(), any()))
                    .thenAnswer(invocation -> {
                        PatientRequestDTO upstream = invocation.getArgument(2);
                        int skip = upstream.getSkip();
                        int limit = upstream.getLimit() > 0 ? upstream.getLimit() : 15;
                        List<FollowUpListDTO> rows = new ArrayList<>();
                        for (int i = skip; i < Math.min(skip + limit, size); i++) {
                            FollowUpListDTO row = new FollowUpListDTO();
                            row.setMemberId("m" + i);
                            row.setEncounterId("enc-" + i);
                            rows.add(row);
                        }
                        boolean hasMore = size > skip + limit;
                        return new ResponseListDTO<>(rows, (long) skip + rows.size() + (hasMore ? 1 : 0));
                    });
            when(callRegisterRepository.findByEncounterIdInAndTypeAndIsDeletedFalse(any(),
                    eq(AppointmentType.MEDICAL_REVIEW))).thenAnswer(invocation -> {
                        List<String> encounterIds = invocation.getArgument(0);
                        return completedRegisters.stream()
                                .filter(register -> encounterIds.contains(register.getEncounterId()))
                                .toList();
                    });
            when(callRegisterRepository.findByMemberIdInAndTypeAndIsDeletedFalseAndIsCompletedFalse(any(),
                    eq(AppointmentType.MEDICAL_REVIEW))).thenReturn(Collections.emptyList());
            when(callRegisterRepository.findByMemberIdInAndTypeAndIsDeletedFalseAndIsCompletedTrue(any(),
                    eq(AppointmentType.MEDICAL_REVIEW))).thenAnswer(invocation -> {
                        List<String> memberIds = invocation.getArgument(0);
                        return completedRegisters.stream()
                                .filter(register -> memberIds.contains(register.getMemberId()))
                                .toList();
                    });

            List<String> received = new ArrayList<>();
            int loadedCount = 0;
            long totalCount;
            int requests = 0;
            do {
                PatientRequestDTO request = new PatientRequestDTO();
                request.setFollowUpType(Constants.OVERDUE);
                request.setSkip(loadedCount);
                request.setLimit(15);
                ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);
                Assertions.assertEquals(loadedCount, request.getSkip(), "client skip must be restored");
                Assertions.assertEquals(15, request.getLimit(), "client limit must be restored");
                Assertions.assertTrue(response.getData().size() <= 15);
                if (response.getTotalCount() > loadedCount + response.getData().size()) {
                    Assertions.assertEquals(15, response.getData().size(),
                            "a page that reports more rows must be full");
                }
                response.getData().forEach(row -> received.add(row.getMemberId()));
                loadedCount += response.getData().size();
                totalCount = response.getTotalCount();
                Assertions.assertTrue(++requests < 20, "paging did not terminate");
            } while (loadedCount < totalCount);

            Assertions.assertEquals(new HashSet<>(received).size(), received.size(),
                    "duplicate patients: " + received);
            return received;
        } finally {
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void getFollowUpListByUnionIds_screenedFollowUpType_setsReferredDateSinceFromScreeningDateTimePlusReferralDays() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(patientService, "screeningRetryAttempts", 3);
        ReflectionTestUtils.setField(patientService, "followupReferralInDays", 2);

        PatientRequestDTO request = new PatientRequestDTO();
        request.setUnionId(List.of(41L));
        request.setFollowUpType(Constants.SCREENED);

        Date screeningDateTime = DateUtil.formatDate("2026-01-15T10:00:00", Constants.MEDICAL_REVIEW_DATE_FORMAT);
        FollowUpListDTO followUp = new FollowUpListDTO();
        followUp.setMemberId("498764");
        followUp.setEncounterId("enc-1");
        followUp.setScreeningDateTime(screeningDateTime);
        ResponseListDTO<FollowUpListDTO> fhirResponse = new ResponseListDTO<>(List.of(followUp), 1L);

        when(fhirServiceApiInterface.getFollowUpListByUnionIds(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                request)).thenReturn(fhirResponse);
        when(callRegisterRepository.findByEncounterIdInAndTypeInAndIsDeletedFalse(any(), any()))
                .thenReturn(Collections.emptyList());
        when(callRegisterRepository.findByMemberIdInAndTypeInAndIsDeletedFalse(any(), any()))
                .thenReturn(Collections.emptyList());

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Date expectedReferralDate = DateUtil.addDate(screeningDateTime, 2);
        Assertions.assertEquals(DateUtil.ConvertDateToString(expectedReferralDate),
                response.getData().get(0).getReferredDateSince());
        TestDataProvider.cleanUp();
    }

    @Test
    void getFollowUpListByUnionIds_overdueFollowUpType_setsReferredDateSinceFromNextMedicalReviewDate() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(patientService, "overdueRetryAttempts", 3);
        ReflectionTestUtils.setField(patientService, "followupReferralInDays", 2);

        PatientRequestDTO request = new PatientRequestDTO();
        request.setUnionId(List.of(41L));
        request.setFollowUpType(Constants.OVERDUE);

        Date nextMedicalReviewDate = DateUtil.formatDate("2026-01-10T10:00:00", Constants.MEDICAL_REVIEW_DATE_FORMAT);
        FollowUpListDTO followUp = new FollowUpListDTO();
        followUp.setMemberId("498764");
        followUp.setEncounterId("enc-1");
        followUp.setNextMedicalReviewDate(nextMedicalReviewDate);
        ResponseListDTO<FollowUpListDTO> fhirResponse = new ResponseListDTO<>(List.of(followUp), 1L);

        HealthFacility healthFacility = new HealthFacility();
        healthFacility.setFhirId("14");
        when(adminServiceApiInterface.getHealthFacilitiy(anyString(), eq(TestConstants.ONE), eq(TestConstants.ONE)))
                .thenReturn(healthFacility);
        when(fhirServiceApiInterface.getFollowUpListByUnionIds(anyString(), anyString(),
                argThat(req -> "14".equals(req.getSiteId())
                        && Objects.isNull(req.getUnionId())
                        && Constants.OVERDUE.equals(req.getFollowUpType()))))
                .thenReturn(fhirResponse);
        when(callRegisterRepository.findByEncounterIdInAndTypeAndIsDeletedFalse(any(), any()))
                .thenReturn(Collections.emptyList());
        when(callRegisterRepository.findByMemberIdInAndTypeAndIsDeletedFalseAndIsCompletedFalse(any(), any()))
                .thenReturn(Collections.emptyList());

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(DateUtil.ConvertDateToString(nextMedicalReviewDate),
                response.getData().get(0).getReferredDateSince());
        TestDataProvider.cleanUp();
    }

    @Test
    void getReferralTickets() {
        //given
        TestDataProvider.init();
        RequestDTO patientRequestDTO = new RequestDTO();
        TestDataProvider.getStaticMock();

        //then
        List<ReferralTicketDTO> response = patientService.getReferralTickets(patientRequestDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void testCreatePregnancyDetails() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        PregnancyDetailsDTO pregnancyDetailsDTO = new PregnancyDetailsDTO();
        pregnancyDetailsDTO.setMemberReference("123");
        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.createPregnancyDetails(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), pregnancyDetailsDTO)).thenReturn(pregnancyDetailsDTO);
        PregnancyDetailsDTO pregnancyDetails = patientService.createPregnancyDetails(pregnancyDetailsDTO);
        Assertions.assertEquals(pregnancyDetailsDTO.getMemberReference(), pregnancyDetails.getMemberReference());
        TestDataProvider.cleanUp();
    }

    @Test
    void testGetPregnancyDetails() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId("123");
        requestDTO.setMemberReference("123");
        requestDTO.setId("123");
        //when
        TestDataProvider.getStaticMock();
        when(fhirServiceApiInterface.getPregnancyDetails(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO)).thenReturn(new PregnancyDetailsDTO());
        PregnancyDetailsDTO pregnancyDetails = patientService.getPregnancyDetails(requestDTO);
        Assertions.assertNotNull(pregnancyDetails);
        TestDataProvider.cleanUp();
    }
}

