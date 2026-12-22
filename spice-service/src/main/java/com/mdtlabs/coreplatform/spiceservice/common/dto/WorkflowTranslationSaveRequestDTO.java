package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import lombok.Data;

/**
 * UHIS-3823 (WB1-B5): Bangla texts to save into the workflow's draft, and outdated texts whose Bangla a translator
 * checked and found still correct ({@code reviewed}, by text key). A blank Bangla removes it, so the app shows the
 * English. {@code baseVersion} is the live version the translator started from.
 */
@Data
public class WorkflowTranslationSaveRequestDTO {

    private List<Item> items;
    private List<String> reviewed;
    private Integer baseVersion;

    /** One Bangla text by its key ({@code formType|fieldId|kind[|option or line]}). */
    @Data
    public static class Item {
        private String key;
        private String bn;
    }
}
