package com.mdtlabs.coreplatform.spiceservice.immunisation.repository;

import java.util.List;

import com.mdtlabs.coreplatform.spiceservice.common.model.ImmunisationMeta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * This is the repository class for communicate link between server side and
 * database. This class used to perform all the disease category module action in database.
 * </p>
 *
 * @author Prem Kalyan Created on Feb 14, 2025.
 */
@Repository
public interface ImmunisationRepository extends JpaRepository<ImmunisationMeta, Long> {

    /**
     * <p>
     *     Fetch the list of active immunisation details.
     * </p>
     *
     * @return - Returns the list of immunisation resource
     */
    List<ImmunisationMeta> findAllByIsActiveTrueAndIsDeletedFalse();
}
