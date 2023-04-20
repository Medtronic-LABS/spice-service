package com.mdtlabs.coreplatform.spiceservice.classification.repository;

import com.mdtlabs.coreplatform.common.model.entity.spice.Classification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * This is the repository class for communicate link between server side and
 * database. This class used to perform all the organization module action in
 * database. In query annotation (nativeQuery = true) the below query perform
 * like SQL. Otherwise its perform like HQL default value for nativeQuery FALSE
 * </p>
 *
 * @author Maria Antony
 */
@Repository
public interface ClassificationRepository extends JpaRepository<Classification, Long> {

    /**
     * To get classification.
     *
     * @param name
     * @return Classification
     */
    Classification findByNameAndIsDeletedFalse(String name);
}
