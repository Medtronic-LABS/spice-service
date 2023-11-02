package com.mdtlabs.coreplatform.spiceservice.metadata.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.common.model.entity.spice.Category;

/**
 * <p>
 *  Interface that communicates between database and server side that is Category entity.
 *  
 *  @author Arunkumar created on Oct 11, 2023
 * </p>
 */
@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    /**
     * Retrives list of categories with isDeleted false and isActive true
     */
    List<Category> findByIsDeletedFalseAndIsActiveTrueOrderByDisplayOrder();
}