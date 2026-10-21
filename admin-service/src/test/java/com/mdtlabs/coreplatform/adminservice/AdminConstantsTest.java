package com.mdtlabs.coreplatform.adminservice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AdminConstantsTest {

    @Test
    void lazyCollectionBatchSizeMatchesTheHealthFacilityCollections() {
        assertEquals(25, AdminConstants.LAZY_COLLECTION_BATCH_SIZE);
    }
}
