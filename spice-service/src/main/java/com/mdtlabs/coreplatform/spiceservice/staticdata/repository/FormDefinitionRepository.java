package com.mdtlabs.coreplatform.spiceservice.staticdata.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.spiceservice.common.model.FormDefinition;

/** UHIS-3819 (WB1-B1): versions of the clinical forms. */
@Repository
public interface FormDefinitionRepository extends JpaRepository<FormDefinition, Long> {

    /** Every version of a form, newest first. */
    List<FormDefinition> findByFormTypeAndIsDeletedFalseOrderByVersionDesc(String formType);

    /** UHIS-3826: the rows of these forms with this status (for example the published version of each). */
    List<FormDefinition> findByFormTypeInAndStatusAndIsDeletedFalse(Collection<String> formTypes, String status);

    /** UHIS-3836: one version of a form, whatever the case of the form type, unless it has this status (a draft). */
    List<FormDefinition> findByFormTypeIgnoreCaseAndVersionAndStatusNotAndIsDeletedFalse(String formType, Integer version,
            String status);

    /** Display names of users, for "by name" in history and conflict messages. */
    @Query(value = "select id, trim(concat(first_name, ' ', last_name)) from \"user\" where id in (:ids)", nativeQuery = true)
    List<Object[]> userNames(@Param("ids") Collection<Long> ids);
}
