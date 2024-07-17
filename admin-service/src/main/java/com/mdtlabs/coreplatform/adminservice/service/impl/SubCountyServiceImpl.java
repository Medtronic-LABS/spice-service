package com.mdtlabs.coreplatform.adminservice.service.impl;


import com.mdtlabs.coreplatform.adminservice.repository.SubCountyRepository;
import com.mdtlabs.coreplatform.adminservice.service.SubCountyService;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SubCounty;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class SubCountyServiceImpl implements SubCountyService {

    public final SubCountyRepository subCountyRepository;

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

}
