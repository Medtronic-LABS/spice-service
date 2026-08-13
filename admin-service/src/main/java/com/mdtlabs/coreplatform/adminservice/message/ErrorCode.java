package com.mdtlabs.coreplatform.adminservice.message;

/**
 * Error codes for user-facing messages. Keys are resolved from {@code error_messages.properties}.
 * Use with {@link com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException},
 * {@link com.mdtlabs.coreplatform.commonservice.common.exception.DataConflictException}, etc.
 */
public enum ErrorCode {

    /** No Branch found for this ID (message: No Branch found for this ID - {0}) */
    BRANCH_NOT_FOUND(2107),

    /** Branch code already exists for tenant (message: Branch code already exists: {0}) */
    BRANCH_CODE_DUPLICATE(2108),

    /** District code missing, non-numeric, or has leading zeros (UHIS-1882) */
    DISTRICT_CODE_INVALID(2103),

    /** District code already used by another active district (numeric / partition_id uniqueness) */
    DISTRICT_CODE_DUPLICATE(2104);

    private final int key;

    ErrorCode(int key) {
        this.key = key;
    }

    public int getKey() {
        return key;
    }
}
