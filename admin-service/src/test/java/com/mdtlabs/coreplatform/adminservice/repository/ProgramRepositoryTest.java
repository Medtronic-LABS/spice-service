package com.mdtlabs.coreplatform.adminservice.repository;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ProgramRepositoryTest {

    @Test
    void programsByHealthFacilityIdsAreDistinct() {
        assertTrue(ProgramRepository.GET_PROGRAM_BY_HEALTH_FACILITY_IDS.startsWith("select distinct program"));
    }
}
