package com.mdtlabs.coreplatform.spiceservice.message;

/**
 * <p>
 * Success code to fetch message from property. Property
 * file(application.property) present in resource folder.
 * </p>
 *
 * @author Nandhakumar created on Jan 04, 2024
 *
 */
public enum SuccessCode {

    // Household
    HOUSEHOLD_SAVE(1001);

 
    private int key;

    SuccessCode(int key) {
        this.key = key;
    }

    public int getKey() {
        return this.key;
    }
}
