package com.mdtlabs.coreplatform.spiceservice.staticdata.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Date;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FormMetaDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.FormMeta;

/** UHIS-3403: each form in the form-data payload carries when it last changed, so a newer copy can be told apart. */
class StaticDataServiceFormVersionTest {

    @BeforeEach
    void user() {
        UserContextDTO user = new UserContextDTO();
        user.setId(1L);
        UserContextHolder.setUserDto(user);
    }

    @AfterEach
    void clear() {
        UserContextHolder.clear();
    }

    private static FormMeta form(Date updatedAt) {
        FormMeta form = new FormMeta();
        form.setFormType("anc");
        form.setFormInput("{\"formLayout\":[]}");
        form.setUpdatedAt(updatedAt);
        return form;
    }

    @Test
    void versionIsTheLastChangedTimeInMillisAndTheRestStillMaps() {
        FormMetaDTO dto = StaticDataServiceImpl.toFormDto(new ModelMapper(), form(new Date(1_762_742_400_123L)));

        assertEquals(1_762_742_400_123L, dto.getVersion());
        assertEquals("anc", dto.getFormType());
        assertEquals("{\"formLayout\":[]}", dto.getFormInput());
    }

    @Test
    void aNewerSaveGivesAHigherVersion() {
        Long before = StaticDataServiceImpl.toFormDto(new ModelMapper(), form(new Date(1_000L))).getVersion();
        Long after = StaticDataServiceImpl.toFormDto(new ModelMapper(), form(new Date(2_000L))).getVersion();

        assertEquals(true, after > before);
    }

    @Test
    void aFormWithNoChangeTimeHasNoVersion() {
        assertNull(StaticDataServiceImpl.toFormDto(new ModelMapper(), form(null)).getVersion());
    }
}
