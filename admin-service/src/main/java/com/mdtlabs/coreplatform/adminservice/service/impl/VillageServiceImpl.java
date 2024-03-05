package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.apache.commons.lang3.StringUtils;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.mdtlabs.coreplatform.adminservice.AdminConstants;
import com.mdtlabs.coreplatform.adminservice.repository.ChiefdomRepository;
import com.mdtlabs.coreplatform.adminservice.repository.CountryRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DistrictRepository;
import com.mdtlabs.coreplatform.adminservice.repository.HealthFacilityRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.adminservice.service.VillageService;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.ErrorConstants;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.District;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Organization;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;
import com.mdtlabs.coreplatform.commonservice.common.repository.OrganizationRepository;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;

/**
 * <p>
 * The VillageServiceImpl class is a service implementation that handles the uploading and downloading of a file.
 * </p>
 *
 * @author Divya S
 */
@Service
public class VillageServiceImpl implements VillageService {

    @Autowired
    private CountryRepository countryRepository;

    @Autowired
    private ChiefdomRepository chiefdomRepository;

    @Autowired
    private DistrictRepository districtRepository;

    @Autowired
    private HealthFacilityRepository healthFacilityRepository;

    @Autowired
    private VillageRepository villageRepository;

    @Autowired
    private OrganizationRepository organizationRepository;

    @Autowired
    private RedisTemplate<String, Map<Long, List<Long>>> redisTemplate;


    /**
     * Sets a region details.
     * 
     * @param country
     * @param countryDistrict
     * @param districtChiefdom
     * @param chiefdomVillage
     */
    private void setMetaData(Map<String, Long> country, 
                Map<String, Map<String, Long>> countryDistrict,
                Map<String, Map<String, Long>> districtChiefdom, 
                Map<String, Map<String, Long>> chiefdomVillage) {
        
        List<Map<String, Object>> regionDetails = villageRepository.getRegionDetails();
        if (!regionDetails.isEmpty()) {
            regionDetails.forEach(details -> { 
                if (!countryDistrict.containsKey(details.get(AdminConstants.KEY_COUNTRY_NAME))) {
                    countryDistrict.put(String.valueOf(details.get(AdminConstants.KEY_COUNTRY_NAME)), new HashMap<>());

                } 
                if (!districtChiefdom.containsKey(details.get(AdminConstants.KEY_DISTRICT_NAME))) {
                    districtChiefdom.put(String.valueOf(details.get(AdminConstants.KEY_DISTRICT_NAME)), new HashMap<>());
                } 
                if (!chiefdomVillage.containsKey(details.get(AdminConstants.KEY_CHIEFDOM_NAME))) {
                    chiefdomVillage.put(String.valueOf(details.get(AdminConstants.KEY_CHIEFDOM_NAME)), new HashMap<>());
                } 
                countryDistrict.get(details.get(AdminConstants.KEY_COUNTRY_NAME))
                    .put(String.valueOf(details.get(AdminConstants.KEY_DISTRICT_NAME)), Long.valueOf(details.get(AdminConstants.KEY_DISTRICT_ID).toString()));
                districtChiefdom.get(details.get(AdminConstants.KEY_DISTRICT_NAME))
                    .put(String.valueOf(details.get(AdminConstants.KEY_CHIEFDOM_NAME)), Long.valueOf(details.get(AdminConstants.KEY_CHIEFDOM_ID).toString()));
                chiefdomVillage.get(details.get(AdminConstants.KEY_CHIEFDOM_NAME))
                    .put(String.valueOf(details.get(AdminConstants.KEY_VILLAGE_NAME)), Long.valueOf(details.get(AdminConstants.KEY_VILLAGE_ID).toString()));

                country.put(String.valueOf(details.get(AdminConstants.KEY_COUNTRY_NAME)), Long.valueOf(details.get(AdminConstants.KEY_COUNTRY_ID).toString()));

                countryDistrict.get(details.get(AdminConstants.KEY_COUNTRY_NAME))
                    .put(AdminConstants.KEY_PARENT_TENANT_ID, Long.valueOf(details.get(AdminConstants.KEY_COUNTRY_TENANT_ID).toString()));
                districtChiefdom.get(details.get(AdminConstants.KEY_DISTRICT_NAME))
                    .put(AdminConstants.KEY_PARENT_TENANT_ID, Long.valueOf(details.get(AdminConstants.KEY_DISTRICT_TENANT_ID).toString()));
                chiefdomVillage.get(details.get(AdminConstants.KEY_CHIEFDOM_NAME))
                    .put(AdminConstants.KEY_PARENT_TENANT_ID, Long.valueOf(details.get(AdminConstants.KEY_CHIEFDOM_TENANT_ID).toString()));

                country.put(AdminConstants.KEY_PARENT_TENANT_ID, Long.valueOf(details.get(AdminConstants.KEY_COUNTRY_TENANT_ID).toString()));

            });
        }
    }

