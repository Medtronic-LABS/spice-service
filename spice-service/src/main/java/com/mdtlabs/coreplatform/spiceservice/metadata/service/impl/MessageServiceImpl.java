package com.mdtlabs.coreplatform.spiceservice.metadata.service.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.model.entity.spice.Message;
import com.mdtlabs.coreplatform.common.service.impl.GenericServiceImpl;
import com.mdtlabs.coreplatform.spiceservice.metadata.repository.MessageRepository;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.MessageService;

@Service
public class MessageServiceImpl extends GenericServiceImpl<Message> implements MessageService {

    @Autowired
    private MessageRepository messageRepository;

    /**
     * {@inheritDoc}
     */
    public List<Message> getMessages() {
        if (Constants.MESSAGES.isEmpty()) {
            Constants.MESSAGES = messageRepository.findByIsDeletedFalseAndIsActiveTrue();
        }
        return Constants.MESSAGES;
    }
}
