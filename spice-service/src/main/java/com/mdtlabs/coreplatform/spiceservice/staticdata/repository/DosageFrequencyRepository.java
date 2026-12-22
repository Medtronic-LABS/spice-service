package com.mdtlabs.coreplatform.spiceservice.staticdata.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.spiceservice.common.model.DosageFrequency;

/**
 * <p>
 * This is the repository class for communicate link between server side and
 * database. This class used to perform all the Dosage frequency based action in database.
 * In query annotation (nativeQuery = true) the below query perform like SQL.
 * Otherwise its perform like HQL default value for nativeQuery FALSE
 * </p>
 *
 * @author Yogeshwaran Mohan Created on May 8, 2024.
 */
@Repository
public interface DosageFrequencyRepository extends JpaRepository<DosageFrequency, Long> {

    /**
     * Finds all dosage frequency by isActive and isDeleted.
     *
     * @return List of dosage frequency
     */
    List<DosageFrequency> findAllByIsActiveTrueAndIsDeletedFalse();

    /**
     * Finds active, non-deleted dosage frequencies whose name is in the given list,
     * ordered by display order (e.g. OD, BD, TDS).
     *
     * @param names list of dosage frequency names to include
     * @return List of dosage frequency ordered by display order
     */
    List<DosageFrequency> findByNameInAndIsActiveTrueAndIsDeletedFalseOrderByDisplayOrderAsc(List<String> names);

}
