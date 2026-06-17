package com.mdtlabs.coreplatform.spiceservice.followup.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegisterDetail;

/**
 * Repository interface for {@link CallRegisterDetail} entities.
 */
@Repository
public interface CallRegisterDetailRepository extends JpaRepository<CallRegisterDetail, Long> {

    List<CallRegisterDetail> findByCallRegisterIdInAndIsDeletedFalse(Collection<Long> callRegisterIds);
}
