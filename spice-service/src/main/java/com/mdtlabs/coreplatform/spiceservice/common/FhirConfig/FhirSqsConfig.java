package com.mdtlabs.coreplatform.spiceservice.common.FhirConfig;


import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.amazonaws.services.sqs.AmazonSQS;
import com.amazonaws.services.sqs.model.MessageAttributeValue;
import com.amazonaws.services.sqs.model.SendMessageRequest;
import com.amazonaws.services.sqs.model.SendMessageResult;
import com.mdtlabs.coreplatform.common.constants.fhir.FhirConstants;
import com.mdtlabs.coreplatform.common.logger.Logger;
import com.mdtlabs.coreplatform.common.util.fhir.UniqueCodeGenerator;


/**
 * <p>
 *   Configuration class for sending up  String to Amazon Queue Service.
 * </p>
 *
 * @author Yogeshwaran M created on Nov 17, 2023
 */

@Component
public class FhirSqsConfig {


    @Autowired
    private AmazonSQS amazonSQS;

    @Value("${aws.spiceMessageQueueUrl}")
    private String queueUrl;

    @Value("${aws.spiceMessageGroupId}")
    private String spiceMessageGroupId;

    public String sendingToFhirQueue(String message) {

        String deduplicationId = UniqueCodeGenerator.generateUniqueCode(message);

        Map<String, MessageAttributeValue> messageAttributes = new HashMap<>();

        messageAttributes.put(FhirConstants.DEDUPLICATION_ID, new MessageAttributeValue()
                .withDataType(FhirConstants.STRING)
                .withStringValue(deduplicationId));
        messageAttributes.put(FhirConstants.MESSAGE_ORIGIN, new MessageAttributeValue()
                .withDataType(FhirConstants.STRING)
                .withStringValue(FhirConstants.SPICE_TO_FHIR));

        SendMessageRequest request = new SendMessageRequest()
                .withQueueUrl(queueUrl)
                .withMessageGroupId(spiceMessageGroupId)
                .withMessageDeduplicationId(deduplicationId)
                .withMessageBody(message)
                .withMessageAttributes(messageAttributes);

        Logger.logInfo(FhirConstants.SPICE_MESSAGE_LOG + request);
        SendMessageResult sendMessageResult = amazonSQS.sendMessage(request);
        Logger.logInfo(FhirConstants.QUEUE_MESSAGE_LOG + sendMessageResult.toString());
        return FhirConstants.QUEUE_SUCCESS_MESSAGE + sendMessageResult.toString();
    }

}
