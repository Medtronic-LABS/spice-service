package com.mdtlabs.coreplatform.spiceservice.common;

import java.util.List;

/**
 * It contains constants which are related to the spice service.
 */
public class Constants {

    private Constants() {}

    // form types.
    public static final String GENERAL_SCREENING = "GENERAL_SCREENING";
    public static final String HOUSEHOLD_REGISTER = "hosuehold_registration";
    public static final String HOUSEHOLD_MEMBER_REGISTER = "household_member_registration";

    // clinical workflow types.
    public static final String CBS = "CBS";
    public static final String ICCM = "ICCM";
    public static final String NCD = "NCD";
    public static final String RMNCH = "RMNCH";
    public static final String TB = "TB";
    public static final List<String> DEFAULT_FORMS = List.of(GENERAL_SCREENING, HOUSEHOLD_REGISTER, HOUSEHOLD_MEMBER_REGISTER);
    public static final String SYMPTOMS = "symptom";

}