    /**
     * {@inheritDoc}
     */
    public void uploadFile(MultipartFile file) {
        try {
            XSSFWorkbook book = new XSSFWorkbook(file.getInputStream());
            XSSFSheet sheet = book.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();
            Map<String, Long> country = new HashMap<>();
            Map<String, Map<String, Long>> countryDistrict = new HashMap<>();
            Map<String, Map<String, Long>> districtChiefdom = new HashMap<>();
            Map<String, Map<String, Long>> chiefdomVillage = new HashMap<>();
            setMetaData(country, countryDistrict, districtChiefdom, chiefdomVillage);

            for (Row row : sheet) {
                Map<String, String> rowMap = new HashMap<>();
                try {
                    if (row.getRowNum() > 0 && row.getLastCellNum() != -1) {
                        for (Cell cell : row) {
                            String cellValue = formatter.formatCellValue(cell);
                            rowMap.put(getHeader(cell, formatter), cellValue);
                        }
                        Long countryId = null;
                        Long districtId = null;
                        Long chiefdomId = null;
                        Long villageId = null;

                        String countryName = rowMap.get(AdminConstants.COUNTRY);
                        String districtName = rowMap.get(AdminConstants.DISTRICT);
                        String chiefdomName = rowMap.get(AdminConstants.CHIEFDOM);
                        String villageName = rowMap.get(AdminConstants.VILLAGE);
                        
                        if (rowMap.containsValue(StringUtils.EMPTY)) {
                            throw new DataNotFoundException(10001);
                        }
                        
                        if (country.containsKey(countryName)) {
                            countryId = country.get(countryName);
                        } else {
                            throw new DataNotFoundException(10001);
                        }
                        Organization organization = null;
                        Map<String, Long> districts = countryDistrict.get(countryName);
                        if (districts.containsKey(districtName)) {
                            districtId = districts.get(districtName);
                        } else {
                            organization = createTenant("district", districts.get(AdminConstants.KEY_PARENT_TENANT_ID) , districtName);
                            districtId = districtRepository.save(new District(districtName, rowMap.get(AdminConstants.DISTRICT_CODE), countryId, organization.getId())).getId();
                            updateOrganization(organization, districtId);
                            updateMap(districts, districtName, districtId);
                            createMap(districtChiefdom, districtName, organization.getId());
                        }

                        Map<String, Long> chiefdoms = districtChiefdom.get(districtName);
                        if (chiefdoms.containsKey(chiefdomName)) {
                            chiefdomId = chiefdoms.get(chiefdomName);
                        } else {
                            organization = createTenant("chiefdom", districts.get(AdminConstants.KEY_PARENT_TENANT_ID) , chiefdomName);
                            chiefdomId = chiefdomRepository.save(new Chiefdom(chiefdomName, rowMap.get(AdminConstants.CHIEFDOM_CODE), countryId, districtId, organization.getId())).getId();
                            updateOrganization(organization, chiefdomId);
                            updateMap(chiefdoms, chiefdomName, chiefdomId);
                            createMap(chiefdomVillage, chiefdomName, organization.getId()); 
                        }
                        
                        Map<String, Long> villages = chiefdomVillage.get(chiefdomName);
                        if (villages.containsKey(villageName)) {
                            villageId = villages.get(villageName);
                        } else {
                            villageId = villageRepository.save(new Village(villageName, rowMap.get(AdminConstants.VILLAGE_CODE), rowMap.get(AdminConstants.VILLAGE_TYPE), 
                                    countryId, districtId, chiefdomId)).getId();
                            updateMap(villages, villageName, villageId);
                        }
                        rowMap.clear();
                    }
                } catch (DataNotFoundException | DataNotAcceptableException exception) {
                    Logger.logError(StringUtil.constructString(ErrorConstants.INVALID_DATA));
                }
            }
            redisTemplate.delete(Constants.ORGANIZATION_REDIS_KEY);
        } catch (IOException ioException) {
            Logger.logError(StringUtil.constructString(ErrorConstants.INVALID_FILE));
            throw new DataNotFoundException(10004);
        }
    }

