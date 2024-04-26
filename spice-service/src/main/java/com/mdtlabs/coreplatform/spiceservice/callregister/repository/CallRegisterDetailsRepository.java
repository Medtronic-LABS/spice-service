package com.mdtlabs.coreplatform.spiceservice.callregister.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegisterDetails;

/**
 * <p>
 * This class is a repository class to perform operation on Call Register repositories
 * </p>
 *
 * @author Yogeshwaran Mohan created on Mar 26, 2024
 */
@Repository
public interface CallRegisterDetailsRepository extends JpaRepository<CallRegisterDetails,Long> {
}
