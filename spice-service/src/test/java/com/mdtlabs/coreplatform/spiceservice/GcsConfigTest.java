package com.mdtlabs.coreplatform.spiceservice;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;

import com.google.cloud.storage.Storage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * <p>
 * GcsConfigTest class used to test all possible positive
 * and negative cases for all methods and conditions used in GcsConfig class.
 * </p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GcsConfigTest {

    @InjectMocks
    GcsConfig gcsConfig;

    private Path credentialsFile;

    @AfterEach
    void tearDown() throws Exception {
        if (credentialsFile != null) {
            Files.deleteIfExists(credentialsFile);
        }
    }

    @Test
    void googleCloudStorage_blankCredentialsPath_throwsIllegalStateException() {
        ReflectionTestUtils.setField(gcsConfig, "credentialsPath", " ");

        IllegalStateException exception = Assertions.assertThrows(IllegalStateException.class,
                gcsConfig::googleCloudStorage);
        Assertions.assertTrue(exception.getMessage().contains("application.storage.gcs.credentials-path"));
    }

    @Test
    void googleCloudStorage_nullCredentialsPath_throwsIllegalStateException() {
        ReflectionTestUtils.setField(gcsConfig, "credentialsPath", null);

        Assertions.assertThrows(IllegalStateException.class, gcsConfig::googleCloudStorage);
    }

    @Test
    void googleCloudStorage_credentialsFileMissing_throwsIllegalStateException() {
        ReflectionTestUtils.setField(gcsConfig, "credentialsPath", "/nonexistent/path/credentials.json");

        IllegalStateException exception = Assertions.assertThrows(IllegalStateException.class,
                gcsConfig::googleCloudStorage);
        Assertions.assertTrue(exception.getMessage().contains("not found"));
    }

    @Test
    void googleCloudStorage_validServiceAccountJson_buildsStorageClient() throws Exception {
        credentialsFile = Files.createTempFile("gcs-test-credentials-", ".json");
        Files.writeString(credentialsFile, fakeServiceAccountJson());
        ReflectionTestUtils.setField(gcsConfig, "credentialsPath", credentialsFile.toString());

        Storage storage = gcsConfig.googleCloudStorage();

        Assertions.assertNotNull(storage);
        Assertions.assertEquals("test-project", storage.getOptions().getProjectId());
    }

    private String fakeServiceAccountJson() throws Exception {
        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
        keyPairGenerator.initialize(2048);
        KeyPair keyPair = keyPairGenerator.generateKeyPair();
        String encodedKey = Base64.getEncoder().encodeToString(keyPair.getPrivate().getEncoded());
        String privateKeyPem = "-----BEGIN PRIVATE KEY-----\n" + encodedKey + "\n-----END PRIVATE KEY-----\n";

        return """
                {
                  "type": "service_account",
                  "project_id": "test-project",
                  "private_key_id": "test-key-id",
                  "private_key": "%s",
                  "client_email": "test@test-project.iam.gserviceaccount.com",
                  "client_id": "123456789",
                  "token_uri": "https://oauth2.googleapis.com/token"
                }
                """.formatted(privateKeyPem.replace("\n", "\\n"));
    }
}