    /**
     * Creates a organization.
     * 
     * @param formName
     * @param parantTenantId
     * @param name
     * @return Organization
     */
    private Organization createTenant(String formName, Long parantTenantId, String name) {
        Organization organization = new Organization(formName, name, parantTenantId);
        organization = organizationRepository.save(organization);
        return organization;
    }

    /**
     * Updates organization formdata id.
     * 
     * @param organization
     * @param formDataId
     * @return Organization
     */
    private Organization updateOrganization(Organization organization, Long formDataId) {
        organization.setFormDataId(formDataId);
        return organizationRepository.save(organization);
    }

    /**
     * Updates data map.
     * 
     * @param dataMap
     * @param name
     * @param id
     */
    private void updateMap(Map<String, Long> dataMap, String name, Long id) {
        dataMap.put(name, id);
    }

    /**
     * Creates a map.
     * 
     * @param dataMap
     * @param name
     * @param tenantId
     */
    private void createMap(Map<String, Map<String, Long>> dataMap, String name, Long tenantId) {
        dataMap.put(name, new HashMap<>());
        updateMap(dataMap.get(name), AdminConstants.KEY_PARENT_TENANT_ID, tenantId);
    }


    /**
     * <p>
     * The function saves a village by retrieving existing district, chiefdom, and health facility
     * information, setting the village's name, code, and health facility, and then saving the village
     * to the repository.
     * </p>
     *
     * @param rowMap          A map containing the values from a row in a data file. The keys in the map
     *                        represent the column names and the values represent the corresponding values in the row.
     * @param meta            The "meta" parameter is a map that contains metadata information. It is used to
     *                        retrieve existing data and update it if necessary.
     * @param metaGroup       A map that contains metadata information grouped by different categories.
     * @param newVillage      The newVillage parameter is an instance of the Village class, which represents
     *                        a village entity in the system. It contains information about the village such as its name,
     *                        code, and associated health facility.
     * @param existingCountry The existingCountry parameter is an object of type Country, which
     *                        represents the country in which the village is located.
     */
    private void saveVillage(Map<String, String> rowMap, Map<String, Object> meta, Map<String, Map<Long, Object>> metaGroup, Village newVillage, Country existingCountry) throws IOException {
        District existingDistrict;
        Chiefdom existingChiefDom;
        HealthFacility existingHealthFacility = null;
        String districtName = rowMap.get(AdminConstants.DISTRICT);
        String districtCode = rowMap.get(AdminConstants.DISTRICT_CODE);
        String chiefDomName = rowMap.get(AdminConstants.CHIEFDOM);
        String chiefDomCode = rowMap.get(AdminConstants.CHIEFDOM_CODE);
        String healthFacilityName = rowMap.get(AdminConstants.HEALTH_FACILITY);
        String healthFacilityCode = rowMap.get(AdminConstants.HEALTH_FACILITY_CODE);
        String villageName = rowMap.get(AdminConstants.VILLAGE);
        String villageCode = rowMap.get(AdminConstants.VILLAGE_CODE);

        /**
         * <p>
         * The function updates a meta object by adding a new key-value pair if the key does not already
         * exist.
         * </p>
         *
         * @param object The "object" parameter is a generic object that is expected to be a Map<String,
         * Object>.
         * @param name The name parameter is a String that represents the name of a key in the meta map.
         * @param id The "id" parameter is a Long value representing the identifier of the object being
         * updated.
         * @param value The "value" parameter is an object that represents the value to be updated or added
         * to the "meta" map.
         * @param metaGroup A map that stores metadata values for different objects. The keys are of type
         * Long and represent the object IDs, and the values are of type Object and represent the metadata
         * values associated with the corresponding object ID.
         */
        Map<?, ?> castedMeta = (Map<?, ?>) meta.get(existingCountry.getName().toLowerCase());
        existingDistrict = getExistingDistrict(metaGroup, newVillage, existingCountry, castedMeta, districtName, districtCode);
        Map<?, ?> districtMap = (Map<?, ?>) castedMeta.get(existingDistrict.getName().toLowerCase());
        existingChiefDom = getExistingChiefDom(metaGroup, newVillage, existingCountry, existingDistrict, castedMeta, chiefDomName, chiefDomCode);
        newVillage.setName(villageName);
        newVillage.setCode(villageCode);
        Village addedVillage = villageRepository.save(newVillage);
        update(districtMap.get(existingChiefDom.getName().toLowerCase()),
                addedVillage.getName() + AdminConstants.VILLAGE_REFERENCE, addedVillage.getId(), addedVillage, metaGroup.get(AdminConstants.VILLAGES));
    }

