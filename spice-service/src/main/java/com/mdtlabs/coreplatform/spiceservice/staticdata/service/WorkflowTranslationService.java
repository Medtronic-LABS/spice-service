package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.zip.ZipInputStream;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import tools.jackson.databind.JsonNode;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.spiceservice.common.PolicyViolationException;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PolicyProblem;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowDraftDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowFormDraftRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowTranslationImportDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowTranslationSaveRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowTranslationsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.FormDefinition;

/**
 * UHIS-3823 (WB1-B5, PRD use case 5): translations of a workflow's texts into Bangla.
 * <ul>
 *   <li><b>List.</b> Every text of the working forms ({@link TranslationTexts}) with its Bangla and status, and the
 *       coverage.</li>
 *   <li><b>Status.</b> No Bangla → {@code MISSING}. Bangla kept unchanged while its English was reworded →
 *       {@code OUTDATED}: walking back through the form's versions while the Bangla stays the same, the English it was
 *       written for differs from today's. Updating the Bangla, or marking it reviewed (stored with the workflow's
 *       details, so it is drafted, published and restored with them), makes it {@code DONE}. Texts already live when
 *       versioning started are {@code DONE} or {@code MISSING}.</li>
 *   <li><b>Save.</b> Bangla edits go into the forms' drafts through {@link WorkflowVersionService#saveFormDraft}, so
 *       the same edit policy, access and conflict checks apply; phones see them only after publishing.</li>
 *   <li><b>Excel.</b> Download every text (sheets Translations, Instructions, About); upload a filled-in copy, see what
 *       it would change, then apply it to the draft. Only the Key, English and Bangla columns are read; other columns
 *       (another language, notes) are ignored.</li>
 * </ul>
 * Reading and downloading need {@code workflow.view}; saving, marking reviewed and uploading need
 * {@code workflow.translate} or {@code workflow.edit}.
 */
@Service
public class WorkflowTranslationService {

    private static final int BAD_REQUEST = 23200;
    static final String DONE = "DONE";
    static final String MISSING = "MISSING";
    static final String OUTDATED = "OUTDATED";
    static final String NEW = "NEW";
    static final String CHANGED = "CHANGED";
    static final String UNCHANGED = "UNCHANGED";
    static final String BLANK = "BLANK";
    static final String SKIPPED = "SKIPPED";
    static final String BLOCKED = "BLOCKED";
    static final String TOO_LONG = "TOO_LONG";
    static final String SHEET = "Translations";
    static final String ABOUT = "About";
    static final String INSTRUCTIONS = "Instructions";
    static final String FILE_FORMAT = "uhis-workflow-translations-1";
    private static final String KEY_HEADER = "Key";
    private static final String EN_HEADER = "English";
    /** Where the second language's column is found in an upload. */
    private static final String SECOND_COLUMN = "second";
    private static final String WORKFLOW_KEY = "Workflow key";
    /** The Translations sheet's columns; the second language's columns carry its name from the culture table. */
    private static List<String> headers(String language) {
        return List.of(KEY_HEADER, "Form", "Where", "Type", EN_HEADER, language, "Status", language + " was written for");
    }
    private static final int MAX_ROWS = 20000;
    /** Largest upload: our own download of the biggest workflow is under 20 KB. */
    static final int MAX_FILE_BYTES = 2 * 1024 * 1024;
    /** Largest unzipped content of an upload (an .xlsx is a zip), checked before the workbook is built. */
    static final long MAX_UNZIPPED_BYTES = 50L * 1024 * 1024;

    private final WorkflowVersionService versions;
    private final WorkflowPermissionService permissions;
    private final TransactionTemplate transaction;

    public WorkflowTranslationService(WorkflowVersionService versions, WorkflowPermissionService permissions,
                                      PlatformTransactionManager transactionManager) {
        this.versions = versions;
        this.permissions = permissions;
        this.transaction = new TransactionTemplate(transactionManager);
    }

    /** One text of the working forms with its status. */
    record Status(TranslationTexts.Text text, String status, String translatedFrom) {
    }

    /** The working forms' texts, in form order, each with its status. */
    record Texts(WorkflowVersionService.State state, Map<String, JsonNode> forms, Map<String, Status> byKey) {
    }

