package com.mdtlabs.coreplatform.adminservice.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import com.mdtlabs.coreplatform.adminservice.message.ApiResponse;
import com.mdtlabs.coreplatform.adminservice.model.dto.ShasthyaKormiWithShebikasRequestDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.ShasthyaKormiWithShebikasResponseDTO;
import com.mdtlabs.coreplatform.adminservice.shasthyashebika.service.ShasthyaShebikaService;
import com.mdtlabs.coreplatform.adminservice.util.TestConstants;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaShebikaAssignmentDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaShebikaDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SubVillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;

import com.mdtlabs.coreplatform.adminservice.model.dto.ShasthyaShebikaItemDTO;

/**
 * <p>
 * JUnit test class for ShasthyaShebikaController.
 * Tests all REST API endpoints for Shasthya Shebika management.
 * </p>
 *
 * @author UHIS Team
 * @since Feb 10, 2026
 */
@ExtendWith(MockitoExtension.class)
class ShasthyaShebikaControllerTest {

    @InjectMocks
    private ShasthyaShebikaController shasthyaShebikaController;

    @Mock
    private ShasthyaShebikaService shasthyaShebikaService;

    private ShasthyaShebikaAssignmentDTO assignmentDTO;
    private ShasthyaShebikaDTO shasthyaShebikaDTO;
    private List<SubVillageDTO> subVillages;

    @BeforeEach
    void setUp() {
        // Initialize test data
        assignmentDTO = createTestAssignmentDTO();
        shasthyaShebikaDTO = createTestShasthyaShebikaDTO();
        subVillages = createTestSubVillages();
    }

    /**
     * Test case for creating a new Shasthya Shebika.
     * Verifies that the controller returns an ApiResponse with CREATED status.
     */
    @Test
    void testCreateShasthyaShebika() {
        // given
        when(shasthyaShebikaService.createShasthyaShebika(any(ShasthyaShebikaAssignmentDTO.class)))
                .thenReturn(shasthyaShebikaDTO);

        // when
        ApiResponse<ShasthyaShebikaDTO> response = shasthyaShebikaController
                .createShasthyaShebika(assignmentDTO);

        // then
        assertNotNull(response);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        verify(shasthyaShebikaService, times(1)).createShasthyaShebika(any(ShasthyaShebikaAssignmentDTO.class));
    }

    /**
     * Test case for creating Shasthya Shebika with valid data.
     * Ensures the service is called with correct parameters.
     */
    @Test
    void testCreateShasthyaShebikaWithValidData() {
        // given
        assignmentDTO.setName("Test SS");
        assignmentDTO.setSsId("SS01");
        assignmentDTO.setShasthyaKormiId(TestConstants.ONE);
        assignmentDTO.setPhoneNumber("1234567890");

        when(shasthyaShebikaService.createShasthyaShebika(assignmentDTO))
                .thenReturn(shasthyaShebikaDTO);

        // when
        ApiResponse<ShasthyaShebikaDTO> response = shasthyaShebikaController
                .createShasthyaShebika(assignmentDTO);

        // then
        assertNotNull(response);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        verify(shasthyaShebikaService, times(1)).createShasthyaShebika(assignmentDTO);
    }

    /**
     * Test case for updating an existing Shasthya Shebika.
     * Verifies that the controller returns an ApiResponse with OK status.
     */
    @Test
    void testUpdateShasthyaShebika() {
        // given
        Long ssId = TestConstants.ONE;
        when(shasthyaShebikaService.updateShasthyaShebika(anyLong(), any(ShasthyaShebikaAssignmentDTO.class)))
                .thenReturn(shasthyaShebikaDTO);

        // when
        ApiResponse<ShasthyaShebikaDTO> response = shasthyaShebikaController
                .updateShasthyaShebika(ssId, assignmentDTO);

        // then
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(shasthyaShebikaService, times(1)).updateShasthyaShebika(anyLong(), any(ShasthyaShebikaAssignmentDTO.class));
    }