    /**
     * <p>
     * The function updates a meta object by adding a new key-value pair if the key does not already
     * exist.
     * </p>
     *
     * @param object    The "object" parameter is a generic object that represents a map of metadata.
     * @param name      The name parameter is a String that represents the name of a key in the meta map.
     * @param id        The id parameter is of type Long and represents an identifier for the object being
     *                  updated.
     * @param value     The "value" parameter is an object that represents the value to be updated or added
     *                  to the "meta" map.
     * @param metaGroup A map that stores metadata for different objects. The keys are of type Long and
     *                  represent the object's ID, and the values are of type Object and represent the metadata
     *                  associated with the object.
     */
    public void update(Object object, String name, Long id, Object value, Map<Long, Object> metaGroup) {
        Map<String, Object> meta = (Map<String, Object>) object;
        if (!meta.containsKey(name.toLowerCase())) {
            Map<String, Object> data = new HashMap<>();
            meta.put(name.toLowerCase(), Map.of("id", id, "val", 1));
        }
    }

    /**
     * <p>
     * The function retrieves data from a dataGroup based on a given object and name.
     * </p>
     *
     * @param object    The "object" parameter is expected to be a Map object containing metadata
     *                  information.
     * @param name      The "name" parameter is a string that represents the key to look for in the "meta"
     *                  map. It is converted to lowercase before checking if it exists in the map.
     * @param dataGroup The dataGroup parameter is a Map with Long keys and Object values. It is used
     *                  to store data objects, where the Long key represents the ID of the data object and the Object
     *                  value represents the data object itself.
     * @return The method is returning an Object.
     */
    private Object getData(Object object, String name, Map<Long, Object> dataGroup) {
        Map<?, ?> meta = (Map<?, ?>) object;
        name = name.toLowerCase();
        if (meta.containsKey(name)) {
            Map<?, ?> metaMap = (Map<?, ?>) meta.get(name);
            return dataGroup.get(metaMap.get(AdminConstants.ID_REFERENCE));
        }
        return null;
    }

    /**
     * <p>
     * The function creates a map with string keys and nested maps as values.
     * </p>
     *
     * @return The method is returning a Map<String, Map<Long, Object>> object.
     */
    private Map<String, Map<Long, Object>> createMetaGroup() {
        Map<String, Map<Long, Object>> metaGroup = new HashMap<>();
        metaGroup.put(AdminConstants.COUNTRIES, new HashMap<>());
        metaGroup.put(AdminConstants.DISTRICTS, new HashMap<>());
        metaGroup.put(AdminConstants.CHIEFDOMS, new HashMap<>());
        metaGroup.put(AdminConstants.HEALTH_FACILITIES, new HashMap<>());
        metaGroup.put(AdminConstants.VILLAGES, new HashMap<>());
        return metaGroup;
    }