    /** The name of the language the texts are translated into (culture table). */
    private String language() {
        return versions.languages().secondName();
    }

    /** Every text with its translation and status, and the coverage. */
    public WorkflowTranslationsDTO list(String key) {
        permissions.require(WorkflowPermissionService.VIEW);
        Texts texts = texts(entry(key));
        WorkflowTranslationsDTO dto = new WorkflowTranslationsDTO();
        dto.setLanguageCode(versions.languages().secondCode());
        dto.setLanguageName(language());
        WorkflowVersionService.State state = texts.state();
        dto.setKey(state.entry().key());
        dto.setName(state.entry().name());
        dto.setLiveVersion(state.live().getVersion());
        dto.setHasDraft(state.hasDraft());
        List<WorkflowTranslationsDTO.Row> rows = new ArrayList<>();
        for (Status s : texts.byKey().values()) {
            TranslationTexts.Text t = s.text();
            WorkflowTranslationsDTO.Row row = new WorkflowTranslationsDTO.Row();
            row.setKey(t.key());
            row.setFormType(t.formType());
            row.setFieldId(t.fieldId());
            row.setKind(t.kind());
            row.setWhere(t.where());
            row.setType(t.type());
            row.setEn(t.en());
            row.setBn(t.bn());
            row.setStatus(s.status());
            row.setTranslatedFrom(s.translatedFrom());
            row.setMaxLength(t.max());
            rows.add(row);
        }
        dto.setRows(rows);
        dto.setTotal(rows.size());
        dto.setDone((int) rows.stream().filter(r -> DONE.equals(r.getStatus())).count());
        dto.setMissing((int) rows.stream().filter(r -> MISSING.equals(r.getStatus())).count());
        dto.setOutdated((int) rows.stream().filter(r -> OUTDATED.equals(r.getStatus())).count());
        dto.setCoverage(rows.isEmpty() ? 100 : (int) Math.floor(100.0 * (dto.getDone() + dto.getOutdated()) / rows.size()));
        return dto;
    }

    /**
     * Saves Bangla texts and reviewed marks into the draft, all or nothing. An unknown key is refused (400); a Bangla
     * longer than its limit is refused (422); a Bangla that drops a {placeholder} is saved but blocks publishing, as for
     * any form save. Marking a text that is not outdated does nothing.
     */
    public WorkflowDraftDTO save(String key, WorkflowTranslationSaveRequestDTO request) {
        permissions.requireAny(WorkflowPermissionService.EDIT, WorkflowPermissionService.TRANSLATE);
        WorkflowCatalog.Entry entry = entry(key);
        WorkflowTranslationSaveRequestDTO sent = Objects.isNull(request) ? new WorkflowTranslationSaveRequestDTO() : request;
        Map<String, String> edits = new LinkedHashMap<>();
        if (Objects.nonNull(sent.getItems())) {
            for (WorkflowTranslationSaveRequestDTO.Item item : sent.getItems()) {
                if (Objects.isNull(item) || Objects.isNull(item.getKey())) {
                    throw new BadRequestException(BAD_REQUEST, "Each translation needs the key of its text");
                }
                edits.put(item.getKey(), Objects.isNull(item.getBn()) ? "" : item.getBn().trim());
            }
        }
        List<String> reviewed = Objects.isNull(sent.getReviewed()) ? List.of() : sent.getReviewed();
        if (edits.isEmpty() && reviewed.isEmpty()) {
            throw new BadRequestException(BAD_REQUEST, "Send " + language() + " texts or texts marked reviewed to save");
        }
        WorkflowDraftDTO result = transaction.execute(status -> apply(entry, sent.getBaseVersion(), edits, reviewed));
        // apply gives nothing back when nothing changed (e.g. only texts that are not outdated were marked)
        return Optional.ofNullable(result).orElseGet(() -> versions.draft(key));
    }

