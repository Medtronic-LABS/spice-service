package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Role;
import com.mdtlabs.coreplatform.spiceservice.common.ConfigVersionService;
import com.mdtlabs.coreplatform.spiceservice.common.PolicyViolationException;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowDraftDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.ClinicalWorkflowManifest;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowFormDraftRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowTranslationImportDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowTranslationSaveRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowTranslationsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowVersionDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.FormDefinition;
import com.mdtlabs.coreplatform.spiceservice.common.model.FormMeta;
import com.mdtlabs.coreplatform.spiceservice.common.model.WorkflowVersion;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ClinicalWorkflowConditionsRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ClinicalWorkflowManifestRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.FormDefinitionRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.FormMetaRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.WorkflowPermissionRepository;


/**
 * UHIS-3823 (WB1-B5): translations: list with status and coverage, save into the draft, Outdated after the English
 * changes, mark reviewed, Excel download and upload. Repositories are backed by lists, as in
 * {@link WorkflowVersionServiceTest}.
 */
class WorkflowTranslationServiceTest {

    private static final String ANC = "{\"time\":1,\"formLayout\":["
            + "{\"id\":\"general\",\"viewType\":\"CardView\",\"title\":\"General\",\"titleCulture\":\"সাধারণ\"},"
            + "{\"id\":\"weight\",\"viewType\":\"EditText\",\"family\":\"general\",\"orderId\":1,\"title\":\"Weight\",\"titleCulture\":\"ওজন\","
            + "\"hint\":\"In {unit}\",\"hintCulture\":\"{unit} এ\"},"
            + "{\"id\":\"height\",\"viewType\":\"EditText\",\"family\":\"general\",\"orderId\":2,\"title\":\"Height\"},"
            + "{\"id\":\"danger\",\"viewType\":\"SingleSelectionView\",\"family\":\"general\",\"orderId\":3,\"title\":\"Danger signs\","
            + "\"optionsList\":[{\"id\":\"yes\",\"name\":\"Yes\",\"cultureValue\":\"হ্যাঁ\"},{\"id\":\"no\",\"name\":\"No\"}]},"
            + "{\"id\":\"note\",\"viewType\":\"Instruction\",\"family\":\"general\",\"orderId\":4,\"title\":\"Advice\","
            + "\"instructions\":[\"Rest\",\"Drink water\"],\"instructionsCulture\":[\"বিশ্রাম\"]}]}";
    private static final String SUMMARY = "{\"formLayout\":["
            + "{\"id\":\"next_visit\",\"viewType\":\"DatePicker\",\"title\":\"Next visit\"}]}";

    private final FormMetaRepository formMetas = mock(FormMetaRepository.class);
    private final FormDefinitionRepository definitions = mock(FormDefinitionRepository.class);
    private final WorkflowVersionStore versionRepo = mock(WorkflowVersionStore.class);
    private final PlatformTransactionManager transactions = mock(PlatformTransactionManager.class);
    private final WorkflowPermissionRepository permissionRows = mock(WorkflowPermissionRepository.class);
    private final WorkflowPermissionService permissions = new WorkflowPermissionService(permissionRows);
    private final ClinicalWorkflowConditionsRepository conditions = mock(ClinicalWorkflowConditionsRepository.class);
    private final ClinicalWorkflowManifestRepository manifests = rmnchManifestWithAncName();
    private final WorkflowVersionService versions = new WorkflowVersionService(formMetas, definitions, versionRepo,
            mock(ConfigVersionService.class), transactions, permissions, manifests, conditions, "v1", WorkflowVersionServiceTest.everythingEditable(), SeededLanguages.languages());

