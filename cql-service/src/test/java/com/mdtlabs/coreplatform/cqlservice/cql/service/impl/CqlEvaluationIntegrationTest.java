package com.mdtlabs.coreplatform.cqlservice.cql.service.impl;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Reference;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import com.mdtlabs.coreplatform.cqlservice.constants.CqlConstants;
import com.mdtlabs.coreplatform.cqlservice.cql.repository.CqlResultRepository;
import com.mdtlabs.coreplatform.cqlservice.model.dto.CqlRequestDTO;
import com.mdtlabs.coreplatform.cqlservice.model.entity.CqlResult;
import com.mdtlabs.coreplatform.cqlservice.util.CqlUtils;

/**
 * Runs the real ANC CQL libraries and value sets through the CQL engine (translation + evaluation),
 * without mocking the engine.
 */
class CqlEvaluationIntegrationTest {

    private static final String ANC_CODE_SYSTEM = "http://fhir.org/guides/who/anc-cds/CodeSystem/anc-custom-codes";

    private static final String ANC_CQL_PATH = "src/main/resources/anc/cql";

    private static final String ANC_VALUESET_PATH = "src/main/resources/anc/valueset";

    private static final String CQL_EXTENSION = ".cql";

    /** The libraries meant to be evaluated on their own: ANCDT*, ANCIND* and ANCS*. The rest are includes. */
    private static final Pattern ANC_LIBRARY = Pattern.compile("ANC(DT|IND|S)\\d+");

    private static final String UNSUPPORTED_LIBRARY = "ANCDT37";

    private static final String LMP_DATE = "2026-03-01";

    @Test
    void evaluatesAncLibrariesAgainstPatientBundle() {
        CqlResultRepository repository = Mockito.mock(CqlResultRepository.class);
        CqlServiceImpl cqlService = newCqlService(repository);

        CqlRequestDTO requestDTO = new CqlRequestDTO();
        requestDTO.setResourceBundle(CqlUtils.getFhirContext().newJsonParser().encodeResourceToString(ancBundle()));
        requestDTO.setLibraries(Set.of(CqlConstants.ANC_DT_01, CqlConstants.ANC_S_01));

        Map<String, Object> results = cqlService.evaluatePatientByLibrary(requestDTO);

        // Expected values and formats match what the previous CQL 1.5 engine produced for this bundle
        assertEquals("2026-12-06", results.get(CqlConstants.ESTIMATED_DUE_DATE));
        assertEquals("2026-12-06", results.get(CqlConstants.ANC_ANTICIPATED_DELIVERY_DATE));
        assertEquals("2026-02-27", results.get(CqlConstants.ESTIMATED_DATE_OF_CONCEPTION));
        assertEquals("2026-05-22", results.get(CqlConstants.ANC_FIRST_CONTACT_DATE));
        assertEquals("2026-07-17", results.get(CqlConstants.ANC_SECOND_CONTACT_DATE));
        assertEquals("2026-08-28", results.get(CqlConstants.ANC_THIRD_CONTACT_DATE));
        assertEquals("2026-09-25", results.get(CqlConstants.ANC_FOURTH_CONTACT_DATE));
        assertEquals("2026-10-23", results.get(CqlConstants.ANC_FIFTH_CONTACT_DATE));
        assertEquals("2026-11-06", results.get(CqlConstants.ANC_SIXTH_CONTACT_DATE));
        assertEquals("2026-11-20", results.get(CqlConstants.ANC_SEVENTH_CONTACT_DATE));
        assertEquals("2026-12-04", results.get(CqlConstants.ANC_EIGHTH_CONTACT_DATE));
        assertEquals(String.valueOf(ChronoUnit.DAYS.between(LocalDate.parse(LMP_DATE), LocalDate.now()) / 7),
                results.get(CqlConstants.GESTATIONAL_AGE));
        assertEquals(Boolean.FALSE, results.get(CqlConstants.ANC_CONTACT));
        assertEquals(Boolean.FALSE, results.get(CqlConstants.ANC_REFERRAL));
        assertEquals("{\"resourceType\":\"Patient\",\"id\":\"pat-1\",\"identifier\":["
                        + "{\"system\":\"http://uhis/patient-id\",\"value\":\"P-001\"},"
                        + "{\"system\":\"http://uhis/village\",\"value\":\"V-01\"}]}",
                results.get(CqlConstants.PATIENT));

        ArgumentCaptor<CqlResult> saved = ArgumentCaptor.forClass(CqlResult.class);
        verify(repository).save(saved.capture());
        assertEquals("P-001", saved.getValue().getPatientId());
        assertEquals("V-01", saved.getValue().getVillageId());
        assertEquals(CqlConstants.ANC_CONTACT_DATA, saved.getValue().getResults().keySet());
    }