    /** The texts as an Excel file: Translations (one row per text), Instructions, About. */
    public byte[] export(String key) {
        permissions.require(WorkflowPermissionService.VIEW);
        Texts texts = texts(entry(key));
        WorkflowVersionService.State state = texts.state();
        try (XSSFWorkbook book = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CellStyle header = book.createCellStyle();
            Font bold = book.createFont();
            bold.setBold(true);
            header.setFont(bold);
            header.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            CellStyle wrap = book.createCellStyle();
            wrap.setWrapText(true);

            String language = language();
            List<String> headers = headers(language);
            Sheet sheet = book.createSheet(SHEET);
            Row head = sheet.createRow(0);
            for (int i = 0; i < headers.size(); i++) {
                Cell cell = head.createCell(i);
                cell.setCellValue(headers.get(i));
                cell.setCellStyle(header);
            }
            int r = 1;
            for (Status s : texts.byKey().values()) {
                TranslationTexts.Text t = s.text();
                Row row = sheet.createRow(r++);
                List<String> values = List.of(t.key(), t.formType(), t.where(), t.type(), t.en(), t.bn(), s.status(),
                        Objects.isNull(s.translatedFrom()) ? "" : s.translatedFrom());
                for (int i = 0; i < values.size(); i++) {
                    Cell cell = row.createCell(i);
                    cell.setCellValue(values.get(i));
                    if (i == 4 || i == 5) {
                        cell.setCellStyle(wrap);
                    }
                }
            }
            int[] widths = {12, 18, 45, 14, 50, 50, 12, 40};
            for (int i = 0; i < widths.length; i++) {
                sheet.setColumnWidth(i, widths[i] * 256);
            }
            sheet.createFreezePane(0, 1);
            sheet.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(0, Math.max(0, r - 1), 0, headers.size() - 1));

            Sheet help = book.createSheet(INSTRUCTIONS);
            List<String> lines = List.of(
                    "How to translate " + state.entry().name() + " with this file",
                    "",
                    "1. Fill in or correct the " + language + " column of the Translations sheet. Only the " + language
                            + " column is read.",
                    "2. Keep {placeholders} such as {name} exactly as they are in the English.",
                    "3. Do not change the Key column, and do not add or remove rows.",
                    "4. A blank " + language + " cell keeps the " + language + " that is there now. To remove a " + language
                            + " text, use the Translations page.",
                    "5. OUTDATED means the English changed after the " + language + " was written: check the " + language
                            + " and correct it.",
                    "6. You may add columns (for example another language or notes); they are ignored and listed when you upload.",
                    "7. Upload the file on the Translations page. You will see what it changes before it is applied to the draft.",
                    "8. Nothing reaches phones until the draft is published.");
            for (int i = 0; i < lines.size(); i++) {
                help.createRow(i).createCell(0).setCellValue(lines.get(i));
            }
            help.setColumnWidth(0, 110 * 256);

            Sheet about = book.createSheet(ABOUT);
            List<String[]> facts = List.of(new String[] {WORKFLOW_KEY, state.entry().key()},
                    new String[] {"Workflow", state.entry().name()},
                    new String[] {"Live version", String.valueOf(state.live().getVersion())},
                    new String[] {"Includes the unpublished draft", state.hasDraft() ? "Yes" : "No"},
                    new String[] {"Downloaded at", Instant.now().toString()},
                    new String[] {"File format", FILE_FORMAT});
            for (int i = 0; i < facts.size(); i++) {
                Row row = about.createRow(i);
                row.createCell(0).setCellValue(facts.get(i)[0]);
                row.createCell(1).setCellValue(facts.get(i)[1]);
            }
            about.setColumnWidth(0, 32 * 256);
            about.setColumnWidth(1, 40 * 256);
            book.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("The translation file could not be written", e);
        }
    }

    /**
     * Reads an uploaded translation file and says, row by row, what it would change. With {@code apply}, the new and
     * changed Bangla texts are saved into the draft (all or nothing); rows that are blocked, too long, outdated or
     * skipped are never applied. A file that is not a translation file of this workflow is refused.
     */
    public WorkflowTranslationImportDTO importFile(String key, InputStream file, boolean apply, Integer baseVersion) {
        permissions.requireAny(WorkflowPermissionService.EDIT, WorkflowPermissionService.TRANSLATE);
        WorkflowCatalog.Entry entry = entry(key);
        Upload upload = read(entry, file);
        List<String[]> lines = upload.lines();
        Texts texts = texts(entry);
        Map<String, Integer> summary = new LinkedHashMap<>();
        for (String result : List.of(NEW, CHANGED, UNCHANGED, BLANK, OUTDATED, SKIPPED, BLOCKED, TOO_LONG)) {
            summary.put(result, 0);
        }
        List<WorkflowTranslationImportDTO.Row> rows = new ArrayList<>();
        Map<String, String> edits = new LinkedHashMap<>();
        Set<String> seen = new HashSet<>();
        for (String[] line : lines) {
            WorkflowTranslationImportDTO.Row row = importRow(line, texts, seen, edits);
            summary.merge(row.getResult(), 1, Integer::sum);
            if (!UNCHANGED.equals(row.getResult())) {
                rows.add(row);
            }
        }
        WorkflowTranslationImportDTO dto = new WorkflowTranslationImportDTO();
        dto.setSummary(summary);
        dto.setRows(rows);
        dto.setIgnoredColumns(upload.ignoredColumns());
        dto.setApplicable(edits.size());
        if (apply) {
            if (edits.isEmpty()) {
                throw new BadRequestException(BAD_REQUEST, "The file has no new or changed " + language() + " texts to apply");
            }
            dto.setDraft(transaction.execute(status -> apply(entry, baseVersion, edits, List.of())));
            dto.setApplied(true);
        }
        return dto;
    }

    /** One row of an uploaded file: line number, key, English and Bangla. A new or changed Bangla is put in {@code edits}. */
    private WorkflowTranslationImportDTO.Row importRow(String[] line, Texts texts, Set<String> seen, Map<String, String> edits) {
        int number = Integer.parseInt(line[0]);
        String textKey = line[1];
        Status s = texts.byKey().get(textKey);
        WorkflowTranslationImportDTO.Row row = new WorkflowTranslationImportDTO.Row();
        row.setLine(number);
        row.setKey(textKey);
        row.setFileBn(line[3]);
        if (!seen.add(textKey)) {
            row.setResult(SKIPPED);
            row.setMessage("This text appears more than once in the file; only the first row is used.");
        } else if (Objects.isNull(s)) {
            row.setResult(SKIPPED);
            row.setMessage("This workflow has no such text now.");
        } else {
            compareRow(row, s.text(), line[2], line[3], edits);
        }
        return row;
    }

    /** What a row of the file would do to a text of the workflow. */
    private void compareRow(WorkflowTranslationImportDTO.Row row, TranslationTexts.Text t, String fileEn, String fileBn,
                            Map<String, String> edits) {
        row.setWhere(t.where());
        row.setEn(t.en());
        row.setCurrentBn(t.bn());
        Set<String> dropped = TranslationTexts.droppedPlaceholders(t.en(), fileBn);
        String result;
        if (!t.en().equals(fileEn)) {
            result = OUTDATED;
            row.setMessage("The English changed since this file was downloaded (now: \"" + t.en() + "\"). Download the file again.");
        } else if (fileBn.isEmpty()) {
            result = BLANK;
            row.setMessage(t.bn().isEmpty() ? "No " + language() + " yet; the app shows the English."
                    : "Blank in the file; the current " + language() + " is kept.");
        } else if (fileBn.equals(t.bn())) {
            result = UNCHANGED;
        } else if (fileBn.codePointCount(0, fileBn.length()) > t.max()) {
            result = TOO_LONG;
            row.setMessage("Use " + t.max() + " characters or fewer.");
        } else if (!dropped.isEmpty()) {
            result = BLOCKED;
            row.setMessage("Translation drops " + String.join(", ", dropped) + ".");
        } else {
            result = t.bn().isEmpty() ? NEW : CHANGED;
            edits.put(row.getKey(), fileBn);
        }
        row.setResult(result);
    }

    /** Saves the edits form by form, then the reviewed marks. Runs inside the caller's transaction. */
    private WorkflowDraftDTO apply(WorkflowCatalog.Entry entry, Integer baseVersion, Map<String, String> edits, List<String> reviewed) {
        Texts texts = texts(entry);
        WorkflowVersionService.State state = texts.state();
        WorkflowVersionService.checkBase(state, baseVersion);
        Map<String, List<TranslationTexts.Text>> byForm = changedByForm(entry, texts, edits);
        Set<String> marked = markedReviewed(entry, texts, edits, reviewed);
        WorkflowDraftDTO result = null;
        Integer live = state.live().getVersion();
        for (Map.Entry<String, List<TranslationTexts.Text>> form : byForm.entrySet()) {
            JsonNode json = texts.forms().get(form.getKey()).deepCopy();
            form.getValue().forEach(t -> TranslationTexts.setTranslation(json, t, edits.get(t.key())));
            FormDefinition draft = state.part(form.getKey()).draft();
            WorkflowFormDraftRequestDTO save = new WorkflowFormDraftRequestDTO();
            save.setFormInput(ClinicalFormAdminService.write(json));
            save.setBaseVersion(live);
            save.setDraftHash(Objects.isNull(draft) ? null : draft.getHash());
            result = versions.saveFormDraft(entry.key(), form.getKey(), save);
        }
        if (!marked.isEmpty()) {
            Map<String, String> next = new LinkedHashMap<>(state.workingReviewed());
            marked.forEach(k -> next.put(k, texts.byKey().get(k).text().en()));
            result = versions.saveReviewed(versions.load(entry), next);
        }
        return result;
    }

    /** The texts the edits change, by form; refused when a key is unknown or a Bangla is too long. */
    private Map<String, List<TranslationTexts.Text>> changedByForm(WorkflowCatalog.Entry entry, Texts texts,
                                                                   Map<String, String> edits) {
        List<PolicyProblem> tooLong = new ArrayList<>();
        Map<String, List<TranslationTexts.Text>> byForm = new LinkedHashMap<>();
        for (Map.Entry<String, String> edit : edits.entrySet()) {
            TranslationTexts.Text t = known(entry, texts, edit.getKey()).text();
            String bn = edit.getValue();
            if (bn.codePointCount(0, bn.length()) > t.max()) {
                tooLong.add(new PolicyProblem(t.key(), t.formType(), t.fieldId(), t.where() + ": use " + t.max()
                        + " characters or fewer for the " + language() + " text"));
            }
            if (!bn.equals(t.bn())) {
                byForm.computeIfAbsent(t.formType(), f -> new ArrayList<>()).add(t);
            }
        }
        if (!tooLong.isEmpty()) {
            throw PolicyViolationException.violation(tooLong);
        }
        return byForm;
    }

    /** The reviewed keys that are outdated and not edited in the same save. */
    private static Set<String> markedReviewed(WorkflowCatalog.Entry entry, Texts texts, Map<String, String> edits,
                                              List<String> reviewed) {
        Set<String> marked = new HashSet<>();
        for (String textKey : reviewed) {
            Status s = known(entry, texts, textKey);
            if (OUTDATED.equals(s.status()) && !edits.containsKey(textKey)) {
                marked.add(textKey);
            }
        }
        return marked;
    }

    private static Status known(WorkflowCatalog.Entry entry, Texts texts, String textKey) {
        Status s = texts.byKey().get(textKey);
        if (Objects.isNull(s)) {
            throw new BadRequestException(BAD_REQUEST, entry.name() + " has no text " + textKey + "; reload the page");
        }
        return s;
    }

    /** The working forms' texts with their statuses. */
    Texts texts(WorkflowCatalog.Entry entry) {
        WorkflowVersionService.State state = versions.load(entry);
        Map<String, String> reviewed = state.workingReviewed();
        Map<String, JsonNode> forms = new LinkedHashMap<>();
        Map<String, Status> byKey = new LinkedHashMap<>();
        for (WorkflowVersionService.Part part : state.parts()) {
            if (!entry.isEditable(part.formType())) {
                // a view-only form (e.g. the counselling notes after the visit) is not translated in V1
                continue;
            }
            FormDefinition working = Objects.nonNull(part.draft()) ? part.draft() : part.live();
            JsonNode form = ClinicalFormAdminService.parse(working.getFormInput(), "The form " + part.formType());
            forms.put(part.formType(), form);
            // PRD UC-05: "Where (visit › section)" for a workflow with visit tabs
            Map<String, String> visits = TranslationTexts.visitLabels(form, entry.visitTabs());
            statuses(part, working, form, reviewed, entry.viewOnlySections()).forEach(s -> byKey.put(s.text().key(),
                    visits.isEmpty() ? s : new Status(TranslationTexts.withVisit(s.text(), visits), s.status(), s.translatedFrom())));
        }
        return new Texts(state, forms, byKey);
    }

    /** The texts of one form's {@code working} version, parsed as {@code form}, each with its status. */
    private static List<Status> statuses(WorkflowVersionService.Part part, FormDefinition working, JsonNode form,
                                         Map<String, String> reviewed, List<String> hiddenSections) {
        List<FormDefinition> older = part.rows().stream()
                .filter(r -> !FormDefinition.STATUS_DRAFT.equals(r.getStatus()) && r != working).toList();
        List<Map<String, TranslationTexts.Text>> history = new ArrayList<>(Collections.nCopies(older.size(), null));
        return TranslationTexts.of(part.formType(), form, hiddenSections).stream().map(t -> status(t, older, history, reviewed)).toList();
    }

    /** How many Bangla texts of a form's draft are outdated: the same count the Translations step shows for the form. */
    static int outdatedInDraft(WorkflowVersionService.Part part, JsonNode draftForm, Map<String, String> reviewed,
                               List<String> hiddenSections) {
        return (int) statuses(part, part.draft(), draftForm, reviewed, hiddenSections).stream()
                .filter(s -> OUTDATED.equals(s.status())).count();
    }

    /**
     * A text's status. Its Bangla was written for the English of the oldest version, walking back from the working
     * copy, that still has the same Bangla; if that English differs from today's and nobody marked today's English
     * reviewed, the Bangla is outdated. Older versions are read only as far as needed, each at most once.
     */
    private static Status status(TranslationTexts.Text t, List<FormDefinition> older, List<Map<String, TranslationTexts.Text>> history,
                                 Map<String, String> reviewed) {
        if (t.bn().isEmpty()) {
            return new Status(t, MISSING, null);
        }
        String from = t.en();
        for (int i = 0; i < older.size(); i++) {
            if (Objects.isNull(history.get(i))) {
                Map<String, TranslationTexts.Text> texts = new HashMap<>();
                JsonNode form = ClinicalFormAdminService.parse(older.get(i).getFormInput(), "Version " + older.get(i).getVersion()
                        + " of form " + t.formType());
                TranslationTexts.of(t.formType(), form).forEach(x -> texts.put(x.key(), x));
                history.set(i, texts);
            }
            TranslationTexts.Text then = history.get(i).get(t.key());
            if (Objects.isNull(then) || !then.bn().equals(t.bn())) {
                break;
            }
            from = then.en();
        }
        if (!from.equals(t.en()) && !t.en().equals(reviewed.get(t.key()))) {
            return new Status(t, OUTDATED, from);
        }
        return new Status(t, DONE, null);
    }

    /** The rows of an uploaded file, and the columns it has that are not read (e.g. another language). */
    private record Upload(List<String[]> lines, List<String> ignoredColumns) {
    }

    /**
     * The uploaded bytes, refused before any workbook is built when the file is larger than {@link #MAX_FILE_BYTES}
     * or unzips to more than {@link #MAX_UNZIPPED_BYTES}, so a large or crafted file cannot fill the memory.
     */
    static byte[] limited(InputStream file) {
        byte[] bytes;
        try {
            bytes = file.readNBytes(MAX_FILE_BYTES + 1);
        } catch (IOException _) {
            throw rejected("the file could not be read");
        }
        if (bytes.length > MAX_FILE_BYTES) {
            throw rejected("it is larger than " + MAX_FILE_BYTES / (1024 * 1024) + " MB");
        }
        long unzipped = 0;
        byte[] buffer = new byte[8192];
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            while (Objects.nonNull(zip.getNextEntry())) {
                int n;
                while ((n = zip.read(buffer)) > 0) {
                    unzipped += n;
                    if (unzipped > MAX_UNZIPPED_BYTES) {
                        throw rejected("its content is too large");
                    }
                }
            }
        } catch (IOException _) {
            throw rejected("it is not an Excel (.xlsx) file");
        }
        return bytes;
    }

    /**
     * The rows of an uploaded file: line number, key, English and Bangla, read by column header, and the names of the
     * columns the download does not have (PRD UC-05 rule 8: another language's column is ignored and listed). Refused
     * when it is not an Excel file, has no Translations sheet with Key, English and Bangla columns, or was downloaded
     * for another workflow.
     */
    private Upload read(WorkflowCatalog.Entry entry, InputStream file) {
        if (Objects.isNull(file)) {
            throw rejected("choose a file downloaded from this page");
        }
        byte[] bytes = limited(file);
        try (Workbook book = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            DataFormatter format = new DataFormatter(Locale.ROOT);
            checkWorkflow(entry, workflowKeyOf(book, format));
            Sheet sheet = book.getSheet(SHEET);
            if (Objects.isNull(sheet) || Objects.isNull(sheet.getRow(0))) {
                throw rejected("it has no " + SHEET + " sheet");
            }
            String language = language();
            List<String> ignored = new ArrayList<>();
            Map<String, Integer> columns = columns(sheet.getRow(0), format, language, ignored);
            if (columns.size() < 3) {
                throw rejected("the " + SHEET + " sheet needs the columns Key, English and " + language);
            }
            if (sheet.getLastRowNum() > MAX_ROWS) {
                throw rejected("it has more than " + MAX_ROWS + " rows");
            }
            return new Upload(lines(sheet, format, columns), ignored);
        } catch (IOException | RuntimeException e) {
            if (e instanceof BadRequestException bad) {
                throw bad;
            }
            throw rejected("it could not be read as an Excel (.xlsx) file");
        }
    }

    /** The workflow key written in the file's About sheet, or null when there is none. */
    private static String workflowKeyOf(Workbook book, DataFormatter format) {
        Sheet about = book.getSheet(ABOUT);
        String forKey = null;
        if (Objects.nonNull(about)) {
            for (Row row : about) {
                if (WORKFLOW_KEY.equals(cell(format, row, 0))) {
                    forKey = cell(format, row, 1);
                }
            }
        }
        return forKey;
    }

    /** Refuses a file that is not a translation file, or one downloaded for another workflow. */
    private void checkWorkflow(WorkflowCatalog.Entry entry, String forKey) {
        if (Objects.isNull(forKey)) {
            throw rejected("it is not a translation file downloaded from the Workflow Builder (its About sheet is missing)");
        }
        if (!entry.key().equals(forKey)) {
            WorkflowCatalog.Entry other = versions.findEntry(forKey);
            throw rejected("this file is for " + (Objects.isNull(other) ? forKey : other.name()) + ", not " + entry.name());
        }
    }

    /** Key, English and second-language column positions, by header; other headers are added to {@code ignored}. */
    private Map<String, Integer> columns(Row head, DataFormatter format, String language, List<String> ignored) {
        String code = versions.languages().secondCode();
        List<String> headers = headers(language);
        Map<String, Integer> columns = new HashMap<>();
        for (Cell cell : head) {
            String name = format.formatCellValue(cell).trim();
            for (String wanted : List.of(KEY_HEADER, EN_HEADER)) {
                if (wanted.equalsIgnoreCase(name)) {
                    columns.putIfAbsent(wanted, cell.getColumnIndex());
                }
            }
            // the second language's column: its name as downloaded, or its code
            if (language.equalsIgnoreCase(name) || (Objects.nonNull(code) && code.equalsIgnoreCase(name))) {
                columns.putIfAbsent(SECOND_COLUMN, cell.getColumnIndex());
            } else if (!name.isEmpty() && headers.stream().noneMatch(name::equalsIgnoreCase) && !ignored.contains(name)) {
                ignored.add(name);
            }
        }
        return columns;
    }

    /** The sheet's rows that have a key: line number, key, English and second language. */
    private static List<String[]> lines(Sheet sheet, DataFormatter format, Map<String, Integer> columns) {
        List<String[]> out = new ArrayList<>();
        for (int i = 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (Objects.nonNull(row)) {
                String textKey = cell(format, row, columns.get(KEY_HEADER));
                if (!textKey.isEmpty()) {
                    out.add(new String[] {String.valueOf(i + 1), textKey, cell(format, row, columns.get(EN_HEADER)),
                            cell(format, row, columns.get(SECOND_COLUMN))});
                }
            }
        }
        return out;
    }

    private static String cell(DataFormatter format, Row row, int column) {
        Cell cell = row.getCell(column);
        return Objects.isNull(cell) ? "" : format.formatCellValue(cell).trim();
    }

    private static BadRequestException rejected(String why) {
        return new BadRequestException(BAD_REQUEST, "Upload rejected: " + why + ".");
    }

    private WorkflowCatalog.Entry entry(String key) {
        return versions.entry(key);
    }
}