    /** The RMNCH manifest with ANC's display name, as the tile-label migration seeds it: publishing ANC needs a name. */
    private static ClinicalWorkflowManifestRepository rmnchManifestWithAncName() {
        ClinicalWorkflowManifest row = new ClinicalWorkflowManifest();
        row.setClinicalWorkflowId(4L);
        row.setManifestVersion(1);
        Map<String, Object> manifest = new LinkedHashMap<>();
        manifest.put("slug", "rmnch");
        manifest.put("tile", Map.of("subModules", Map.of("anc", Map.of("labels", Map.of("en", "ANC")))));
        row.setManifest(manifest);
        ClinicalWorkflowManifestRepository repository = mock(ClinicalWorkflowManifestRepository.class);
        when(repository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(List.of(row));
        when(repository.save(any(ClinicalWorkflowManifest.class))).thenAnswer(call -> call.getArgument(0));
        return repository;
    }
    private final WorkflowTranslationService service = new WorkflowTranslationService(versions, permissions, transactions);

    private final List<FormDefinition> definitionRows = new ArrayList<>();
    private final List<WorkflowVersion> versionRows = new ArrayList<>();
    private FormMeta anc;
    private long nextId = 1;

    @BeforeEach
    void setUp() {
        signIn(true);
        ClinicalWorkflow rmnch = new ClinicalWorkflow();
        rmnch.setId(4L);
        anc = formMeta(23L, "anc", rmnch, ANC);
        when(formMetas.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(List.of(anc, formMeta(109L, "rmnch_anc_summary", rmnch, SUMMARY)));
        when(formMetas.save(any(FormMeta.class))).thenAnswer(call -> call.getArgument(0));
        when(transactions.getTransaction(any())).thenReturn(mock(TransactionStatus.class));
        when(definitions.findByFormTypeAndIsDeletedFalseOrderByVersionDesc(anyString())).thenAnswer(call ->
                definitionRows.stream().filter(r -> r.getFormType().equals(call.getArgument(0)))
                        .sorted(Comparator.comparing(FormDefinition::getVersion).reversed()).toList());
        when(definitions.saveAndFlush(any(FormDefinition.class))).thenAnswer(call -> save(definitionRows, call.getArgument(0)));
        doAnswer(call -> definitionRows.remove((FormDefinition) call.getArgument(0))).when(definitions).delete(any(FormDefinition.class));
        when(definitions.userNames(any())).thenReturn(List.<Object[]>of(new Object[] {1L, "Asha Rahman"}));
        when(versionRepo.findByWorkflowKeyAndIsDeletedFalseOrderByVersionDesc(anyString())).thenAnswer(call ->
                versionRows.stream().filter(r -> r.getWorkflowKey().equals(call.getArgument(0)))
                        .sorted(Comparator.comparing(WorkflowVersion::getVersion, Comparator.nullsLast(Comparator.<Integer>naturalOrder())).reversed()).toList());
        when(versionRepo.saveAndFlush(any(WorkflowVersion.class))).thenAnswer(call -> save(versionRows, call.getArgument(0)));
        doAnswer(call -> versionRows.remove((WorkflowVersion) call.getArgument(0))).when(versionRepo).delete(any(WorkflowVersion.class));
        when(conditions.conditionsOf(anyString())).thenReturn(List.of());
    }

    @AfterEach
    void clear() {
        UserContextHolder.clear();
    }

    @Test
    void theTextsOfAViewOnlyFormAreLeftOut() {
        WorkflowVersionService builder = new WorkflowVersionService(formMetas, definitions, versionRepo, mock(ConfigVersionService.class),
                transactions, permissions, mock(ClinicalWorkflowManifestRepository.class), conditions, "v1", SeededCatalog.catalog(), SeededLanguages.languages());

        List<String> keys = keys(new WorkflowTranslationService(builder, permissions, transactions).list("anc"));

        assertEquals(10, keys.size());
        assertTrue(keys.stream().noneMatch(k -> k.startsWith("rmnch_anc_summary|")));
    }

    @Test
    void everyTextIsListedInFormOrderWithItsStatusAndTheCoverage() {
        WorkflowTranslationsDTO list = service.list("anc");

        assertEquals(List.of("anc|general|title", "anc|weight|title", "anc|weight|hint", "anc|height|title", "anc|danger|title",
                "anc|danger|option|yes", "anc|danger|option|no", "anc|note|title", "anc|note|instruction|0",
                "anc|note|instruction|1", "rmnch_anc_summary|next_visit|title"), keys(list));
        assertEquals(11, list.getTotal());
        assertEquals(5, list.getDone());
        assertEquals(6, list.getMissing());
        assertEquals(0, list.getOutdated(), "texts already live when versioning started are never outdated");
        assertEquals(45, list.getCoverage());
        WorkflowTranslationsDTO.Row yes = row(list, "anc|danger|option|yes");
        assertEquals("General › Danger signs › Yes", yes.getWhere());
        assertEquals("Option", yes.getType());
        assertEquals("হ্যাঁ", yes.getBn());
        assertEquals("MISSING", row(list, "anc|note|instruction|1").getStatus());
        assertEquals(1000, row(list, "anc|note|instruction|1").getMaxLength());
        assertEquals(300, row(list, "anc|height|title").getMaxLength());
    }

    @Test
    void savedTranslationsGoIntoTheDraftOnlyAndEveryKindOfTextCanBeSet() {
        WorkflowDraftDTO draft = service.save("anc", save(1, Map.of("anc|height|title", " উচ্চতা ", "anc|danger|option|no", "না",
                "anc|note|instruction|1", "পানি পান করুন", "rmnch_anc_summary|next_visit|title", "পরবর্তী ভিজিট")));

        assertTrue(draft.isHasDraft());
        assertEquals(ANC, anc.getFormInput(), "phones still get the live form until it is published");
        WorkflowTranslationsDTO list = service.list("anc");
        assertEquals("উচ্চতা", row(list, "anc|height|title").getBn());
        assertEquals("না", row(list, "anc|danger|option|no").getBn());
        assertEquals("পানি পান করুন", row(list, "anc|note|instruction|1").getBn());
        assertEquals("পরবর্তী ভিজিট", row(list, "rmnch_anc_summary|next_visit|title").getBn());
        assertEquals(9, list.getDone());
        assertTrue(draft.getForms().get(0).getFormInput().contains("\"instructionsCulture\":[\"বিশ্রাম\",\"পানি পান করুন\"]"));
    }

    @Test
    void aBlankTranslationRemovesItSoTheAppShowsTheEnglish() {
        WorkflowDraftDTO draft = service.save("anc", save(1, Map.of("anc|weight|title", "  ")));

        assertFalse(draft.getForms().get(0).getFormInput().contains("ওজন"));
        assertEquals("MISSING", row(service.list("anc"), "anc|weight|title").getStatus());
    }

    @Test
    void aTranslationLeftUnchangedAfterTheEnglishChangesIsOutdatedUntilUpdated() {
        publishEnglish("\"Weight\"", "\"Body weight\"");

        WorkflowTranslationsDTO list = service.list("anc");
        WorkflowTranslationsDTO.Row weight = row(list, "anc|weight|title");
        assertEquals("OUTDATED", weight.getStatus());
        assertEquals("Weight", weight.getTranslatedFrom());
        assertEquals(1, list.getOutdated());
        assertEquals(45, list.getCoverage(), "an outdated text still has Bangla");
        assertEquals("DONE", row(list, "anc|weight|hint").getStatus());

        service.save("anc", save(2, Map.of("anc|weight|title", "শরীরের ওজন")));
        assertEquals("DONE", row(service.list("anc"), "anc|weight|title").getStatus());
    }

    @Test
    void anEnglishChangeStillInTheDraftAlreadyShowsItsTranslationAsOutdated() {
        versions.saveFormDraft("anc", "anc", form(ANC.replace("\"Height\"", "\"Body height\"").replace("\"Weight\"", "\"Body weight\""), 1));

        assertEquals("OUTDATED", row(service.list("anc"), "anc|weight|title").getStatus());
        assertEquals("MISSING", row(service.list("anc"), "anc|height|title").getStatus());
    }

    @Test
    void theDraftWarnsHowManyTranslatedTextsAreOutdatedUntilTheyAreReviewedOrUpdated() {
        String warning = "anc: 1 Bangla text is outdated: the English changed after the Bangla was written.";
        WorkflowDraftDTO renamed = versions.saveFormDraft("anc", "anc", form(ANC.replace("\"Weight\"", "\"Body weight\""), 1));
        assertTrue(renamed.getWarnings().contains(warning), renamed.getWarnings().toString());
        assertTrue(renamed.getProblems().isEmpty(), "a warning never blocks publishing");

        WorkflowDraftDTO reviewed = service.save("anc", reviewed(1, "anc|weight|title"));
        assertFalse(reviewed.getWarnings().contains(warning));

        versions.discardDraft("anc");
        versions.saveFormDraft("anc", "anc", form(ANC.replace("\"Weight\"", "\"Body weight\""), 1));
        WorkflowDraftDTO updated = service.save("anc", save(1, Map.of("anc|weight|title", "শরীরের ওজন")));
        assertFalse(updated.getWarnings().contains(warning));
    }

    @Test
    void markReviewedIsDraftedPublishedAndDiscardedWithTheWorkflow() {
        publishEnglish("\"Weight\"", "\"Body weight\"");

        WorkflowDraftDTO draft = service.save("anc", reviewed(2, "anc|weight|title", "anc|height|title"));
        assertTrue(draft.isHasDraft());
        assertEquals(List.of("Translations: 1 Bangla text marked reviewed (still correct after the English changed)"), draft.getChanges());
        assertEquals("DONE", row(service.list("anc"), "anc|weight|title").getStatus());

        versions.discardDraft("anc");
        assertEquals("OUTDATED", row(service.list("anc"), "anc|weight|title").getStatus());

        service.save("anc", reviewed(2, "anc|weight|title"));
        WorkflowVersionDTO published = versions.publish("anc", 2);
        assertEquals(3, published.getVersion());
        assertEquals("DONE", row(service.list("anc"), "anc|weight|title").getStatus());
        assertFalse(versions.draft("anc").isHasDraft());

        publishEnglish("\"Body weight\"", "\"Weight today\"");
        assertEquals("OUTDATED", row(service.list("anc"), "anc|weight|title").getStatus(), "a later English change needs a new review");
    }

    @Test
    void markingATextThatIsNotOutdatedChangesNothing() {
        WorkflowDraftDTO draft = service.save("anc", reviewed(1, "anc|weight|title"));

        assertFalse(draft.isHasDraft());
    }

    @Test
    void aTranslatorMaySaveTranslationsButNotWithoutAnyTranslationKey() {
        signInAs("TRANSLATOR", WorkflowPermissionService.VIEW, WorkflowPermissionService.TRANSLATE);
        assertTrue(service.save("anc", save(1, Map.of("anc|height|title", "উচ্চতা"))).isHasDraft());

        signInAs("VIEWER", WorkflowPermissionService.VIEW);
        var saveInput = save(1, Map.of("anc|height|title", "উচ্চতা"));
        assertThrows(ForbiddenException.class, () -> service.save("anc", saveInput));
        var byteArrayInputStreamInput = new ByteArrayInputStream(service.export("anc"));
        assertThrows(ForbiddenException.class, () -> service.importFile("anc", byteArrayInputStreamInput, false, null));
    }

    @Test
    void anUnknownTextOrATranslationTooLongIsRefusedAndNothingIsSaved() {
        var saveInput = save(1, Map.of("anc|nope|title", "x"));
        assertThrows(BadRequestException.class, () -> service.save("anc", saveInput));
        var saveInput2 = save(1, Map.of("anc|height|title", "ক".repeat(301)));
        PolicyViolationException tooLong = assertThrows(PolicyViolationException.class,
                () -> service.save("anc", saveInput2));
        assertEquals(PolicyViolationException.POLICY_VIOLATION, tooLong.getCode());
        var workflowTranslationSaveRequestDTOInput = new WorkflowTranslationSaveRequestDTO();
        assertThrows(BadRequestException.class, () -> service.save("anc", workflowTranslationSaveRequestDTOInput));
        assertFalse(versions.draft("anc").isHasDraft());
    }

    @Test
    void aTranslationThatDropsAPlaceholderIsSavedButBlocksPublishing() {
        WorkflowDraftDTO draft = service.save("anc", save(1, Map.of("anc|weight|hint", "এককে")));

        assertTrue(draft.getProblems().stream().anyMatch(p -> p.message().contains("drops {unit}")));
        assertThrows(PolicyViolationException.class, () -> versions.publish("anc", 1));
    }

    @Test
    void aSaveFromAnOlderVersionIsRefused() {
        publishEnglish("\"Weight\"", "\"Body weight\"");

        var saveInput = save(1, Map.of("anc|height|title", "উচ্চতা"));
        assertThrows(com.mdtlabs.coreplatform.commonservice.common.exception.DataConflictException.class,
                () -> service.save("anc", saveInput));
    }

    @Test
    void theDownloadHasEveryTextAndAnAboutSheetForThisWorkflow() throws IOException {
        publishEnglish("\"Weight\"", "\"Body weight\"");

        try (XSSFWorkbook book = new XSSFWorkbook(new ByteArrayInputStream(service.export("anc")))) {
            assertEquals(List.of("Translations", "Instructions", "About"),
                    List.of(book.getSheetName(0), book.getSheetName(1), book.getSheetName(2)));
            Sheet sheet = book.getSheet("Translations");
            assertEquals(11, sheet.getLastRowNum());
            assertEquals("Key", sheet.getRow(0).getCell(0).getStringCellValue());
            Row weight = sheet.getRow(2);
            assertEquals("anc|weight|title", weight.getCell(0).getStringCellValue());
            assertEquals("Body weight", weight.getCell(4).getStringCellValue());
            assertEquals("ওজন", weight.getCell(5).getStringCellValue());
            assertEquals("OUTDATED", weight.getCell(6).getStringCellValue());
            assertEquals("Weight", weight.getCell(7).getStringCellValue());
            assertEquals("anc", book.getSheet("About").getRow(0).getCell(1).getStringCellValue());
        }
    }

    @Test
    void anUploadIsCheckedRowByRowThenAppliedToTheDraft() {
        byte[] file = edit(service.export("anc"), sheet -> {
            translation(sheet, "anc|height|title", "উচ্চতা");                 // new
            translation(sheet, "anc|weight|title", "দেহের ওজন");              // changed
            translation(sheet, "anc|danger|title", "");                     // blank
            translation(sheet, "anc|weight|hint", "এককে");                  // drops the unit placeholder
            translation(sheet, "anc|danger|option|no", "ন".repeat(301));    // too long
            english(sheet, "anc|note|title", "Old advice");            // English changed since download
            translation(sheet, "anc|note|title", "পরামর্শ");
            Row extra = sheet.createRow(sheet.getLastRowNum() + 1);
            extra.createCell(0).setCellValue("anc|gone|title");        // no such text now
            extra.createCell(5).setCellValue("x");
            Row repeat = sheet.createRow(sheet.getLastRowNum() + 1);
            repeat.createCell(0).setCellValue("anc|height|title");     // repeated
            repeat.createCell(4).setCellValue("Height");
            repeat.createCell(5).setCellValue("আবার");
            sheet.getRow(0).createCell(8).setCellValue("Hindi");      // other columns are ignored and listed
            sheet.getRow(0).createCell(9).setCellValue("Notes");
        });

        WorkflowTranslationImportDTO check = service.importFile("anc", new ByteArrayInputStream(file), false, null);
        assertFalse(check.isApplied());
        assertNull(check.getDraft());
        assertEquals(1, check.getSummary().get("NEW"));
        assertEquals(1, check.getSummary().get("CHANGED"));
        assertEquals(1, check.getSummary().get("BLOCKED"));
        assertEquals(1, check.getSummary().get("TOO_LONG"));
        assertEquals(1, check.getSummary().get("OUTDATED"));
        assertEquals(2, check.getSummary().get("SKIPPED"));
        assertEquals(3, check.getSummary().get("BLANK"), "danger signs, advice line 2 and next visit have no Bangla in the file");
        assertEquals(2, check.getApplicable());
        assertEquals(List.of("Hindi", "Notes"), check.getIgnoredColumns(), "the download's own columns are not listed");
        assertFalse(versions.draft("anc").isHasDraft(), "checking saves nothing");

        WorkflowTranslationImportDTO applied = service.importFile("anc", new ByteArrayInputStream(file), true, 1);
        assertTrue(applied.isApplied());
        assertTrue(applied.getDraft().isHasDraft());
        WorkflowTranslationsDTO list = service.list("anc");
        assertEquals("উচ্চতা", row(list, "anc|height|title").getBn());
        assertEquals("দেহের ওজন", row(list, "anc|weight|title").getBn());
        assertEquals("{unit} এ", row(list, "anc|weight|hint").getBn(), "blocked rows are never applied");
        assertEquals("", row(list, "anc|note|title").getBn(), "outdated rows are never applied");
    }

    @Test
    void aFileForAnotherWorkflowOrNotAnExcelFileIsRejected() {
        byte[] pnc = edit(service.export("anc"), sheet -> { });
        byte[] other = edit(pnc, sheet -> sheet.getWorkbook().getSheet("About").getRow(0).getCell(1).setCellValue("pnc"));

        var byteArrayInputStreamInput = new ByteArrayInputStream(other);
        BadRequestException wrong = assertThrows(BadRequestException.class,
                () -> service.importFile("anc", byteArrayInputStreamInput, false, null));
        assertTrue(wrong.getMessage().contains("Upload rejected: this file is for Postnatal care, not Antenatal care"), wrong.getMessage());
        var byteArrayInputStreamInput2 = new ByteArrayInputStream("a,b".getBytes());
        BadRequestException notExcel = assertThrows(BadRequestException.class,
                () -> service.importFile("anc", byteArrayInputStreamInput2, false, null));
        assertTrue(notExcel.getMessage().contains("Upload rejected"), notExcel.getMessage());
        byte[] noAbout = edit(pnc, sheet -> sheet.getWorkbook().removeSheetAt(2));
        var byteArrayInputStreamInput3 = new ByteArrayInputStream(noAbout);
        assertThrows(BadRequestException.class, () -> service.importFile("anc", byteArrayInputStreamInput3, false, null));
    }

    @Test
    void aTooLargeFileIsRejectedBeforeTheWorkbookIsBuilt() throws IOException {
        byte[] big = new byte[WorkflowTranslationService.MAX_FILE_BYTES + 1];
        ByteArrayInputStream bigFile = new ByteArrayInputStream(big);
        BadRequestException tooBig = assertThrows(BadRequestException.class, () -> service.importFile("anc", bigFile, false, null));
        assertTrue(tooBig.getMessage().contains("Upload rejected: it is larger than 2 MB"), tooBig.getMessage());

        // a small zip that unpacks to more than the limit (zeros compress about 1000 to 1)
        ByteArrayOutputStream bomb = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bomb)) {
            zip.putNextEntry(new ZipEntry("xl/worksheets/sheet1.xml"));
            byte[] zeros = new byte[1024 * 1024];
            for (int i = 0; i <= WorkflowTranslationService.MAX_UNZIPPED_BYTES / zeros.length; i++) {
                zip.write(zeros);
            }
            zip.closeEntry();
        }
        assertTrue(bomb.size() < WorkflowTranslationService.MAX_FILE_BYTES, "the test file itself is small: " + bomb.size());
        ByteArrayInputStream bombFile = new ByteArrayInputStream(bomb.toByteArray());
        BadRequestException unpacked = assertThrows(BadRequestException.class, () -> service.importFile("anc", bombFile, false, null));
        assertTrue(unpacked.getMessage().contains("Upload rejected: its content is too large"), unpacked.getMessage());

        // our own download is far below both limits and is still read
        assertEquals(0, service.importFile("anc", new ByteArrayInputStream(service.export("anc")), false, null).getIgnoredColumns().size());
    }

