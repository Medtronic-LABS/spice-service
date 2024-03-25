package com.mdtlabs.coreplatform.spiceservice.metadata.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.spiceservice.common.model.Symptom;

/**
 * <p>
 * This is the repository class for communicate link between server side and
 * database. This class used to perform all the role module action in database.
 * In query annotation (nativeQuery = true) the below query perform like SQL.
 * Otherwise its perform like HQL default value for nativeQuery FALSE
 * </p>
 *
 */
@Repository
public interface SymptomRepository extends JpaRepository<Symptom, Long> {

    /**
     * Finds a symotom by category.
     * 
     * @param category
     * @return List<Symptom>
     */
    List<Symptom> findByCategory(String category);
    
}