    /**
     * <p>
     * The function "addRegions" retrieves a list of active and non-deleted countries from a repository
     * and updates a metadata map and metadata group map with the country information.
     * </p>
     *
     * @param meta      A map containing metadata information.
     * @param metaGroup The `metaGroup` parameter is a `Map` that contains information about different
     *                  groups of metadata. It is a nested `Map` where the outer `Map` has `String` keys representing the
     *                  group names, and the corresponding values are inner `Map` objects.
     */
    private void addRegions(Map<String, Object> meta, Map<String, Map<Long, Object>> metaGroup) {
        List<Country> regions = countryRepository.findByIsDeletedFalseAndIsActiveTrue();
        regions.forEach(region ->
                update(meta, region.getName(), region.getId(), region, metaGroup.get(AdminConstants.COUNTRIES))
        );
    }


    /**
     * <p>
     * The function "getHeader" returns the lowercase formatted value of the cell in the first row and
     * same column as the given cell.
     * </p>
     *
     * @param cell      The "cell" parameter is the cell for which we want to retrieve the header.
     * @param formatter The formatter is an instance of the DataFormatter class, which is used to format
     *                  the cell values as strings. It provides methods to format the cell values based on their data
     *                  type and formatting applied to them. In this case, the formatCellValue() method is used to get
     *                  the formatted value of the cell
     * @return The method is returning a string value.
     */
    private String getHeader(Cell cell, DataFormatter formatter) {
        return
                formatter.formatCellValue(cell.getSheet().getRow(0).getCell(cell.getColumnIndex())).toLowerCase();
    }

    /**
     * <p>
     * The function retrieves an existing health facility based on the provided parameters.
     * </p>
     *
     * @param metaGroup              A map containing metadata groups. Each metadata group is represented by a key
     *                               (String) and a value (Map<Long, Object>).
     * @param newVillage             The newVillage parameter is an object representing the new village that needs
     *                               to be checked for an existing health facility.
     * @param existingChiefDom       The existingChiefDom parameter represents an existing Chiefdom object.
     * @param districtMap            districtMap is a map that contains information about districts. It is used to
     *                               retrieve data related to a specific district.
     * @param villageName            The village name that we are checking for existence in the system.
     * @param existingHealthFacility The existing health facility object that needs to be retrieved or
     *                               updated.
     * @return The method is returning an instance of the HealthFacility class.
     */
    private HealthFacility getExistingHealthFacility(Map<String, Map<Long, Object>> metaGroup, Village newVillage, Chiefdom existingChiefDom, Map<?, ?> districtMap, String villageName, HealthFacility existingHealthFacility) {
        Village existingVillage;
        existingVillage = Objects.nonNull(existingChiefDom.getId()) ? (Village) getData(districtMap.get(existingChiefDom.getName().toLowerCase()), villageName + AdminConstants.VILLAGE_REFERENCE, metaGroup.get(AdminConstants.VILLAGES)) : null;
        if (!Objects.isNull(existingVillage)) {
            newVillage.setId(existingVillage.getId());
            // existingHealthFacility = villageRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(existingVillage.getId()).getHealthFacility();
        }
        return existingHealthFacility;
    }