    /**
     * Test case for updating Shasthya Shebika with new sub-villages.
     * Ensures the service correctly handles sub-village reassignment.
     */
    @Test
    void testUpdateShasthyaShebikaWithNewSubVillages() {
        // given
        Long ssId = TestConstants.ONE;
        List<Long> newSubVillageIds = List.of(TestConstants.ONE, TestConstants.TWO);
        assignmentDTO.setSubVillageIds(newSubVillageIds);

        when(shasthyaShebikaService.updateShasthyaShebika(ssId, assignmentDTO))
                .thenReturn(shasthyaShebikaDTO);

        // when
        ApiResponse<ShasthyaShebikaDTO> response = shasthyaShebikaController
                .updateShasthyaShebika(ssId, assignmentDTO);

        // then
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(shasthyaShebikaService, times(1)).updateShasthyaShebika(ssId, assignmentDTO);
    }

    /**
     * Test case for getting Shasthya Shebikas by Shasthya Kormi user IDs.
     * Verifies that the controller returns a map grouped by SK user ID.
     */
    @Test
    void testGetByShasthyaKormiId() {
        // given
        List<Long> shasthyaKormiIds = List.of(TestConstants.ONE, TestConstants.TWO);
        Map<Long, List<ShasthyaShebikaDTO>> expectedMap = new HashMap<>();
        expectedMap.put(TestConstants.ONE, List.of(shasthyaShebikaDTO));
        expectedMap.put(TestConstants.TWO, new ArrayList<>());

        when(shasthyaShebikaService.getByShasthyaKormiIdList(anyList(), anyBoolean())).thenReturn(expectedMap);

        // when
        ApiResponse<Map<Long, List<ShasthyaShebikaDTO>>> response = shasthyaShebikaController
                .getByShasthyaKormiId(shasthyaKormiIds, false);

        // then
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(shasthyaShebikaService, times(1)).getByShasthyaKormiIdList(anyList(), eq(false));
    }

    /**
     * Test case for POST /by-shasthya-kormi-id with includeDeleted=true.
     * Ensures the flag is passed through to the service.
     */
    @Test
    void testGetByShasthyaKormiId_IncludeDeleted_PassedThrough() {
        List<Long> shasthyaKormiIds = List.of(TestConstants.ONE);
        Map<Long, List<ShasthyaShebikaDTO>> expectedMap = new HashMap<>();
        expectedMap.put(TestConstants.ONE, List.of(shasthyaShebikaDTO));
        when(shasthyaShebikaService.getByShasthyaKormiIdList(anyList(), anyBoolean())).thenReturn(expectedMap);

        ApiResponse<Map<Long, List<ShasthyaShebikaDTO>>> response = shasthyaShebikaController
                .getByShasthyaKormiId(shasthyaKormiIds, true);

        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(shasthyaShebikaService, times(1)).getByShasthyaKormiIdList(shasthyaKormiIds, true);
    }

    /**
     * Test case for getting Shasthya Shebikas by empty SK user ID list.
     * Ensures the controller throws BadRequestException for empty input.
     */
    @Test
    void testGetByShasthyaKormiIdWithEmptyList() {
        // given
        List<Long> shasthyaKormiIds = new ArrayList<>();

        // when & then
        assertThrows(BadRequestException.class, () -> {
            shasthyaShebikaController.getByShasthyaKormiId(shasthyaKormiIds, false);
        });

        // Verify service was never called
        verify(shasthyaShebikaService, times(0)).getByShasthyaKormiIdList(anyList(), anyBoolean());
    }

    /**
     * Test case for POST /by-shasthya-kormi-id with null list.
     * Ensures the controller throws BadRequestException for null input.
     */
    @Test
    void testGetByShasthyaKormiId_NullList_ThrowsBadRequest() {
        assertThrows(BadRequestException.class, () ->
                shasthyaShebikaController.getByShasthyaKormiId((List<Long>) null, false));
        verify(shasthyaShebikaService, times(0)).getByShasthyaKormiIdList(anyList(), anyBoolean());
    }

