package com.mdtlabs.coreplatform.adminservice.service.impl;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.annotation.Transactional;

import com.mdtlabs.coreplatform.adminservice.model.dto.MedicationDTO;
import com.mdtlabs.coreplatform.adminservice.model.entity.Medication;
import com.mdtlabs.coreplatform.adminservice.repository.ClassificationRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DosageFormRepository;
import com.mdtlabs.coreplatform.adminservice.repository.GroupRepository;
import com.mdtlabs.coreplatform.adminservice.repository.MedicationRepository;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;

/**
 * Open-in-view related behaviour of {@link MedicationServiceImpl}: transaction boundaries and the finders used by
 * the entity-returning and the delete paths. The remaining behaviour is covered by MedicationServiceTest.
 */
@ExtendWith(MockitoExtension.class)
class MedicationServiceImplTest {

    @InjectMocks
    private MedicationServiceImpl service;

    @Mock
    private MedicationRepository medicationRepository;

    @Mock
    private ClassificationRepository classificationRepository;

    @Mock
    private DosageFormRepository dosageFormRepository;

    @Mock
    private GroupRepository groupRepository;

    private static Transactional transactional(String name, Class<?>... parameterTypes) throws NoSuchMethodException {
        Method method = MedicationServiceImpl.class.getMethod(name, parameterTypes);
        return method.getAnnotation(Transactional.class);
    }

    @Test
    void createIsTransactionalWithGroupsLoadedInTheSameTransaction() throws NoSuchMethodException {
        assertFalse(transactional("createMedication", List.class).readOnly());
    }

    @Test
    void readsThatMapLazyAssociationsAreReadOnly() throws NoSuchMethodException {
        assertTrue(transactional("getAllMedications", SearchRequestDTO.class).readOnly());
        assertTrue(transactional("searchMedicationByName", SearchRequestDTO.class).readOnly());
        assertTrue(transactional("getMedicationsByIds", List.class).readOnly());
        assertTrue(transactional("getMedicationDetailsByIds", List.class).readOnly());
        assertTrue(transactional("getRecommendedMedications", SearchRequestDTO.class).readOnly());
        assertTrue(transactional("getClassifications", Long.class).readOnly());
        assertTrue(transactional("getMedicationById", SearchRequestDTO.class).readOnly());
        assertTrue(transactional("getMedicationByName", SearchRequestDTO.class).readOnly());
        assertNull(transactional("updateMedication", MedicationDTO.class));
    }

    @Test
    void entityReturningReadsUseTheGraphFinders() {
        Medication medication = new Medication();
        SearchRequestDTO request = new SearchRequestDTO();
        request.setId(1L);
        request.setName("name");
        when(medicationRepository.findWithGroupsByIdAndIsDeletedFalseAndIsActiveTrue(1L)).thenReturn(medication);
        when(medicationRepository.findWithGroupsByNameAndIsDeletedFalseAndIsActiveTrue("name"))
                .thenReturn(medication);

        assertSame(medication, service.getMedicationById(request));
        assertSame(medication, service.getMedicationByName(request));
        verify(medicationRepository, never()).findByIdAndIsDeletedFalseAndIsActiveTrue(1L);
    }

    @Test
    void deleteKeepsUsingThePlainFinder() {
        Medication medication = new Medication();
        SearchRequestDTO request = new SearchRequestDTO();
        request.setId(1L);
        when(medicationRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(1L)).thenReturn(medication);
        when(medicationRepository.save(medication)).thenReturn(medication);

        assertTrue(service.deleteMedicationById(request));

        assertTrue(medication.isDeleted());
        assertFalse(medication.isActive());
        verify(medicationRepository, never())
                .findWithGroupsByIdAndIsDeletedFalseAndIsActiveTrue(1L);
    }
}
