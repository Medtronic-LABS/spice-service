package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.RoleDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Culture;
import com.mdtlabs.coreplatform.spiceservice.common.ConfigVersionService;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MenuAdminDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MenuItemUpdateDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MenuUpdateDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.Menu;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.CultureRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.MenuRepository;

/**
 * UHIS-3210: admin write path for the {@code menu} table. The admin controls which main tabs are on, their order
 * and per-language label; the set of tab names is fixed by what the app can open.
 * <p>
 * Access: only SUPER_ADMIN or a super user, checked here. The {@code api_role_permission} filter cannot do it:
 * {@code AuthenticationFilter.hasBypassAccess} skips it for every mobile role (SK, PO, FO, Nurse, HE, CHCP,
 * telecounselors) and for AREA_MANAGER, DIVISIONAL_MANAGER, HO and SUPER_ADMIN.
 * <p>
 * Audit: the Hibernate {@code AuditLogListener} already records {@code Menu} saves including the jsonb and array
 * columns (UHIS-3203 {@code MenuMetaAuditIT}), so no explicit {@code ConfigAuditService} row is written here.
 * <p>
 * Deliberately not {@code @Transactional}: the single {@code save} commits before {@link ConfigVersionService#bump()},
 * otherwise a pod could reload the old row and memoize the new version.
 */
@Service
public class MenuAdminService {

    /** Main-tab names the app handles ({@code MenuConstants} / {@code HomeScreenFragment}), plus PERFORMANCE MONITORING which the menu data already uses. */
    public static final List<String> ALLOWED_ITEMS = List.of("HOUSEHOLDS", "DASHBOARD", "SERVICE RECIPIENT",
            "MY PATIENTS", "REGISTRATION", "DISPENSE", "TELE SUPPORT", "CONFIRM DIAGNOSIS", "PERFORMANCE MONITORING");

    private static final Set<String> APP_TYPES = Set.of(Constants.COMMUNITY, Constants.NON_COMMUNITY);
    private static final String NAME = "name";
    private static final String TYPE = "type";
    private static final String MAIN = "main";
    private static final String ORDER = "order";
    private static final String DISPLAY_VALUE = "displayValue";
    private static final int BAD_REQUEST = 23200;

    private final MenuRepository menuRepository;
    private final CultureRepository cultureRepository;
    private final ConfigVersionService configVersionService;

    public MenuAdminService(MenuRepository menuRepository, CultureRepository cultureRepository,
                            ConfigVersionService configVersionService) {
        this.menuRepository = menuRepository;
        this.cultureRepository = cultureRepository;
        this.configVersionService = configVersionService;
    }

    public MenuAdminDTO get(String roleName, Long countryId, String appType) {
        requireAdmin();
        checkAppType(appType);
        Menu menu = menuRepository.findForUpsert(roleName, countryId, appType);
        if (Objects.isNull(menu)) {
            throw new DataNotFoundException(BAD_REQUEST, "No menu for role " + roleName + ", country " + countryId + ", app type " + appType);
        }
        return toDto(menu, appType);
    }

    /** Each item must be one the app can open, and listed once. */
    private static void checkItemNames(List<MenuItemUpdateDTO> items) {
        Set<String> names = new LinkedHashSet<>();
        for (MenuItemUpdateDTO item : items) {
            if (!ALLOWED_ITEMS.contains(item.getName())) {
                throw new BadRequestException(BAD_REQUEST, "Menu item " + item.getName() + " is not one the app can open. Allowed: " + ALLOWED_ITEMS);
            }
            if (!names.add(item.getName())) {
                throw new BadRequestException(BAD_REQUEST, "Menu item " + item.getName() + " is listed twice");
            }
        }
    }

