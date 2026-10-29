package com.mdtlabs.coreplatform.adminservice.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Method;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;

/**
 * With open-in-view off the branch reads resolve district and chiefdom per row; they share one read-only
 * transaction so repeated ids are served by the first-level cache. Behaviour is covered by BranchServiceTest.
 */
class BranchServiceImplTest {

    @Test
    void branchReadsRunInOneReadOnlyTransaction() {
        long annotated = Stream.of(BranchServiceImpl.class.getMethods())
                .filter(method -> java.util.List.of("getBranchById", "getBranchList", "getBranchesByUser",
                        "getBranchesByRegionFilters").contains(method.getName()))
                .map((Method method) -> method.getAnnotation(Transactional.class))
                .filter(transactional -> transactional != null && transactional.readOnly())
                .count();
        assertEquals(4, annotated, "all four branch reads must be read-only transactional");
    }
}
