package com.mdtlabs.coreplatform.spiceservice;

import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageOptions;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * <p>
 * GcsConfigTest class used to test GCS configuration and
 * Application Default Credentials based Storage client creation.
 * </p>
 */
@ExtendWith(MockitoExtension.class)
class GcsConfigTest {

    private final GcsConfig gcsConfig = new GcsConfig();

    @Test
    void googleCloudStorage_withApplicationDefaultCredentials_returnsStorageClient() {
        Storage storage = Mockito.mock(Storage.class);
        StorageOptions storageOptions = Mockito.mock(StorageOptions.class);

        try (MockedStatic<StorageOptions> storageOptionsMock =
                     Mockito.mockStatic(StorageOptions.class)) {

            storageOptionsMock.when(StorageOptions::getDefaultInstance)
                    .thenReturn(storageOptions);

            Mockito.when(storageOptions.getService())
                    .thenReturn(storage);

            Storage result = gcsConfig.googleCloudStorage();

            Assertions.assertNotNull(result);
            Assertions.assertSame(storage, result);

            storageOptionsMock.verify(
                    StorageOptions::getDefaultInstance,
                    Mockito.times(1));

            Mockito.verify(storageOptions, Mockito.times(1))
                    .getService();
        }
    }

    @Test
    void googleCloudStorage_whenStorageCreationFails_throwsIllegalStateException() {
        StorageOptions storageOptions = Mockito.mock(StorageOptions.class);

        try (MockedStatic<StorageOptions> storageOptionsMock =
                     Mockito.mockStatic(StorageOptions.class)) {

            storageOptionsMock.when(StorageOptions::getDefaultInstance)
                    .thenReturn(storageOptions);

            RuntimeException cause = new RuntimeException("Unable to create GCS client");

            Mockito.when(storageOptions.getService())
                    .thenThrow(cause);

            IllegalStateException exception = Assertions.assertThrows(
                    IllegalStateException.class,
                    gcsConfig::googleCloudStorage);

            Assertions.assertEquals(
                    "Failed to initialize GCS client using Application Default Credentials",
                    exception.getMessage());

            Assertions.assertSame(cause, exception.getCause());
        }
    }
}