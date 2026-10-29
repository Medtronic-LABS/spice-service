package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.adminservice.model.dto.RegionOptionDTO;
import com.mdtlabs.coreplatform.adminservice.repository.ChiefdomRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DistrictRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DivisionRepository;
import com.mdtlabs.coreplatform.adminservice.repository.SubVillageRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.adminservice.service.RegionLookupService;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;

/**
 * {@inheritDoc}
 */
@Service
public class RegionLookupServiceImpl implements RegionLookupService {

    private final DivisionRepository divisionRepository;
    private final DistrictRepository districtRepository;
    private final ChiefdomRepository chiefdomRepository;
    private final VillageRepository villageRepository;
    private final SubVillageRepository subVillageRepository;

    public RegionLookupServiceImpl(DivisionRepository divisionRepository, DistrictRepository districtRepository,
                                   ChiefdomRepository chiefdomRepository, VillageRepository villageRepository,
                                   SubVillageRepository subVillageRepository) {
        this.divisionRepository = divisionRepository;
        this.districtRepository = districtRepository;
        this.chiefdomRepository = chiefdomRepository;
        this.villageRepository = villageRepository;
        this.subVillageRepository = subVillageRepository;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<RegionOptionDTO> getDivisions() {
        return divisionRepository.findAllRegionOptions();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<RegionOptionDTO> getDistricts(Long divisionId) {
        validateParent(divisionId, divisionRepository.existsByIdAndIsDeletedFalseAndIsActiveTrue(
                requireId(divisionId, 1310)), 1314);
        return districtRepository.findRegionOptionsByParentId(divisionId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<RegionOptionDTO> getUpazilas(Long districtId) {
        validateParent(districtId, districtRepository.existsByIdAndIsDeletedFalseAndIsActiveTrue(
                requireId(districtId, 1311)), 1315);
        return chiefdomRepository.findRegionOptionsByParentId(districtId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<RegionOptionDTO> getUnions(Long upazilaId) {
        validateParent(upazilaId, chiefdomRepository.existsByIdAndIsDeletedFalseAndIsActiveTrue(
                requireId(upazilaId, 1312)), 1316);
        return villageRepository.findRegionOptionsByParentId(upazilaId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<RegionOptionDTO> getVillages(Long unionId) {
        validateParent(unionId, villageRepository.existsByIdAndIsDeletedFalseAndIsActiveTrue(
                requireId(unionId, 1313)), 1317);
        return subVillageRepository.findRegionOptionsByParentId(unionId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isValidHierarchy(Long divisionId, Long districtId, Long upazilaId, Long unionId, Long villageId) {
        requireId(divisionId, 1310);
        requireId(districtId, 1311);
        requireId(upazilaId, 1312);
        requireId(unionId, 1313);
        requireId(villageId, 1320);
        return subVillageRepository.findById(villageId).filter(RegionLookupServiceImpl::isLive)
                .filter(village -> Objects.equals(village.getVillageId(), unionId))
                .flatMap(village -> villageRepository.findById(unionId).filter(RegionLookupServiceImpl::isLive))
                .filter(union -> Objects.equals(union.getChiefdomId(), upazilaId))
                .flatMap(union -> chiefdomRepository.findById(upazilaId).filter(RegionLookupServiceImpl::isLive))
                .filter(upazila -> Objects.equals(upazila.getDistrictId(), districtId))
                .flatMap(upazila -> districtRepository.findById(districtId).filter(RegionLookupServiceImpl::isLive))
                .filter(district -> Objects.equals(district.getDivisionId(), divisionId))
                .flatMap(district -> divisionRepository.findById(divisionId).filter(RegionLookupServiceImpl::isLive))
                .isPresent();
    }

    private static boolean isLive(BaseEntity entity) {
        return !entity.isDeleted() && entity.isActive();
    }

    private static Long requireId(Long id, int missingCode) {
        if (Objects.isNull(id) || id <= 0) {
            throw new BadRequestException(missingCode);
        }
        return id;
    }

    private static void validateParent(Long id, boolean exists, int notFoundCode) {
        if (!exists) {
            throw new DataNotFoundException(notFoundCode);
        }
    }
}