    /**
     * <p>
     * The function sets the health facility for a new village, creating a new health facility if it
     * doesn't already exist.
     * </p>
     *
     * @param metaGroup          A map containing meta data groups.
     * @param newVillage         The newVillage parameter is an object representing a new village.
     * @param existingCountry    The existingCountry parameter is an object representing the country to
     *                           which the health facility belongs.
     * @param healthFacilityName The name of the health facility to be set.
     * @param existingChiefDom   The existingChiefDom parameter represents an object of the Chiefdom
     *                           class, which contains information about an existing chiefdom.
     * @param districtMap        districtMap is a map that contains information about districts. The keys in
     *                           the map are the names of the districts (in lowercase) and the values are objects representing
     *                           the districts.
     * @param healthFacilityCode The `healthFacilityCode` parameter is a String that represents the
     *                           code of the health facility.
     * @param existingDistrict   The existingDistrict parameter is an object representing an existing
     *                           district in a country.
     */
    private void setHealthFacility(Map<String, Map<Long, Object>> metaGroup, Village newVillage, Country existingCountry, String healthFacilityName, Chiefdom existingChiefDom, Map<?, ?> districtMap, String healthFacilityCode, District existingDistrict) {
        HealthFacility existingHealthFacility;
        if (!Objects.isNull(healthFacilityName)) {
            existingHealthFacility = Objects.nonNull(existingChiefDom.getId()) ? (HealthFacility) getData(districtMap.get(existingChiefDom.getName().toLowerCase()), healthFacilityName, metaGroup.get(AdminConstants.HEALTH_FACILITIES)) : null;
            if (Objects.isNull(existingHealthFacility)) {
                HealthFacility newHeathFacility = new HealthFacility(healthFacilityName, healthFacilityCode, existingCountry, existingDistrict, existingChiefDom);
                existingHealthFacility = healthFacilityRepository.save(newHeathFacility);
            }
            // newVillage.setHealthFacility(existingHealthFacility);
            update(districtMap.get(existingChiefDom.getName().toLowerCase()),
                    existingHealthFacility.getName(), existingHealthFacility.getId(), existingHealthFacility, metaGroup.get(AdminConstants.HEALTH_FACILITIES));
        }
    }

    /**
     * <p>
     * The function retrieves an existing Chiefdom object based on certain conditions, and if it
     * doesn't exist, it creates a new Chiefdom object and saves it to the repository.
     * </p>
     *
     * @param metaGroup        A map containing meta data groups. The keys are strings representing the group
     *                         names, and the values are maps containing the actual meta data. The keys of the inner maps are
     *                         long values representing the IDs of the meta data objects, and the values are the meta data
     *                         objects themselves.
     * @param newVillage       The newVillage parameter is an object representing a new village that needs to
     *                         be assigned to an existing Chiefdom.
     * @param existingCountry  The existingCountry parameter is an object representing an existing
     *                         country.
     * @param existingDistrict The existingDistrict parameter is an object representing an existing
     *                         district in a country.
     * @param castedMeta       The `castedMeta` parameter is a map with an unknown key and value type.
     * @param chiefDomName     The chiefdom name is a String parameter that represents the name of the
     *                         chiefdom.
     * @param chiefDomCode     The parameter `chiefDomCode` is a String that represents the code of the
     *                         chiefdom.
     * @return The method is returning an object of type Chiefdom.
     */
    private Chiefdom getExistingChiefDom(Map<String, Map<Long, Object>> metaGroup, Village newVillage, Country existingCountry, District existingDistrict, Map<?, ?> castedMeta, String chiefDomName, String chiefDomCode) {
        Chiefdom existingChiefDom;
        existingChiefDom = Objects.nonNull(existingDistrict.getId()) ? (Chiefdom) getData(castedMeta.get(existingDistrict.getName().toLowerCase()), chiefDomName, metaGroup.get(AdminConstants.CHIEFDOMS)) : null;
        if (Objects.isNull(existingChiefDom)) {
            Organization organization = organizationRepository.save(new Organization("chiefdom", chiefDomName, existingDistrict.getTenantId()));
            Chiefdom newChiefdom = new Chiefdom(chiefDomName, chiefDomCode, existingCountry.getId(), existingDistrict.getId(), organization.getId());
            existingChiefDom = chiefdomRepository.save(newChiefdom);
            organization.setFormDataId(existingChiefDom.getId());
            organizationRepository.save(organization);
        }
        newVillage.setChiefdomId(existingChiefDom.getId());
        update(castedMeta.get(existingDistrict.getName().toLowerCase()),
                existingChiefDom.getName(), existingChiefDom.getId(), existingChiefDom, metaGroup.get(AdminConstants.CHIEFDOMS));
        return existingChiefDom;
    }

