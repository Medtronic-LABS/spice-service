package com.mdtlabs.coreplatform.adminservice.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.jpa.repository.query.Procedure;

/**
 * Unit tests for the VillageRepository member/household sequence stored procedure mappings (UHIS-2569).
 * The procedures are declared as (IN villageId BIGINT, OUT sequence BIGINT). Without an explicit
 * outputParameterName, Spring Data JPA names the OUT parameter "out" and PostgreSQL rejects the
 * generated call ("syntax error at or near =>"), which breaks household and member creation.
 */
class VillageRepositorySequenceProcedureTest {

    @ParameterizedTest
    @ValueSource(strings = {"getMemberSequenceByVillageId", "getHouseholdSequenceByVillageId"})
    void sequenceProcedureMapsOutputParameterName(String methodName) throws Exception {
        Procedure procedure = VillageRepository.class.getMethod(methodName, Long.class)
                .getAnnotation(Procedure.class);

        assertNotNull(procedure);
        assertEquals(methodName, procedure.procedureName());
        assertEquals("sequence", procedure.outputParameterName());
    }
}
