package com.mdtlabs.coreplatform.spiceservice.staticdata.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.spiceservice.common.model.MetaCodeDetails;

/**
 * This interface is responsible for performing database operations between
 * server and MetaCodeDetails entity.
 *
 *  @author Karthick M created On 05 Mar 2024
 */
@Repository
public interface MetaCodeDetailsRepository extends JpaRepository<MetaCodeDetails, Long> {
}
