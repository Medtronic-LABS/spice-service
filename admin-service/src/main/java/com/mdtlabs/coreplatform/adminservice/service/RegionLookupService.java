package com.mdtlabs.coreplatform.adminservice.service;

import java.util.List;

import com.mdtlabs.coreplatform.adminservice.model.dto.RegionOptionDTO;

/**
 * Country-wide region lookups (Division, District, Upazila, Union, Village) used by Member Transfer search.
 * Results are deliberately not restricted to the caller's assigned region.
 * Upazila is stored as {@code chiefdom}, Union as {@code village} and Village as {@code sub_village}.
 */
public interface RegionLookupService {

    /**
     * @return all active divisions
     */
    List<RegionOptionDTO> getDivisions();

    /**
     * @param divisionId existing division ID
     * @return active districts of the division
     */
    List<RegionOptionDTO> getDistricts(Long divisionId);

    /**
     * @param districtId existing district ID
     * @return active upazilas (chiefdoms) of the district
     */
    List<RegionOptionDTO> getUpazilas(Long districtId);

    /**
     * @param upazilaId existing upazila (chiefdom) ID
     * @return active unions (villages) of the upazila
     */
    List<RegionOptionDTO> getUnions(Long upazilaId);

    /**
     * @param unionId existing union (village) ID
     * @return active villages (sub-villages) of the union
     */
    List<RegionOptionDTO> getVillages(Long unionId);

    /**
     * Checks that the five locations exist (active, not deleted) and form one chain:
     * village belongs to union, union to upazila, upazila to district, district to division.
     *
     * @return true only when every level exists and links to the next
     */
    boolean isValidHierarchy(Long divisionId, Long districtId, Long upazilaId, Long unionId, Long villageId);
}
