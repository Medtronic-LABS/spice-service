package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import lombok.Data;

/**
 * UHIS-3823 (WB1-B5): every text of a workflow's working forms with its Bangla and status, and the coverage.
 * <ul>
 *   <li>{@code status}: {@code DONE} (has Bangla), {@code MISSING} (no Bangla; the app shows the English) or
 *       {@code OUTDATED} (the English changed after the Bangla was written, and nobody has updated or reviewed it).</li>
 *   <li>{@code coverage}: texts with Bangla (done and outdated) out of all texts, as a whole percent.</li>
 * </ul>
 */
@Data
public class WorkflowTranslationsDTO {

    private String key;
    private String name;
    private Integer liveVersion;
    private boolean hasDraft;
    private int total;
    private int done;
    private int missing;
    private int outdated;
    private int coverage;
    private List<Row> rows;
    /** The language the texts are translated into, from the {@code culture} table: its code (e.g. bn) and name. */
    private String languageCode;
    private String languageName;

    /** One text. {@code where} is section › question (› option or line), in the form's order. */
    @Data
    public static class Row {
        private String key;
        private String formType;
        private String fieldId;
        private String kind;
        private String where;
        private String type;
        private String en;
        private String bn;
        private String status;
        /** For an outdated text: the English the Bangla was written for. */
        private String translatedFrom;
        private int maxLength;
    }
}
