package com.mdtlabs.coreplatform.spiceservice.common;

import java.util.List;

/**
 * It contains constants which are related to the spice service.
 */
public class Constants {

    private Constants() {}

    // form types.
    public static final String GENERAL_SCREENING = "general_screening";
    public static final String HOUSEHOLD_REGISTER = "household_registration";
    public static final String HOUSEHOLD_MEMBER_REGISTER = "household_member_registration";

    // clinical workflow types.
    public static final String CBS = "CBS";
    public static final String ICCM = "ICCM";
    public static final String TOTAL_COUNT = "totalCount";
    public static final String PATIENT_LIST = "patientList";
    public static final String NCD = "NCD";
    public static final String RMNCH = "RMNCH";
    public static final String TB = "TB";
    public static final List<String> DEFAULT_FORMS = List.of(GENERAL_SCREENING, HOUSEHOLD_REGISTER, HOUSEHOLD_MEMBER_REGISTER);
    public static final String SYMPTOMS = "symptom";
    public static final String FEVER = "Fever";
    public static final String DIARRHOEA = "Diarrhoea";
    public static final String COUGH = "Cough";
    public static final String HH_VISIT = "HH Visit";
    
    public static final String SUCCESSFUL = "SUCCESSFUL";
    public static final String UN_SUCCESSFUL = "UN_SUCCESSFUL";
    
    public static final Boolean BOOLEAN_TRUE = Boolean.TRUE;
    public static final Boolean BOOLEAN_FALSE = Boolean.FALSE;
    
    public static final int ONE = 1;
    public static final int HOUSEHOLD_LIST_SKIP = 0;
    public static final int HOUSEHOLD_LIST_LIMIT = 30;

}
