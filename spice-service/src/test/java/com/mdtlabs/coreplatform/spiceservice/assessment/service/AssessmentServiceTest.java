package com.mdtlabs.coreplatform.spiceservice.assessment.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.InAppNotificationDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.OfflineSyncLogDTO;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.NotificationApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.OfflineApiInterface;
import com.mdtlabs.coreplatform.spiceservice.assessment.service.impl.AssessmentServiceImpl;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.MetaUtils;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PncNeonatalDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import com.mdtlabs.coreplatform.spiceservice.common.dto.SummaryDTO;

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
class AssessmentServiceTest {
    @InjectMocks
    private AssessmentServiceImpl assessmentService;

    @Mock
    private FhirServiceApiInterface fhirServiceApiInterface;

    @Mock
    private NotificationApiInterface notificationApiInterface;

    @Mock
    private FollowUpService followUpService;

    @Mock
    private MetaUtils metaUtils;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private OfflineApiInterface offlineApiInterface;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(assessmentService, "objectMapper", objectMapper);
        ReflectionTestUtils.setField(assessmentService, "offlineApiInterface", offlineApiInterface);
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
    }

    @AfterEach
    void tearDown() {
        TestDataProvider.cleanUp();
    }

    @Test
    void createAssessment_whenCommunityType_shouldProcessSuccessfully() {
        // Given
        AssessmentDTO inputDTO = new AssessmentDTO();
        inputDTO.setAssessmentType("COMMUNITY");
        inputDTO.setPatientId("1");
        inputDTO.setAssessmentOrganizationId("1");
        inputDTO.setMemberReference("member-1");
        inputDTO.setReferralTicketType("REFERRED");
        inputDTO.setAssessmentTakenOn(new Date());
        
        Map<String, String> assessmentLocation = new HashMap<>();
        assessmentLocation.put("assessmentCategory", "category1");
        assessmentLocation.put("assessmentLocationType", "DOOR_TO_DOOR");
        inputDTO.setAssessmentLocation(assessmentLocation);

        EncounterDetailsDTO encounterDTO = new EncounterDetailsDTO();
        encounterDTO.setProvenance(new ProvenanceDTO());
        encounterDTO.getProvenance().setOrganizationId("1");
        inputDTO.setEncounter(encounterDTO);

        AssessmentDetailsDTO detailsDTO = new AssessmentDetailsDTO();
        detailsDTO.setPncNeonatal(new PncNeonatalDTO());
        inputDTO.setAssessmentDetails(detailsDTO);

        AssessmentDTO responseDTO = new AssessmentDTO();
        responseDTO.setId("1");
        responseDTO.setReferralTicketType("REFERRED");
        responseDTO.setAssessmentDetails(detailsDTO);
        responseDTO.setPatientId("1");
        responseDTO.setAssessmentOrganizationId("1");
        responseDTO.setMemberReference("member-1");
        responseDTO.setAssessmentTakenOn(new Date());
        responseDTO.setEncounter(encounterDTO);
        responseDTO.setAssessmentLocation(assessmentLocation);

        List<InAppNotificationDTO> notifications = new ArrayList<>();
        notifications.add(new InAppNotificationDTO());

        // Mock dependencies
        when(fhirServiceApiInterface.assessmentCreate(anyString(), anyString(), any(AssessmentDTO.class)))
            .thenReturn(responseDTO);
        when(followUpService.createFollowUp(any(FollowUpDTO.class)))
            .thenReturn(new FollowUpDTO());
        doNothing().when(notificationApiInterface).createInappNotification(anyString(), anyLong(), anyList());
        when(fhirServiceApiInterface.getMembers(anyString(), anyString(), anyList()))
            .thenReturn(ResponseEntity.ok(new ArrayList<>()));
        when(offlineApiInterface.saveOfflineSyncLog(anyString(), anyString(), any(OfflineSyncLogDTO.class)))
            .thenReturn(true);

        // When
        AssessmentDTO result = assessmentService.createAssessment(inputDTO);

        // Then
        assertNotNull(result);
        assertEquals("1", result.getId());
        assertEquals("REFERRED", result.getReferralTicketType());

        // Verify interactions
        verify(fhirServiceApiInterface, times(1))
            .assessmentCreate(anyString(), anyString(), any(AssessmentDTO.class));
    }

    @Test
    void createAssessment_whenCommunityTypeWithoutNotifications_shouldNotCallNotificationAPI() {
        // Given
        AssessmentDTO inputDTO = new AssessmentDTO();
        inputDTO.setAssessmentType("COMMUNITY");
        inputDTO.setPatientId("1");
        inputDTO.setAssessmentOrganizationId("1");
        inputDTO.setMemberReference("member-1");
        inputDTO.setAssessmentTakenOn(new Date());

        Map<String, String> assessmentLocation = new HashMap<>();
        assessmentLocation.put("assessmentCategory", "category1");
        assessmentLocation.put("assessmentLocationType", "DOOR_TO_DOOR");
        inputDTO.setAssessmentLocation(assessmentLocation);

        EncounterDetailsDTO encounterDTO = new EncounterDetailsDTO();
        encounterDTO.setProvenance(new ProvenanceDTO());
        encounterDTO.getProvenance().setOrganizationId("1");
        inputDTO.setEncounter(encounterDTO);

        AssessmentDetailsDTO detailsDTO = new AssessmentDetailsDTO();
        inputDTO.setAssessmentDetails(detailsDTO);

        AssessmentDTO responseDTO = new AssessmentDTO();
        responseDTO.setId("1");
        responseDTO.setReferralTicketType("REFERRED");
        responseDTO.setAssessmentDetails(detailsDTO);
        responseDTO.setPatientId("1");
        responseDTO.setAssessmentOrganizationId("1");
        responseDTO.setMemberReference("member-1");
        responseDTO.setAssessmentTakenOn(new Date());
        responseDTO.setEncounter(encounterDTO);
        responseDTO.setAssessmentLocation(assessmentLocation);

        // Mock dependencies
        when(fhirServiceApiInterface.assessmentCreate(anyString(), anyString(), any(AssessmentDTO.class)))
            .thenReturn(responseDTO);
        when(followUpService.createFollowUp(any(FollowUpDTO.class)))
            .thenReturn(new FollowUpDTO());
        when(offlineApiInterface.saveOfflineSyncLog(anyString(), anyString(), any(OfflineSyncLogDTO.class)))
            .thenReturn(true);
        when(fhirServiceApiInterface.getMembers(anyString(), anyString(), anyList()))
            .thenReturn(ResponseEntity.ok(new ArrayList<>()));

        // When
        AssessmentDTO result = assessmentService.createAssessment(inputDTO);

        // Then
        assertNotNull(result);
        assertEquals("1", result.getId());
        assertEquals("REFERRED", result.getReferralTicketType());

        // Verify no notification was sent
        verify(notificationApiInterface, never())
            .createInappNotification(anyString(), anyLong(), anyList());
    }
}
