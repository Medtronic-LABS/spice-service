package com.mdtlabs.coreplatform.spiceservice.rxbuddy.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.spiceservice.common.model.RxBuddyFollowUp;

/**
 * <p>
 * This class is a repository class to perform operation on Rx Buddy Followup.
 * </p>
 *
 * @author John Kennedy created on Apr 04, 2025
 */
@Repository
public interface RxBuddyFollowUpRepository extends JpaRepository<RxBuddyFollowUp, Long> {

}
