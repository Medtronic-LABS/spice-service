package com.mdtlabs.coreplatform.spiceservice.household.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.spiceservice.common.model.HouseholdMember;
/**
 * <p>
 * This is the repository class for communicate link between server side and
 * database. This class used to perform all the user module action in database.
 * In query annotation (nativeQuery = true) the below query perform like SQL.
 * Otherwise its perform like HQL default value for nativeQuery FALSE
 * </p>
 *
 * @author Nandhakumar created on Jan 04, 2024
 */
@Repository
public interface HouseholdMemberRepository extends JpaRepository<HouseholdMember, Long> {
    
}