package com.mdtlabs.coreplatform.adminservice.util;

import java.util.Collection;
import java.util.Objects;

import org.hibernate.Hibernate;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;

/**
 * Initializes the lazy associations of {@link HealthFacility} entities while the transaction that loaded them is
 * still open, so that the entities, or the DTOs holding references to their associations, can be serialized after
 * the transaction has ended.
 */
public final class HealthFacilityInitializer {

    private HealthFacilityInitializer() {
    }

    /**
     * Initializes the culture of every given health facility. The culture is copied by reference, as a proxy,
     * into the DTOs that the health facilities are mapped to, so it has to be loaded before the mapping result
     * leaves the transaction.
     *
     * @param healthFacilities the health facilities loaded in the current transaction
     */
    public static void initializeCulture(Collection<HealthFacility> healthFacilities) {
        healthFacilities.forEach(healthFacility -> Hibernate.initialize(healthFacility.getCulture()));
    }

    /**
     * Initializes the country, district, chiefdom, culture, linked villages, clinical workflows and customized
     * workflows of the health facility. The to-one associations are included because a finder with an
     * {@code @EntityGraph} loads the associations it does not list as lazy proxies.
     * It has to be called while the persistence context that loaded the health facility is still open.
     *
     * @param healthFacility the health facility loaded in the current transaction, may be null
     * @return the same health facility with its lazy associations initialized
     */
    public static HealthFacility initialize(HealthFacility healthFacility) {
        if (!Objects.isNull(healthFacility)) {
            Hibernate.initialize(healthFacility.getCountry());
            Hibernate.initialize(healthFacility.getDistrict());
            Hibernate.initialize(healthFacility.getChiefdom());
            Hibernate.initialize(healthFacility.getCulture());
            Hibernate.initialize(healthFacility.getLinkedVillages());
            Hibernate.initialize(healthFacility.getClinicalWorkflows());
            Hibernate.initialize(healthFacility.getCustomizedWorkflows());
        }
        return healthFacility;
    }
}