    @Test
    void applyingAFileWithNothingNewIsRefused() {
        var byteArrayInputStreamInput = new ByteArrayInputStream(service.export("anc"));
        assertThrows(BadRequestException.class, () -> service.importFile("anc", byteArrayInputStreamInput, true, 1));
    }

    // ---- helpers

    private void publishEnglish(String from, String to) {
        WorkflowDraftDTO now = versions.draft("anc");
        String working = now.getForms().get(0).getFormInput();
        versions.saveFormDraft("anc", "anc", form(working.replace(from, to), now.getLiveVersion()));
        versions.publish("anc", now.getLiveVersion());
    }

    private static WorkflowFormDraftRequestDTO form(String json, int base) {
        WorkflowFormDraftRequestDTO request = new WorkflowFormDraftRequestDTO();
        request.setFormInput(json);
        request.setBaseVersion(base);
        return request;
    }

    private static WorkflowTranslationSaveRequestDTO save(int base, Map<String, String> translations) {
        WorkflowTranslationSaveRequestDTO request = new WorkflowTranslationSaveRequestDTO();
        List<WorkflowTranslationSaveRequestDTO.Item> items = new ArrayList<>();
        new LinkedHashMap<>(translations).forEach((k, v) -> {
            WorkflowTranslationSaveRequestDTO.Item item = new WorkflowTranslationSaveRequestDTO.Item();
            item.setKey(k);
            item.setBn(v);
            items.add(item);
        });
        request.setItems(items);
        request.setBaseVersion(base);
        return request;
    }

