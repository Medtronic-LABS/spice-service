package com.mdtlabs.coreplatform.spiceservice.common.FhirConfig;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.amazonaws.services.sqs.AmazonSQS;
import com.amazonaws.services.sqs.model.SendMessageRequest;
import com.amazonaws.services.sqs.model.SendMessageResult;

import com.mdtlabs.coreplatform.spiceservice.common.fhirconfig.FhirSqsConfig;


@ExtendWith(MockitoExtension.class)
class FhirSqsConfigTest {
    @Mock
    private AmazonSQS amazonSQS;

    @InjectMocks
    private FhirSqsConfig fhirSqsConfig;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(fhirSqsConfig, "queueUrl", "https://sqs.ap-south-1.amazonaws.com/881532488544/Spice-Uat-FHIR-Queue.fifo");
        ReflectionTestUtils.setField(fhirSqsConfig, "spiceMessageGroupId", "spice-to-fhir");
    }

    /**
     * Method under test:  {@link FhirSqsConfig#sendingToFhirQueue(String)}
     */
    @Test
    void testSendingToFhirQueue() {

        when(amazonSQS.sendMessage(Mockito.<SendMessageRequest>any())).thenReturn(new SendMessageResult());
        String actualSendingToFhirQueueResult = fhirSqsConfig.sendingToFhirQueue("Not all who wander are lost");
        verify(amazonSQS).sendMessage(Mockito.<SendMessageRequest>any());
        assertEquals("Message produced successfully with result : \n{}", actualSendingToFhirQueueResult);
    }


}
