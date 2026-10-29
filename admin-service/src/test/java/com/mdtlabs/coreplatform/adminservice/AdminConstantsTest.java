package com.mdtlabs.coreplatform.adminservice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.PropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.FileSystemResource;

/**
 * Guards the region-upload limit defaults and message templates declared in {@link AdminConstants}.
 */
class AdminConstantsTest {

    private static final long BYTES_PER_MIB = 1024L * 1024L;
    private static final String APPLICATION_YML = "src/main/resources/application.yml";
    private static final String MAX_ROWS_PROPERTY = "region.upload.max-rows";
    private static final String MAX_ROWS_ENV_VAR = "REGION_UPLOAD_MAX_ROWS";

    /** An environment backed by the real application.yml, as the service reads it at startup. */
    private static StandardEnvironment environmentWithApplicationYml() throws IOException {
        StandardEnvironment environment = new StandardEnvironment();
        List<PropertySource<?>> sources = new YamlPropertySourceLoader()
                .load("application", new FileSystemResource(Path.of(APPLICATION_YML)));
        sources.forEach(environment.getPropertySources()::addLast);
        return environment;
    }

    @Test
    void uploadLimitDefaults_arePositiveAndKeepTheExistingMultipartCeiling() {
        assertEquals(AdminConstants.DEFAULT_UPLOAD_MAX_FILE_SIZE_BYTES, 15 * BYTES_PER_MIB);
        assertEquals(100_000L, AdminConstants.DEFAULT_UPLOAD_MAX_ROWS);
        assertTrue(AdminConstants.DEFAULT_UPLOAD_MAX_COLUMNS >= AdminConstants.TEN);
        assertTrue(AdminConstants.DEFAULT_UPLOAD_MAX_UNCOMPRESSED_BYTES > AdminConstants.DEFAULT_UPLOAD_MAX_SHARED_STRINGS_BYTES);
    }

    @Test
    void uploadLimitMessages_acceptTheirLimitArgument() {
        assertEquals("File size exceeds the maximum allowed upload size of 5 bytes.",
                String.format(AdminConstants.MSG_UPLOAD_FILE_TOO_LARGE, 5L));
        assertEquals("File has more than the maximum allowed 7 data rows. Split the file into smaller parts "
                + "(for example one district per file) and upload them one at a time.",
                String.format(AdminConstants.MSG_UPLOAD_TOO_MANY_ROWS, 7L));
        assertEquals("File has more than the maximum allowed 9 columns.",
                String.format(AdminConstants.MSG_UPLOAD_TOO_MANY_COLUMNS, 9));
    }

    @Test
    void uploadLimitErrorCode_usesTheGenericMessageCode() {
        assertEquals(10006, AdminConstants.UPLOAD_LIMIT_ERROR_CODE);
    }

    @Test
    void lazyCollectionBatchSizeMatchesTheHealthFacilityCollections() {
        assertEquals(25, AdminConstants.LAZY_COLLECTION_BATCH_SIZE);
    }

    @Test
    void maxRowsInApplicationYml_defaultsToTheConstant() throws IOException {
        StandardEnvironment environment = environmentWithApplicationYml();
        // the yml carries its own copy of the default; it must not drift from the constant
        assertEquals(String.valueOf(AdminConstants.DEFAULT_UPLOAD_MAX_ROWS), environment.getProperty(MAX_ROWS_PROPERTY));
    }

    @Test
    void maxRowsInApplicationYml_canBeOverriddenThroughTheEnvironmentVariable() throws IOException {
        StandardEnvironment environment = environmentWithApplicationYml();
        environment.getPropertySources().addFirst(new MapPropertySource("test-env", java.util.Map.of(MAX_ROWS_ENV_VAR, "50000")));

        assertEquals("50000", environment.getProperty(MAX_ROWS_PROPERTY));
    }
}
