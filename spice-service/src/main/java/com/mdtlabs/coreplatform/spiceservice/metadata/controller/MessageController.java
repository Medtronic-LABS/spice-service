package com.mdtlabs.coreplatform.spiceservice.metadata.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.common.controller.GenericController;
import com.mdtlabs.coreplatform.common.model.entity.spice.Message;

/**
 * <p>
 * Message Controller used to perform any action in the message module like read and
 * write.
 * </p>
 *
 * @author Divya created on May 29, 2023
 */
@RestController
@RequestMapping(value = "/message")
public class MessageController extends GenericController<Message> {
}
