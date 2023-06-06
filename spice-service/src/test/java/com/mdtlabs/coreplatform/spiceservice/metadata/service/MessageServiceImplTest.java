package com.mdtlabs.coreplatform.spiceservice.metadata.service;

import java.util.List;

import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.mdtlabs.coreplatform.common.model.entity.spice.Message;
import com.mdtlabs.coreplatform.spiceservice.metadata.repository.MessageRepository;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.impl.MessageServiceImpl;

/**
 * <p>
 * This is a JUnit test class for the `getMessages()` method of the `MessageServiceImpl` class, which uses Mockito to mock
 * the `MessageRepository` dependency.
 * </p>
 *
 * @author Divya S created on June 14, 2023
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MessageServiceImplTest {

    @InjectMocks
    private MessageServiceImpl messageService;

    @Mock
    private MessageRepository messageRepository;

    @Test
    void getMessages() {
        //given
        List<Message> messages = List.of(new Message());

        //when
        when(messageRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(messages);

        //then
        List<Message> messageList = messageService.getMessages();
        Assertions.assertNotNull(messageList);
    }
}