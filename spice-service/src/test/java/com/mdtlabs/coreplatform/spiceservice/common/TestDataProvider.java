package com.mdtlabs.coreplatform.spiceservice.common;

import static org.mockito.Mockito.mockStatic;

import java.text.MessageFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.mockito.MockedStatic;
import org.modelmapper.ModelMapper;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserTenantsContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Organization;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Role;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Timezone;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.User;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HealthFacilityDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.StaticUserDataResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HealthFacilityDTO.ChiefdomDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.Menu;

public class TestDataProvider {
    public static ModelMapper modelMapper = new ModelMapper();
    private static MockedStatic<CommonUtil> commonUtil;
    private static MockedStatic<UserSelectedTenantContextHolder> userSelectedTenantContextHolder;
    private static MockedStatic<UserTenantsContextHolder> userTenantsContextHolder;
    private static MockedStatic<UserContextHolder> userContextHolder;
    private static MockedStatic<MessageFormat> messageFormat;

    public static void init() {
        commonUtil = mockStatic(CommonUtil.class);
        userSelectedTenantContextHolder = mockStatic(UserSelectedTenantContextHolder.class);
        userTenantsContextHolder = mockStatic(UserTenantsContextHolder.class);
        userContextHolder = mockStatic(UserContextHolder.class);
        messageFormat = mockStatic(MessageFormat.class);
    }

    public static void getStaticMock() {
        UserDTO userDTO = TestDataProvider.getUserDTO();
        userDTO.setId(TestConstants.ONE);
        userDTO.setIsSuperUser(Boolean.FALSE);
        userDTO.setTenantId(TestConstants.ONE);
        userDTO.setCountry(getCountry());
        commonUtil.when(CommonUtil::getAuthToken).thenReturn("BearerTest");
        userSelectedTenantContextHolder.when(UserSelectedTenantContextHolder::get).thenReturn(1L);
        userTenantsContextHolder.when(UserTenantsContextHolder::get).thenReturn(List.of(1L));
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userDTO);
    }

    public static Country getCountry() {
        Country country = new Country();
        country.setName("SL");
        country.setUnitMeasurement("+23");
        return country;
    }

    public static void getUserDtoMock(boolean isSuperUser) {
        UserDTO userDTO = TestDataProvider.getUserDTO();
        userDTO.setId(TestConstants.ONE);
        userDTO.setIsSuperUser(isSuperUser);
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userDTO);
    }

    public static void getMessageValidatorMock() {
        messageFormat.when(() -> MessageFormat.format("Invalid token.", TestConstants.ARGUMENT, TestConstants.MESSAGE)).thenReturn("message");
        messageFormat.when(() -> MessageFormat.format("Invalid token.", TestConstants.ARGUMENT)).thenReturn("message");
    }
    
    public static void cleanUp() {
        commonUtil.close();
        userSelectedTenantContextHolder.close();
        userTenantsContextHolder.close();
        userContextHolder.close();
        messageFormat.close();
    }

    public static UserDTO getUserDTO() {
        UserDTO userDTO = modelMapper.map(getUser(), UserDTO.class);
        return userDTO;
    }

    public static User getUser() {
        User user = new User();
        user.setId(TestConstants.ONE);
        user.setFirstName(TestConstants.FIRST_NAME);
        user.setLastName(TestConstants.LAST_NAME);
        user.setPhoneNumber(TestConstants.PHONE_NUMBER);
        user.setUsername(TestConstants.USER_NAME);
        user.setForgetPasswordTime(new Date());
        user.setTenantId(TestConstants.ONE);
        user.setCountryCode(TestConstants.COUNTRY_CODE);
        user.getRoles().add(getRole());
        user.setOrganizations(getSetOrganizations());
        user.getSuiteAccess().add("Admin");
        user.setTimezone(getTimezone());
        return user;
    }

    public static Role getRole() {
        Role role = new Role();
        role.setId(TestConstants.ONE);
        role.setName(Constants.ROLE_PROVIDER);
        role.setLevel(1000l);
        role.setSuiteAccessName("mobile");
        return role;
    }

    public static Set<Organization> getSetOrganizations() {
        Set<Organization> setOrganizations = new HashSet<>();
        setOrganizations.add(getOrganization());
        return setOrganizations;
    }

    public static Organization getOrganization() {
        Organization organization = new Organization();
        organization.setId(TestConstants.ONE);
        organization.setFormName(TestConstants.FORM_NAME);
        organization.setFormDataId(TestConstants.ONE);
        organization.setName(TestConstants.ORGANIZATION_NAME);
        organization.setFormDataId(TestConstants.ONE);
        organization.setActive(Boolean.TRUE);
        return organization;
    }

    public static Timezone getTimezone() {
        Timezone timeZone = new Timezone();
        timeZone.setAbbreviation(TestConstants.ABBREVIATION);
        timeZone.setDescription(TestConstants.DESCRIPTION);
        timeZone.setOffset(TestConstants.OFFSET);
        return timeZone;
    }

    public static StaticUserDataResponseDTO getStaticUserDataResponseDTO() {
        StaticUserDataResponseDTO response = new StaticUserDataResponseDTO();
        response.setDefaultHealthFacility(getHealthFacilityDTO());
        response.setNearestHealthFacilities(List.of(getHealthFacilityDTO()));
        response.setMenu(getMenu());
        response.setUserProfile(getUserResponseDTO());
        response.setVillages(List.of(getVillage()));
        // response.setClincalWorkflowIds(Set.of(1l));
        return response;
    }

    public static UserResponseDTO getUserResponseDTO() {
        UserResponseDTO userResponseDTO = new ModelMapper().map(getUserDTO(), UserResponseDTO.class);

        // userResponseDTO.setFirstName(null);
        // userResponseDTO.setLastName(null);
        // userResponseDTO.setGender(null);
        // userResponseDTO.setSuiteAccess(null);
        // userResponseDTO.setOrganizations(getSetOrganizations());
        
        // userResponseDTO.setRoles(Set.of(getRole()));
        return userResponseDTO;
    }

    public static VillageDTO getVillage() {
        VillageDTO village = new VillageDTO();

        village.setChiefdomId(1l);
        village.setCountryId(1l);
        village.setDistrictId(1l);
        village.setId(1l);
        village.setName("village1");
//        village.setVillagecode("012");
        return village;
    }

    public static HealthFacilityDTO getHealthFacilityDTO() {
        HealthFacilityDTO healthFacility = new HealthFacilityDTO();
        healthFacility.setName("ABC");
        healthFacility.setTenantId(TestConstants.ONE);
        ChiefdomDTO chiefdomDTO = new ChiefdomDTO();
        healthFacility.setChiefdom(chiefdomDTO);
        ClinicalWorkflow workflow = new ClinicalWorkflow();
        workflow.setWorkflowName("iccm");
        healthFacility.setClinicalWorkflows(List.of(workflow));
        return healthFacility;
    }

    public static Menu getMenu() {
        Menu menu = new Menu();
        menu.setId(null);
        menu.setMenus(List.of(Map.of("name", "HOUESHOLD", "order", 1)));
        return menu;
    }

}
