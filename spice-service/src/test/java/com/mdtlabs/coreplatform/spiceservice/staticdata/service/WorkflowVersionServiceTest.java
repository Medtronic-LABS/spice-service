package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataConflictException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Role;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow;
import com.mdtlabs.coreplatform.spiceservice.common.ConfigVersionService;
import com.mdtlabs.coreplatform.spiceservice.common.PolicyViolationException;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowDetailsDraftRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowDraftDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowFormDraftRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowVersionDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.ClinicalWorkflowManifest;
import com.mdtlabs.coreplatform.spiceservice.common.model.FormDefinition;
import com.mdtlabs.coreplatform.spiceservice.common.model.FormMeta;
import com.mdtlabs.coreplatform.spiceservice.common.model.WorkflowVersion;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ClinicalWorkflowConditionsRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ClinicalWorkflowManifestRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.FormDefinitionRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.FormMetaRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.WorkflowPermissionRepository;


/**
 * UHIS-3819 (WB1-B1): draft, publish, history and rollback of a whole workflow. The repositories are backed by lists
 * that apply the database's "one draft, one published" rules, so the service is tested against the same constraints.
 */
class WorkflowVersionServiceTest {

    private static final String ANC = "{\"time\":1,\"formLayout\":["
            + "{\"id\":\"general\",\"viewType\":\"CardView\",\"title\":\"General\"},"
            + "{\"id\":\"weight\",\"viewType\":\"EditText\",\"family\":\"general\",\"title\":\"Weight\",\"titleCulture\":\"ওজন\"},"
            + "{\"id\":\"height\",\"viewType\":\"EditText\",\"family\":\"general\",\"title\":\"Height\"}]}";
    private static final String SUMMARY = "{\"formLayout\":["
            + "{\"id\":\"next_visit\",\"viewType\":\"DatePicker\",\"title\":\"Next visit\"}]}";

    private final FormMetaRepository formMetas = mock(FormMetaRepository.class);
    private final FormDefinitionRepository definitions = mock(FormDefinitionRepository.class);
    private final WorkflowVersionStore versions = mock(WorkflowVersionStore.class);
    private final ConfigVersionService config = mock(ConfigVersionService.class);
    private final PlatformTransactionManager transactions = mock(PlatformTransactionManager.class);
    private final WorkflowPermissionRepository permissionRows = mock(WorkflowPermissionRepository.class);
    private final WorkflowPermissionService permissions = new WorkflowPermissionService(permissionRows);
    private final ClinicalWorkflowManifestRepository manifests = mock(ClinicalWorkflowManifestRepository.class);
    private final ClinicalWorkflowConditionsRepository conditions = mock(ClinicalWorkflowConditionsRepository.class);
    private final WorkflowVersionService service =
            new WorkflowVersionService(formMetas, definitions, versions, config, transactions, permissions, manifests, conditions, "v1", everythingEditable(), SeededLanguages.languages());
    /** clinical_workflow.conditions of rmnch as stored locally: two child rows, then the adult row ANC and PNC share. */
    private static final String RMNCH_RULES = "[{\"gender\":\"male\",\"maxAge\":25,\"minAge\":0,\"subModule\":\"childhoodVisit\",\"moduleType\":\"assessment\"},"
            + "{\"gender\":\"female\",\"maxAge\":25,\"minAge\":0,\"subModule\":\"childhoodVisit\",\"moduleType\":\"assessment\"},"
            + "{\"gender\":\"female\",\"maxAge\":661,\"minAge\":168,\"moduleType\":\"assessment\"}]";
    private String storedRmnch = RMNCH_RULES;
    private ClinicalWorkflowManifest rmnchManifest;

    private final List<FormDefinition> definitionRows = new ArrayList<>();
    private final List<WorkflowVersion> versionRows = new ArrayList<>();
    private FormMeta anc;
    private FormMeta summary;
    private long nextId = 1;

