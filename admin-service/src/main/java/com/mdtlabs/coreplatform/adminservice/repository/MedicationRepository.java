package com.mdtlabs.coreplatform.adminservice.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.adminservice.model.entity.Medication;

/**
 * <p>
 * This is the repository class for communicate link between server side and
 * database. This class used to perform all the role module action in database.
 * In query annotation (nativeQuery = true) the below query perform like SQL.
 * Otherwise its perform like HQL default value for nativeQuery FALSE
 * </p>
 *
 * @since Dec 26, 2023
 * @author Karthick M
 */
@Repository
public interface MedicationRepository extends JpaRepository<Medication, Long> {

    String MEDICATION_BY_MANDATORY_FIELDS = "select medication from Medication "
    + "as medication where (:countryId is null or medication.countryId=:countryId)"
    + " AND (:name is null or medication.name=:medicationName) "
    + " AND (:classificationId is null or medication.classificationId=:classificationId)"
    + " AND (:brandId is null or medication.brandId=:brandId) AND (:dosageFormId is null or "
    + " medication.dosageFormId=:dosageFormId) AND medication.isDeleted=false AND medication.isActive=true"
    + " AND (:tenantId is null or medication.tenantId=:tenantId)";


    String MEDICATION_BY_COUNTRY = "select medication from Medication"
        + " AS medication where (:countryId is null or medication.countryId=:countryId)"
        + " AND medication.isDeleted=false AND medication.isActive=true"
        + " AND (:tenantId is null or medication.tenantId=:tenantId)"
        + " AND (COALESCE(:searchTerm) is null or lower(medication.name) LIKE"
        + " CONCAT('%',lower(CAST(:searchTerm AS text)),'%'))";

    
    public static final String GET_OTHER_MEDICATION = "FROM Medication AS medication"
        + " WHERE medication.countryId = :countryId AND medication.brandName = :brandName AND"
        + " medication.name = :name AND medication.classificationName = :classificationName"
        + " AND medication.dosageFormName = :dosageFormName AND medication.isDeleted=false AND"
        + " medication.isActive=true";

    @Query(value = MEDICATION_BY_MANDATORY_FIELDS)
    Medication getMedicationByMandatoryFields(@Param("classificationId") long classification,
                    @Param("brandId") long brand, @Param("dosageFormId") long dosageForm, 
                    @Param("countryId") long country,
                    @Param("medicationName") String name, @Param("tenantId") Long tenantId);

    Medication findByIdAndIsDeletedFalseAndTenantId(Long id, Long tenantId);

    Medication findByNameAndIsDeletedFalse(String name);

    @Query(value = MEDICATION_BY_COUNTRY)
    Page<Medication> getAllMedications(@Param("searchTerm") String searchTerm, @Param("countryId") Long countryId, @Param("tenantId") Long tenantId, Pageable pageable);

    @Query(value = GET_OTHER_MEDICATION)
    Medication getOtherMedication(@Param("countryId") long countryId,
    @Param("name") String medicationName, @Param("brandName") String brandName,
    @Param("classificationName") String classificationName, @Param("dosageFormName") String dosageFormName);
    
}
