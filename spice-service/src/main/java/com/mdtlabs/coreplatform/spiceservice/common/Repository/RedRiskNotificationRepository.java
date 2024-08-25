package com.mdtlabs.coreplatform.spiceservice.common.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.RedRiskNotification;
/**
 * This is the repository which acts as link between server side and database.
 * This class is used to perform all the complaints module action in database.
 * In query annotation (nativeQuery = true), the below query perform like SQL.
 * Otherwise it performs like HQL.
 *
 *@since Aug 21, 2024
 *@author Tamilarasi Shanmugasundaram
 */
@Repository
public interface RedRiskNotificationRepository extends JpaRepository<RedRiskNotification, Long> {
}