    /**
     * Test case for getting Shasthya Shebikas by single SK user ID.
     * Verifies that batch retrieval works for a single user.
     */
    @Test
    void testGetByShasthyaKormiIdWithSingleUser() {
        // given
        List<Long> shasthyaKormiIds = List.of(TestConstants.ONE);
        Map<Long, List<ShasthyaShebikaDTO>> resultMap = new HashMap<>();
        resultMap.put(TestConstants.ONE, List.of(shasthyaShebikaDTO));

        when(shasthyaShebikaService.getByShasthyaKormiIdList(shasthyaKormiIds, false)).thenReturn(resultMap);

        // when
        ApiResponse<Map<Long, List<ShasthyaShebikaDTO>>> response = shasthyaShebikaController
                .getByShasthyaKormiId(shasthyaKormiIds, false);

        // then
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(shasthyaShebikaService, times(1)).getByShasthyaKormiIdList(shasthyaKormiIds, false);
    }

    /**
     * Test case for getting sub-villages assigned to a Shasthya Shebika.
     * Verifies that the controller returns a list of SubVillageDTOs.
     */
    @Test
    void testGetSubVillagesBySsId() {
        // given
        Long ssId = TestConstants.ONE;
        when(shasthyaShebikaService.getSubVillagesBySsId(anyLong())).thenReturn(subVillages);

        // when
        ApiResponse<List<SubVillageDTO>> response = shasthyaShebikaController.getSubVillagesBySsId(ssId);

        // then
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(shasthyaShebikaService, times(1)).getSubVillagesBySsId(anyLong());
    }

    /**
     * Test case for getting sub-villages with null SS ID.
     * Ensures the controller throws BadRequestException for null input.
     */
    @Test
    void testGetSubVillagesBySsId_NullId_ThrowsBadRequest() {
        assertThrows(BadRequestException.class, () ->
                shasthyaShebikaController.getSubVillagesBySsId(null));
        verify(shasthyaShebikaService, times(0)).getSubVillagesBySsId(anyLong());
    }

    /**
     * Test case for getting sub-villages when SS has no assignments.
     * Ensures the controller handles empty results properly.
     */
    @Test
    void testGetSubVillagesBySsIdWithNoAssignments() {
        // given
        Long ssId = TestConstants.ONE;
        List<SubVillageDTO> emptyList = new ArrayList<>();

        when(shasthyaShebikaService.getSubVillagesBySsId(ssId)).thenReturn(emptyList);

        // when
        ApiResponse<List<SubVillageDTO>> response = shasthyaShebikaController.getSubVillagesBySsId(ssId);

        // then
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(shasthyaShebikaService, times(1)).getSubVillagesBySsId(ssId);
    }

    /**
     * Test case for getting sub-villages with multiple assignments.
     * Verifies that all sub-villages are returned correctly.
     */
    @Test
    void testGetSubVillagesBySsIdWithMultipleAssignments() {
        // given
        Long ssId = TestConstants.ONE;
        List<SubVillageDTO> multipleSubVillages = new ArrayList<>();
        multipleSubVillages.add(createSubVillageDTO(TestConstants.ONE, "SubVillage1"));
        multipleSubVillages.add(createSubVillageDTO(TestConstants.TWO, "SubVillage2"));
        multipleSubVillages.add(createSubVillageDTO(3L, "SubVillage3"));

        when(shasthyaShebikaService.getSubVillagesBySsId(ssId)).thenReturn(multipleSubVillages);

        // when
        ApiResponse<List<SubVillageDTO>> response = shasthyaShebikaController.getSubVillagesBySsId(ssId);

        // then
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(shasthyaShebikaService, times(1)).getSubVillagesBySsId(ssId);
    }

