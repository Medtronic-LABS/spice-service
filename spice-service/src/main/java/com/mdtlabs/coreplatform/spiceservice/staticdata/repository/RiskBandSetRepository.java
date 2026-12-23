package com.mdtlabs.coreplatform.spiceservice.staticdata.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.spiceservice.common.model.RiskBandSet;

/**
 * Database access for {@link RiskBandSet}.
 */
@Repository
public interface RiskBandSetRepository extends JpaRepository<RiskBandSet, Long> {

    List<RiskBandSet> findByIsDeletedFalseAndIsActiveTrue();
}