    @BeforeEach
    void setUp() {
        signIn(1L, true);
        ClinicalWorkflow rmnch = new ClinicalWorkflow();
        rmnch.setId(4L);
        anc = formMeta(23L, "anc", rmnch, ANC);
        summary = formMeta(109L, "rmnch_anc_summary", rmnch, SUMMARY);
        when(formMetas.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(List.of(anc, summary,
                formMeta(24L, "pncMother", rmnch, SUMMARY)));
        when(formMetas.save(any(FormMeta.class))).thenAnswer(call -> call.getArgument(0));
        when(transactions.getTransaction(any())).thenReturn(mock(TransactionStatus.class));

        when(definitions.findByFormTypeAndIsDeletedFalseOrderByVersionDesc(anyString())).thenAnswer(call ->
                definitionRows.stream().filter(r -> r.getFormType().equals(call.getArgument(0)))
                        .sorted(Comparator.comparing(FormDefinition::getVersion).reversed()).toList());
        when(definitions.saveAndFlush(any(FormDefinition.class))).thenAnswer(call -> saveDefinition(call.getArgument(0)));
        doAnswer(call -> definitionRows.remove((FormDefinition) call.getArgument(0))).when(definitions).delete(any(FormDefinition.class));
        when(definitions.userNames(any())).thenReturn(List.<Object[]>of(new Object[] {1L, "Asha Rahman"}, new Object[] {2L, "Karim Uddin"}));

        when(versions.findByWorkflowKeyAndIsDeletedFalseOrderByVersionDesc(anyString())).thenAnswer(call ->
                versionRows.stream().filter(r -> r.getWorkflowKey().equals(call.getArgument(0)))
                        .sorted(Comparator.comparing(WorkflowVersion::getVersion, Comparator.nullsLast(Comparator.<Integer>naturalOrder())).reversed()).toList());
        when(versions.saveAndFlush(any(WorkflowVersion.class))).thenAnswer(call -> saveVersion(call.getArgument(0)));
        doAnswer(call -> versionRows.remove((WorkflowVersion) call.getArgument(0))).when(versions).delete(any(WorkflowVersion.class));

        rmnchManifest = new ClinicalWorkflowManifest();
        rmnchManifest.setClinicalWorkflowId(4L);
        rmnchManifest.setManifestVersion(7);
        Map<String, Object> manifest = new LinkedHashMap<>();
        manifest.put("slug", "rmnch");
        manifest.put("roles", Map.of("tile", List.of("SK")));
        // what the display-name migration seeds: the names the app shows today (pncChild left out on purpose)
        manifest.put("tile", Map.of("subModules", Map.of(
                "anc", Map.of("labels", Map.of("en", "ANC", "bn", "এএনসি সেবা")),
                "pncMother", Map.of("labels", Map.of("en", "PNC", "bn", "পিএনসি সেবা")))));
        rmnchManifest.setManifest(manifest);
        when(manifests.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(List.of(rmnchManifest));
        when(manifests.save(any(ClinicalWorkflowManifest.class))).thenAnswer(call -> call.getArgument(0));
        when(conditions.conditionsOf("rmnch")).thenAnswer(call -> List.of(storedRmnch));
        when(conditions.updateConditions(eq("rmnch"), anyString(), any())).thenAnswer(call -> {
            storedRmnch = call.getArgument(1);
            return 1;
        });
    }

    @AfterEach
    void clear() {
        UserContextHolder.clear();
    }

    @Test
    void theFirstOpenRecordsVersionOneFromWhatIsLiveIncludingTranslations() {
        WorkflowDraftDTO draft = service.draft("anc");

        assertEquals(1, draft.getLiveVersion());
        assertFalse(draft.isHasDraft());
        assertNull(draft.getDraftVersion());
        assertEquals(List.of("anc", "rmnch_anc_summary"), draft.getForms().stream().map(WorkflowDraftDTO.Form::getFormType).toList());
        assertTrue(draft.getForms().get(0).getFormInput().contains("ওজন"));
        List<WorkflowVersionDTO> history = service.versions("anc");
        assertEquals(1, history.size());
        assertEquals(List.of(WorkflowVersionService.FIRST_VERSION), history.get(0).getChanges());
        assertEquals(Map.of("anc", 1, "rmnch_anc_summary", 1), history.get(0).getFormVersions());
        assertEquals("PUBLISHED", history.get(0).getStatus());
    }

    @Test
    void aSavedChangeGoesToTheDraftAndTheLiveFormIsUnchanged() {
        WorkflowDraftDTO draft = service.saveFormDraft("anc", "anc", request(ANC.replace("\"Weight\"", "\"Body weight\""), 1, null));

        assertTrue(draft.isHasDraft());
        assertEquals(1, draft.getLiveVersion());
        assertEquals(2, draft.getDraftVersion());
        assertEquals(List.of("anc: \"Weight\" → \"Body weight\""), draft.getChanges());
        assertEquals("Asha Rahman", draft.getUpdatedByName());
        assertTrue(draft.getForms().get(0).getFormInput().contains("Body weight"));
        assertEquals(ANC, anc.getFormInput(), "phones still get the live form");
        verify(config, never()).bump();
    }

    @Test
    void aViewOnlyFormOfTheWorkflowCannotBeSavedButItsOtherFormsCan() {
        WorkflowVersionService builder = new WorkflowVersionService(formMetas, definitions, versions, config, transactions,
                permissions, manifests, conditions, "v1", SeededCatalog.catalog(), SeededLanguages.languages());

        var requestInput = request(SUMMARY.replace("Next visit", "Next ANC visit"), 1, null);
        RuntimeException refused = assertThrows(RuntimeException.class, () -> builder.saveFormDraft("anc", "rmnch_anc_summary", requestInput));
        assertTrue(refused.getMessage().contains("rmnch_anc_summary cannot change in this version"));
        builder.saveFormDraft("anc", "anc", request(ANC.replace("\"Weight\"", "\"Body weight\""), 1, null));
        assertEquals(2, builder.publish("anc", 1).getVersion());
        assertTrue(summary.getFormInput().contains("\"Next visit\""), "the summary form is not changed");
    }

    @Test
    void publishMakesEveryDraftFormLiveTogetherAsTheNextVersion() {
        service.saveFormDraft("anc", "anc", request(ANC.replace("\"Weight\"", "\"Body weight\"").replace("ওজন", "শরীরের ওজন"), 1, null));
        service.saveFormDraft("anc", "rmnch_anc_summary", request(SUMMARY.replace("Next visit", "Next ANC visit"), 1, null));

        WorkflowVersionDTO published = service.publish("anc", 1);

        assertEquals(2, published.getVersion());
        assertEquals("PUBLISHED", published.getStatus());
        assertEquals("Asha Rahman", published.getPublishedByName());
        assertEquals(Map.of("anc", 2, "rmnch_anc_summary", 2), published.getFormVersions());
        assertEquals(List.of("anc: \"Weight\" → \"Body weight\"", "anc: 1 translation changed",
                "rmnch_anc_summary: \"Next visit\" → \"Next ANC visit\""), published.getChanges());
        assertTrue(anc.getFormInput().contains("Body weight"));
        assertTrue(summary.getFormInput().contains("Next ANC visit"));
        verify(config, times(1)).bump();
        List<WorkflowVersionDTO> history = service.versions("anc");
        assertEquals(List.of(2, 1), history.stream().map(WorkflowVersionDTO::getVersion).toList());
        assertEquals("ARCHIVED", history.get(1).getStatus());
        assertFalse(service.draft("anc").isHasDraft());
    }

    @Test
    void aFormWithoutADraftKeepsItsVersionWhenTheWorkflowIsPublished() {
        service.saveFormDraft("anc", "anc", request(ANC.replace("\"Height\"", "\"Height (cm)\""), 1, null));

        WorkflowVersionDTO published = service.publish("anc", 1);

        assertEquals(Map.of("anc", 2, "rmnch_anc_summary", 1), published.getFormVersions());
        assertEquals(SUMMARY, summary.getFormInput());
    }

    @Test
    void aSaveIsRefusedWhenSomeoneElseChangedTheDraftSinceItWasLoaded() {
        WorkflowDraftDTO mine = service.saveFormDraft("anc", "anc", request(ANC.replace("\"Weight\"", "\"Weight 1\""), 1, null));
        String loadedHash = mine.getForms().get(0).getDraftHash();
        signIn(2L, true);
        service.saveFormDraft("anc", "anc", request(ANC.replace("\"Weight\"", "\"Weight 2\""), 1, loadedHash));
        signIn(1L, true);

        var requestInput = request(ANC.replace("\"Weight\"", "\"Weight 3\""), 1, loadedHash);
        DataConflictException refused = assertThrows(DataConflictException.class, () -> service.saveFormDraft("anc", "anc", requestInput));

        assertTrue(refused.getMessage().contains("This draft was changed by Karim Uddin at"), refused.getMessage());
        assertTrue(refused.getMessage().endsWith("Reload to see their changes."));
    }

    @Test
    void aSaveIsRefusedWhenADraftWasStartedAfterTheAdminLoadedTheLiveVersion() {
        signIn(2L, true);
        service.saveFormDraft("anc", "anc", request(ANC.replace("\"Weight\"", "\"Weight 2\""), 1, null));
        signIn(1L, true);

        var requestInput = request(ANC.replace("\"Weight\"", "\"Weight 3\""), 1, null);
        assertThrows(DataConflictException.class, () -> service.saveFormDraft("anc", "anc", requestInput));
    }

    @Test
    void aSaveBasedOnAnOlderLiveVersionIsRefused() {
        service.saveFormDraft("anc", "anc", request(ANC.replace("\"Weight\"", "\"Body weight\""), 1, null));
        service.publish("anc", 1);

        var requestInput = request(ANC.replace("\"Height\"", "\"Height (cm)\""), 1, null);
        DataConflictException refused = assertThrows(DataConflictException.class, () -> service.saveFormDraft("anc", "anc", requestInput));

        assertTrue(refused.getMessage().contains("Antenatal care is now at version 2 (you started from version 1)"));
    }

    @Test
    void aSaveOrPublishWithoutABaseVersionIsRefusedSoTheStaleCheckCannotBeSkipped() {
        WorkflowFormDraftRequestDTO noBase = request(ANC.replace("\"Weight\"", "\"Body weight\""), null, null);
        BadRequestException form = assertThrows(BadRequestException.class, () -> service.saveFormDraft("anc", "anc", noBase));
        assertTrue(form.getMessage().contains("baseVersion is required"), form.getMessage());
        WorkflowDetailsDraftRequestDTO noBaseName = name("Antenatal care", "", null);
        assertThrows(BadRequestException.class, () -> service.saveDetailsDraft("anc", noBaseName));
        service.saveFormDraft("anc", "anc", request(ANC.replace("\"Weight\"", "\"Body weight\""), 1, null));
        assertThrows(BadRequestException.class, () -> service.publish("anc", null));
        assertEquals(1, service.draft("anc").getLiveVersion());
        verify(config, never()).bump();
    }

    @Test
    void aFormFarLargerThanTheLiveOneIsRefusedAndNotKeptInTheDraft() {
        String huge = "H".repeat(2 * ANC.length() + WorkflowVersionService.MAX_FORM_GROWTH);
        WorkflowFormDraftRequestDTO tooLarge = request(ANC.replace("\"Weight\"", "\"" + huge + "\""), 1, null);
        BadRequestException refused = assertThrows(BadRequestException.class, () -> service.saveFormDraft("anc", "anc", tooLarge));
        assertTrue(refused.getMessage().contains("far larger than the live one"), refused.getMessage());
        assertFalse(service.draft("anc").getForms().stream().anyMatch(f -> Objects.nonNull(f.getDraftHash())));

        // a long but normal rename is still saved (and only blocked at publish when over its limit)
        service.saveFormDraft("anc", "anc", request(ANC.replace("\"Weight\"", "\"" + "W".repeat(400) + "\""), 1, null));
        assertTrue(service.draft("anc").getForms().stream().anyMatch(f -> Objects.nonNull(f.getDraftHash())));
    }

    @Test
    void savingTheLiveFormAgainRemovesTheDraft() {
        service.saveFormDraft("anc", "anc", request(ANC.replace("\"Weight\"", "\"Body weight\""), 1, null));
        String hash = service.draft("anc").getForms().get(0).getDraftHash();

        WorkflowDraftDTO draft = service.saveFormDraft("anc", "anc", request(ANC.replace("\"time\":1", "\"time\":2"), 1, hash));

        assertFalse(draft.isHasDraft());
    }

    @Test
    void discardThrowsAwayTheWholeDraftAndKeepsTheLiveVersion() {
        service.saveFormDraft("anc", "anc", request(ANC.replace("\"Weight\"", "\"Body weight\""), 1, null));
        service.saveFormDraft("anc", "rmnch_anc_summary", request(SUMMARY.replace("Next visit", "Next ANC visit"), 1, null));

        WorkflowDraftDTO after = service.discardDraft("anc");

        assertFalse(after.isHasDraft());
        assertEquals(1, after.getLiveVersion());
        assertEquals(ANC, anc.getFormInput());
        assertThrows(DataNotFoundException.class, () -> service.discardDraft("anc"));
    }

    @Test
    void restoringAnOlderVersionCreatesADraftThatPublishesAsANewVersion() {
        service.saveFormDraft("anc", "anc", request(ANC.replace("\"Weight\"", "\"Body weight\""), 1, null));
        service.publish("anc", 1);

        WorkflowDraftDTO restored = service.restore("anc", 1);
        assertTrue(restored.isHasDraft());
        assertEquals(3, restored.getDraftVersion());
        assertEquals(List.of("anc: \"Body weight\" → \"Weight\""), restored.getChanges());

        WorkflowVersionDTO published = service.publish("anc", 2);
        assertEquals(3, published.getVersion());
        assertEquals(Map.of("anc", 3, "rmnch_anc_summary", 1), published.getFormVersions());
        assertEquals(VersionlessJson.of(ANC), VersionlessJson.of(anc.getFormInput()), "phones get version 1's form again");
        assertEquals(List.of(3, 2, 1), service.versions("anc").stream().map(WorkflowVersionDTO::getVersion).toList());
    }

    @Test
    void restoreIsRefusedWhileADraftExistsOrForTheLiveVersion() {
        service.saveFormDraft("anc", "anc", request(ANC.replace("\"Weight\"", "\"Body weight\""), 1, null));
        service.publish("anc", 1);
        assertThrows(BadRequestException.class, () -> service.restore("anc", 2));
        service.saveFormDraft("anc", "anc", request(ANC.replace("\"Height\"", "\"Height (cm)\""), 2, null));

        assertThrows(DataConflictException.class, () -> service.restore("anc", 1));
    }

    @Test
    void aChangeMadeOutsideTheBuilderIsRecordedAsANewVersion() {
        service.draft("anc");
        anc.setFormInput(ANC.replace("\"Height\"", "\"Height in cm\""));

        List<WorkflowVersionDTO> history = service.versions("anc");

        assertEquals(2, history.get(0).getVersion());
        assertEquals(List.of(WorkflowVersionService.OUTSIDE_BUILDER + "anc"), history.get(0).getChanges());
        assertNull(history.get(0).getPublishedBy());
        assertEquals(Map.of("anc", 2, "rmnch_anc_summary", 1), history.get(0).getFormVersions());
    }

    @Test
    void publishingWithNoDraftOrAnUnchangedDraftIsRefused() {
        assertThrows(BadRequestException.class, () -> service.publish("anc", 1));
        verify(config, never()).bump();
    }

    @Test
    void fieldsCannotBeAddedOrRemoved() {
        String fewer = "{\"formLayout\":[{\"id\":\"general\",\"viewType\":\"CardView\",\"title\":\"General\"}]}";

        var requestInput = request(fewer, 1, null);
        PolicyViolationException refused = assertThrows(PolicyViolationException.class, () -> service.saveFormDraft("anc", "anc", requestInput));

        assertEquals(PolicyViolationException.POLICY_VIOLATION, refused.getCode());
        assertTrue(refused.getMessage().contains("cannot be removed: [weight, height]"), refused.getMessage());
        assertEquals(ANC, service.draft("anc").getForms().get(0).getFormInput(), "nothing was saved");
    }

    @Test
    void aChangeOutsideThePolicyIsRefusedWithItsPathAndNotSaved() {
        var requestInput = request(ANC.replace("\"family\":\"general\",\"title\":\"Height\"",
                        "\"family\":\"general\",\"title\":\"Height\",\"isMandatory\":true"), 1, null);
        PolicyViolationException refused = assertThrows(PolicyViolationException.class, () -> service.saveFormDraft("anc", "anc", requestInput));

        assertEquals("anc.formLayout[height].isMandatory", refused.getProblems().get(0).path());
        assertFalse(service.draft("anc").isHasDraft());
    }

    @Test
    void anEmptyDisplayNameIsKeptInTheDraftButBlocksPublishing() {
        WorkflowDraftDTO draft = service.saveFormDraft("anc", "anc", request(ANC.replace("\"Weight\"", "\"\""), 1, null));

        assertTrue(draft.isHasDraft(), "a half-finished draft is kept");
        assertEquals("anc.formLayout[weight].title", draft.getProblems().get(0).path());
        PolicyViolationException blocked = assertThrows(PolicyViolationException.class, () -> service.publish("anc", 1));
        assertEquals(PolicyViolationException.PUBLISH_BLOCKED, blocked.getCode());
        assertEquals("weight", blocked.getProblems().get(0).fieldId());
        assertEquals(ANC, anc.getFormInput(), "nothing went live");
        verify(config, never()).bump();
    }

    @Test
    void missingTranslationIsAWarningThatDoesNotBlockPublishing() {
        WorkflowDraftDTO draft = service.saveFormDraft("anc", "anc", request(ANC.replace("\"Height\"", "\"Height (cm)\""), 1, null));

        assertEquals(List.of("anc: 2 texts have no translation; they will show in English."), draft.getWarnings());
        assertTrue(draft.getProblems().isEmpty());
        assertEquals("v1", draft.getEditPolicy());
        assertEquals(2, service.publish("anc", 1).getVersion());
    }

    @Test
    void anUnknownEditPolicyStopsTheServiceFromStarting() {
        var seededCatalogInput = SeededCatalog.catalog();
        var seededLanguagesInput = SeededLanguages.languages();
        assertThrows(IllegalStateException.class,
                () -> new WorkflowVersionService(formMetas, definitions, versions, config, transactions, permissions, manifests, conditions, "v9", seededCatalogInput, seededLanguagesInput));
    }

    @Test
    void aFormOfAnotherWorkflowOrAnUnknownWorkflowIsRefused() {
        var requestInput = request(SUMMARY, 1, null);
        assertThrows(BadRequestException.class, () -> service.saveFormDraft("anc", "pncMother", requestInput));
        assertThrows(DataNotFoundException.class, () -> service.draft("iccm"));
    }

    @Test
    void theListHasTheTwelveWorkflowsInTheTableOrderWithVersionDraftAndLastChange() {
        service.saveFormDraft("anc", "anc", request(ANC.replace("\"Weight\"", "\"Body weight\""), 1, null));
        service.publish("anc", 1);
        signIn(2L, true);
        service.saveFormDraft("anc", "rmnch_anc_summary", request(SUMMARY.replace("Next visit", "Next ANC visit"), 2, null));

        List<WorkflowSummaryDTO> rows = service.list();

        assertEquals(List.of("member-registration", "household-registration", "pw-registration", "anc", "pnc",
                "child", "pregnancy-outcome", "family-planning", "ncd", "eye-care", "cataract", "communicable"),
                rows.stream().map(WorkflowSummaryDTO::getKey).toList());
        assertEquals(List.of("Member registration", "Household registration", "Pregnant woman registration", "Antenatal care",
                "Postnatal care", "Child health visit", "Pregnancy outcome", "Family planning", "NCD", "Eye Care",
                "Cataract", "Communicable diseases"),
                rows.stream().map(WorkflowSummaryDTO::getName).toList());
        WorkflowSummaryDTO ancRow = rows.get(3);
        assertEquals(2, ancRow.getVersion());
        assertTrue(ancRow.isHasDraft());
        assertEquals("Karim Uddin", ancRow.getUpdatedByName(), "the last draft save");
        assertEquals(List.of("anc", "rmnch_anc_summary"), ancRow.getFormTypes());
        WorkflowSummaryDTO pncRow = rows.get(4);
        assertEquals(1, pncRow.getVersion());
        assertFalse(pncRow.isHasDraft());
        assertNull(pncRow.getUpdatedByName(), "version 1 was recorded, not published by anyone");
        assertTrue(Objects.nonNull(pncRow.getUpdatedAt()));
    }

    @Test
    void theListNeedsWorkflowView() {
        signInAs("EDITOR", WorkflowPermissionService.EDIT);

        assertThrows(ForbiddenException.class, service::list);
    }

    @Test
    void aDisplayNameIsSavedToTheDraftThenPublishedIntoItsOwnManifestLabel() {
        WorkflowDraftDTO draft = service.saveDetailsDraft("anc", name("Antenatal care", "প্রসবপূর্ব সেবা", 1));

        assertTrue(draft.isHasDraft());
        assertEquals(2, draft.getDraftVersion());
        assertEquals(Map.of("en", "Antenatal care", "bn", "প্রসবপূর্ব সেবা"), draft.getDisplayName());
        assertEquals(Map.of("en", "ANC", "bn", "এএনসি সেবা"), draft.getLiveDisplayName(), "never set: the app's own tile name");
        assertTrue(draft.isDisplayNameEditable());
        assertEquals(List.of("Display name: \"ANC\" → \"Antenatal care\"",
                "Display name (Bangla): \"এএনসি সেবা\" → \"প্রসবপূর্ব সেবা\""), draft.getChanges());
        assertEquals("Asha Rahman", draft.getUpdatedByName());
        assertEquals(seededTile(Map.of()), rmnchManifest.getManifest().get("tile"), "phones see nothing before publish");
        assertTrue(service.list().get(3).isHasDraft());

        WorkflowVersionDTO published = service.publish("anc", 1);

        assertEquals(2, published.getVersion());
        assertEquals("Display name: \"ANC\" → \"Antenatal care\"", published.getChanges().get(0));
        assertEquals(seededTile(Map.of("anc", Map.of("en", "Antenatal care", "bn", "প্রসবপূর্ব সেবা"))),
                rmnchManifest.getManifest().get("tile"));
        assertEquals(8, rmnchManifest.getManifestVersion());
        assertEquals("rmnch", rmnchManifest.getManifest().get("slug"), "the rest of the manifest is kept");
        verify(config, times(1)).bump();
        WorkflowDraftDTO after = service.draft("anc");
        assertFalse(after.isHasDraft());
        assertEquals("Antenatal care", after.getLiveDisplayName().get("en"));
        assertEquals(List.of(2, 1), service.versions("anc").stream().map(WorkflowVersionDTO::getVersion).toList());
    }

    @Test
    void workflowsSharingAManifestKeepTheirOwnLabels() {
        service.saveDetailsDraft("anc", name("Antenatal care", "", 1));
        service.publish("anc", 1);
        service.saveDetailsDraft("pnc", name("Postnatal care", "", 1));
        service.publish("pnc", 1);

        assertEquals(seededTile(Map.of("anc", Map.of("en", "Antenatal care"), "pncMother", Map.of("en", "Postnatal care"))),
                rmnchManifest.getManifest().get("tile"));
    }

    @Test
    void aFormChangeAndANameChangeArePublishedTogetherAsOneVersion() {
        service.saveFormDraft("anc", "anc", request(ANC.replace("\"Weight\"", "\"Body weight\""), 1, null));
        service.saveDetailsDraft("anc", name("Antenatal care", "", 1));

        WorkflowVersionDTO published = service.publish("anc", 1);

        assertEquals(2, published.getVersion());
        assertEquals(List.of("Display name: \"ANC\" → \"Antenatal care\"",
                "Display name (Bangla): \"এএনসি সেবা\" → (the English name)", "anc: \"Weight\" → \"Body weight\""),
                published.getChanges());
        assertTrue(anc.getFormInput().contains("Body weight"));
    }

    @Test
    void aDisplayNameOver40CharactersIsRefusedAndNotSaved() {
        String longName = "A".repeat(41);

        var nameInput = name(longName, "", 1);
        PolicyViolationException refused = assertThrows(PolicyViolationException.class,
                () -> service.saveDetailsDraft("anc", nameInput));

        assertTrue(refused.getProblems().get(0).message().contains("40 characters"));
        assertFalse(service.draft("anc").isHasDraft());
        assertEquals("A".repeat(40), service.saveDetailsDraft("anc", name("A".repeat(40), "", 1)).getDisplayName().get("en"));
    }

    @Test
    void clearingOnlyTheTranslatedNameSaysTheEnglishNameIsShown() {
        service.saveDetailsDraft("anc", name("Antenatal care", "প্রসবপূর্ব সেবা", 1));
        service.publish("anc", 1);

        assertEquals(List.of("Display name (Bangla): \"প্রসবপূর্ব সেবা\" → (the English name)"),
                service.saveDetailsDraft("anc", name("Antenatal care", "", 2)).getChanges());
    }

    /** #7: the second language is the server's culture row, not Bangla in code; another country's works the same. */
    @Test
    void theDisplayNameUsesTheServersSecondLanguageFromTheCultureTable() {
        WorkflowVersionService swahili = new WorkflowVersionService(formMetas, definitions, versions, config, transactions,
                permissions, manifests, conditions, "v1", everythingEditable(), SeededLanguages.of(
                        SeededLanguages.culture(1L, "English", "en"), SeededLanguages.culture(2L, "Kiswahili", "sw")));
        WorkflowDetailsDraftRequestDTO request = new WorkflowDetailsDraftRequestDTO();
        request.setDisplayName(Map.of("en", "Antenatal care", "sw", "Huduma ya ujauzito", "bn", "ignored"));
        request.setBaseVersion(1);

        WorkflowDraftDTO draft = swahili.saveDetailsDraft("anc", request);

        assertEquals("sw", draft.getLanguageCode());
        assertEquals("Kiswahili", draft.getLanguageName());
        assertEquals(Map.of("en", "Antenatal care", "sw", "Huduma ya ujauzito"), draft.getDisplayName());
        assertTrue(draft.getChanges().contains("Display name (Kiswahili): (the English name) → \"Huduma ya ujauzito\""),
                draft.getChanges().toString());
        swahili.publish("anc", 1);
        @SuppressWarnings("unchecked")
        Map<String, Object> labels = (Map<String, Object>) ((Map<String, Object>) ((Map<String, Object>) ((Map<String, Object>)
                rmnchManifest.getManifest().get("tile")).get("subModules")).get("anc")).get("labels");
        assertEquals("Huduma ya ujauzito", labels.get("sw"), "phones get the label under the culture's code");
    }

    @Test
    void aTileWithNoNameAnywhereAsksForOneAndCannotBePublished() {
        WorkflowDraftDTO child = service.draft("child");

        assertEquals(Map.of("en", "", "bn", ""), child.getLiveDisplayName(), "nothing in code fills it in");
        assertEquals(List.of(WorkflowVersionService.NAME_MISSING), child.getProblems().stream().map(p -> p.message()).toList());
        service.saveDetailsDraft("child", name("Child Health", "", 1));
        assertTrue(service.draft("child").getProblems().isEmpty());
    }

    @Test
    void aBlankEnglishDisplayNameIsRefusedAndNotSaved() {
        for (WorkflowDetailsDraftRequestDTO blank : List.of(name("", "", 1), name(" ", "প্রসবপূর্ব সেবা", 1))) {
            PolicyViolationException refused = assertThrows(PolicyViolationException.class,
                    () -> service.saveDetailsDraft("anc", blank));

            assertEquals(WorkflowVersionService.NAME_MISSING, refused.getProblems().get(0).message());
            assertEquals("anc.displayName.en", refused.getProblems().get(0).path());
        }
        assertFalse(service.draft("anc").isHasDraft());
    }

    @Test
    void savingTheLiveNameAgainRemovesTheDraftAndDiscardThrowsAwayAName() {
        service.saveDetailsDraft("anc", name("Antenatal care", "", 1));
        assertFalse(service.saveDetailsDraft("anc", name(" ANC ", "এএনসি সেবা", 1)).isHasDraft());

        service.saveDetailsDraft("anc", name("Antenatal care", "", 1));
        WorkflowDraftDTO discarded = service.discardDraft("anc");

        assertFalse(discarded.isHasDraft());
        assertEquals("ANC", discarded.getDisplayName().get("en"));
    }

    @Test
    void restoringAVersionWithNoNameBringsBackTheManifestName() {
        service.saveDetailsDraft("anc", name("Antenatal care", "", 1));
        service.publish("anc", 1);

        WorkflowDraftDTO restored = service.restore("anc", 1);

        assertTrue(restored.isHasDraft());
        assertEquals(Map.of("en", "ANC", "bn", "এএনসি সেবা"), restored.getDisplayName());
        assertEquals(List.of("Display name: \"Antenatal care\" → \"ANC\"",
                "Display name (Bangla): (the English name) → \"এএনসি সেবা\""), restored.getChanges());
        service.publish("anc", 2);
        assertEquals(seededTile(Map.of()), rmnchManifest.getManifest().get("tile"), "the names the manifest had before");
    }

    @Test
    void aTranslatorMayChangeTheTranslatedNameButNotTheEnglishOne() {
        signInAs("TRANSLATOR", WorkflowPermissionService.TRANSLATE, WorkflowPermissionService.VIEW);

        assertEquals("প্রসবপূর্ব সেবা", service.saveDetailsDraft("anc", name("ANC", "প্রসবপূর্ব সেবা", 1)).getDisplayName().get("bn"));
        var nameInput = name("Antenatal care", "প্রসবপূর্ব সেবা", 1);
        assertThrows(ForbiddenException.class, () -> service.saveDetailsDraft("anc", nameInput));
    }

    @Test
    void aWorkflowThatIsNotATileHasNoDisplayName() {
        var nameInput = name("Members", "", 1);
        assertThrows(BadRequestException.class, () -> service.saveDetailsDraft("member-registration", nameInput));
        var nameInput2 = name("Antenatal care", "", 9);
        assertThrows(DataConflictException.class, () -> service.saveDetailsDraft("anc", nameInput2));
    }

    @Test
    void ancShowsItsAgeCriteriaAsThePrdDoes() {
        WorkflowDraftDTO draft = service.draft("anc");

        assertTrue(draft.isEligibilityEditable());
        assertEquals(Map.of("lower", Map.of("op", ">=", "value", 14L), "upper", Map.of("op", "<=", "value", 55L)), draft.getLiveEligibility());
        assertEquals("Female", draft.getEligibilityGender());
        assertEquals("PNC", draft.getEligibilitySharedWith());
        assertEquals("Health workers see this workflow for patients where Gender = Female and Age ≥ 14 years and Age ≤ 55 years.",
                draft.getEligibilitySummary());
    }

    @Test
    void ageFourteenToFifteenIsSavedToTheDraftThenPublishedIntoTheStoredRuleOnly() {
        WorkflowDraftDTO draft = service.saveDetailsDraft("anc", ages(">=", 15, "<=", 55, 1));

        assertTrue(draft.isHasDraft());
        assertEquals(List.of("Eligibility: Age ≥ 14 years → Age ≥ 15 years"), draft.getChanges());
        assertTrue(draft.getEligibilitySummary().contains("Age ≥ 15 years"));
        assertTrue(draft.getWarnings().get(0).contains("publishing changes it for PNC too"));
        assertEquals(RMNCH_RULES, storedRmnch, "phones see nothing before publish");
        verify(conditions, never()).updateConditions(anyString(), anyString(), any());

        WorkflowVersionDTO published = service.publish("anc", 1);

        assertEquals(List.of("Eligibility: Age ≥ 14 years → Age ≥ 15 years"), published.getChanges());
        assertTrue(storedRmnch.contains("\"gender\":\"female\",\"maxAge\":661,\"minAge\":180,\"moduleType\":\"assessment\""), storedRmnch);
        assertTrue(storedRmnch.startsWith("[{\"gender\":\"male\",\"maxAge\":25,\"minAge\":0,\"subModule\":\"childhoodVisit\""),
                "the child rows stay as they were: " + storedRmnch);
        verify(config, times(1)).bump();
        WorkflowDraftDTO after = service.draft("anc");
        assertFalse(after.isHasDraft());
        assertEquals(Map.of("op", ">=", "value", 15L), after.getLiveEligibility().get("lower"));
        assertTrue(service.draft("pnc").getEligibilitySummary().contains("Age ≥ 15 years"), "PNC shares the rule");
    }

    @Test
    void theOperatorsConvertToMonthsAsTheStoredDataDoes() {
        service.saveDetailsDraft("anc", ages(">", 14, "<", 50, 1));
        service.publish("anc", 1);

        assertTrue(storedRmnch.contains("\"maxAge\":600,\"minAge\":180"), storedRmnch);
        assertEquals(Map.of("lower", Map.of("op", ">", "value", 14L), "upper", Map.of("op", "<", "value", 50L)),
                service.draft("anc").getLiveEligibility(), "the published operators are shown back");
    }

    @Test
    void addingOrRemovingACriterionOrAnOperatorTheAppCannotApplyIsRefusedAndNotSaved() {
        WorkflowDetailsDraftRequestDTO noUpper = ages(">=", 15, "<=", 55, 1);
        noUpper.getEligibility().remove("upper");
        assertThrows(PolicyViolationException.class, () -> service.saveDetailsDraft("anc", noUpper));
        var agesInput = ages("!=", 15, "<=", 55, 1);
        // ≠ is two age ranges, which the app's lists would show twice; "is" is not a number operator (PRD 10.1)
        PolicyViolationException notEqual = assertThrows(PolicyViolationException.class,
                () -> service.saveDetailsDraft("anc", agesInput));
        assertEquals("Use ≥ or > for this criterion.", notEqual.getProblems().get(0).message());
        var agesInput2 = ages("is", 15, "<=", 55, 1);
        assertThrows(PolicyViolationException.class, () -> service.saveDetailsDraft("anc", agesInput2));
        // PRD V1 AC-03: a crafted new criterion or a gender is refused, not silently ignored
        WorkflowDetailsDraftRequestDTO extra = ages(">=", 14, "<=", 55, 1);
        extra.getEligibility().put("weight", Map.of("op", ">=", "value", 40));
        assertThrows(PolicyViolationException.class, () -> service.saveDetailsDraft("anc", extra));
        WorkflowDetailsDraftRequestDTO gender = ages(">=", 14, "<=", 55, 1);
        gender.other("gender", "Male");
        PolicyViolationException refused = assertThrows(PolicyViolationException.class, () -> service.saveDetailsDraft("anc", gender));
        assertTrue(refused.getMessage().contains("gender cannot change in this version"), refused.getMessage());

        assertFalse(service.draft("anc").isHasDraft());
    }

    @Test
    void equalsBetweenAndALowerOperatorOnTheUpperLineAreNotOfferedInV1() {
        var agesInput = ages("=", 20, "<=", 55, 1);
        // Selva on UHIS-3822: ≥ or > for the minimum, ≤ or < for the maximum; =, ≠ and between are not in V1
        PolicyViolationException equals = assertThrows(PolicyViolationException.class,
                () -> service.saveDetailsDraft("anc", agesInput));
        assertEquals("Use ≥ or > for this criterion.", equals.getProblems().get(0).message());
        WorkflowDetailsDraftRequestDTO between = ages(">=", 14, "<=", 55, 1);
        between.getEligibility().put("lower", Map.of("op", "between", "value", 15, "value2", 50));
        assertThrows(PolicyViolationException.class, () -> service.saveDetailsDraft("anc", between));
        var agesInput2 = ages(">=", 14, ">=", 55, 1);
        PolicyViolationException swapped = assertThrows(PolicyViolationException.class,
                () -> service.saveDetailsDraft("anc", agesInput2));
        assertEquals("Use ≤ or < for this criterion.", swapped.getProblems().get(0).message());

        assertFalse(service.draft("anc").isHasDraft());
        assertEquals(RMNCH_RULES, storedRmnch);
    }

    @Test
    void aMissingValueOrAFirstValueNotSmallerIsKeptButBlocksPublishing() {
        WorkflowDetailsDraftRequestDTO missing = ages(">=", 15, "<=", 55, 1);
        ((Map<String, Object>) missing.getEligibility().get("lower")).put("value", null);
        WorkflowDraftDTO draft = service.saveDetailsDraft("anc", missing);
        assertEquals("Complete every eligibility criterion.", draft.getProblems().get(0).message());
        assertThrows(PolicyViolationException.class, () -> service.publish("anc", 1));

        draft = service.saveDetailsDraft("anc", ages(">=", 60, "<=", 55, 1));
        assertEquals("The first value must be smaller.", draft.getProblems().get(0).message());
        assertThrows(PolicyViolationException.class, () -> service.publish("anc", 1));
        assertEquals(RMNCH_RULES, storedRmnch);
    }

    @Test
    void theSameAgesSpelledAnotherWayLeaveNoDraft() {
        assertFalse(service.saveDetailsDraft("anc", ages(">", 13, "<=", 55, 1)).isHasDraft());
    }

    @Test
    void aTranslatorCannotChangeEligibility() {
        signInAs("TRANSLATOR", WorkflowPermissionService.TRANSLATE, WorkflowPermissionService.VIEW);

        var agesInput = ages(">=", 15, "<=", 55, 1);
        assertThrows(ForbiddenException.class, () -> service.saveDetailsDraft("anc", agesInput));
    }

    @Test
    void publishIsRefusedWhenTheRuleWasChangedElsewhereSinceTheDraft() {
        service.saveDetailsDraft("anc", ages(">=", 15, "<=", 55, 1));
        storedRmnch = RMNCH_RULES.replace("\"maxAge\":661", "\"maxAge\":601");

        assertThrows(DataConflictException.class, () -> service.publish("anc", 1));
        verify(conditions, never()).updateConditions(anyString(), anyString(), any());
    }

    @Test
    void restoringAnOlderVersionBringsBackItsAges() {
        service.saveDetailsDraft("anc", ages(">=", 15, "<=", 55, 1));
        service.publish("anc", 1);
        service.saveDetailsDraft("anc", ages(">=", 16, "<=", 55, 2));
        service.publish("anc", 2);

        WorkflowDraftDTO restored = service.restore("anc", 2);

        assertTrue(restored.isHasDraft());
        assertEquals(List.of("Eligibility: Age ≥ 16 years → Age ≥ 15 years"), restored.getChanges());
        service.publish("anc", 3);
        assertTrue(storedRmnch.contains("\"maxAge\":661,\"minAge\":180"), storedRmnch);
    }

    @Test
    void restoringVersionOneBringsBackTheAgesUhisStartedWith() {
        service.draft("anc");
        service.saveDetailsDraft("anc", ages(">=", 15, "<=", 55, 1));
        service.publish("anc", 1);

        WorkflowDraftDTO restored = service.restore("anc", 1);

        assertEquals(List.of("Eligibility: Age ≥ 15 years → Age ≥ 14 years"), restored.getChanges());
        service.publish("anc", 2);
        assertTrue(storedRmnch.contains("\"maxAge\":661,\"minAge\":168"), storedRmnch);
    }

    @Test
    void restoringPncBringsBackItsOwnAgesAfterAncChangedTheSharedRule() {
        service.draft("pnc");
        // a version from before ages were kept with it, as the first ones on a server may be
        versionRows.stream().filter(v -> "pnc".equals(v.getWorkflowKey())).forEach(v -> v.setDetails(new LinkedHashMap<>()));
        service.saveDetailsDraft("anc", ages(">=", 15, "<=", 55, 1));
        service.publish("anc", 1);
        service.saveDetailsDraft("pnc", name("Postnatal care", "", 1));
        service.publish("pnc", 1);

        WorkflowDraftDTO restored = service.restore("pnc", 1);

        assertTrue(restored.getChanges().contains("Eligibility: Age ≥ 15 years → Age ≥ 14 years"), restored.getChanges().toString());
        service.publish("pnc", 2);
        assertTrue(storedRmnch.contains("\"maxAge\":661,\"minAge\":168"), storedRmnch);
    }

    @Test
    void aVersionMadeByAChangeOutsideTheBuilderKeepsTheAgesLiveAtThatMoment() {
        service.draft("anc");
        service.draft("pnc");
        service.saveDetailsDraft("pnc", ages(">=", 15, "<=", 55, 1));
        service.publish("pnc", 1);
        anc.setFormInput(ANC.replace("\"Weight\"", "\"Body weight\""));
        service.draft("anc");
        service.saveDetailsDraft("anc", ages(">=", 16, "<=", 55, 2));
        service.publish("anc", 2);

        assertEquals(List.of("Eligibility: Age ≥ 16 years → Age ≥ 15 years"), service.restore("anc", 2).getChanges());
    }

    @Test
    void registrationsAndChildHealthHaveNoEditableAgesInV1() {
        assertFalse(service.draft("child").isEligibilityEditable());
        var agesInput = ages(">=", 1, "<=", 2, 1);
        assertThrows(BadRequestException.class, () -> service.saveDetailsDraft("child", agesInput));
        var agesInput2 = ages(">=", 1, "<=", 2, 1);
        assertThrows(BadRequestException.class, () -> service.saveDetailsDraft("member-registration", agesInput2));
    }

    @Test
    void aUserWithoutKeysCannotUseTheBuilder() {
        signIn(3L, false);

        assertThrows(ForbiddenException.class, () -> service.draft("anc"));
        assertThrows(ForbiddenException.class, () -> service.publish("anc", null));
    }

    @Test
    void withoutWorkflowViewTheWorkflowAndItsHistoryCannotBeOpened() {
        signInAs("EDITOR", WorkflowPermissionService.EDIT);

        assertThrows(ForbiddenException.class, () -> service.draft("anc"));
        assertThrows(ForbiddenException.class, () -> service.versions("anc"));
    }

    @Test
    void withoutWorkflowPublishADraftCannotBePublishedOrDiscarded() {
        signInAs("EDITOR", WorkflowPermissionService.VIEW, WorkflowPermissionService.EDIT);
        service.saveFormDraft("anc", "anc", request(ANC.replace("\"Weight\"", "\"Body weight\""), 1, null));

        ForbiddenException refused = assertThrows(ForbiddenException.class, () -> service.publish("anc", 1));
        assertTrue(refused.getMessage().contains("workflow.publish"), refused.getMessage());
        assertThrows(ForbiddenException.class, () -> service.discardDraft("anc"));
        assertTrue(service.draft("anc").isHasDraft());
        verify(config, never()).bump();
    }

    @Test
    void aTranslatorCanChangeTranslationsButNotDisplayNames() {
        signInAs("TRANSLATOR", WorkflowPermissionService.VIEW, WorkflowPermissionService.TRANSLATE);

        WorkflowDraftDTO draft = service.saveFormDraft("anc", "anc", request(ANC.replace("ওজন", "শরীরের ওজন"), 1, null));
        assertEquals(List.of("anc: 1 translation changed"), draft.getChanges());

        String hash = draft.getForms().get(0).getDraftHash();
        var requestInput = request(ANC.replace("ওজন", "শরীরের ওজন").replace("\"Weight\"", "\"Body weight\""), 1, hash);
        assertThrows(ForbiddenException.class, () -> service.saveFormDraft("anc", "anc", requestInput));
        assertThrows(ForbiddenException.class, () -> service.restore("anc", 1));
    }

    @Test
    void aViewerCanReadButNotSave() {
        signInAs("VIEWER", WorkflowPermissionService.VIEW);

        assertEquals(1, service.draft("anc").getLiveVersion());
        assertEquals(1, service.versions("anc").size());
        var requestInput = request(ANC.replace("ওজন", "ও"), 1, null);
        assertThrows(ForbiddenException.class, () -> service.saveFormDraft("anc", "anc", requestInput));
    }

    /** The RMNCH tile block as seeded, with some sub-modules' labels replaced. */
    private static Map<String, Object> seededTile(Map<String, Map<String, String>> changed) {
        Map<String, Object> subModules = new LinkedHashMap<>();
        subModules.put("anc", Map.of("labels", changed.getOrDefault("anc", Map.of("en", "ANC", "bn", "এএনসি সেবা"))));
        subModules.put("pncMother", Map.of("labels", changed.getOrDefault("pncMother", Map.of("en", "PNC", "bn", "পিএনসি সেবা"))));
        return Map.of("subModules", subModules);
    }

    private static WorkflowDetailsDraftRequestDTO ages(String lowerOp, int lower, String upperOp, int upper, Integer baseVersion) {
        WorkflowDetailsDraftRequestDTO request = new WorkflowDetailsDraftRequestDTO();
        Map<String, Object> lines = new LinkedHashMap<>();
        lines.put("lower", new LinkedHashMap<>(Map.of("op", lowerOp, "value", lower)));
        lines.put("upper", new LinkedHashMap<>(Map.of("op", upperOp, "value", upper)));
        request.setEligibility(lines);
        request.setBaseVersion(baseVersion);
        return request;
    }

    private static WorkflowDetailsDraftRequestDTO name(String en, String bn, Integer baseVersion) {
        WorkflowDetailsDraftRequestDTO request = new WorkflowDetailsDraftRequestDTO();
        Map<String, String> displayName = new LinkedHashMap<>();
        displayName.put("en", en);
        displayName.put("bn", bn);
        request.setDisplayName(displayName);
        request.setBaseVersion(baseVersion);
        return request;
    }

    private static WorkflowFormDraftRequestDTO request(String formInput, Integer baseVersion, String draftHash) {
        WorkflowFormDraftRequestDTO request = new WorkflowFormDraftRequestDTO();
        request.setFormInput(formInput);
        request.setBaseVersion(baseVersion);
        request.setDraftHash(draftHash);
        return request;
    }

    /** A user whose only role is {@code role}, holding {@code keys}. */
    private void signInAs(String role, String... keys) {
        Role roleDto = new Role();
        roleDto.setName(role);
        UserContextDTO user = new UserContextDTO();
        user.setId(1L);
        user.setIsSuperUser(false);
        user.setRoles(List.of(roleDto));
        UserContextHolder.setUserDto(user);
        when(permissionRows.apisOfRoles(any())).thenReturn(java.util.Arrays.stream(keys)
                .map(WorkflowPermissionService.KEY_APIS::get).toList());
    }

    private static void signIn(long id, boolean superUser) {
        UserContextDTO user = new UserContextDTO();
        user.setId(id);
        user.setIsSuperUser(superUser);
        user.setRoles(List.of());
        UserContextHolder.setUserDto(user);
    }

    private static FormMeta formMeta(Long id, String type, ClinicalWorkflow workflow, String json) {
        FormMeta form = new FormMeta();
        form.setId(id);
        form.setFormType(type);
        form.setClinicalWorkflow(workflow);
        form.setFormInput(json);
        return form;
    }

    /** Like the database: one draft and one published row per form, unique version numbers. */
    private FormDefinition saveDefinition(FormDefinition row) {
        long sameStatus = definitionRows.stream().filter(r -> r != row && r.getFormType().equals(row.getFormType())
                && !FormDefinition.STATUS_ARCHIVED.equals(row.getStatus()) && r.getStatus().equals(row.getStatus())).count();
        long sameVersion = definitionRows.stream().filter(r -> r != row && r.getFormType().equals(row.getFormType())
                && r.getVersion().equals(row.getVersion())).count();
        if (sameStatus > 0 || sameVersion > 0) {
            throw new DataIntegrityViolationException("unique index");
        }
        stamp(row);
        if (!definitionRows.contains(row)) {
            definitionRows.add(row);
        }
        return row;
    }

    /** Like the database: one published version per workflow, unique version numbers. */
    private WorkflowVersion saveVersion(WorkflowVersion row) {
        long clash = versionRows.stream().filter(r -> r != row && r.getWorkflowKey().equals(row.getWorkflowKey())
                && ((Objects.nonNull(row.getVersion()) && row.getVersion().equals(r.getVersion()))
                || (!WorkflowVersion.STATUS_ARCHIVED.equals(row.getStatus()) && r.getStatus().equals(row.getStatus())))).count();
        if (clash > 0) {
            throw new DataIntegrityViolationException("unique index");
        }
        boolean added = Objects.isNull(row.getId());
        stamp(row);
        if (added) {
            versionRows.add(row);
        }
        return row;
    }

    /** What the entity listeners do on save: id, timestamps and who saved it. */
    private void stamp(BaseEntity row) {
        if (Objects.isNull(row.getId())) {
            row.setId(nextId++);
            row.setCreatedAt(new Date());
        }
        row.setUpdatedAt(new Date(System.currentTimeMillis() + nextId++));
        row.setUpdatedBy(UserContextHolder.getUserDto().getId());
    }

    /** Compares form JSON without the {@code time} stamp. */
    private static final class VersionlessJson {
        static String of(String json) {
            return WorkflowVersionService.hash(ClinicalFormAdminService.parse(json, "test"));
        }
    }
    /** The default list with nothing view-only, so a second form (the summary) can be edited in these tests. */
    static WorkflowCatalog everythingEditable() {
        List<WorkflowCatalog.Entry> entries = SeededCatalog.ENTRIES.stream().map(e -> new WorkflowCatalog.Entry(e.key(),
                e.name(), e.formTypes(), e.shownAs(), e.manifestSlug(), e.labelKey(), List.of(), List.of(), Map.of(),
                e.ages(), e.appRules(), e.appInputs())).toList();
        return new WorkflowCatalog(null) {
            @Override
            public List<WorkflowCatalog.Entry> entries() {
                return entries;
            }
        };
    }

    /** UHIS-3832: restoring a version from before the visit marks keeps the live marks, so publish is not blocked. */
    @Test
    void aRestoredFormKeepsTheLiveVisitMarks() {
        tools.jackson.databind.JsonNode old = ClinicalFormAdminService.parse("{\"formLayout\":[{\"id\":\"height\",\"title\":\"Ht\"},"
                + "{\"id\":\"bp\",\"title\":\"BP\",\"visit\":\"FIRST\"}]}", "old");
        tools.jackson.databind.JsonNode live = ClinicalFormAdminService.parse("{\"formLayout\":[{\"id\":\"height\",\"title\":\"Height\","
                + "\"visit\":\"FIRST\"},{\"id\":\"bp\",\"title\":\"BP\"}]}", "live");

        tools.jackson.databind.JsonNode restored = WorkflowVersionService.withVisitsOf(old, live);

        assertEquals("{\"formLayout\":[{\"id\":\"height\",\"title\":\"Ht\",\"visit\":\"FIRST\"},{\"id\":\"bp\",\"title\":\"BP\"}]}",
                ClinicalFormAdminService.write(restored));
        assertTrue(FormEditPolicy.check("anc", live, restored).violations().isEmpty());
    }
}
