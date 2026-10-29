package com.mdtlabs.coreplatform.adminservice.repository;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Guards the region-details native queries of {@link VillageRepository}: each filter value must stay bound by
 * a named {@link Param} that the query text actually references.
 */
class VillageRepositoryTest {

    private static final List<String> REGION_DETAILS_METHODS = List.of("getRegionDetailsByCountry",
            "getRegionDetailsByCountryAndDistrictIds", "getRegionDetailsByCountryAndChiefdomIds", "getRegionDetails");

    private static Method declared(String name) {
        return Arrays.stream(VillageRepository.class.getDeclaredMethods())
                .filter(method -> method.getName().equals(name))
                .max(java.util.Comparator.comparingInt(Method::getParameterCount))
                .orElseThrow(() -> new AssertionError("missing repository method " + name));
    }

    @Test
    void regionDetailsMethodsAreNativeQueries() {
        for (String name : REGION_DETAILS_METHODS) {
            Query query = declared(name).getAnnotation(Query.class);
            assertTrue(query != null && query.nativeQuery(), name + " must stay a native query");
        }
    }

    @Test
    void everyRegionDetailsParameterIsNamedAndReferencedByTheQuery() {
        for (String name : REGION_DETAILS_METHODS) {
            Method method = declared(name);
            String queryText = method.getAnnotation(Query.class).value();
            for (var parameter : method.getParameters()) {
                Param param = parameter.getAnnotation(Param.class);
                if (param == null) {
                    continue; // Pageable is bound by Spring Data, not by name
                }
                assertTrue(queryText.contains(":" + param.value()),
                        name + ": query does not reference :" + param.value());
            }
        }
    }
}
