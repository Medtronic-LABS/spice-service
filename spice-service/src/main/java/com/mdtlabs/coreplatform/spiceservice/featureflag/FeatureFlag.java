package com.mdtlabs.coreplatform.spiceservice.featureflag;

/**
 * App feature flags the backend can switch on with {@code APP_FEATURES}.
 * <p>
 * The constant name is the wire value sent in the user-data {@code features} list, so it must match the app's
 * {@code FeatureFlag} enum: UPPER_SNAKE_CASE, no {@code FEATURE_} prefix. Never rename a constant once an app
 * release reads it.
 * </p>
 */
public enum FeatureFlag {

    /** Follow-up tabs load from the cfr-service follow-up list (UHIS-3755 / UHIS-3778). */
    FOLLOW_UP_LIST_V2,

    /**
     * Support screen offers "Send app data to support": multipart {@code POST /user-service/user/support}
     * (UHIS-3757). Off keeps the existing JSON support form. The backend serves both paths either way.
     */
    SEND_APP_DATA_TO_SUPPORT
}
