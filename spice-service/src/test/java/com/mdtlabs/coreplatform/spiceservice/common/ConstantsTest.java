package com.mdtlabs.coreplatform.spiceservice.common;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ConstantsTest {

    /** SimpleApp sync accepts a reading only in exactly these spellings of the units. */
    @Test
    void defaultBloodGlucoseUnits_areTheSpellingsDownstreamAccepts() {
        assertEquals("mmol/L", Constants.GLUCOSE_DEFAULT_UNIT);
        assertEquals("%", Constants.HBA1C_DEFAULT_UNIT);
    }
}
