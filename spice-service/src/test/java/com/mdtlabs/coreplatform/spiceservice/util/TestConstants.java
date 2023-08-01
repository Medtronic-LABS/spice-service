package com.mdtlabs.coreplatform.spiceservice.util;

import java.util.Map;

/**
 * <p>
 *   This class has the Constants for test classes.
 * </p>
 *
 * @author Maria Antony
 */
public class TestConstants {
    public static final Long ONE = 1L;

    public static final int INTEGER_ONE = 1;
    public static final int ZERO = 0;
    public static final String USER_NAME = "user@spice.mdt";
    public static final String PLAIN_PASSWORD = "Test123";
    public static final String TOKEN = "REMOVED";
    public static final String SALT_KEY = "spice";
    public static final String CRYPTO_SECRET_KEY = "cryptoSecretKey";
    public static final String AUTH_SERVICE_URI = "auth-service";
    public static final String MEDICATION_NAME = "Paracetamol";
    public static final String QUALIPHARM_USER_NAME_KEY = "qualipharmUsername";
    public static final String QUALIPHARM_PASSWORD_KEY = "qualipharmPassword";
    public static final String QUALIPHARM_USER_NAME = "user@spice.mdt";
    public static final String QUALIPHARM_PLAIN_PASSWORD = "Test123";
    public static final String DOSAGE_FREQUENCY_NAME = "OD";
    public static final String MFL_CODE = "MA12";
    public static final String TYPE = "testUnit";
    public static final String MENTAL_HEALTH_DISORDER_TYPE = "Known Patient";
    public static final String MENTAL_HEALTH_CONDITION = "Doing well";
    public static final Map<String, String> SUICIDE_SCREENER = Map.of("If Yes, have you ever attempted or had a plan to go ahead with it?", "Yes");
    public static final String SUICIDAL_IDEATION = "Yes";
    public static final Map<String, String> SUBSTANCE_ABUSE = Map.of("Do you take alcohol or any other substance?", "Yes");
    public static final Integer CageId  = 1;
    public static final String GOT_INSTRUCTIONS = "Got Instructions.";
    public static final String CATEGORY = "testCategory";

}
