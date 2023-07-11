package com.mdtlabs.coreplatform.spiceservice.offlinelog.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mdtlabs.coreplatform.common.model.entity.spice.OfflineLog;

/**
 * <p>
 * This interface handles the connection between service layer and database and
 * is responsible for database operations for offlineLog entity.
 * </p>
 *
 * @author Nandhakumar.K created on jul 05, 2023
 */
public interface OfflineLogRepository extends JpaRepository<OfflineLog, Long> {
    
}

