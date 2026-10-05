package com.mdtlabs.coreplatform.cqlservice.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.context.FhirVersionEnum;
import ca.uhn.fhir.rest.client.api.IGenericClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;

import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = org.mockito.quality.Strictness.LENIENT)
class CqlUtilsTest {

    @Test
    void getFhirContextReturnsExpectedResult() {
        //given
        FhirContext expectedFhirContext = FhirContext.forCached(FhirVersionEnum.R4);

        //then
        FhirContext actualResponse = CqlUtils.getFhirContext();
        assertEquals(expectedFhirContext.getVersion().getVersion(), actualResponse.getVersion().getVersion());
        assertNotNull(actualResponse);
    }

    @Test
    void getFhirClientReturnsExpectedResult() {
        //then
        IGenericClient actualResponse = CqlUtils.getFhirClient(TestConstants.URL, TestConstants.CLIENT_VALUE,
                TestConstants.TOKEN);
        assertNotNull(actualResponse);
        assertNotNull(actualResponse.getHttpClient());
    }

    @Test
    void getIdFromHistoryUrlReturnsExpectedResult() {
        //given
        String url = TestConstants.HISTORY_URL;
        String expectedResponse = TestConstants.ONE;

        //then
        String actualResponse = CqlUtils.getIdFromHistoryUrl(url);
        assertEquals(expectedResponse, actualResponse);
    }

    @Test
    void getIdFromReferenceReturnsExpectedResult() {
        //given
        String url = TestConstants.REFERENCE_URL;
        String expectedResponse = TestConstants.ONE;

        //then
        String actualResponse = CqlUtils.getIdFromReference(url);
        assertEquals(expectedResponse, actualResponse);
    }

    @Test
    void parseFhirClientPoolSizeReturnsConfiguredValue() {
        assertEquals(12, CqlUtils.parseFhirClientPoolSize(" 12 "));
    }

    @Test
    void parseFhirClientPoolSizeFallsBackToDefaultWhenNotConfigured() {
        int defaultSize = CqlUtils.parseFhirClientPoolSize(null);
        assertEquals(defaultSize, CqlUtils.parseFhirClientPoolSize(" "));
    }

    @Test
    void parseFhirClientPoolSizeFallsBackToDefaultWhenNotANumber() {
        int defaultSize = CqlUtils.parseFhirClientPoolSize(null);
        assertEquals(defaultSize, CqlUtils.parseFhirClientPoolSize("not-a-number"));
    }

    @Test
    void getCqlFilesReturnsOnlyNonEmptyCqlFiles(@TempDir Path directory) throws IOException {
        //given
        Files.writeString(directory.resolve("first.cql"), "library First");
        Files.writeString(directory.resolve("empty.cql"), "");
        Files.writeString(directory.resolve("notes.txt"), "not a cql file");

        //then
        List<String> response = CqlUtils.getCqlFiles(directory.toString());
        assertEquals(List.of("library First"), response);
    }

    @Test
    void getCqlFilesThrowsWhenDirectoryDoesNotExist(@TempDir Path directory) {
        //given
        String missingPath = directory.resolve("missing").toString();

        //then
        assertThrows(DataNotFoundException.class, () -> CqlUtils.getCqlFiles(missingPath));
    }

}
