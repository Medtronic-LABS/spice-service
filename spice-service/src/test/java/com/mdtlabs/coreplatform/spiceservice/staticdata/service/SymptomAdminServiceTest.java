package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Culture;
import com.mdtlabs.coreplatform.spiceservice.common.ConfigVersionService;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaCategoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.SymptomEditDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.SymptomValueDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.Symptom;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.CultureRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.SymptomRepository;

/** UHIS-3249: only the label and order of a symptom can change; the name never does. */
class SymptomAdminServiceTest {

    private final SymptomRepository symptoms = mock(SymptomRepository.class);
    private final CultureRepository cultures = mock(CultureRepository.class);
    private final ConfigVersionService version = mock(ConfigVersionService.class);
    private final SymptomAdminService service = new SymptomAdminService(symptoms, cultures, version);

    private Symptom first;
    private Symptom second;

    @BeforeEach
    void setUp() {
        UserContextDTO user = new UserContextDTO();
        user.setId(1L);
        user.setIsSuperUser(true);
        UserContextHolder.setUserDto(user);
        Culture bn = new Culture();
        bn.setCode("bn");
        when(cultures.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(List.of(bn));
        first = symptom(2L, "Headache", "ancSigns", 2L);
        second = symptom(1L, "No symptoms", "ancSigns", 1L);
        Symptom other = symptom(3L, "Cough", "illness", 1L);
        when(symptoms.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(List.of(first, second, other));
        when(symptoms.findById(2L)).thenReturn(Optional.of(first));
        when(symptoms.save(any(Symptom.class))).thenAnswer(call -> call.getArgument(0));
    }

    @AfterEach
    void clear() {
        UserContextHolder.clear();
    }

    private static Symptom symptom(Long id, String name, String type, Long order) {
        Symptom symptom = new Symptom();
        symptom.setId(id);
        symptom.setName(name);
        symptom.setType(type);
        symptom.setValue(name.toLowerCase());
        symptom.setDisplayOrder(order);
        return symptom;
    }

    @Test
    void typesAreCountedAndValuesComeInDisplayOrder() {
        assertEquals(List.of(new MetaCategoryDTO("ancSigns", 2, 2), new MetaCategoryDTO("illness", 1, 1)), service.types());
        assertEquals(List.of("No symptoms", "Headache"),
                service.values("ancSigns").stream().map(SymptomValueDTO::getName).toList());
        assertThrows(DataNotFoundException.class, () -> service.values("nope"));
    }

    @Test
    void labelAndOrderChangeButTheNameDoesNot() {
        SymptomEditDTO edit = new SymptomEditDTO();
        edit.setDisplayOrder(9L);
        edit.setDisplayValues(Map.of("bn", "মাথাব্যথা"));

        SymptomValueDTO result = service.update(2L, edit);

        InOrder order = inOrder(symptoms, version);
        order.verify(symptoms).save(first);
        order.verify(version).bump();
        assertEquals("Headache", result.getName());
        assertEquals(9L, result.getDisplayOrder());
        assertEquals(Map.of("bn", "মাথাব্যথা"), result.getDisplayValues());
    }

    @Test
    void anEditThatChangesNothingDoesNotSaveOrBump() {
        service.update(2L, new SymptomEditDTO());
        SymptomEditDTO same = new SymptomEditDTO();
        same.setDisplayOrder(2L);
        service.update(2L, same);

        verify(symptoms, never()).save(any());
        verify(version, never()).bump();
    }

    @Test
    void badLabelsAndUnknownSymptomsAreRejected() {
        SymptomEditDTO unknownCulture = new SymptomEditDTO();
        unknownCulture.setDisplayValues(Map.of("xx", "y"));
        assertThrows(BadRequestException.class, () -> service.update(2L, unknownCulture));
        SymptomEditDTO blank = new SymptomEditDTO();
        blank.setDisplayValues(Map.of("bn", " "));
        assertThrows(BadRequestException.class, () -> service.update(2L, blank));
        var symptomEditDTOInput = new SymptomEditDTO();
        assertThrows(DataNotFoundException.class, () -> service.update(99L, symptomEditDTOInput));
        verify(symptoms, never()).save(any());
    }

    @Test
    void everyCallNeedsSuperAdminOrSuperUser() {
        UserContextDTO sk = new UserContextDTO();
        sk.setId(2L);
        sk.setIsSuperUser(false);
        UserContextHolder.setUserDto(sk);

        assertThrows(ForbiddenException.class, service::types);
        assertThrows(ForbiddenException.class, () -> service.values("ancSigns"));
        var symptomEditDTOInput = new SymptomEditDTO();
        assertThrows(ForbiddenException.class, () -> service.update(2L, symptomEditDTOInput));
        verify(symptoms, never()).save(any());
    }
}
