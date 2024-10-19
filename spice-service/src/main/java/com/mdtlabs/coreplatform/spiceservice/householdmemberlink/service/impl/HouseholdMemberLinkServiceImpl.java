package com.mdtlabs.coreplatform.spiceservice.householdmemberlink.service.impl;

import com.mdtlabs.coreplatform.spiceservice.common.model.HouseholdMemberLink;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberLinkDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.householdmemberlink.respository.HouseholdMemberLinkRepository;
import com.mdtlabs.coreplatform.spiceservice.householdmemberlink.service.HouseholdMemberLinkService;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class HouseholdMemberLinkServiceImpl implements HouseholdMemberLinkService {

    @Autowired
    HouseholdMemberLinkRepository householdMemberLinkRepository;

    /**
     * {@inheritDoc}
     */
    @Override
    public void createHouseholdMemberLink(HouseholdMemberDTO householdMemberDTO) {
        HouseholdMemberLink householdMemberLink = new HouseholdMemberLink();
        householdMemberLink.setMemberId(householdMemberDTO.getId());
        householdMemberLink.setPatientId(householdMemberDTO.getPatientId());
        householdMemberLink.setVillageId(householdMemberDTO.getVillageId());
        householdMemberLink.setStatus(Constants.UNASSIGNED);
        householdMemberLink.setName(householdMemberDTO.getName());
        householdMemberLinkRepository.save(householdMemberLink);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<HouseholdMemberLinkDTO> getHouseholdMemberLinkList(RequestDTO requestDTO) {
        ModelMapper mapper = new ModelMapper();
        List<String> villageIds = requestDTO.getVillageIds();
        List<HouseholdMemberLink> householdMemberLinks = householdMemberLinkRepository.findByVillageIds(villageIds, Constants.UNASSIGNED, requestDTO.getLastSyncTime(),
                requestDTO.getCurrentSyncTime());
        return householdMemberLinks != null ? householdMemberLinks.stream().map(householdMemberLink -> mapper.map(householdMemberLink, HouseholdMemberLinkDTO.class)).toList()
                : new ArrayList<>();
    }
}
