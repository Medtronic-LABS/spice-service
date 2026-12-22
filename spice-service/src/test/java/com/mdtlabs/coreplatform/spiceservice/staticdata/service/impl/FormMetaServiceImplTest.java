package com.mdtlabs.coreplatform.spiceservice.staticdata.service.impl;

import com.mdtlabs.coreplatform.spiceservice.common.CommonUtil;
import com.mdtlabs.coreplatform.spiceservice.common.ConfigVersionService;
import com.mdtlabs.coreplatform.spiceservice.common.model.FormMetaUi;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.FormMetaUiRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.OptionalLong;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FormMetaServiceImplTest {

    @Mock
    private FormMetaUiRepository formMetaUiRepository;

    @Mock
    private ConfigVersionService configVersionService;

    @InjectMocks
    private  FormMetaServiceImpl formMetaService;

    @Test
    void versionedModeReloadsOnlyWhenVersionMoves() {
        FormMetaUi form = new FormMetaUi();
        form.setFormName("household");
        when(configVersionService.isEnabled()).thenReturn(true);
        when(configVersionService.current()).thenReturn(OptionalLong.of(1));
        when(formMetaUiRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(List.of(form));
        assertSame(form, formMetaService.getMetaForms("household"));
        assertEquals(1, formMetaService.getMetaForms().size());
        verify(formMetaUiRepository, times(1)).findByIsDeletedFalseAndIsActiveTrue();
        when(configVersionService.current()).thenReturn(OptionalLong.of(2));
        formMetaService.getMetaForms();
        verify(formMetaUiRepository, times(2)).findByIsDeletedFalseAndIsActiveTrue();
        assertNull(formMetaService.getMetaForms("missing"));
    }

    @Test
    void versionedModeRedisDownKeepsLastGoodForms() {
        when(configVersionService.isEnabled()).thenReturn(true);
        when(configVersionService.current()).thenReturn(OptionalLong.of(1)).thenReturn(OptionalLong.empty());
        when(formMetaUiRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(List.of(new FormMetaUi()));
        formMetaService.getMetaForms();
        formMetaService.getMetaForms();
        verify(formMetaUiRepository, times(1)).findByIsDeletedFalseAndIsActiveTrue();
    }

    @Test
    void testGetMetaForms() {
        formMetaService.getMetaForms();
        verify(formMetaUiRepository, times(1)).findByIsDeletedFalseAndIsActiveTrue();
    }

    @Test
    void testGetMetaFormsWithValue() {
        List<FormMetaUi> formMetaUi = List.of(new FormMetaUi());
        CommonUtil.getCommonListsInstance().setFormMetaUis(formMetaUi);
        List<FormMetaUi> metaForms = formMetaService.getMetaForms();
        verify(formMetaUiRepository, times(0)).findByIsDeletedFalseAndIsActiveTrue();
        assertEquals(metaForms, formMetaUi);
    }

    @Test
    void testGetMetaFormsArgs() {
        FormMetaUi formMetaUi = new FormMetaUi();
        formMetaUi.setFormName("s");
        when(formMetaUiRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(List.of(formMetaUi));
        FormMetaUi metaForm = formMetaService.getMetaForms("s");
        verify(formMetaUiRepository, times(1)).findByIsDeletedFalseAndIsActiveTrue();
        assertEquals(metaForm, formMetaUi);
    }

}