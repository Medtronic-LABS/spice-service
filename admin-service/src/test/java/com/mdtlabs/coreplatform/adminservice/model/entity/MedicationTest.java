package com.mdtlabs.coreplatform.adminservice.model.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.hibernate.annotations.BatchSize;
import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.adminservice.AdminConstants;

class MedicationTest {

    @Test
    void groupsAreBatchFetched() throws NoSuchFieldException {
        BatchSize batchSize = Medication.class.getDeclaredField("groups").getAnnotation(BatchSize.class);
        assertEquals(AdminConstants.LAZY_COLLECTION_BATCH_SIZE, batchSize.size());
    }
}
