package com.mdtlabs.coreplatform.spiceservice.common;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * Helpers for Tele Support call-register visit-reject reasons.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class CallRegisterUtil {

    /**
     * True when the call result / visit-reject reason is treatment elsewhere or migration.
     */
    public static boolean isPatientMigratedOrOtherFacilityReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return false;
        }
        String trimmed = reason.trim();
        return Constants.PATIENT_MIGRATED_OR_OTHER_FACILITY_REASONS.stream()
                .anyMatch(knownReason -> knownReason.equalsIgnoreCase(trimmed));
    }
}
