package com.mdtlabs.coreplatform.adminservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mdtlabs.coreplatform.adminservice.model.dto.RegionOptionDTO;
import com.mdtlabs.coreplatform.adminservice.repository.ChiefdomRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DistrictRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DivisionRepository;
import com.mdtlabs.coreplatform.adminservice.repository.SubVillageRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.adminservice.service.impl.RegionLookupServiceImpl;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.District;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Division;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SubVillage;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;

@ExtendWith(MockitoExtension.class)
class RegionLookupServiceTest {

    @InjectMocks
    private RegionLookupServiceImpl service;

    @Mock
    private DivisionRepository divisionRepository;
    @Mock
    private DistrictRepository districtRepository;
    @Mock
    private ChiefdomRepository chiefdomRepository;
    @Mock
    private VillageRepository villageRepository;
    @Mock
    private SubVillageRepository subVillageRepository;

    @Test
    void getDivisionsReturnsAllWithoutUserScoping() {
        List<RegionOptionDTO> all = List.of(new RegionOptionDTO(1L, "Dhaka"), new RegionOptionDTO(2L, "Sylhet"));
        when(divisionRepository.findAllRegionOptions()).thenReturn(all);

        assertEquals(all, service.getDivisions());
    }

    @Test
    void getDistrictsReturnsOnlyChildrenOfDivision() {
        List<RegionOptionDTO> children = List.of(new RegionOptionDTO(10L, "Gazipur", 1L));
        when(divisionRepository.existsByIdAndIsDeletedFalseAndIsActiveTrue(1L)).thenReturn(true);
        when(districtRepository.findRegionOptionsByParentId(1L)).thenReturn(children);

        assertEquals(children, service.getDistricts(1L));
        verify(districtRepository, never()).findRegionOptionsByParentId(2L);
    }

    @Test
    void getUpazilasReturnsChildrenOfDistrict() {
        List<RegionOptionDTO> children = List.of(new RegionOptionDTO(20L, "Kaliakair", 10L));
        when(districtRepository.existsByIdAndIsDeletedFalseAndIsActiveTrue(10L)).thenReturn(true);
        when(chiefdomRepository.findRegionOptionsByParentId(10L)).thenReturn(children);

        assertEquals(children, service.getUpazilas(10L));
    }

    @Test
    void getUnionsReturnsChildrenOfUpazila() {
        List<RegionOptionDTO> children = List.of(new RegionOptionDTO(30L, "Boktarpur", 20L));
        when(chiefdomRepository.existsByIdAndIsDeletedFalseAndIsActiveTrue(20L)).thenReturn(true);
        when(villageRepository.findRegionOptionsByParentId(20L)).thenReturn(children);

        assertEquals(children, service.getUnions(20L));
    }

    @Test
    void getVillagesReturnsChildrenOfUnion() {
        List<RegionOptionDTO> children = List.of(new RegionOptionDTO(40L, "Char Para", 30L));
        when(villageRepository.existsByIdAndIsDeletedFalseAndIsActiveTrue(30L)).thenReturn(true);
        when(subVillageRepository.findRegionOptionsByParentId(30L)).thenReturn(children);

        assertEquals(children, service.getVillages(30L));
    }

    @Test
    void validParentWithNoChildrenReturnsEmptyList() {
        when(districtRepository.existsByIdAndIsDeletedFalseAndIsActiveTrue(10L)).thenReturn(true);
        when(chiefdomRepository.findRegionOptionsByParentId(10L)).thenReturn(List.of());

        assertTrue(service.getUpazilas(10L).isEmpty());
    }

    @Test
    void missingOrMalformedParentIdIsBadRequest() {
        assertThrows(BadRequestException.class, () -> service.getDistricts(null));
        assertThrows(BadRequestException.class, () -> service.getUpazilas(0L));
        assertThrows(BadRequestException.class, () -> service.getUnions(-5L));
        assertThrows(BadRequestException.class, () -> service.getVillages(null));
        verify(districtRepository, never()).findRegionOptionsByParentId(anyLong());
    }

    @Test
    void nonexistentParentIsNotFoundAndNeverQueriesChildren() {
        when(divisionRepository.existsByIdAndIsDeletedFalseAndIsActiveTrue(99L)).thenReturn(false);
        when(districtRepository.existsByIdAndIsDeletedFalseAndIsActiveTrue(99L)).thenReturn(false);
        when(chiefdomRepository.existsByIdAndIsDeletedFalseAndIsActiveTrue(99L)).thenReturn(false);
        when(villageRepository.existsByIdAndIsDeletedFalseAndIsActiveTrue(99L)).thenReturn(false);

        assertThrows(DataNotFoundException.class, () -> service.getDistricts(99L));
        assertThrows(DataNotFoundException.class, () -> service.getUpazilas(99L));
        assertThrows(DataNotFoundException.class, () -> service.getUnions(99L));
        assertThrows(DataNotFoundException.class, () -> service.getVillages(99L));
        verify(districtRepository, never()).findRegionOptionsByParentId(anyLong());
        verify(subVillageRepository, never()).findRegionOptionsByParentId(anyLong());
    }

    private void stubChain(Long division, Long district, Long upazila, Long union) {
        SubVillage village = new SubVillage();
        village.setVillageId(union);
        Village unionEntity = new Village();
        unionEntity.setChiefdomId(upazila);
        Chiefdom upazilaEntity = new Chiefdom();
        upazilaEntity.setDistrictId(district);
        District districtEntity = new District();
        districtEntity.setDivisionId(division);
        when(subVillageRepository.findById(5L)).thenReturn(Optional.of(village));
        when(villageRepository.findById(4L)).thenReturn(Optional.of(unionEntity));
        when(chiefdomRepository.findById(3L)).thenReturn(Optional.of(upazilaEntity));
        when(districtRepository.findById(2L)).thenReturn(Optional.of(districtEntity));
        when(divisionRepository.findById(1L)).thenReturn(Optional.of(new Division()));
    }

    @Test
    void hierarchyIsValidWhenEveryLevelLinksToItsParent() {
        stubChain(1L, 2L, 3L, 4L);

        assertTrue(service.isValidHierarchy(1L, 2L, 3L, 4L, 5L));
    }

    @Test
    void hierarchyIsInvalidWhenAnyLinkIsBroken() {
        SubVillage village = new SubVillage();
        village.setVillageId(99L);
        when(subVillageRepository.findById(5L)).thenReturn(Optional.of(village));

        assertFalse(service.isValidHierarchy(1L, 2L, 3L, 4L, 5L));
    }

    @Test
    void hierarchyIsInvalidWhenLocationMissingOrInactive() {
        when(subVillageRepository.findById(5L)).thenReturn(Optional.empty());
        assertFalse(service.isValidHierarchy(1L, 2L, 3L, 4L, 5L));

        SubVillage inactive = new SubVillage();
        inactive.setVillageId(4L);
        inactive.setActive(false);
        when(subVillageRepository.findById(5L)).thenReturn(Optional.of(inactive));
        assertFalse(service.isValidHierarchy(1L, 2L, 3L, 4L, 5L));
    }

    @Test
    void hierarchyRequiresAllFiveIds() {
        assertThrows(BadRequestException.class, () -> service.isValidHierarchy(null, 2L, 3L, 4L, 5L));
        assertThrows(BadRequestException.class, () -> service.isValidHierarchy(1L, 2L, 3L, 4L, null));
    }
}
