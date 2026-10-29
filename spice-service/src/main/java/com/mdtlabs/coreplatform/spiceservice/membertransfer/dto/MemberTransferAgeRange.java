package com.mdtlabs.coreplatform.spiceservice.membertransfer.dto;

import java.util.Arrays;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;

/**
 * Age-range filter options for the Member Transfer search. Bounds are in completed years, inclusive;
 * a null bound is open-ended.
 */
public enum MemberTransferAgeRange {

    UP_TO_18("0-18", 0, 18),
    FROM_19_TO_35("19-35", 19, 35),
    FROM_36_TO_60("36-60", 36, 60),
    OVER_60("61+", 61, null);

    private final String code;
    private final Integer minAge;
    private final Integer maxAge;

    MemberTransferAgeRange(String code, Integer minAge, Integer maxAge) {
        this.code = code;
        this.minAge = minAge;
        this.maxAge = maxAge;
    }

    public String getCode() {
        return code;
    }

    /** Lower bound; null for the youngest bucket so the search does not add a pointless birthdate filter. */
    public Integer getMinAge() {
        return minAge > 0 ? minAge : null;
    }

    public Integer getMaxAge() {
        return maxAge;
    }

    public static Optional<MemberTransferAgeRange> fromCode(String code) {
        // An unencoded "61+" arrives as "61 " (+ decodes to a space), so trailing +/space are ignored.
        String value = StringUtils.strip(code, "+ ");
        return Arrays.stream(values()).filter(range -> range.code.replace("+", "").equals(value)).findFirst();
    }
}
