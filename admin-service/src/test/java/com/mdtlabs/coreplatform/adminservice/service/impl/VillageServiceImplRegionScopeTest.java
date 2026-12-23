package com.mdtlabs.coreplatform.adminservice.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import com.mdtlabs.coreplatform.adminservice.AdminConstants;
import com.mdtlabs.coreplatform.adminservice.model.dto.RegionUploadResult;
import com.mdtlabs.coreplatform.adminservice.repository.ChiefdomRepository;
import com.mdtlabs.coreplatform.adminservice.repository.CountryRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DistrictRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DivisionRepository;
import com.mdtlabs.coreplatform.commonservice.common.repository.OrganizationRepository;
import com.mdtlabs.coreplatform.adminservice.repository.SubVillageRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.adminservice.service.CountryService;
import com.mdtlabs.coreplatform.adminservice.service.SubVillageService;
import com.mdtlabs.coreplatform.adminservice.service.geoscope.GeoScopeService;
import com.mdtlabs.coreplatform.adminservice.util.XlsxTestFiles;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.geoscope.GeoScope;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.District;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Division;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;

/**
 * UHIS-3796: region upload and download for a {@code DISTRICT}-scoped user (DSO, HO, Divisional Manager).
 * Uploads accept rows under an assigned district and reject the rest row by row; downloads cover only the user's
 * scope. Unscoped users behave as before.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class VillageServiceImplRegionScopeTest {

    private static final List<String> COMMUNITY = List.of("COMMUNITY");
    private static final Long COUNTRY_ID = 1L;
    // "division" takes the place of the optional sub-village code column: the fixed header allows at most ten
    private static final Object[] HEADER = {"country", "country code", "district", "district code", "chiefdom",
            "chiefdom code", "village", "village code", "sub village", "division"};
    private static final int MATCHES_PER_ACCEPTED_ROW = 3;

    @InjectMocks
    private VillageServiceImpl villageService;

    @Mock
    private GeoScopeService geoScopeService;

    @Mock
    private VillageRepository villageRepository;

    @Mock
    private CountryRepository countryRepository;

    @Mock
    private ChiefdomRepository chiefdomRepository;

    @Mock
    private DistrictRepository districtRepository;

    @Mock
    private DivisionRepository divisionRepository;

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private RedisTemplate<String, Map<Long, List<Long>>> redisTemplate;

    @Mock(stubOnly = true)
    private SubVillageService subVillageService;

    @Mock(stubOnly = true)
    private SubVillageRepository subVillageRepository;

    @Mock
    private CountryService countryService;

    @Mock
    private StringRedisTemplate stringRedisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @BeforeEach
    void setUp() {
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        when(stringRedisTemplate.delete(anyString())).thenReturn(true);
        when(stringRedisTemplate.expire(anyString(), any(Duration.class))).thenReturn(true);
        // Northern Region (5201, North Division) is assigned; Southern Region (5202, South Division) exists but is not
        when(villageRepository.getRegionDetails()).thenReturn(List.of(
                region(1L, "Northern Region", "5201", 7L, "North Division", "D07"),
                region(2L, "Southern Region", "5202", 8L, "South Division", "D08")));
        when(countryRepository.getRegionCodeByCountryId(COUNTRY_ID)).thenReturn("SL");

        District northern = new District("Northern Region", "5201", COUNTRY_ID, 7L, 2L);
        northern.setId(1L);
        Division northDivision = new Division();
        northDivision.setId(7L);
        northDivision.setName("North Division");
        northDivision.setCode("D07");
        List<District> assigned = List.of(northern);
        List<Division> assignedDivisions = List.of(northDivision);
        when(districtRepository.findAllById(List.of(1L))).thenReturn(assigned);
        when(divisionRepository.findAllById(Set.of(7L))).thenReturn(assignedDivisions);
    }

    private static Map<String, Object> region(Long districtId, String districtName, String districtCode,
            Long divisionId, String divisionName, String divisionCode) {
        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, COUNTRY_ID);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        map.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 1L);
        map.put(AdminConstants.KEY_DIVISION_ID, divisionId);
        map.put(AdminConstants.KEY_DIVISION_NAME, divisionName);
        map.put(AdminConstants.KEY_DIVISION_CODE, divisionCode);
        map.put(AdminConstants.KEY_DISTRICT_ID, districtId);
        map.put(AdminConstants.KEY_DISTRICT_NAME, districtName);
        map.put(AdminConstants.KEY_DISTRICT_CODE, districtCode);
        map.put(AdminConstants.KEY_DISTRICT_TENANT_ID, 10L + districtId);
        map.put(AdminConstants.KEY_CHIEFDOM_ID, districtId);
        map.put(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali");
        map.put(AdminConstants.KEY_CHIEFDOM_CODE, "BOM");
        map.put(AdminConstants.KEY_CHIEFDOM_TENANT_ID, 20L + districtId);
        map.put(AdminConstants.KEY_VILLAGE_ID, districtId);
        map.put(AdminConstants.KEY_VILLAGE_NAME, "Bolgatanga Regional Hospital");
        map.put(AdminConstants.KEY_VILLAGE_CODE, "V001");
        return map;
    }

    private static Object[] row(String district, String districtCode, String division) {
        return new Object[]{"Sierra Leone", "SL", district, districtCode, "Bombali", "BOM",
                "Bolgatanga Regional Hospital", "V001", "", division};
    }

    private static MultipartFile xlsx(List<Object[]> rows) throws IOException {
        return new MockMultipartFile("file", "region.xlsx", AdminConstants.CONTENT_TYPE_XLSX, XlsxTestFiles.toBytes(rows));
    }

    private void verifyNoMasterDataWrites() {
        verify(districtRepository, never()).save(any(District.class));
        verify(divisionRepository, never()).save(any(Division.class));
        verify(countryRepository, never()).updateRegionCodeIfBlank(anyLong(), anyString());
        verify(countryRepository, never()).getRegionCodeByCountryId(anyLong());
    }

    @Test
    void districtScopedUpload_acceptsAssignedDistrictRows_andRejectsOtherAndNewDistrictsRowByRow() throws IOException {
        when(geoScopeService.resolveForCurrentUser()).thenReturn(GeoScope.districtScoped(List.of(1L)));
        List<Object[]> rows = List.of(HEADER,
                row("Northern Region", "5201", ""),
                row("Southern Region", "5202", ""),
                row("Eastern Region", "5299", ""),
                row("Northern Region", "5201", ""));

        RegionUploadResult result = villageService.uploadRegionFile(xlsx(rows), COMMUNITY, null);

        assertEquals(2 * MATCHES_PER_ACCEPTED_ROW, result.getMatched());
        assertEquals(0, result.getCreated());
        assertEquals(2, result.getRejected());
        assertEquals(2, result.getRejectedRows().size());
        RegionUploadResult.RejectedRow outside = result.getRejectedRows().get(0);
        assertEquals(3, outside.getRowNumber());
        assertEquals("Southern Region > Bombali > Bolgatanga Regional Hospital", outside.getLocation());
        assertEquals("District 'Southern Region' is not one of your assigned districts", outside.getReason());
        RegionUploadResult.RejectedRow created = result.getRejectedRows().get(1);
        assertEquals(4, created.getRowNumber());
        assertEquals("Creating District 'Eastern Region' is not allowed for your role", created.getReason());
        verifyNoMasterDataWrites();
        verify(chiefdomRepository, never()).save(any(Chiefdom.class));
        verify(villageRepository, never()).save(any(Village.class));
    }

    @Test
    void districtScopedUpload_rejectsAnotherOrNewDivision_butAcceptsTheDistrictsOwnDivision() throws IOException {
        when(geoScopeService.resolveForCurrentUser()).thenReturn(GeoScope.districtScoped(List.of(1L)));
        List<Object[]> rows = List.of(HEADER,
                row("Northern Region", "5201", "North Division"),
                row("Northern Region", "5201", "South Division"),
                row("Northern Region", "5201", "Brand New Division"));

        RegionUploadResult result = villageService.uploadRegionFile(xlsx(rows), COMMUNITY, null);

        assertEquals(MATCHES_PER_ACCEPTED_ROW, result.getMatched());
        assertEquals(2, result.getRejected());
        assertEquals("Division 'South Division' does not contain District 'Northern Region'",
                result.getRejectedRows().get(0).getReason());
        assertEquals("South Division > Northern Region > Bombali > Bolgatanga Regional Hospital",
                result.getRejectedRows().get(0).getLocation());
        assertEquals("Creating Division 'Brand New Division' is not allowed for your role",
                result.getRejectedRows().get(1).getReason());
        verifyNoMasterDataWrites();
    }

    @Test
    void districtScopedUpload_rejectsADistrictCodeWhoseNameDoesNotMatch() throws IOException {
        when(geoScopeService.resolveForCurrentUser()).thenReturn(GeoScope.districtScoped(List.of(1L)));
        List<Object[]> rows = List.of(HEADER, row("Renamed Region", "5201", ""));

        RegionUploadResult result = villageService.uploadRegionFile(xlsx(rows), COMMUNITY, null);

        assertEquals(0, result.getMatched());
        assertEquals(1, result.getRejected());
        assertEquals("District code '5201' belongs to 'Northern Region', not 'Renamed Region'",
                result.getRejectedRows().get(0).getReason());
    }

    @Test
    void districtScopedUploadWithNoDistricts_rejectsEveryRowWithoutFailingTheFile() throws IOException {
        when(geoScopeService.resolveForCurrentUser()).thenReturn(GeoScope.districtScoped(List.of()));
        List<Object[]> rows = List.of(HEADER, row("Northern Region", "5201", ""), row("Southern Region", "5202", ""));

        RegionUploadResult result = villageService.uploadRegionFile(xlsx(rows), COMMUNITY, null);

        assertEquals(0, result.getMatched());
        assertEquals(2, result.getRejected());
        verify(districtRepository, never()).findAllById(any());
        verifyNoMasterDataWrites();
    }

    @Test
    void unscopedUpload_isUnchanged_andReportsNoRejectedRows() throws IOException {
        when(geoScopeService.resolveForCurrentUser()).thenReturn(GeoScope.unrestricted());
        List<Object[]> rows = List.of(HEADER, row("Northern Region", "5201", ""));

        RegionUploadResult result = villageService.uploadRegionFile(xlsx(rows), COMMUNITY, null);

        assertEquals(MATCHES_PER_ACCEPTED_ROW, result.getMatched());
        assertEquals(0, result.getRejected());
        assertTrue(result.getRejectedRows().isEmpty());
        // the unscoped path still syncs the country region code, as before
        verify(countryRepository).getRegionCodeByCountryId(COUNTRY_ID);
        verify(districtRepository, never()).findAllById(any());
    }

    @Test
    void areaManagerUpload_isForbiddenBeforeTheFileIsRead() throws IOException {
        when(geoScopeService.currentUserHasRole(Constants.ROLE_AREA_MANAGER)).thenReturn(true);
        MultipartFile file = org.mockito.Mockito.spy(xlsx(List.of(HEADER, row("Northern Region", "5201", ""))));

        ForbiddenException refused = assertThrows(ForbiddenException.class,
                () -> villageService.uploadRegionFile(file, COMMUNITY, null));

        assertEquals(20005, refused.getCode());
        verify(file, never()).getInputStream();
        verify(geoScopeService, never()).resolveForCurrentUser();
        verifyNoMasterDataWrites();
    }
    // ---- download ----

    @Test
    void districtScopedDownload_withNoDistrictFilter_isLimitedToTheAssignedDistricts() {
        when(geoScopeService.resolveForCurrentUser()).thenReturn(GeoScope.districtScoped(List.of(1L, 3L)));

        villageService.downloadRegionFile(COUNTRY_ID, COMMUNITY);

        verify(villageRepository).getRegionDetails(eq(COUNTRY_ID), isNull(), eq(false), anyList(),
                eq(true), eq(List.of(1L, 3L)), eq(false), anyList(), eq(false), anyList());
        verify(villageRepository, never()).getRegionDetails(COUNTRY_ID);
    }

    @Test
    void districtScopedDownload_keepsOnlyRequestedDistrictsThatAreAssigned() {
        when(geoScopeService.resolveForCurrentUser()).thenReturn(GeoScope.districtScoped(List.of(1L, 3L)));

        villageService.downloadRegionFile(COUNTRY_ID, COMMUNITY, null, null, List.of(3L, 9L), null, null);

        verify(villageRepository).getRegionDetails(eq(COUNTRY_ID), isNull(), eq(false), anyList(),
                eq(true), eq(List.of(3L)), eq(false), anyList(), eq(false), anyList());
    }

    @Test
    void districtScopedDownload_withOnlyUnassignedDistrictsRequested_returnsNoRows() {
        when(geoScopeService.resolveForCurrentUser()).thenReturn(GeoScope.districtScoped(List.of(1L)));

        villageService.downloadRegionFile(COUNTRY_ID, COMMUNITY, null, null, List.of(9L), null, null);

        verify(villageRepository, never()).getRegionDetails(anyLong(), any(), anyBoolean(), anyList(),
                anyBoolean(), anyList(), anyBoolean(), anyList(), anyBoolean(), anyList());
        verify(villageRepository, never()).getRegionDetails(COUNTRY_ID);
    }

    @Test
    void geoScopedDownloadWithNoAccess_returnsNoRows() {
        when(geoScopeService.resolveForCurrentUser()).thenReturn(GeoScope.districtScoped(List.of()));

        villageService.downloadRegionFile(COUNTRY_ID, COMMUNITY);

        verify(villageRepository, never()).getRegionDetails(COUNTRY_ID);
        verify(villageRepository, never()).getRegionDetails(anyLong(), any(), anyBoolean(), anyList(),
                anyBoolean(), anyList(), anyBoolean(), anyList(), anyBoolean(), anyList());
    }

    @Test
    void chiefdomScopedDownload_isLimitedToTheAssignedUpazilas() {
        when(geoScopeService.resolveForCurrentUser()).thenReturn(GeoScope.chiefdomScoped(List.of(40L), List.of(1L)));

        villageService.downloadRegionFile(COUNTRY_ID, COMMUNITY);

        verify(villageRepository).getRegionDetails(eq(COUNTRY_ID), isNull(), eq(false), anyList(),
                eq(false), anyList(), eq(true), eq(List.of(40L)), eq(false), anyList());
    }

    @Test
    void unscopedDownload_isUnchanged() {
        when(geoScopeService.resolveForCurrentUser()).thenReturn(GeoScope.unrestricted());

        villageService.downloadRegionFile(COUNTRY_ID, COMMUNITY);

        verify(villageRepository).getRegionDetails(COUNTRY_ID);
    }
}
