package com.mdtlabs.coreplatform.adminservice.model.dto;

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
 */
@Data
@NoArgsConstructor
public class RegionUploadResult {

    private int matched;
    private int created;

    public RegionUploadResult(int matched, int created) {
        this.matched = matched;
        this.created = created;
    }
}
