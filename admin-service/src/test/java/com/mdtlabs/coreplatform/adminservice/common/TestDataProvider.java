package com.mdtlabs.coreplatform.adminservice.common;

import java.util.Date;
import java.util.List;
import java.util.Set;

import com.mdtlabs.coreplatform.adminservice.util.TestConstants;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.DesignationListResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Designation;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.District;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Role;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.User;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;

public class TestDataProvider {

    public static Country getCountry() {
        Country country = new Country();
        country.setId(1L);
        country.setName("Sierra Leone");
        return country;
    }

    public static List<Country> getCountries() {
        return List.of(getCountry());
    }

    public static District getDistrict() {
        District district = new District();
        district.setId(1L);
        district.setName("northern region");
        district.setCode("1");
        return district;
    }

    public static Chiefdom getChiefdom() {
        Chiefdom chiefdom = new Chiefdom();
        chiefdom.setId(1L);
        chiefdom.setName("bombali");
        chiefdom.setCode("1");
        return chiefdom;
    }

    public static HealthFacility getHealthFacility() {
        HealthFacility healthFacility = new HealthFacility();
        healthFacility.setId(1L);
        healthFacility.setName("afya kijijini");
        return healthFacility;
    }

    public static Village getVillage() {
        Village village = new Village();
        village.setId(1L);
        village.setName("bolgatanga Regional Hospital");
        return village;
    }


    public static User getUser() {
        User user = new User();
        user.setId(TestConstants.ONE);
        user.setFirstName(TestConstants.FIRST_NAME);
        user.setLastName(TestConstants.LAST_NAME);
        user.setPhoneNumber(TestConstants.PHONE_NUMBER);
        user.setUsername(TestConstants.USER_NAME);
        user.setForgetPasswordTime(new Date());
        user.setCountryCode(TestConstants.COUNTRY_CODE);
        user.setRoles(Set.of(getRole()));
        return user;
    }




    public static Role getRole() {
        Role role = new Role();
        role.setId(TestConstants.ONE);
        role.setName(Constants.ROLE_SUPER_ADMIN);
        return role;
    }


    public static Designation getDesignation() {
        Designation designation = new Designation();
        designation.setCountryId(TestConstants.ONE);
        designation.setName(Constants.ROLE_PHYSICIAN_PRESCRIBER);
        return designation;
    }

    public static DesignationListResponseDTO getDesignationListResponseDTO() {
        DesignationListResponseDTO designationListResponseDTO = new DesignationListResponseDTO();
        designationListResponseDTO.setCountryId(TestConstants.ONE);
        designationListResponseDTO.setName(Constants.ROLE_PHYSICIAN_PRESCRIBER);
        return designationListResponseDTO;
    }

    public static VillageDTO getVillageDTO() {
        VillageDTO villageDTO = new VillageDTO();
        villageDTO.setId(1L);
        villageDTO.setName("bolgatanga Regional Hospital");
        villageDTO.setCode("1234");
        return villageDTO;
    }
}
