package com.mdtlabs.coreplatform.spiceservice.staticdata.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.Menu;

/** UHIS-3209: which menu row a user gets, by role, country and app type. */
class StaticDataServiceUserMenuTest {

    @BeforeEach
    void user() {
        UserContextDTO user = new UserContextDTO();
        user.setId(1L); // BaseEntity stamps createdBy from the context
        UserContextHolder.setUserDto(user);
    }

    @AfterEach
    void clear() {
        UserContextHolder.clear();
    }

    private static Menu row(String role, Long country, String appType, List<String> meta, String... items) {
        Menu menu = new Menu();
        menu.setRoleName(role);
        menu.setCountryId(country);
        menu.setAppTypes(List.of(appType));
        menu.setMeta(meta);
        menu.setMenus(java.util.Arrays.stream(items).map(i -> Map.<String, Object>of("name", i)).toList());
        return menu;
    }

    private static List<Object> names(Menu menu) {
        return menu.getMenus().stream().map(i -> i.get("name")).toList();
    }

    @Test
    void countryRowBeatsNullCountryRowForTheSameRole() {
        Menu nullCountry = row("SUPER_ADMIN", null, "COMMUNITY", List.of("n"), "NULL_COUNTRY");
        Menu country1 = row("SUPER_ADMIN", 1L, "COMMUNITY", List.of("c1"), "COUNTRY_1");
        for (List<Menu> order : List.of(List.of(nullCountry, country1), List.of(country1, nullCountry))) {
            Menu menu = StaticDataServiceImpl.resolveUserMenu(order, List.of("SUPER_ADMIN"), 1L, List.of("COMMUNITY"));
            assertEquals(List.of("COUNTRY_1"), names(menu));
            assertEquals(List.of("c1"), menu.getMeta());
        }
    }

    @Test
    void otherCountryRowIsNeverUsedAndNullCountryRowIsTheFallback() {
        Menu other = row("CHW", 2L, "COMMUNITY", List.of("x"), "COUNTRY_2");
        Menu nullCountry = row("CHW", null, "COMMUNITY", List.of("n"), "NULL_COUNTRY");
        Menu menu = StaticDataServiceImpl.resolveUserMenu(List.of(other, nullCountry), List.of("CHW"), 1L, List.of("COMMUNITY"));
        assertEquals(List.of("NULL_COUNTRY"), names(menu));
        assertNull(StaticDataServiceImpl.resolveUserMenu(List.of(other), List.of("CHW"), 1L, List.of("COMMUNITY")));
    }

    @Test
    void appTypeFiltersWhenKnownAndDoesNotWhenUnknown() {
        Menu nonCommunity = row("NURSE", 1L, "NON_COMMUNITY", List.of("nc"), "NC");
        Menu community = row("NURSE", 1L, "COMMUNITY", List.of("c"), "C");
        List<Menu> rows = List.of(nonCommunity, community);
        assertEquals(List.of("C"), names(StaticDataServiceImpl.resolveUserMenu(rows, List.of("NURSE"), 1L, List.of("COMMUNITY"))));
        // no app type on the request: keeps the old behaviour of not filtering
        assertSame(nonCommunity, StaticDataServiceImpl.resolveUserMenu(rows, List.of("NURSE"), 1L, null));
    }

    @Test
    void multiRoleUserGetsMergedItemsAndUnionOfMetaNotTheFirstRowsMeta() {
        Menu sk = row("SHASTIYA_KORMI", 1L, "COMMUNITY", List.of("a", "b"), "HOUSEHOLDS", "DASHBOARD");
        Menu fo = row("FO", 1L, "COMMUNITY", List.of("b", "c"), "DASHBOARD", "MY PATIENTS");
        Menu menu = StaticDataServiceImpl.resolveUserMenu(List.of(fo, sk), List.of("SHASTIYA_KORMI", "FO"), 1L, List.of("COMMUNITY"));
        assertEquals(List.of("HOUSEHOLDS", "DASHBOARD", "MY PATIENTS"), names(menu));
        assertEquals(List.of("a", "b", "c"), menu.getMeta());
    }

    @Test
    void noMatchingRowReturnsNull() {
        assertNull(StaticDataServiceImpl.resolveUserMenu(List.of(), List.of("CHW"), 1L, List.of("COMMUNITY")));
        assertNull(StaticDataServiceImpl.resolveUserMenu(null, List.of("CHW"), 1L, List.of("COMMUNITY")));
    }

    @Test
    void theLeftMenuHasNoWorkflowsItemInAnySectionAndKeepsEverythingElse() {
        Map<String, Object> region = Map.of("name", "REGION", "order", 1);
        Map<String, Object> workflows = Map.of("name", "WORKFLOWS", "order", 2, "route", "/workflows");
        Map<String, Object> users = Map.of("name", "USERS_BY_REGION", "order", 3);
        List<Map<String, Object>> stored = List.of(
                Map.of("BY_REGION", List.of(region, workflows, users), "BY_BRANCH", List.of(workflows, region)),
                Map.of("name", "HOME"));

        assertEquals(List.of(Map.of("BY_REGION", List.of(region, users), "BY_BRANCH", List.of(region)), Map.of("name", "HOME")),
                StaticDataServiceImpl.withoutWorkflows(stored));
        assertEquals(List.of(), StaticDataServiceImpl.withoutWorkflows(null));
    }
}