    /**
     * Test case for removing (soft deleting) Shasthya Shebikas.
     * Verifies that the controller handles deletion requests properly.
     */
    @Test
    void testRemoveShasthyaShebika() {
        // given
        List<Long> ssIds = List.of(TestConstants.ONE, TestConstants.TWO);
        doNothing().when(shasthyaShebikaService).removeShasthyaShebika(anyList());

        // when
        ApiResponse<Void> response = shasthyaShebikaController.removeShasthyaShebika(ssIds);

        // then
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(shasthyaShebikaService, times(1)).removeShasthyaShebika(anyList());
    }

    /**
     * Test case for removing a single Shasthya Shebika.
     * Ensures single record deletion works correctly.
     */
    @Test
    void testRemoveSingleShasthyaShebika() {
        // given
        List<Long> ssIds = List.of(TestConstants.ONE);
        doNothing().when(shasthyaShebikaService).removeShasthyaShebika(ssIds);

        // when
        ApiResponse<Void> response = shasthyaShebikaController.removeShasthyaShebika(ssIds);

        // then
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(shasthyaShebikaService, times(1)).removeShasthyaShebika(ssIds);
    }

    /**
     * Test case for removing multiple Shasthya Shebikas in bulk.
     * Verifies that bulk deletion is handled correctly.
     */
    @Test
    void testRemoveMultipleShasthyaShebikas() {
        // given
        List<Long> ssIds = List.of(TestConstants.ONE, TestConstants.TWO, 3L, 4L, 5L);
        doNothing().when(shasthyaShebikaService).removeShasthyaShebika(ssIds);

        // when
        ApiResponse<Void> response = shasthyaShebikaController.removeShasthyaShebika(ssIds);

        // then
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(shasthyaShebikaService, times(1)).removeShasthyaShebika(ssIds);
    }

    /**
     * Test case for removing Shasthya Shebikas with empty list.
     * Ensures the controller throws BadRequestException for empty deletion requests.
     */
    @Test
    void testRemoveShasthyaShebikaWithEmptyList() {
        // given
        List<Long> emptyList = new ArrayList<>();

        // when & then
        assertThrows(BadRequestException.class, () -> {
            shasthyaShebikaController.removeShasthyaShebika(emptyList);
        });
        
        // Verify service was never called
        verify(shasthyaShebikaService, times(0)).removeShasthyaShebika(emptyList);
    }

    /**
     * Test case for removing Shasthya Shebikas with null list.
     * Ensures the controller throws BadRequestException for null input.
     */
    @Test
    void testRemoveShasthyaShebika_NullList_ThrowsBadRequest() {
        assertThrows(BadRequestException.class, () ->
                shasthyaShebikaController.removeShasthyaShebika(null));
        verify(shasthyaShebikaService, times(0)).removeShasthyaShebika(anyList());
    }

    /**
     * Test case for PUT /shasthya-shebika/remove-by-shasthya-kormi-id/{id}.
     * Verifies that the controller delegates the cascade removal to the service and returns OK.
     */
    @Test
    void testRemoveShasthyaShebikasByKormiId_Success() {
        // given
        doNothing().when(shasthyaShebikaService).removeShasthyaShebikasByKormiId(TestConstants.ONE);

        // when
        ApiResponse<Void> response = shasthyaShebikaController
                .removeShasthyaShebikasByKormiId(TestConstants.ONE);

        // then
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(shasthyaShebikaService, times(1)).removeShasthyaShebikasByKormiId(TestConstants.ONE);
    }

    /**
     * Test case for remove-by-shasthya-kormi-id with a null id.
     * Ensures the controller rejects the request before reaching the service.
     */
    @Test
    void testRemoveShasthyaShebikasByKormiId_NullId_ThrowsBadRequest() {
        assertThrows(BadRequestException.class, () ->
                shasthyaShebikaController.removeShasthyaShebikasByKormiId(null));

        verify(shasthyaShebikaService, times(0)).removeShasthyaShebikasByKormiId(anyLong());
    }

