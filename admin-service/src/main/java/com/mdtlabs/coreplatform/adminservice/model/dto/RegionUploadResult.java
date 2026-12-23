package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.ArrayList;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Summary returned by location-hierarchy bulk upload (UHIS-1872).
 * <p>
 * {@code matched} and {@code created} count <em>entity touches</em> (each spreadsheet
 * row × hierarchy level), not distinct location IDs. A 1000-row re-upload of one
 * district reports {@code matched} in the thousands. Treat {@code created == 0} as
 * the idempotent signal; do not present these figures as a census. spice_web may
 * surface {@code created} later — not a backend blocker.
 * </p>
 * <p>
 * {@code rejected} counts the rows refused because they fall outside the uploading user's assigned districts, or
 * would create or change a Division or District (UHIS-3796). It is always 0 for users with no District scope.
 * {@code rejectedRows} lists those rows with the reason, up to a cap; when {@code rejected} is larger than the list,
 * the list was cut short. The rest of the file is still processed.
 * </p>
 */
@Data
@NoArgsConstructor
public class RegionUploadResult {

    private int matched;
    private int created;
    private int rejected;
    private List<RejectedRow> rejectedRows = new ArrayList<>();

    public RegionUploadResult(int matched, int created) {
        this.matched = matched;
        this.created = created;
    }

    public RegionUploadResult(int matched, int created, int rejected, List<RejectedRow> rejectedRows) {
        this.matched = matched;
        this.created = created;
        this.rejected = rejected;
        this.rejectedRows = rejectedRows;
    }

    /**
     * One rejected spreadsheet row: its row number as shown in the spreadsheet (header is row 1), the location
     * names it carried, and why it was rejected.
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RejectedRow {
        private int rowNumber;
        private String location;
        private String reason;
    }
}