    private static WorkflowTranslationSaveRequestDTO reviewed(int base, String... keys) {
        WorkflowTranslationSaveRequestDTO request = new WorkflowTranslationSaveRequestDTO();
        request.setReviewed(List.of(keys));
        request.setBaseVersion(base);
        return request;
    }

    private static List<String> keys(WorkflowTranslationsDTO list) {
        return list.getRows().stream().map(WorkflowTranslationsDTO.Row::getKey).toList();
    }

    private static WorkflowTranslationsDTO.Row row(WorkflowTranslationsDTO list, String key) {
        return list.getRows().stream().filter(r -> r.getKey().equals(key)).findFirst().orElseThrow();
    }

    private static byte[] edit(byte[] file, Consumer<Sheet> change) {
        try (XSSFWorkbook book = new XSSFWorkbook(new ByteArrayInputStream(file)); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            change.accept(book.getSheet("Translations"));
            book.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Row rowOf(Sheet sheet, String key) {
        for (Row row : sheet) {
            if (key.equals(row.getCell(0).getStringCellValue())) {
                return row;
            }
        }
        throw new IllegalArgumentException(key);
    }

    private static void translation(Sheet sheet, String key, String value) {
        rowOf(sheet, key).getCell(5).setCellValue(value);
    }

    private static void english(Sheet sheet, String key, String value) {
        rowOf(sheet, key).getCell(4).setCellValue(value);
    }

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

    private static void signIn(boolean superUser) {
        UserContextDTO user = new UserContextDTO();
        user.setId(1L);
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

    /** Saves like the database, refusing a second draft or published row (as the unique indexes do). */
    private <T extends BaseEntity> T save(List<T> rows, T row) {
        boolean clash = rows.stream().anyMatch(r -> r != row && sameSlot(r, row));
        if (clash) {
            throw new DataIntegrityViolationException("unique index");
        }
        if (Objects.isNull(row.getId())) {
            row.setId(nextId++);
            row.setCreatedAt(new Date());
            rows.add(row);
        }
        row.setUpdatedAt(new Date(System.currentTimeMillis() + nextId++));
        row.setUpdatedBy(1L);
        return row;
    }

    private static boolean sameSlot(BaseEntity a, BaseEntity b) {
        if (a instanceof FormDefinition x && b instanceof FormDefinition y) {
            return x.getFormType().equals(y.getFormType()) && (x.getVersion().equals(y.getVersion())
                    || (!FormDefinition.STATUS_ARCHIVED.equals(y.getStatus()) && x.getStatus().equals(y.getStatus())));
        }
        if (a instanceof WorkflowVersion x && b instanceof WorkflowVersion y) {
            return x.getWorkflowKey().equals(y.getWorkflowKey()) && ((Objects.nonNull(y.getVersion()) && y.getVersion().equals(x.getVersion()))
                    || (!WorkflowVersion.STATUS_ARCHIVED.equals(y.getStatus()) && x.getStatus().equals(y.getStatus())));
        }
        return false;
    }
}
