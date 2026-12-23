package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Culture;
import com.mdtlabs.coreplatform.spiceservice.common.ConfigVersionService;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaCategoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaValueDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaValueRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.Meta;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.CultureRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.MetaRepository;

/** UHIS-3247: list value write rules, the save-then-bump order, and writes that change nothing. */
class MetaValueAdminServiceTest {

    private static final String CATEGORY = "population_type";

    private final MetaRepository metas = mock(MetaRepository.class);
    private final CultureRepository cultures = mock(CultureRepository.class);
    private final ConfigVersionService version = mock(ConfigVersionService.class);
    private final MetaValueAdminService service = new MetaValueAdminService(metas, cultures, version);

    private Meta existing;

    @BeforeEach
    void setUp() {
        UserContextDTO user = new UserContextDTO();
        user.setId(1L); // BaseEntity stamps createdBy from the context
        user.setIsSuperUser(true);
        UserContextHolder.setUserDto(user);
        Culture en = new Culture();
        en.setCode("en");
        Culture bn = new Culture();
        bn.setCode("bn");
        when(cultures.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(List.of(en, bn));
        existing = meta(3L, "General population", "generalPopulation", 1);
        existing.setType("T");
        existing.setAppTypes(List.of("COMMUNITY"));
        when(metas.findByCategoryAndIsDeletedFalseOrderByDisplayOrderAscIdAsc(CATEGORY))
                .thenReturn(List.of(existing, meta(4L, "Female Sex Worker", "femaleSexWorker", 2)));
        when(metas.findById(3L)).thenReturn(Optional.of(existing));
        when(metas.save(any(Meta.class))).thenAnswer(call -> call.getArgument(0));
    }

    @AfterEach
    void clear() {
        UserContextHolder.clear();
    }

    private static Meta meta(Long id, String name, String value, int order) {
        Meta meta = new Meta();
        meta.setId(id);
        meta.setCategory(CATEGORY);
        meta.setName(name);
        meta.setValue(value);
        meta.setDisplayOrder(order);
        return meta;
    }

    private static MetaValueRequestDTO request(String name) {
        MetaValueRequestDTO request = new MetaValueRequestDTO();
        request.setName(name);
        return request;
    }

    @Test
    void categoriesCountAllAndActiveValues() {
        Meta off = meta(5L, "x", "x", 1);
        off.setActive(false);
        Meta other = meta(6L, "y", "y", 1);
        other.setCategory("tb_status");
        when(metas.findByCategoryIsNotNullAndIsDeletedFalse()).thenReturn(List.of(existing, off, other));

        List<MetaCategoryDTO> categories = service.categories();

        assertEquals(List.of(new MetaCategoryDTO("population_type", 2, 1), new MetaCategoryDTO("tb_status", 1, 1)), categories);
    }

    @Test
    void valuesOfAnUnknownCategoryAreNotFound() {
        when(metas.findByCategoryAndIsDeletedFalseOrderByDisplayOrderAscIdAsc("nope")).thenReturn(List.of());
        assertThrows(DataNotFoundException.class, () -> service.values("nope"));
    }

    @Test
    void addedValueCopiesTypeAndAppTypesAndGoesLast() {
        MetaValueRequestDTO request = request(" Men who have sex with men ");
        request.setCategory(CATEGORY);
        request.setValue("msm");
        request.setDisplayValues(Map.of("bn", "পুরুষ"));

        MetaValueDTO created = service.create(request);

        ArgumentCaptor<Meta> saved = ArgumentCaptor.forClass(Meta.class);
        InOrder order = inOrder(metas, version);
        order.verify(metas).save(saved.capture());
        order.verify(version).bump();
        assertEquals("Men who have sex with men", saved.getValue().getName());
        assertEquals("T", saved.getValue().getType());
        assertEquals(List.of("COMMUNITY"), saved.getValue().getAppTypes());
        assertEquals(3, saved.getValue().getDisplayOrder());
        assertTrue(saved.getValue().isActive());
        assertEquals("msm", created.getValue());
    }

    @Test
    void addRejectsUnknownCategoryDuplicateValueAndBadLabels() {
        MetaValueRequestDTO newCategory = request("A");
        newCategory.setCategory("brand_new");
        newCategory.setValue("a");
        when(metas.findByCategoryAndIsDeletedFalseOrderByDisplayOrderAscIdAsc("brand_new")).thenReturn(List.of());
        assertThrows(BadRequestException.class, () -> service.create(newCategory));

        MetaValueRequestDTO duplicate = request("A");
        duplicate.setCategory(CATEGORY);
        duplicate.setValue("femaleSexWorker");
        assertThrows(BadRequestException.class, () -> service.create(duplicate));

        MetaValueRequestDTO noValue = request("A");
        noValue.setCategory(CATEGORY);
        assertThrows(BadRequestException.class, () -> service.create(noValue));

        MetaValueRequestDTO badCulture = request("A");
        badCulture.setCategory(CATEGORY);
        badCulture.setValue("a");
        badCulture.setDisplayValues(Map.of("xx", "A"));
        assertThrows(BadRequestException.class, () -> service.create(badCulture));
        badCulture.setDisplayValues(Map.of("bn", " "));
        assertThrows(BadRequestException.class, () -> service.create(badCulture));

        verify(metas, never()).save(any());
        verify(version, never()).bump();
    }

    @Test
    void editSavesThenBumpsAndKeepsTheValueKey() {
        MetaValueRequestDTO edit = request("General");
        edit.setValue("somethingElse"); // ignored: the key never changes
        edit.setDisplayValues(Map.of("bn", "সাধারণ"));
        edit.setDisplayOrder(5);

        MetaValueDTO result = service.update(3L, edit);

        InOrder order = inOrder(metas, version);
        order.verify(metas).save(existing);
        order.verify(version).bump();
        assertEquals("generalPopulation", result.getValue());
        assertEquals("General", result.getName());
        assertEquals(5, result.getDisplayOrder());
        assertEquals(Map.of("bn", "সাধারণ"), result.getDisplayValues());
    }

    @Test
    void deactivateAndReactivate() {
        MetaValueRequestDTO off = request("General population");
        off.setActive(false);
        assertFalse(service.update(3L, off).isActive());
        MetaValueRequestDTO on = request("General population");
        on.setActive(true);
        assertTrue(service.update(3L, on).isActive());
        verify(version, org.mockito.Mockito.times(2)).bump();
    }

    @Test
    void editThatChangesNothingDoesNotSaveOrBump() {
        MetaValueRequestDTO same = request("General population");
        same.setDisplayOrder(1);
        same.setActive(true);

        service.update(3L, same);
        service.update(3L, request("General population")); // fields left null are not changed

        verify(metas, never()).save(any());
        verify(version, never()).bump();
    }

    @Test
    void editOfAnUnknownOrDeletedValueIsNotFound() {
        var requestInput = request("A");
        assertThrows(DataNotFoundException.class, () -> service.update(99L, requestInput));
        Meta deleted = meta(7L, "x", "x", 1);
        deleted.setDeleted(true);
        when(metas.findById(7L)).thenReturn(Optional.of(deleted));
        var requestInput2 = request("A");
        assertThrows(DataNotFoundException.class, () -> service.update(7L, requestInput2));
        Meta uncategorised = meta(8L, "SK1", "sk1", 1);
        uncategorised.setCategory(null);
        when(metas.findById(8L)).thenReturn(Optional.of(uncategorised));
        var requestInput3 = request("A");
        assertThrows(DataNotFoundException.class, () -> service.update(8L, requestInput3));
    }

    @Test
    void everyCallNeedsSuperAdminOrSuperUser() {
        UserContextDTO sk = new UserContextDTO();
        sk.setId(2L);
        sk.setIsSuperUser(false);
        UserContextHolder.setUserDto(sk);

        assertThrows(ForbiddenException.class, service::categories);
        assertThrows(ForbiddenException.class, () -> service.values(CATEGORY));
        var requestInput = request("A");
        assertThrows(ForbiddenException.class, () -> service.create(requestInput));
        var requestInput2 = request("A");
        assertThrows(ForbiddenException.class, () -> service.update(3L, requestInput2));
        verify(metas, never()).save(any());
    }
}