    /**
     * Test case for remove-by-shasthya-kormi-id when the service throws.
     * The caller (user-service) relies on the failure surfacing so SK deletion rolls back,
     * so the controller must not swallow it (also covers the catch block).
     */
    @Test
    void testRemoveShasthyaShebikasByKormiId_ServiceThrows_PropagatesException() {
        doThrow(new RuntimeException("Service error"))
                .when(shasthyaShebikaService).removeShasthyaShebikasByKormiId(TestConstants.ONE);

        assertThrows(RuntimeException.class, () ->
                shasthyaShebikaController.removeShasthyaShebikasByKormiId(TestConstants.ONE));
    }

    /**
     * Test case for POST /shasthya-shebika/kormi-with-shebikas (create Kormi with shebikas).
     * Verifies that the controller delegates to the service and returns CREATED with the result.
     */
    @Test
    void testCreateKormiWithShebikas_Success() {
        // given
        ShasthyaKormiWithShebikasRequestDTO request = new ShasthyaKormiWithShebikasRequestDTO();
        UserRequestDTO kormi = new UserRequestDTO();
        kormi.setUsername("kormi1");
        kormi.setFirstName("Kormi");
        request.setShasthyaKormi(kormi);
        request.setShasthyaShebikas(List.of(new ShasthyaShebikaItemDTO()));

        UserResponseDTO kormiResponse = new UserResponseDTO();
        kormiResponse.setId(TestConstants.ONE);
        kormiResponse.setUsername("kormi1");
        ShasthyaKormiWithShebikasResponseDTO serviceResult = new ShasthyaKormiWithShebikasResponseDTO(kormiResponse, List.of(shasthyaShebikaDTO));
        when(shasthyaShebikaService.createOrUpdateKormiWithShebikas(any(ShasthyaKormiWithShebikasRequestDTO.class))).thenReturn(serviceResult);

        // when
        ApiResponse<ShasthyaKormiWithShebikasResponseDTO> response = shasthyaShebikaController.createKormiWithShebikas(request);

        // then
        assertNotNull(response);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        verify(shasthyaShebikaService, times(1)).createOrUpdateKormiWithShebikas(any(ShasthyaKormiWithShebikasRequestDTO.class));
    }

    /**
     * Test case for POST /kormi-with-shebikas when Kormi has id (update path).
     * Verifies that the controller returns OK and USER_UPDATE success code.
     */
    @Test
    void testCreateKormiWithShebikas_WhenKormiHasId_ReturnsOK() {
        ShasthyaKormiWithShebikasRequestDTO request = new ShasthyaKormiWithShebikasRequestDTO();
        UserRequestDTO kormi = new UserRequestDTO();
        kormi.setId(TestConstants.ONE);
        kormi.setUsername("kormi1");
        request.setShasthyaKormi(kormi);
        request.setShasthyaShebikas(List.of());

        UserResponseDTO kormiResponse = new UserResponseDTO();
        kormiResponse.setId(TestConstants.ONE);
        ShasthyaKormiWithShebikasResponseDTO serviceResult = new ShasthyaKormiWithShebikasResponseDTO(kormiResponse, List.of());
        when(shasthyaShebikaService.createOrUpdateKormiWithShebikas(any(ShasthyaKormiWithShebikasRequestDTO.class))).thenReturn(serviceResult);

        ApiResponse<ShasthyaKormiWithShebikasResponseDTO> response = shasthyaShebikaController.createKormiWithShebikas(request);

        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(shasthyaShebikaService, times(1)).createOrUpdateKormiWithShebikas(any(ShasthyaKormiWithShebikasRequestDTO.class));
    }

