package com.mdtlabs.coreplatform.spiceservice.metadata.service.impl;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.mdtlabs.coreplatform.common.Constants;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.google.common.reflect.TypeToken;
import com.mdtlabs.coreplatform.common.model.dto.spice.CultureDTO;
import com.mdtlabs.coreplatform.common.model.entity.Culture;
import com.mdtlabs.coreplatform.common.model.entity.spice.CultureValues;
import com.mdtlabs.coreplatform.common.service.impl.GenericServiceImpl;
import com.mdtlabs.coreplatform.spiceservice.common.repository.CultureValuesRepository;
import com.mdtlabs.coreplatform.spiceservice.metadata.repository.CultureRepository;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.CultureService;

/**
 * <p>
 * This service class contain all the business logic for culture module and perform
 * all the user operation here.
 * </p>
 *
 * @author VigneshKumar created on Jun 30, 2022
 */
@Service
public class CultureServiceImpl extends GenericServiceImpl<Culture> implements CultureService {
    
    @Autowired
    private CultureRepository cultureRepository;
    
    @Autowired
    private CultureValuesRepository cultureValuesRepository;
    
    /**
     * {@inheritDoc}
     */
    public List<CultureDTO> getAllCultures(){
        List<Culture> cultures = cultureRepository.findByIsDeletedFalseAndIsActiveTrue();
        ModelMapper modelMapper = new ModelMapper();
        List<CultureDTO> cultureList = modelMapper.map(cultures.stream().toList(),  new TypeToken<List<CultureDTO>>() {
        }.getType()) ;
        Constants.CULTURE_LIST = cultureList;
        return Constants.CULTURE_LIST;
    }
    
    /**
     * {@inheritDoc}
     */
    public Culture getCultureByName(String name) {
        return cultureRepository.findByNameIgnoreCase(name);
    }
    
    /**
     * {@inheritDoc}
     */
    public void getCultureValues(){ 
        List<CultureValues> cultureValuesList = cultureValuesRepository.findAll();
        Map<Long, Map<String, Map<Long, String>>> cultureValuesMap = new HashMap<>();
        Map<Long, Map<String, Map<Long, Object>>> jsonCultureValuesMap = new HashMap<>();
        cultureValuesList.forEach(cultureValue -> {
            if (!Objects.isNull(cultureValue.getCultureValue())) {
                mapCultureValuesWithCultureId(cultureValue, cultureValuesMap);
            } else if (!Objects.isNull(cultureValue.getJsonCultureValue())) {
                mapJSONCultureValuesWithCultureId(cultureValue, jsonCultureValuesMap);
            }
        });
        Constants.CULTURE_VALUES_MAP = cultureValuesMap;
        Constants.JSON_CULTURE_VALUES_MAP = jsonCultureValuesMap; 
    }

    /**
     *  Map culture values with the respective culture ID.
     * @param cultureValue List of culture values.
     * @param cultureValuesMap Culture values mapped with the culture ID.
     */
    private void mapCultureValuesWithCultureId(CultureValues cultureValue, Map<Long, Map<String, Map<Long, String>>> cultureValuesMap) {
        Map<String, Map<Long, String>> cultureValues = new HashMap<>();
        if(cultureValuesMap.containsKey(cultureValue.getCultureId())) {
            cultureValues = cultureValuesMap.get(cultureValue.getCultureId());
        }
        if (cultureValues.containsKey(cultureValue.getFormName())) {
            cultureValues.get(cultureValue.getFormName()).put(cultureValue.getFormDataId(),
                    cultureValue.getCultureValue());
        } else {
            Map<Long, String> cultureMap = new HashMap<>();
            cultureMap.put(cultureValue.getFormDataId(), cultureValue.getCultureValue());
            cultureValues.put(cultureValue.getFormName(), cultureMap);
        }
        cultureValuesMap.put(cultureValue.getCultureId(), cultureValues);
    }

    /**
     *  Map JSON culture values with the respective culture ID.
     * @param cultureValue List of culture values.
     * @param jsonCultureValuesMap Culture JSON values mapped with the culture ID.
     */
    private void mapJSONCultureValuesWithCultureId(CultureValues cultureValue, Map<Long, Map<String, Map<Long, Object>>> jsonCultureValuesMap) {
        Map<String, Map<Long, Object>> cultureValues = new HashMap<>();
        if(jsonCultureValuesMap.containsKey(cultureValue.getCultureId())) {
            cultureValues = jsonCultureValuesMap.get(cultureValue.getCultureId());
        }
        if (cultureValues.containsKey(cultureValue.getFormName())) {
            cultureValues.get(cultureValue.getFormName()).put(cultureValue.getFormDataId(),
                    cultureValue.getJsonCultureValue());
        } else {
            Map<Long, Object> cultureMap = new HashMap<>();
            cultureMap.put(cultureValue.getFormDataId(), cultureValue.getJsonCultureValue());
            cultureValues.put(cultureValue.getFormName(), cultureMap);
        }
        jsonCultureValuesMap.put(cultureValue.getCultureId(), cultureValues);
    }

}
