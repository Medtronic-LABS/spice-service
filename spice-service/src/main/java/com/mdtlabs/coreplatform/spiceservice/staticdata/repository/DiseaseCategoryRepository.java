package com.mdtlabs.coreplatform.spiceservice.staticdata.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.spiceservice.common.model.DiseaseCategory;

/**
 * <p>
 * This is the repository class for communicate link between server side and
 * database. This class used to perform all the disease category module action in database.
 * In query annotation (nativeQuery = true) the below query perform like SQL.
 * Otherwise its perform like HQL default value for nativeQuery FALSE
 * </p>
 *
 * @author Jeyaharini Ananthakrishnan Created on Mar 13, 2024.
 */
@Repository
public interface DiseaseCategoryRepository extends JpaRepository<DiseaseCategory, Long> {

    /**
     * API to get all active records. The lazy {@code diseaseCondition} collection is fetched by the query itself because
     * callers map the result to DTOs outside any persistence session (Open Session In View is disabled). The join
     * changes the row order the database returns, so the order is stated explicitly: categories and their conditions
     * by display order.
     *
     * @return List
     */
    @Query("select category from DiseaseCategory category left join fetch category.diseaseCondition condition "
            + "where category.isActive = true and category.isDeleted = false "
            + "order by category.displayOrder, category.id, condition.displayOrder, condition.id")
    List<DiseaseCategory> findAllByIsActiveTrueAndIsDeletedFalse();

}
