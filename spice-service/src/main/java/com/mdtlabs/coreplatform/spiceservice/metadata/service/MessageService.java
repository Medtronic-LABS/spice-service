package com.mdtlabs.coreplatform.spiceservice.metadata.service;

import java.util.List;

import com.mdtlabs.coreplatform.common.model.entity.spice.Message;
import com.mdtlabs.coreplatform.common.service.GenericService;

public interface MessageService extends GenericService<Message> {

    /**
     * This function returns a list of messages.
     *
     * @return A list of messages is being returned.
     */
    List<Message> getMessages();
}
