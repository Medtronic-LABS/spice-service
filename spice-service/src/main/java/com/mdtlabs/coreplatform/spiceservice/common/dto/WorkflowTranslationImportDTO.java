package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;
import java.util.Map;

import lombok.Data;

/**
 * UHIS-3823 (WB1-B5): what an uploaded translation file would change, or changed ({@code applied}).
 * <p>
 * Each row's {@code result}: {@code NEW} (Bangla added), {@code CHANGED} (Bangla replaced), {@code UNCHANGED},
 * {@code BLANK} (no Bangla in the file; the current one is kept), {@code OUTDATED} (the English changed since the file
 * was downloaded; not applied), {@code SKIPPED} (no such text now, or repeated), {@code BLOCKED} (the Bangla drops a
 * {placeholder} of the English) or {@code TOO_LONG}. Only {@code NEW} and {@code CHANGED} rows are applied.
 */
@Data
public class WorkflowTranslationImportDTO {

    private boolean applied;
    private int applicable;
    private Map<String, Integer> summary;
    private List<Row> rows;
    /** Columns of the file that are not read, e.g. another language (PRD UC-05 rule 8); empty when there are none. */
    private List<String> ignoredColumns = List.of();
    private WorkflowDraftDTO draft;

    /** One row of the file that is not unchanged. */
    @Data
    public static class Row {
        private int line;
        private String key;
        private String where;
        private String en;
        private String currentBn;
        private String fileBn;
        private String result;
        private String message;
    }
}
