package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataConflictException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow;
import com.mdtlabs.coreplatform.spiceservice.common.ConfigVersionService;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ClinicalFormDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ClinicalFormEditDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.FormMeta;
import com.mdtlabs.coreplatform.spiceservice.common.model.ClinicalWorkflowManifest;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ClinicalWorkflowManifestRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.FormAuditRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.FormMetaRepository;

/** UHIS-3402: the admin can edit what is inside a form's fields, never which fields exist. */
class ClinicalFormAdminServiceTest {

    private static final String ANC = "{\"time\":1,\"formLayout\":["
            + "{\"id\":\"general\",\"viewType\":\"CardView\",\"title\":\"General\"},"
            + "{\"id\":\"weight\",\"viewType\":\"EditText\",\"family\":\"general\",\"title\":\"Weight\",\"titleCulture\":\"ওজন\"},"
            + "{\"id\":\"height\",\"viewType\":\"EditText\",\"family\":\"general\",\"title\":\"Height\"}]}";

    private final FormMetaRepository forms = mock(FormMetaRepository.class);
    private final ConfigVersionService version = mock(ConfigVersionService.class);
    private final FormAuditRepository audit = mock(FormAuditRepository.class);
    private final ClinicalWorkflowManifestRepository manifests = mock(ClinicalWorkflowManifestRepository.class);
    private final ClinicalFormAdminService service =
            new ClinicalFormAdminService(forms, version, audit, manifests, new WorkflowBuilderFeature(true),
                    SeededCatalog.catalog());
    /** The Phase 3 direct save, used only while the Workflow Builder is off (with it on, every direct save is refused). */
    private final ClinicalFormAdminService direct =
            new ClinicalFormAdminService(forms, version, audit, manifests, new WorkflowBuilderFeature(false),
                    SeededCatalog.catalog());

    private FormMeta anc;