    /**
     * Test case for createShasthyaShebika when service throws.
     * Ensures the controller propagates the exception (catch block coverage).
     */
    @Test
    void testCreateShasthyaShebika_ServiceThrows_PropagatesException() {
        when(shasthyaShebikaService.createShasthyaShebika(any(ShasthyaShebikaAssignmentDTO.class)))
                .thenThrow(new RuntimeException("Service error"));

        assertThrows(RuntimeException.class, () ->
                shasthyaShebikaController.createShasthyaShebika(assignmentDTO));
    }

    /**
     * Test case for updateShasthyaShebika when service throws.
     * Ensures the controller propagates the exception (catch block coverage).
     */
    @Test
    void testUpdateShasthyaShebika_ServiceThrows_PropagatesException() {
        when(shasthyaShebikaService.updateShasthyaShebika(anyLong(), any(ShasthyaShebikaAssignmentDTO.class)))
                .thenThrow(new RuntimeException("Service error"));

        assertThrows(RuntimeException.class, () ->
                shasthyaShebikaController.updateShasthyaShebika(TestConstants.ONE, assignmentDTO));
    }

    /**
     * Test case for getSubVillagesBySsId when service throws.
     * Ensures the controller propagates the exception (catch block coverage).
     */
    @Test
    void testGetSubVillagesBySsId_ServiceThrows_PropagatesException() {
        when(shasthyaShebikaService.getSubVillagesBySsId(TestConstants.ONE))
                .thenThrow(new RuntimeException("Service error"));

        assertThrows(RuntimeException.class, () ->
                shasthyaShebikaController.getSubVillagesBySsId(TestConstants.ONE));
    }

    /**
     * Test case for getByShasthyaKormiId (POST list) when service throws.
     * Ensures the controller propagates the exception (catch block coverage).
     */
    @Test
    void testGetByShasthyaKormiId_List_ServiceThrows_PropagatesException() {
        when(shasthyaShebikaService.getByShasthyaKormiIdList(anyList(), anyBoolean()))
                .thenThrow(new RuntimeException("Service error"));

        List<Long> kormiIds = List.of(TestConstants.ONE);
        assertThrows(RuntimeException.class, () ->
                shasthyaShebikaController.getByShasthyaKormiId(kormiIds, false));
    }

    /**
     * Test case for getByShasthyaKormiId (GET single id) when service throws.
     * Ensures the controller propagates the exception (catch block coverage).
     */
    @Test
    void testGetByShasthyaKormiId_SingleId_ServiceThrows_PropagatesException() {
        when(shasthyaShebikaService.getByShasthyaKormiId(TestConstants.ONE))
                .thenThrow(new RuntimeException("Service error"));

        assertThrows(RuntimeException.class, () ->
                shasthyaShebikaController.getByShasthyaKormiId(TestConstants.ONE));
    }

    /**
     * Test case for removeShasthyaShebika when service throws.
     * Ensures the controller propagates the exception (catch block coverage).
     */
    @Test
    void testRemoveShasthyaShebika_ServiceThrows_PropagatesException() {
        doThrow(new RuntimeException("Service error"))
                .when(shasthyaShebikaService).removeShasthyaShebika(anyList());

        List<Long> ssIds = List.of(TestConstants.ONE);
        assertThrows(RuntimeException.class, () ->
                shasthyaShebikaController.removeShasthyaShebika(ssIds));
    }

    /**
     * Test case for createKormiWithShebikas when service throws.
     * Ensures the controller propagates the exception (catch block coverage).
     */
    @Test
    void testCreateKormiWithShebikas_ServiceThrows_PropagatesException() {
        ShasthyaKormiWithShebikasRequestDTO request = new ShasthyaKormiWithShebikasRequestDTO();
        request.setShasthyaKormi(new UserRequestDTO());
        request.setShasthyaShebikas(List.of());
        when(shasthyaShebikaService.createOrUpdateKormiWithShebikas(any(ShasthyaKormiWithShebikasRequestDTO.class)))
                .thenThrow(new RuntimeException("Service error"));

        assertThrows(RuntimeException.class, () ->
                shasthyaShebikaController.createKormiWithShebikas(request));
    }