    public MenuAdminDTO upsert(MenuUpdateDTO request) {
        requireAdmin();
        checkAppType(request.getAppType());
        if (!menuRepository.existsByRoleNameAndIsDeletedFalse(request.getRoleName())) {
            throw new BadRequestException(BAD_REQUEST, "Unknown role " + request.getRoleName() + ": a menu can only be set for a role that already has one");
        }
        List<MenuItemUpdateDTO> items = request.getItems();
        checkItemNames(items);
        Set<String> cultureCodes = cultureRepository.findByIsDeletedFalseAndIsActiveTrue().stream()
                .map(Culture::getCode).collect(Collectors.toSet());
        Set<String> labelCultures = new LinkedHashSet<>();
        items.stream().filter(i -> Objects.nonNull(i.getLabels())).forEach(i -> i.getLabels().forEach((code, label) -> {
            if (!cultureCodes.contains(code)) {
                throw new BadRequestException(BAD_REQUEST, "Unknown culture code " + code + ". Known: " + cultureCodes);
            }
            if (Objects.isNull(label) || label.isBlank()) {
                throw new BadRequestException(BAD_REQUEST, "Empty " + code + " label for " + i.getName());
            }
            labelCultures.add(code);
        }));

        Menu existing = menuRepository.findForUpsert(request.getRoleName(), request.getCountryId(), request.getAppType());
        Menu menu = Objects.nonNull(existing) ? existing : newMenu(request);
        List<Map<String, Object>> menus = build(items, null);
        Map<String, List<Map<String, Object>>> byCulture = new LinkedHashMap<>();
        labelCultures.forEach(code -> byCulture.put(code, build(items, code)));
        // Same content as stored: no save and no bump, so handsets are not told to re-pull for nothing.
        if (Objects.nonNull(existing) && menus.equals(existing.menusIgnoringCulture())
                && byCulture.equals(Objects.requireNonNullElse(existing.getJsonDisplayValues(), Map.of()))) {
            return toDto(existing, request.getAppType());
        }
        menu.setMenus(menus);
        menu.setJsonDisplayValues(byCulture);
        Menu saved = menuRepository.save(menu);
        configVersionService.bump();
        return toDto(saved, request.getAppType());
    }

    private Menu newMenu(MenuUpdateDTO request) {
        Menu menu = new Menu();
        menu.setRoleName(request.getRoleName());
        menu.setCountryId(request.getCountryId());
        menu.setAppTypes(List.of(request.getAppType()));
        // A new country row replaces the null-country row for that country on read, so it must carry the same metadata.
        menuRepository.findByRoleNameInAndIsActiveTrueAndIsDeletedFalse(List.of(request.getRoleName())).stream().findFirst()
                .ifPresent(source -> {
                    menu.setMeta(source.getMeta());
                    menu.setMetaForms(source.getMetaForms());
                });
        return menu;
    }

    private static List<Map<String, Object>> build(List<MenuItemUpdateDTO> items, String cultureCode) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            MenuItemUpdateDTO item = items.get(i);
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put(NAME, item.getName());
            entry.put(TYPE, MAIN);
            entry.put(ORDER, i + 1);
            entry.put(DISPLAY_VALUE, Objects.nonNull(cultureCode) && Objects.nonNull(item.getLabels())
                    && item.getLabels().containsKey(cultureCode) ? item.getLabels().get(cultureCode) : item.getDisplayValue());
            out.add(entry);
        }
        return out;
    }

    private static MenuAdminDTO toDto(Menu menu, String appType) {
        MenuAdminDTO dto = new MenuAdminDTO();
        dto.setId(menu.getId());
        dto.setRoleName(menu.getRoleName());
        dto.setCountryId(menu.getCountryId());
        dto.setAppType(appType);
        dto.setItems(menu.menusIgnoringCulture());
        dto.setLabelsByCulture(menu.getJsonDisplayValues());
        dto.setAllowedItems(ALLOWED_ITEMS);
        return dto;
    }

    /** Shared with the other config admin APIs (list values) so the rule lives in one place. */
    static void requireAdmin() {
        UserContextDTO user = UserContextHolder.getUserDto();
        boolean admin = Objects.nonNull(user) && (Boolean.TRUE.equals(user.getIsSuperUser())
                || (Objects.nonNull(user.getRoles()) && user.getRoles().stream().map(RoleDTO::getName)
                        .anyMatch(com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_SUPER_ADMIN::equals)));
        if (!admin) {
            throw new ForbiddenException(BAD_REQUEST, "Only SUPER_ADMIN can edit menus");
        }
    }

    private static void checkAppType(String appType) {
        if (!APP_TYPES.contains(appType)) {
            throw new BadRequestException(BAD_REQUEST, "appType must be one of " + APP_TYPES);
        }
    }
}
