package com.mdtlabs.coreplatform.spiceservice.metadata.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.common.model.entity.spice.Message;
import com.mdtlabs.coreplatform.common.repository.GenericRepository;

@Repository
public interface MessageRepository extends GenericRepository<Message> {

    List<Message> findByIsDeletedFalseAndIsActiveTrue();
}
