package com.mdtlabs.coreplatform.spiceservice.followup.repository;

import java.util.List;

import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;

/**
 * <p>
 * This class is a repository class to perform operation on Call Register repositories
 * </p>
 *
 * @author Yogeshwaran Mohan created on Mar 26, 2024
 */
@Repository
public interface CallRegisterRepository extends JpaRepository<CallRegister, Long> {

    /**
     * Find a CallRegister by id
     *
     * @param id - Id
     * @return CallRegister
     */
    CallRegister findByIdAndIsDeletedFalse(Long id);

    /**
     * Find a List of CallRegister by Village ids
     *
     * @param villageIds  - Village Ids
     * @param isCompleted - Is completed
     * @return List<CallRegister>
     */
    List<CallRegister> findByVillageIdInAndIsCompletedAndIsDeletedFalse(List<String> villageIds, Boolean isCompleted);

    /**
     * Find a List of CallRegister by Encounter types
     *
     * @param memberId      - Member Id
     * @param encounterType - Encounter type
     * @param type          - List of Appointment type
     * @param isCompleted   - Is completed
     * @return List<CallRegister>
     */
    List<CallRegister> findByMemberIdAndEncounterTypeAndTypeInAndIsCompletedAndIsDeletedFalse(String memberId, String encounterType,
                                                                                              List<AppointmentType> type, Boolean isCompleted);

}