    /**
     * <p>
     * Evaluates every ANC library on its own, so that a dependency change which breaks one of them fails
     * the build rather than surfacing in production. The libraries share a {@link CqlServiceImpl}, and so a
     * compiled-library cache, which keeps the whole sweep to roughly the cost of compiling the ANC content once.
     * </p>
     * <p>
     * ANCDT37 is expected to fail. Its "Count(({...}) O where O is true) >= 3" expression uses a construct the
     * 4.9.0 engine rejects with "Invoke is not currently supported", where the previous 1.5 engine evaluated it.
     * Nothing can reach it today: the only caller of evaluatePatientByLibrary hardcodes ANCDT01 and ANCS01, and
     * no controller endpoint accepts a library list. It is pinned here as a known limitation - if this assertion
     * starts failing, the engine or the CQL has changed and the limitation should be revisited.
     * </p>
     */
    @Test
    void evaluatesEveryAncLibraryExceptTheKnownUnsupportedOne() throws IOException {
        CqlResultRepository repository = Mockito.mock(CqlResultRepository.class);
        CqlServiceImpl cqlService = newCqlService(repository);
        String resourceBundle = CqlUtils.getFhirContext().newJsonParser().encodeResourceToString(ancBundle());

        List<String> libraries = ancLibraryIds();
        assertFalse(libraries.isEmpty(), "No ANC libraries found under " + ANC_CQL_PATH);
        assertTrue(libraries.contains(UNSUPPORTED_LIBRARY),
                UNSUPPORTED_LIBRARY + " is no longer present; drop it from this test");

        for (String library : libraries) {
            CqlRequestDTO requestDTO = new CqlRequestDTO();
            requestDTO.setResourceBundle(resourceBundle);
            requestDTO.setLibraries(Set.of(library));

            if (UNSUPPORTED_LIBRARY.equals(library)) {
                assertThrows(RuntimeException.class, () -> cqlService.evaluatePatientByLibrary(requestDTO),
                        library + " now evaluates; see this test's javadoc before removing the exemption");
            } else {
                Map<String, Object> results = assertDoesNotThrow(
                        () -> cqlService.evaluatePatientByLibrary(requestDTO), library + " failed to evaluate");
                assertNoQuotedStrings(library, results);
            }
        }
    }

    private static CqlServiceImpl newCqlService(CqlResultRepository repository) {
        CqlServiceImpl cqlService = new CqlServiceImpl(repository);
        ReflectionTestUtils.setField(cqlService, "cqlPath", ANC_CQL_PATH);
        ReflectionTestUtils.setField(cqlService, "valuesetPath", ANC_VALUESET_PATH);
        return cqlService;
    }

    private static List<String> ancLibraryIds() throws IOException {
        try (Stream<Path> files = Files.list(Path.of(ANC_CQL_PATH))) {
            return files.map(file -> file.getFileName().toString())
                    .filter(name -> name.endsWith(CQL_EXTENSION))
                    .map(name -> name.substring(0, name.length() - CQL_EXTENSION.length()))
                    .filter(name -> ANC_LIBRARY.matcher(name).matches())
                    .sorted()
                    .toList();
        }
    }

    /**
     * A CQL string renders as the quoted literal 'value' through toString(), so an unwrapped one reaching the
     * results means the conversion in CqlServiceImpl.toJavaValue has regressed.
     */
    private static void assertNoQuotedStrings(String library, Map<String, Object> results) {
        results.forEach((expression, value) -> {
            if (value instanceof String text) {
                assertFalse(text.startsWith("'") && text.endsWith("'"),
                        library + "." + expression + " returned a quoted CQL literal: " + text);
            }
        });
    }

    private static Bundle ancBundle() {
        Patient patient = new Patient();
        patient.setId("pat-1");
        patient.addIdentifier().setSystem("http://uhis/patient-id").setValue("P-001");
        patient.addIdentifier().setSystem("http://uhis/village").setValue("V-01");

        Encounter encounter = new Encounter();
        encounter.setId("enc-1");
        encounter.setSubject(new Reference("Patient/pat-1"));

        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(patient);
        bundle.addEntry().setResource(encounter);
        bundle.addEntry().setResource(observation("obs-lmp", "ANC.B6.DE14", LMP_DATE));
        bundle.addEntry().setResource(observation("obs-edd", "ANC.B6.DE22", "2026-12-06"));
        return bundle;
    }

    private static Observation observation(String id, String code, String date) {
        Observation observation = new Observation();
        observation.setId(id);
        observation.setStatus(Observation.ObservationStatus.FINAL);
        observation.setCode(new CodeableConcept().addCoding(
                new org.hl7.fhir.r4.model.Coding(ANC_CODE_SYSTEM, code, null)));
        observation.setSubject(new Reference("Patient/pat-1"));
        observation.setEncounter(new Reference("Encounter/enc-1"));
        observation.setValue(new DateTimeType(date));
        return observation;
    }
}
