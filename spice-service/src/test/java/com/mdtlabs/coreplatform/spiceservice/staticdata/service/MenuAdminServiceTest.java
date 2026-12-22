package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Role;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.CultureDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Culture;
import com.mdtlabs.coreplatform.spiceservice.common.ConfigVersionService;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MenuItemUpdateDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MenuUpdateDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.Menu;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.CultureRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.MenuRepository;

/** UHIS-3210: menu write rules, the save-then-bump order, and reading a saved menu back in two cultures. */
class MenuAdminServiceTest {

    private final MenuRepository menus = mock(MenuRepository.class);
    private final CultureRepository cultures = mock(CultureRepository.class);
    private final ConfigVersionService version = mock(ConfigVersionService.class);
    private final MenuAdminService service = new MenuAdminService(menus, cultures, version);

    @BeforeEach
    void setUp() {
        UserContextDTO user = new UserContextDTO();
        user.setId(1L); // BaseEntity stamps createdBy from the context
        user.setIsSuperUser(true);
        UserContextHolder.setUserDto(user);
        Culture en = new Culture();
        en.setCode("en");
        Culture bn = new Culture();
        bn.setCode("bn");
        when(cultures.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(List.of(en, bn));
        when(menus.existsByRoleNameAndIsDeletedFalse("CHW")).thenReturn(true);
        when(menus.save(any(Menu.class))).thenAnswer(call -> call.getArgument(0));
    }

    @AfterEach
    void clear() {
        UserContextHolder.clear();
    }

    private static MenuItemUpdateDTO item(String name, String bn, String en) {
        MenuItemUpdateDTO item = new MenuItemUpdateDTO();
        item.setName(name);
        item.setDisplayValue(bn);
        item.setLabels(en == null ? null : Map.of("en", en, "bn", bn));
        return item;
    }

    private static MenuUpdateDTO request(MenuItemUpdateDTO... items) {
        MenuUpdateDTO request = new MenuUpdateDTO();
        request.setRoleName("CHW");
        request.setCountryId(1L);
        request.setAppType("COMMUNITY");
        request.setItems(List.of(items));
        return request;
    }

    private Menu saved() {
        ArgumentCaptor<Menu> captor = ArgumentCaptor.forClass(Menu.class);
        verify(menus).save(captor.capture());
        return captor.getValue();
    }

    private static void asCulture(String code) {
        CultureDTO culture = new CultureDTO();
        culture.setCode(code);
        UserContextHolder.getUserDto().setCulture(culture);
    }

    @Test
    void savedMenuReadsBackInTwoCulturesAndKeepsOrder() {
        service.upsert(request(item("DASHBOARD", "ড্যাশবোর্ড", "Dashboard"), item("HOUSEHOLDS", "খানা", "Households")));
        Menu menu = saved();

        asCulture("en");
        assertEquals(List.of("Dashboard", "Households"), menu.getMenus().stream().map(m -> m.get("displayValue")).toList());
        asCulture("bn");
        assertEquals(List.of("ড্যাশবোর্ড", "খানা"), menu.getMenus().stream().map(m -> m.get("displayValue")).toList());
        // the column itself holds the default language and the position is the order
        assertEquals(List.of(1, 2), menu.menusIgnoringCulture().stream().map(m -> m.get("order")).toList());
        assertEquals("ড্যাশবোর্ড", menu.menusIgnoringCulture().getFirst().get("displayValue"));
    }

    @Test
    void cultureWithoutALabelFallsBackToTheDefaultLabel() {
        MenuItemUpdateDTO withEnglish = item("DASHBOARD", "ড্যাশবোর্ড", "Dashboard");
        MenuItemUpdateDTO bnOnly = new MenuItemUpdateDTO();
        bnOnly.setName("HOUSEHOLDS");
        bnOnly.setDisplayValue("খানা");
        service.upsert(request(withEnglish, bnOnly));
        asCulture("en");
        assertEquals(List.of("Dashboard", "খানা"), saved().getMenus().stream().map(m -> m.get("displayValue")).toList());
    }

    @Test
    void savesBeforeBumpingSoAReloadingPodNeverReadsTheOldRow() {
        service.upsert(request(item("DASHBOARD", "ড্যাশবোর্ড", null)));
        InOrder order = inOrder(menus, version);
        order.verify(menus).save(any(Menu.class));
        order.verify(version).bump();
    }

    @Test
    void updatesTheExistingRowInPlace() {
        Menu row = new Menu();
        row.setRoleName("CHW");
        when(menus.findForUpsert("CHW", 1L, "COMMUNITY")).thenReturn(row);
        service.upsert(request(item("DASHBOARD", "ড্যাশবোর্ড", null)));
        assertEquals(row, saved());
    }

    @Test
    void newCountryRowCarriesTheMetadataOfTheRoleRow() {
        Menu nullCountry = new Menu();
        nullCountry.setMeta(List.of("Symptoms"));
        nullCountry.setMetaForms(List.of("Forms"));
        when(menus.findByRoleNameInAndIsActiveTrueAndIsDeletedFalse(List.of("CHW"))).thenReturn(List.of(nullCountry));
        service.upsert(request(item("DASHBOARD", "ড্যাশবোর্ড", null)));
        Menu menu = saved();
        assertEquals(List.of("Symptoms"), menu.getMeta());
        assertEquals(List.of("Forms"), menu.getMetaForms());
        assertEquals(1L, menu.getCountryId());
        assertEquals(List.of("COMMUNITY"), menu.getAppTypes());
    }

    @Test
    void rejectsBadRequestsWithoutWritingOrBumping() {
        var requestInput = request(item("NOT_A_TAB", "x", null));
        assertThrows(BadRequestException.class, () -> service.upsert(requestInput));
        var requestInput2 = request(item("DASHBOARD", "x", null), item("DASHBOARD", "y", null));
        assertThrows(BadRequestException.class, () -> service.upsert(requestInput2));
        MenuUpdateDTO badAppType = request(item("DASHBOARD", "x", null));
        badAppType.setAppType("WEB");
        assertThrows(BadRequestException.class, () -> service.upsert(badAppType));
        MenuUpdateDTO badRole = request(item("DASHBOARD", "x", null));
        badRole.setRoleName("TYPO");
        assertThrows(BadRequestException.class, () -> service.upsert(badRole));
        MenuItemUpdateDTO badCulture = item("DASHBOARD", "x", null);
        badCulture.setLabels(Map.of("fr", "Tableau"));
        var requestInput3 = request(badCulture);
        assertThrows(BadRequestException.class, () -> service.upsert(requestInput3));
        verify(menus, never()).save(any());
        verify(version, never()).bump();
    }

    @Test
    void onlyAdminsMayReadOrWrite() {
        UserContextHolder.getUserDto().setIsSuperUser(false);
        Role sk = new Role();
        sk.setName("SHASTIYA_KORMI");
        UserContextHolder.getUserDto().setRoles(List.of(sk));
        var requestInput = request(item("DASHBOARD", "x", null));
        assertThrows(ForbiddenException.class, () -> service.upsert(requestInput));
        assertThrows(ForbiddenException.class, () -> service.get("CHW", 1L, "COMMUNITY"));
        Role superAdmin = new Role();
        superAdmin.setName("SUPER_ADMIN");
        UserContextHolder.getUserDto().setRoles(List.of(superAdmin));
        service.upsert(request(item("DASHBOARD", "x", null)));
        verify(menus, never()).findForUpsert("NOPE", null, "COMMUNITY");
        verify(version).bump();
    }

    @Test
    void repeatingTheSameMenuSavesAndBumpsOnlyOnce() {
        MenuUpdateDTO request = request(item("DASHBOARD", "ড্যাশবোর্ড", "Dashboard"), item("HOUSEHOLDS", "খানা", "Households"));
        service.upsert(request);
        Menu stored = saved();
        when(menus.findForUpsert("CHW", 1L, "COMMUNITY")).thenReturn(stored);

        service.upsert(request);
        verify(menus, times(1)).save(any(Menu.class));
        verify(version, times(1)).bump();

        service.upsert(request(item("HOUSEHOLDS", "খানা", "Households"), item("DASHBOARD", "ড্যাশবোর্ড", "Dashboard")));
        verify(menus, times(2)).save(any(Menu.class));
        verify(version, times(2)).bump();
    }

    @Test
    void getMissingMenuIsNotFound() {
        assertThrows(DataNotFoundException.class, () -> service.get("CHW", 1L, "COMMUNITY"));
    }
}
