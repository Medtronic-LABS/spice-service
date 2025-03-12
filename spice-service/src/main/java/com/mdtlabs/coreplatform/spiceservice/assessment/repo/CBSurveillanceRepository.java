package com.mdtlabs.coreplatform.spiceservice.assessment.repo;

import com.mdtlabs.coreplatform.spiceservice.common.model.CBSurveillance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * This is the repository which acts as link between server side and database.
 * This class is used to perform all the complaints module action in database.
 * In query annotation (nativeQuery = true), the below query perform like SQL.
 * Otherwise it performs like HQL.
 *
 * @since Mar 10, 2025
 * @author Dhanalakshmi Muniyan
 */
@Repository
public interface CBSurveillanceRepository extends JpaRepository<CBSurveillance, Long> {

    /**
     * Fetch CBSurveillance records where peerSupervisorId matches the given id and isViewed is false.
     *
     * @param peerSupervisorId the ID of the peer supervisor
     * @return List of CBSurveillance entities
     */
    List<CBSurveillance> findByPeerSupervisorIdAndIsViewedFalse(Long peerSupervisorId);
}