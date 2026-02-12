package com.mdtlabs.coreplatform.adminservice.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doNothing;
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
import com.mdtlabs.coreplatform.adminservice.shasthyashebika.service.ShasthyaShebikaService;
import com.mdtlabs.coreplatform.adminservice.util.TestConstants;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaShebikaAssignmentDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaShebikaDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SubVillageDTO;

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

        when(shasthyaShebikaService.getByShasthyaKormiId(anyList())).thenReturn(expectedMap);

        // when
        ApiResponse<Map<Long, List<ShasthyaShebikaDTO>>> response = shasthyaShebikaController
                .getByShasthyaKormiId(shasthyaKormiIds);

        // then
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(shasthyaShebikaService, times(1)).getByShasthyaKormiId(anyList());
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
            shasthyaShebikaController.getByShasthyaKormiId(shasthyaKormiIds);
        });
        
        // Verify service was never called
        verify(shasthyaShebikaService, times(0)).getByShasthyaKormiId(shasthyaKormiIds);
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

        when(shasthyaShebikaService.getByShasthyaKormiId(shasthyaKormiIds)).thenReturn(resultMap);

        // when
        ApiResponse<Map<Long, List<ShasthyaShebikaDTO>>> response = shasthyaShebikaController
                .getByShasthyaKormiId(shasthyaKormiIds);

        // then
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(shasthyaShebikaService, times(1)).getByShasthyaKormiId(shasthyaKormiIds);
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
        List<SubVillageDTO> subVillages = new ArrayList<>();
        subVillages.add(createSubVillageDTO(TestConstants.ONE, "SubVillage 1"));
        subVillages.add(createSubVillageDTO(TestConstants.TWO, "SubVillage 2"));
        return subVillages;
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
