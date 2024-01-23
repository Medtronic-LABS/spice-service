package com.mdtlabs.coreplatform.adminservice.common;

import java.util.List;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.District;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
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
}
