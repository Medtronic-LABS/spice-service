package com.mdtlabs.coreplatform.spiceservice.customizedmodules.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.model.entity.spice.CustomizedModule;
import com.mdtlabs.coreplatform.spiceservice.customizedmodules.repository.CustomizedModuleRepository;
import com.mdtlabs.coreplatform.spiceservice.customizedmodules.service.impl.CustomizedModulesServiceImpl;
import com.mdtlabs.coreplatform.spiceservice.util.TestDataProvider;

/**
 * <p>
 *     CustomizedModulesServiceTest class used to test all possible positive
 *     and negative cases for all methods and conditions used in CustomizedModulesService class.
 * </p>
 *
 * @author Jaganathan created on Mar 3, 2023
 */
@ExtendWith(MockitoExtension.class)
public class CustomizedModulesServiceImplTest {

    @InjectMocks
    private CustomizedModulesServiceImpl customizedModulesService;
    @Mock
    private CustomizedModuleRepository customizedModuleRepository;

    @Test
    @DisplayName("CreateCustomizedModules Test")
    void createCustomizedModules() {
        //given
        Long patientTrackId = 1l;
        String type = Constants.TYPE;
        Map<String, Object> module = Map.of(Constants.ID, 1l);
        List<Map<String, Object>> modules = List.of(module);
        List<CustomizedModule> customizedModules = List.of(TestDataProvider.getCustomizedModule());
        customizedModules.get(0).setModuleValue(module);
        //when
        when(customizedModuleRepository.saveAll(customizedModules)).thenReturn(customizedModules);
        //then
        customizedModulesService.createCustomizedModules(modules, type, patientTrackId);
        verify(customizedModuleRepository, atLeastOnce()).saveAll(customizedModules);

    }

}
