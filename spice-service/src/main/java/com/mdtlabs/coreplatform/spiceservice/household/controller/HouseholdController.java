package com.mdtlabs.coreplatform.spiceservice.household.controller;

import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberSequenceDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdSequenceDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.spiceservice.household.service.HouseholdService;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;

import java.util.List;

/**
 * <p>
 * This class is a controller class to perform operation on Household
 * operations.
 * </p>
 *
 * @author Nandhakumar karthikeyan created on Jan 04, 2024
 */
@RestController
@RequestMapping(value = "/household")
@Validated
public class HouseholdController {

    @Autowired
    private HouseholdService householdService;

    /**
     * Creates new household.
     *
     * @param householdDto - householdDto dto
     * @return householdDto Entity
     */
    @PostMapping("/create")
    public ResponseEntity<HouseholdDTO> createHousehold(@RequestBody HouseholdDTO householdDTO) {
        return ResponseEntity.ok().body(householdService.createHousehold(householdDTO));
   }

    /**
     * Get a household form FHIR DB.
     *
     * @param householdDto - householdDto dto
     * @return householdDto Entity
     */
    @GetMapping("/{householdId}")
    public SuccessResponse<HouseholdDTO> getHouseHold(@PathVariable(value = "householdId") String householdId) {
        return new SuccessResponse<>(SuccessCode.GOT_HOUSEHOLD, householdService.getHousehold(householdId), HttpStatus.OK);
    }

    /**
     * Creates new household Member.
     *
     * @param HouseholdMemberDTO - HouseholdMember Entity
     * @return HouseholdMember Entity
     */
    @PostMapping("/create-member")
    public ResponseEntity<HouseholdMemberDTO> createHouseholdMember(@RequestBody HouseholdMemberDTO householdMember) {
        return ResponseEntity.ok().body(householdService.createHouseholdMember(householdMember));
    }

    /**
     * Update Household Details
     *
     * @param HouseHoldDTO - Household Entity
     * @return HouseholdDTO Entity
     */
    @PostMapping("/update")
    public ResponseEntity<HouseholdDTO> updateHousehold(@RequestBody HouseholdDTO householdDTO) {
        return ResponseEntity.ok().body(householdService.updateHousehold(householdDTO));
    }

    /**
     * Update household Member.
     *
     * @param HouseholdMemberDTO - HouseholdMember Entity
     * @return HouseholdMember Entity
     */
    @PostMapping("/update-member")
    public ResponseEntity<HouseholdMemberDTO> updateHouseholdMember(@RequestBody HouseholdMemberDTO householdMember) {
        return ResponseEntity.ok().body(householdService.updateHouseholdMember(householdMember));
    }

    /**
     * Retrieve household list.
     *
     * @param request - RequestDTO Entity
     * @return HouseholdDTO List
     */
    @PostMapping("/list")
    public List<HouseholdDTO> getHouseholdList(@RequestBody RequestDTO request) {
        return  householdService.getHouseholdList(request);
    }

    /**
     * Retrieve household member list.
     *
     * @param request - RequestDTO Entity
     * @return HouseholdDTO List
     */
    @PostMapping("/member/list")
    public List<HouseholdMemberDTO> getHouseholdMemberList(@RequestBody RequestDTO request) {
        return  householdService.getHouseholdMemberList(request);
    }

    /**
     * Get Household sequence by villages
     *
     * @param request - RequestDTO Entity
     * @return HouseholdSequenceDTO
     */
    @PostMapping("/sequence")
    public List<HouseholdSequenceDTO> getHouseholdSequenceByVillages(@RequestBody RequestDTO request) {
        return householdService.getHouseholdSequenceByVillages(request);
    }

    /**
     * Get Household member sequence by villages
     *
     * @param request - RequestDTO Entity
     * @return HouseholdMemberSequenceDTO
     */
    @PostMapping("/member/sequence")
    public List<HouseholdMemberSequenceDTO> getHouseholdMemberSequenceByVillages(@RequestBody RequestDTO request) {
        return householdService.getHouseholdMemberSequenceByVillages(request);
    }
}
