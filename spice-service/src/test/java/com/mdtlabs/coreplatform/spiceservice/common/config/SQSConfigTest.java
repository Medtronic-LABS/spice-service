package com.mdtlabs.coreplatform.spiceservice.common.config;


import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.amazonaws.services.sqs.AmazonSQSClient;



@ExtendWith(MockitoExtension.class)
class SQSConfigTest {
    @InjectMocks
    private SQSConfig sQSConfig;

    /**
     * Method under test: {@link SQSConfig#amazonSQSClient()}
     */
    @Test
    void testAmazonSQSClient() {

        //given
        ReflectionTestUtils.setField(sQSConfig, "awsRegion", "ap-south-1");


        assertTrue(sQSConfig.amazonSQSClient() instanceof AmazonSQSClient);
    }
}
