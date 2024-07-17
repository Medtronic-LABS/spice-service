package com.mdtlabs.coreplatform.adminservice.common;

import java.util.Date;
import java.util.List;
import java.util.Set;

import com.mdtlabs.coreplatform.adminservice.util.TestConstants;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.County;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Role;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SubCounty;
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

    public static County getCounty() {
        County county = new County();
        county.setId(1L);
        county.setName("northern region");
        county.setCode("1");
        return county;
    }

    public static SubCounty getSubCounty() {
        SubCounty subCounty = new SubCounty();
        subCounty.setId(1L);
        subCounty.setName("bombali");
        subCounty.setCode("1");
        return subCounty;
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
}
