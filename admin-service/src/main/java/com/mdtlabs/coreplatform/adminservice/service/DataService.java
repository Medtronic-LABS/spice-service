package com.mdtlabs.coreplatform.adminservice.service;

import java.util.List;

import com.mdtlabs.coreplatform.adminservice.model.dto.ChiefdomDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.DataRequestDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.DistrictDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.RegionDataDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;

public interface DataService {

    List<VillageDTO> getVillages(DataRequestDTO request);

    List<ChiefdomDTO> getChiefDoms(DataRequestDTO request);

    List<DistrictDTO> getDistricts(DataRequestDTO request);

    ResponseListDTO<RegionDataDTO> getRegionDetails(SearchRequestDTO request);
    
}