    @BeforeEach
    void setUp() {
        UserContextDTO user = new UserContextDTO();
        user.setId(1L);
        user.setIsSuperUser(true);
        UserContextHolder.setUserDto(user);
        ClinicalWorkflow rmnch = new ClinicalWorkflow();
        rmnch.setId(4L);
        rmnch.setWorkflowName("RMNCH");
        anc = form(23L, "pncNeonatal", rmnch, ANC);
        FormMeta registration = form(16L, "household_registration", null, "{\"formLayout\":[]}");
        when(forms.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(List.of(anc, registration));
        when(forms.save(any(FormMeta.class))).thenAnswer(call -> call.getArgument(0));
        when(audit.lastEdits()).thenReturn(List.of());
        when(manifests.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(List.of());
    }

    @AfterEach
    void clear() {
        UserContextHolder.clear();
    }

    private static FormMeta form(Long id, String type, ClinicalWorkflow workflow, String json) {
        FormMeta form = new FormMeta();
        form.setId(id);
        form.setFormType(type);
        form.setClinicalWorkflow(workflow);
        form.setFormInput(json);
        return form;
    }

    private static ClinicalFormEditDTO edit(String json) {
        ClinicalFormEditDTO dto = new ClinicalFormEditDTO();
        dto.setFormInput(json);
        return dto;
    }

    @Test
    void theWorkflowsScreenGetsTheSameListWithTheBuilderOnOrOff() {
        ClinicalFormAdminService off = new ClinicalFormAdminService(forms, version, audit, manifests,
                new WorkflowBuilderFeature(false), SeededCatalog.catalog());

        assertEquals(SeededCatalog.ENTRIES, service.workflows());
        assertEquals(SeededCatalog.ENTRIES, off.workflows());
        assertEquals("ANC", off.workflows().get(3).shownAs());
    }

    @Test
    void listHasNoJsonCountsFieldsWithoutHeadersAndPutsWorkflowlessFormsFirst() {
        List<ClinicalFormDTO> list = service.list();

        assertEquals(List.of("household_registration", "pncNeonatal"),
                list.stream().map(ClinicalFormDTO::getFormType).toList());
        ClinicalFormDTO first = list.get(1);
        assertEquals("RMNCH", first.getWorkflowName());
        assertEquals(2, first.getFieldCount());
        assertNull(first.getFormInput());
        assertNull(list.get(0).getWorkflowName());
    }

    @Test
    void aFormHasNoEditTimeUntilAnAdminHasSavedIt() {
        assertNull(service.list().get(1).getLastEditedAt());

        when(audit.lastEdits()).thenReturn(List.<Object[]>of(new Object[] {23L, java.sql.Timestamp.from(java.time.Instant.parse("2026-11-10T07:11:55Z"))}));

        List<ClinicalFormDTO> list = service.list();
        assertEquals("2026-11-10T07:11:55Z", list.get(1).getLastEditedAt());
        assertNull(list.get(0).getLastEditedAt());
    }

    @Test
    void aFormSaysWhetherItsWorkflowIsOnAndAFormWithNoWorkflowSaysNothing() {
        List<ClinicalFormDTO> list = service.list();
        assertEquals(Boolean.TRUE, list.get(1).getWorkflowActive());
        assertNull(list.get(0).getWorkflowActive());

        anc.getClinicalWorkflow().setActive(false);

        assertEquals(Boolean.FALSE, service.list().get(1).getWorkflowActive());
    }

    @Test
    void aFormCarriesTheTileRolesOfItsWorkflowManifest() {
        ClinicalWorkflowManifest manifest = new ClinicalWorkflowManifest();
        manifest.setClinicalWorkflowId(4L);
        manifest.setManifest(java.util.Map.of("slug", "rmnch", "roles", java.util.Map.of("tile", List.of("SK", "NURSE"))));
        when(manifests.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(List.of(manifest));

        List<ClinicalFormDTO> list = service.list();

        assertEquals(List.of("SK", "NURSE"), list.get(1).getTileRoles());
        assertEquals(List.of(), list.get(0).getTileRoles());
    }

    @Test
    void getReturnsTheJsonAndUnknownTypeIsNotFound() {
        assertEquals(ANC, service.get("pncNeonatal").getFormInput());
        assertThrows(DataNotFoundException.class, () -> service.get("nope"));
    }

    @Test
    void twoRowsOfOneTypeAreRefused() {
        when(forms.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(List.of(anc, form(99L, "pncNeonatal", null, ANC)));
        assertThrows(BadRequestException.class, () -> service.get("pncNeonatal"));
    }

    @Test
    void aFormOfAVersionedWorkflowIsSavedOnlyThroughTheBuilderDraft() {
        when(forms.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(List.of(form(23L, "anc", null, ANC)));

        var editInput = edit(ANC);
        DataConflictException refused = assertThrows(DataConflictException.class, () -> service.update("anc", editInput));

        assertTrue(refused.getMessage().contains("/workflow-builder/workflows/anc/forms/anc/draft"), refused.getMessage());
        verify(forms, never()).save(any(FormMeta.class));
        verify(version, never()).bump();
    }

    @Test
    void whileTheBuilderIsOnAFormOfNoShownWorkflowCannotBeSavedDirectly() {
        when(forms.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(List.of(form(16L, "household_registration", null, ANC)));

        ClinicalFormAdminService hidden = new ClinicalFormAdminService(forms, version, audit, manifests,
                new WorkflowBuilderFeature(true), SeededCatalog.switchedOff("household-registration"));

        var editInput = edit(ANC);
        DataConflictException refused = assertThrows(DataConflictException.class,
                () -> hidden.update("household_registration", editInput));

        assertTrue(refused.getMessage().contains("cannot be edited while the Workflow Builder is on"), refused.getMessage());
        verify(forms, never()).save(any(FormMeta.class));
        verify(version, never()).bump();
    }

    @Test
    void whileTheBuilderIsOffAFormOfAVersionedWorkflowIsSavedDirectlyAsBefore() {
        FormMeta ancForm = form(23L, "anc", null, ANC);
        when(forms.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(List.of(ancForm));
        ClinicalFormAdminService off =
                new ClinicalFormAdminService(forms, version, audit, manifests, new WorkflowBuilderFeature(false),
                        SeededCatalog.catalog());
        String edited = ANC.replace("\"title\":\"Weight\"", "\"title\":\"Body weight\"").replace("\"time\":1", "\"time\":2");

        ClinicalFormDTO saved = off.update("anc", edit(edited));

        assertTrue(saved.getFormInput().contains("Body weight"));
        verify(forms).save(ancForm);
        verify(version).bump();
    }

    @Test
    void aChangedLabelIsSavedThenTheVersionMoves() {
        String edited = ANC.replace("\"title\":\"Weight\"", "\"title\":\"Body weight\"").replace("\"time\":1", "\"time\":2");

        ClinicalFormDTO saved = direct.update("pncNeonatal", edit(edited));

        assertTrue(saved.getFormInput().contains("Body weight"));
        assertTrue(saved.getFormInput().contains("ওজন"));
        InOrder order = inOrder(forms, version);
        order.verify(forms).save(anc);
        order.verify(version).bump();
    }

    @Test
    void aSaveThatOnlyChangesTheTimeStampDoesNothing() {
        direct.update("pncNeonatal", edit(ANC.replace("\"time\":1", "\"time\":999")));

        verify(forms, never()).save(any());
        verify(version, never()).bump();
    }

    @Test
    void addingOrRemovingAFieldIsRefused() {
        String added = ANC.replace("]}", ",{\"id\":\"bmi\",\"viewType\":\"EditText\"}]}");
        String removed = ANC.replace(",{\"id\":\"height\",\"viewType\":\"EditText\",\"family\":\"general\",\"title\":\"Height\"}", "");

        var editInput = edit(added);
        BadRequestException addedError = assertThrows(BadRequestException.class, () -> direct.update("pncNeonatal", editInput));
        assertTrue(addedError.getMessage().contains("bmi"));
        var editInput2 = edit(removed);
        BadRequestException removedError = assertThrows(BadRequestException.class, () -> direct.update("pncNeonatal", editInput2));
        assertTrue(removedError.getMessage().contains("height"));
        verify(forms, never()).save(any());
        verify(version, never()).bump();
    }

    @Test
    void renamingAFieldIdCountsAsAddAndRemove() {
        var editInput = edit(ANC.replace("\"id\":\"weight\"", "\"id\":\"weightKg\""));
        assertThrows(BadRequestException.class,
                () -> direct.update("pncNeonatal", editInput));
    }

    @Test
    void malformedFormsAreRefused() {
        var editInput = edit(null);
        assertThrows(BadRequestException.class, () -> direct.update("pncNeonatal", editInput));
        var editInput2 = edit("  ");
        assertThrows(BadRequestException.class, () -> direct.update("pncNeonatal", editInput2));
        var editInput3 = edit("{not json");
        assertThrows(BadRequestException.class, () -> direct.update("pncNeonatal", editInput3));
        var editInput4 = edit("{\"time\":1}");
        assertThrows(BadRequestException.class, () -> direct.update("pncNeonatal", editInput4));
        var editInput5 = edit("{\"formLayout\":[{\"viewType\":\"EditText\"}]}");
        assertThrows(BadRequestException.class, () -> direct.update("pncNeonatal", editInput5));
        var editInput6 = edit("{\"formLayout\":[{\"id\":\"a\"}]}");
        assertThrows(BadRequestException.class, () -> direct.update("pncNeonatal", editInput6));
        var editInput7 = edit(
                "{\"formLayout\":[{\"id\":\"a\",\"viewType\":\"X\"},{\"id\":\"a\",\"viewType\":\"X\"}]}");
        assertThrows(BadRequestException.class, () -> direct.update("pncNeonatal", editInput7));
        verify(forms, never()).save(any());
    }

    private static String withRule(String rule) {
        return ANC.replace("\"title\":\"Height\"}", "\"title\":\"Height\",\"contextRule\":" + rule + "}");
    }

    @Test
    void aGestationalContextRuleIsSavedAndAnUnusableOneIsRefused() {
        direct.update("pncNeonatal", edit(withRule("{\"context\":\"gestationalWeeks\",\"greaterThanOrEqual\":20,\"whenUnknown\":\"hide\"}")));
        verify(forms).save(anc);

        for (String bad : List.of(
                "{\"context\":\"visitNumber\",\"greaterThanOrEqual\":2}",
                "{\"greaterThanOrEqual\":2}",
                "\"x\"",
                "{\"context\":\"gestationalWeeks\",\"greaterThanOrEqual\":\"12\"}",
                "{\"context\":\"gestationalWeeks\",\"lessThanOrEqual\":-1}",
                "{\"context\":\"gestationalWeeks\",\"greaterThan\":99}",
                "{\"context\":\"gestationalWeeks\",\"greaterThanOrEqual\":30,\"lessThan\":20}",
                "{\"context\":\"gestationalWeeks\",\"greaterThan\":1,\"whenUnknown\":\"maybe\"}")) {
            var editInput = edit(withRule(bad));
            assertThrows(BadRequestException.class, () -> direct.update("pncNeonatal", editInput), bad);
        }
    }

    @Test
    void anAgeInMonthsRuleHasItsOwnRange() {
        direct.update("pncNeonatal", edit(withRule("{\"context\":\"ageMonths\",\"greaterThan\":11,\"lessThanOrEqual\":216,\"whenUnknown\":\"hide\"}")));
        verify(forms).save(anc);

        var editInput = edit(withRule("{\"context\":\"ageMonths\",\"greaterThan\":217}"));
        assertThrows(BadRequestException.class,
                () -> direct.update("pncNeonatal", editInput));
        var editInput2 = edit(withRule("{\"context\":\"gestationalWeeks\",\"greaterThan\":46}"));
        assertThrows(BadRequestException.class,
                () -> direct.update("pncNeonatal", editInput2));
    }

    @Test
    void onlyAnAdminMayReadOrWrite() {
        UserContextDTO sk = new UserContextDTO();
        sk.setId(2L);
        sk.setIsSuperUser(false);
        UserContextHolder.setUserDto(sk);

        assertThrows(ForbiddenException.class, service::list);
        assertThrows(ForbiddenException.class, () -> service.get("pncNeonatal"));
        var editInput = edit(ANC);
        assertThrows(ForbiddenException.class, () -> direct.update("pncNeonatal", editInput));
        verify(forms, never()).save(any());
    }
}