    /**
     * <p>
     * The function retrieves an existing district from a map based on certain conditions, and if it
     * doesn't exist, it creates a new district and saves it to a repository.
     * </p>
     *
     * @param metaGroup       A map containing meta data groups. The keys are strings representing the group
     *                        names, and the values are maps containing the actual meta data. The keys of the inner maps are long
     *                        values representing the IDs of the meta data objects, and the values are the meta data objects
     *                        themselves.
     * @param newVillage      The newVillage parameter is an object representing a new village that needs to be
     *                        assigned to an existing district.
     * @param existingCountry The existingCountry parameter is an object of type Country.
     * @param castedMeta      The `castedMeta` parameter is a map with unspecified key and value types.
     * @param districtName    The name of the district to be checked or created.
     * @param districtCode    The district code is a unique identifier for a district within a country. It is
     *                        used to distinguish one district from another.
     * @return The method is returning an instance of the District class.
     */
    private District getExistingDistrict(Map<String, Map<Long, Object>> metaGroup, Village newVillage, Country existingCountry, Map<?, ?> castedMeta, String districtName, String districtCode) {
        District existingDistrict;
        existingDistrict = Objects.nonNull(existingCountry.getId())
                ? (District) getData(castedMeta, districtName, metaGroup.get(AdminConstants.DISTRICTS)) : null;

        if (Objects.isNull(existingDistrict)) {

            Organization organization = organizationRepository.save(new Organization("district", districtName, existingCountry.getTenantId()));
            District newDistrict = new District(districtName, districtCode, existingCountry.getId(), organization.getId());
            existingDistrict = districtRepository.save(newDistrict);
            organization.setFormDataId(existingDistrict.getId());
            organizationRepository.save(organization);
        }
        newVillage.setDistrictId(existingDistrict.getId());
        update(castedMeta,
                existingDistrict.getName(), existingDistrict.getId(), existingDistrict, metaGroup.get(AdminConstants.DISTRICTS));
        return existingDistrict;
    }

    /**
     * {@inheritDoc}
     */
    public byte[] downloadFile(Long countryId) {
        List<Map<String, Object>> regionDetails = villageRepository.getRegionDetails(countryId);

        try (Workbook workbook = new XSSFWorkbook();
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(AdminConstants.WORKSHEET);

            // Create header row
            Row headerRow = sheet.createRow(0);
            headerRow.createCell(0).setCellValue(AdminConstants.COUNTRY);
            headerRow.createCell(1).setCellValue(AdminConstants.COUNTRY_CODE);
            headerRow.createCell(2).setCellValue(AdminConstants.DISTRICT);
            headerRow.createCell(3).setCellValue(AdminConstants.DISTRICT_CODE);
            headerRow.createCell(4).setCellValue(AdminConstants.CHIEFDOM);
            headerRow.createCell(5).setCellValue(AdminConstants.CHIEFDOM_CODE);
            headerRow.createCell(6).setCellValue(AdminConstants.VILLAGE);
            headerRow.createCell(7).setCellValue(AdminConstants.VILLAGE_CODE);
            headerRow.createCell(8).setCellValue(AdminConstants.VILLAGE_TYPE);
            
            // Populate data rows
            int rowNum = 1;

            for (Map<String, Object> details : regionDetails) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(String.valueOf(details.get(AdminConstants.KEY_COUNTRY_NAME)));
                row.createCell(1).setCellValue(String.valueOf(details.get(AdminConstants.KEY_COUNTRY_CODE)));
                row.createCell(2).setCellValue(String.valueOf(details.get(AdminConstants.KEY_DISTRICT_NAME)));
                row.createCell(3).setCellValue(String.valueOf(details.get(AdminConstants.KEY_DISTRICT_CODE)));
                row.createCell(4).setCellValue(String.valueOf(details.get(AdminConstants.KEY_CHIEFDOM_NAME)));
                row.createCell(5).setCellValue(String.valueOf(details.get(AdminConstants.CHIEFDOM_CODE)));
                row.createCell(6).setCellValue(String.valueOf(details.get(AdminConstants.KEY_VILLAGE_NAME)));
                row.createCell(7).setCellValue(String.valueOf(details.get(AdminConstants.KEY_VILLAGE_CODE)));
                row.createCell(8).setCellValue(String.valueOf(details.get(AdminConstants.KEY_VILLAGE_TYPE)));
            }

            workbook.write(byteArrayOutputStream);
            Logger.logInfo("Excel file generated successfully.");
            return byteArrayOutputStream.toByteArray();

        } catch (IOException e) {
            throw new SpiceValidation(10004);
        }
    }
}
