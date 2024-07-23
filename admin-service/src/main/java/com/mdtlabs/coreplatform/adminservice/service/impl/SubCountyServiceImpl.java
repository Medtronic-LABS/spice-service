package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.adminservice.repository.SubCountyRepository;
import com.mdtlabs.coreplatform.adminservice.service.SubCountyService;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SubCounty;


/**
 * <p>
 * The SubCountyServiceImpl class is a service implementation that handles CRUD related to to SubCounty entity.
 * </p>
 *
 * @author Divya S
 */
@Service
public class SubCountyServiceImpl implements SubCountyService {

    private final SubCountyRepository subCountyRepository;

    @Autowired
    public SubCountyServiceImpl(SubCountyRepository subCountyRepository) {
        this.subCountyRepository = subCountyRepository;
    }

    /**
     * {@inheritDoc}
     */
    public List<Map<String, Object>> getSubCountyCountByCountyIds(List<Long> countyIds, Boolean isActive) {
        return subCountyRepository.getSubCountyCountByCountyIds(countyIds, isActive);
    }

    /**
     * {@inheritDoc}
     */
    public List<Long> activateOrDeactivateSubCounties(Long countryId, Long accountId, boolean isActive) {
        List<SubCounty> subCounties = subCountyRepository.findByCountryIdAndCountyIdAndIsActive(
                countryId, accountId, !isActive);
        List<Long> tenantIds = new ArrayList<>();
        if (!subCounties.isEmpty()) {
            subCounties.stream().forEach(subcounty -> {
                subcounty.setActive(isActive);
                tenantIds.add(subcounty.getTenantId());
            });
            subCountyRepository.saveAll(subCounties);
        }
        return tenantIds;
    }

    /**
     * {@inheritDoc}
     */
    public List<Map<String, Object>> getSubCountyCountByCountryIds(List<Long> countryIds, Boolean isActive) {
        List<Map<String, Object>> subCounties = subCountyRepository.getSubCountyCountByCountryIds(countryIds, isActive);
        if (Objects.nonNull(subCounties)) {
            return subCounties;
        }
        return new ArrayList<>();
    }
}