    /**
     * Test case for updateKormiWithShebikas when service throws.
     * Ensures the controller propagates the exception (catch block coverage).
     */
    @Test
    void testUpdateKormiWithShebikas_ServiceThrows_PropagatesException() {
        ShasthyaKormiWithShebikasRequestDTO request = new ShasthyaKormiWithShebikasRequestDTO();
        request.setShasthyaKormi(new UserRequestDTO());
        request.setShasthyaShebikas(List.of());
        when(shasthyaShebikaService.createOrUpdateKormiWithShebikas(any(ShasthyaKormiWithShebikasRequestDTO.class)))
                .thenThrow(new RuntimeException("Service error"));

        assertThrows(RuntimeException.class, () ->
                shasthyaShebikaController.updateKormiWithShebikas(request));
    }

    /**
     * Test case for PUT /shasthya-shebika/kormi-with-shebikas (update Kormi with shebikas).
     * Verifies that the controller delegates to the service and returns OK with the result.
     */
    @Test
    void testUpdateKormiWithShebikas_Success() {
        // given
        ShasthyaKormiWithShebikasRequestDTO request = new ShasthyaKormiWithShebikasRequestDTO();
        UserRequestDTO kormi = new UserRequestDTO();
        kormi.setId(TestConstants.ONE);
        kormi.setUsername("kormi1");
        request.setShasthyaKormi(kormi);
        request.setShasthyaShebikas(List.of(new ShasthyaShebikaItemDTO()));

        UserResponseDTO kormiResponse = new UserResponseDTO();
        kormiResponse.setId(TestConstants.ONE);
        ShasthyaKormiWithShebikasResponseDTO serviceResult = new ShasthyaKormiWithShebikasResponseDTO(kormiResponse, List.of(shasthyaShebikaDTO));
        when(shasthyaShebikaService.createOrUpdateKormiWithShebikas(any(ShasthyaKormiWithShebikasRequestDTO.class))).thenReturn(serviceResult);

        // when
        ApiResponse<ShasthyaKormiWithShebikasResponseDTO> response = shasthyaShebikaController.updateKormiWithShebikas(request);

        // then
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        verify(shasthyaShebikaService, times(1)).createOrUpdateKormiWithShebikas(any(ShasthyaKormiWithShebikasRequestDTO.class));
    }

    // ========== Helper Methods for Test Data Creation ==========

    /**
     * Creates a test ShasthyaShebikaAssignmentDTO with sample data.
     */
    private ShasthyaShebikaAssignmentDTO createTestAssignmentDTO() {
        ShasthyaShebikaAssignmentDTO dto = new ShasthyaShebikaAssignmentDTO();
        dto.setName("Test Shasthya Shebika");
        dto.setPhoneNumber("1234567890");
        dto.setSsId("SS01");
        dto.setShasthyaKormiId(TestConstants.ONE);
        dto.setSubVillageIds(List.of(TestConstants.ONE, TestConstants.TWO));
        return dto;
    }

    /**
     * Creates a test ShasthyaShebikaDTO with sample data.
     */
    private ShasthyaShebikaDTO createTestShasthyaShebikaDTO() {
        ShasthyaShebikaDTO dto = new ShasthyaShebikaDTO();
        dto.setId(TestConstants.ONE);
        dto.setName("Test Shasthya Shebika");
        dto.setPhoneNumber("1234567890");
        dto.setSsId("SS01");
        dto.setShasthyaKormiId(TestConstants.ONE);
        dto.setSubVillages(createTestSubVillages());
        return dto;
    }

    /**
     * Creates a list of test SubVillageDTOs.
     */
    private List<SubVillageDTO> createTestSubVillages() {
        List<SubVillageDTO> testSubVillages = new ArrayList<>();
        testSubVillages.add(createSubVillageDTO(TestConstants.ONE, "SubVillage 1"));
        testSubVillages.add(createSubVillageDTO(TestConstants.TWO, "SubVillage 2"));
        return testSubVillages;
    }

