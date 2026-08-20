package com.mdtlabs.coreplatform.spiceservice.common.enumeration;

/**
 * Comparison operators for the Tele Support {@code daysSinceLastCall} filter.
 * <p>
 * The request field is a single string {@code OPERATOR_DAYS}, for example
 * {@code EQ_10}, {@code GT_10}, {@code LT_10}. Only these three operators are
 * accepted.
 * </p>
 */
public enum DaysSinceLastCallOperator {
    EQ,
    GT,
    LT;

    /**
     * @param daysSince complete calendar days since the last call
     * @param threshold the {@code DAYS} portion of {@code OPERATOR_DAYS}
     * @return whether {@code daysSince} satisfies this operator against {@code threshold}
     */
    public boolean matches(long daysSince, int threshold) {
        return switch (this) {
            case EQ -> daysSince == threshold;
            case GT -> daysSince > threshold;
            case LT -> daysSince < threshold;
        };
    }
}