    /**
     * Test case for getting Shasthya Shebikas by single SK user ID (GET endpoint).
     * Verifies that the controller returns a list of ShasthyaShebikaDTOs.
     */
    @Test
    void testGetByShasthyaKormiId_SingleUser_Success() {
        // given
        Long shasthyaKormiId = TestConstants.ONE;
        List<ShasthyaShebikaDTO> ssList = new ArrayList<>();
        ssList.add(shasthyaShebikaDTO);

        when(shasthyaShebikaService.getByShasthyaKormiId(shasthyaKormiId)).thenReturn(ssList);

        // when
        List<ShasthyaShebikaDTO> response = shasthyaShebikaController.getByShasthyaKormiId(shasthyaKormiId);

        // then
        assertNotNull(response);
        assertEquals(1, response.size());
        assertEquals(shasthyaShebikaDTO, response.get(0));
        verify(shasthyaShebikaService, times(1)).getByShasthyaKormiId(shasthyaKormiId);
    }

    /**
     * Test case for getting Shasthya Shebikas by single SK user ID with empty result.
     * Ensures the controller handles empty results properly.
     */
    @Test
    void testGetByShasthyaKormiId_SingleUser_EmptyResult() {
        // given
        Long shasthyaKormiId = TestConstants.ONE;
        List<ShasthyaShebikaDTO> emptyList = new ArrayList<>();

        when(shasthyaShebikaService.getByShasthyaKormiId(shasthyaKormiId)).thenReturn(emptyList);

        // when
        List<ShasthyaShebikaDTO> response = shasthyaShebikaController.getByShasthyaKormiId(shasthyaKormiId);

        // then
        assertNotNull(response);
        assertTrue(response.isEmpty());
        verify(shasthyaShebikaService, times(1)).getByShasthyaKormiId(shasthyaKormiId);
    }

    /**
     * Test case for getting Shasthya Shebikas by single SK user ID with null ID.
     * Ensures the controller throws BadRequestException for null input.
     */
    @Test
    void testGetByShasthyaKormiId_SingleUser_NullId() {
        // when & then
        assertThrows(BadRequestException.class, () -> {
            shasthyaShebikaController.getByShasthyaKormiId((Long) null);
        });

        // Verify service was never called
        verify(shasthyaShebikaService, times(0)).getByShasthyaKormiId(anyLong());
    }

    /**
     * Test case for getting Shasthya Shebikas by single SK user ID with multiple SS.
     * Verifies that all SS are returned correctly.
     */
    @Test
    void testGetByShasthyaKormiId_SingleUser_MultipleSS() {
        // given
        Long shasthyaKormiId = TestConstants.ONE;
        ShasthyaShebikaDTO ssDTO1 = new ShasthyaShebikaDTO();
        ssDTO1.setId(1L);
        ssDTO1.setName("SS 1");
        
        ShasthyaShebikaDTO ssDTO2 = new ShasthyaShebikaDTO();
        ssDTO2.setId(2L);
        ssDTO2.setName("SS 2");
        
        List<ShasthyaShebikaDTO> ssList = List.of(ssDTO1, ssDTO2);

        when(shasthyaShebikaService.getByShasthyaKormiId(shasthyaKormiId)).thenReturn(ssList);

        // when
        List<ShasthyaShebikaDTO> response = shasthyaShebikaController.getByShasthyaKormiId(shasthyaKormiId);

        // then
        assertNotNull(response);
        assertEquals(2, response.size());
        verify(shasthyaShebikaService, times(1)).getByShasthyaKormiId(shasthyaKormiId);
    }

    /**
     * Creates a single SubVillageDTO with given id and name.
     */
    private SubVillageDTO createSubVillageDTO(Long id, String name) {
        SubVillageDTO dto = new SubVillageDTO();
        dto.setId(id);
        dto.setName(name);
        return dto;
    }
}
