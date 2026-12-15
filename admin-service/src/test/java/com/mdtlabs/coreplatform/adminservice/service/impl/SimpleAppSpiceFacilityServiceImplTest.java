package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppIntegrationConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppSpiceReportResponse;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppSpiceUploadResponse;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppSpiceFacilityRepository;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppSpiceReportRepository;
import com.mdtlabs.coreplatform.adminservice.service.impl.SimpleAppSpiceFacilityServiceImpl.SiteLine;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Role;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p>
 * The SPICE facility mapping API: the checks of every site record, the hand-over to simple-app-service (mocked
 * {@link SimpleAppSpiceUploadSupport}), the district report, and the unmapped-facility CSV export (there is no approval).
 * </p>
 *
 * @author UHIS Team
 * @since Nov 30, 2026
 */
class SimpleAppSpiceFacilityServiceImplTest {

    private SimpleAppSpiceFacilityRepository repository;
    private SimpleAppSpiceUploadSupport uploads;
    private SpiceFacilityLinkProcessor links;
    private SimpleAppSpiceFacilityServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = mock(SimpleAppSpiceFacilityRepository.class);
        uploads = mock(SimpleAppSpiceUploadSupport.class);
        links = mock(SpiceFacilityLinkProcessor.class);
        service = new SimpleAppSpiceFacilityServiceImpl(repository, uploads, links, new ObjectMapper(), 3);
        UserContextHolder.setUserDto(user("superuser@test.com", "SUPER_ADMIN"));
        when(uploads.requireDistrict(49)).thenReturn("Kurigram");
        when(uploads.requireDistrict(12)).thenThrow(new SimpleAppIntegrationException(HttpStatus.NOT_FOUND,
                SimpleAppIntegrationConstants.ERR_NOT_FOUND, "No district has the code 12"));
        when(links.link(anyInt(), anyBoolean(), anyString(), anyList()))
                .thenAnswer(inv -> new SimpleAppSpiceUploadResponse(49, null, inv.getArgument(1), ((List<?>) inv.getArgument(3)).size(),
                        Map.of(), Map.of(), List.of(), null).withDistrict("Kurigram"));
    }

    @AfterEach
    void clear() {
        UserContextHolder.setUserDto(null);
    }

    private static UserContextDTO user(String name, String roleName) {
        UserContextDTO user = new UserContextDTO();
        user.setUsername(name);
        user.setId(1L);
        Role role = new Role();
        role.setName(roleName);
        user.setRoles(List.of(role));
        return user;
    }

    private static byte[] json(String body) {
        return body.getBytes(StandardCharsets.UTF_8);
    }

    private static String upload(String records) {
        return "{\"partition_id\":49,\"dry_run\":false,\"records\":" + records + "}";
    }

    private static String recordJson(Object siteId, String name, String organization, String status) {
        return "{\"spice_site_id\":" + siteId + ",\"spice_site_name\":" + quoted(name) + ",\"spice_organization_id\":" + quoted(organization)
                + ",\"simple_app_status\":" + quoted(status) + "}";
    }

    private static String quoted(String value) {
        return value == null ? "null" : "\"" + value + "\"";
    }

    @SuppressWarnings("unchecked")
    private List<SiteLine> sentLines() {
        ArgumentCaptor<List<SiteLine>> captor = ArgumentCaptor.forClass(List.class);
        verify(links).link(eq(49), anyBoolean(), eq("superuser@test.com"), captor.capture());
        return captor.getValue();
    }

    @Test
    void everyRecordIsMatchedHere_andBothStatusesAreKeptAsReceived() {
        SimpleAppSpiceUploadResponse response = service.upload(json(upload("[" + recordJson(701, "Ulipur UHC", "a1b2-org", "success") + ","
                + recordJson("\"702\"", "Chilmari UHC", "c3d4-org", "FAILURE") + "]")));

        assertThat(response.dryRun()).isFalse();
        assertThat(response.recordCount()).isEqualTo(2);
        assertThat(sentLines()).containsExactly(new SiteLine(1, 701L, "Ulipur UHC", "a1b2-org", "SUCCESS", null, null),
                new SiteLine(2, 702L, "Chilmari UHC", "c3d4-org", "FAILURE", null, null));
    }

    @Test
    void anInvalidRecordIsPassedOnAsInvalid_withItsReason() {
        service.upload(json(upload("[" + recordJson(0, "A", "o1", "SUCCESS") + "," + recordJson(702, null, "o2", "SUCCESS") + ","
                + recordJson(703, "C", "has space", "SUCCESS") + "]")));

        List<SiteLine> lines = sentLines();
        assertThat(lines).allMatch(r -> SimpleAppSpiceLinkConstants.OUTCOME_INVALID.equals(r.outcome()));
        assertThat(lines.get(0).reason()).contains("spice_site_id");
        assertThat(lines.get(1).reason()).contains("spice_site_name");
        assertThat(lines.get(2).reason()).contains("spice_organization_id");
    }

    @Test
    void anUnknownStatusOrField_orANonObject_isInvalid() {
        service.upload(json(upload("[" + recordJson(701, "A", "o1", "PENDING") + ",{\"spice_site_id\":702,\"uhis_organization_id\":\"9\"},5]")));

        List<SiteLine> lines = sentLines();
        assertThat(lines.get(0).reason()).contains("simple_app_status");
        assertThat(lines.get(1).reason()).contains("unknown field 'uhis_organization_id'");
        assertThat(lines.get(2).reason()).contains("not a JSON object");
    }

    @Test
    void theSameSiteTwiceInOneUpload_isADuplicate() {
        service.upload(json(upload("[" + recordJson(701, "A", "o1", "SUCCESS") + "," + recordJson(701, "A", "o1", "SUCCESS") + "]")));

        List<SiteLine> lines = sentLines();
        assertThat(lines.get(0).outcome()).isNull();
        assertThat(lines.get(1).reason()).contains("duplicate of entry 1");
    }

    @Test
    void aMalformedRequestIsRefused_andNothingIsHandedOver() {
        byte[] notAnArray = json("{\"partition_id\":49,\"records\":{}}");
        byte[] unknownField = json("{\"partition_id\":49,\"records\":[],\"x\":1}");
        byte[] oldRunFields = json("{\"partition_id\":49,\"run_label\":\"K\",\"reason\":\"r\",\"records\":[]}");
        byte[] notJson = json("not json");
        byte[] tooMany = json(upload("[{},{},{},{}]"));
        byte[] unknownDistrict = json(upload("[]").replace("49", "12"));

        assertThatThrownBy(() -> service.upload(notAnArray)).isInstanceOf(SimpleAppIntegrationException.class).hasMessageContaining("records");
        assertThatThrownBy(() -> service.upload(unknownField)).isInstanceOf(SimpleAppIntegrationException.class);
        assertThatThrownBy(() -> service.upload(oldRunFields)).isInstanceOf(SimpleAppIntegrationException.class);
        assertThatThrownBy(() -> service.upload(notJson)).isInstanceOf(SimpleAppIntegrationException.class);
        assertThatThrownBy(() -> service.upload(tooMany))
                .isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE));
        assertThatThrownBy(() -> service.upload(unknownDistrict))
                .isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(links, never()).link(anyInt(), anyBoolean(), anyString(), anyList());
    }

    @Test
    void everyOperationIsSuperAdminOnly() {
        UserContextHolder.setUserDto(user("nurse", "PROVIDER"));
        byte[] uploadBody = json(upload("[]"));

        for (Runnable call : List.<Runnable>of(() -> service.upload(uploadBody), () -> service.getReport("49", null, null, null, null),
                () -> service.exportUnmappedFacilitiesCsv(49))) {
            assertThatThrownBy(call::run).isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> {
                assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
                assertThat(e.getCode()).isEqualTo(SimpleAppIntegrationConstants.ERR_FORBIDDEN);
            });
        }
        verify(repository, never()).unmappedFacilities(any());
    }

    @Test
    void theReportIsTheDistrictsFacilityRows() {
        SimpleAppSpiceReportResponse report = new SimpleAppSpiceReportResponse(49, "Kurigram", Map.of("VALIDATED", 1L), null,
                "NO_MATCH", 5, 10, List.of());
        when(uploads.report(SimpleAppSpiceReportRepository.Kind.FACILITY, 49, "Kurigram", null, "NO_MATCH", 5, 10)).thenReturn(report);

        assertThat(service.getReport("49", null, "NO_MATCH", 5, 10)).isSameAs(report);
        assertThatThrownBy(() -> service.getReport("x", null, null, null, null)).isInstanceOf(SimpleAppIntegrationException.class);
        assertThatThrownBy(() -> service.getReport("12", null, null, null, null))
                .isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void theCsvListsOnlyWhatTheRepositoryReportsAsUnmapped_withAHeader_andCreatesNoMapping() {
        when(repository.unmappedFacilities(49)).thenReturn(List.of(new SimpleAppSpiceFacilityRepository.UnmappedFacility("600", 11, "Ulipur UHC",
                "UHC", "UL-1", "Kurigram", "49", "Ulipur", "Main road, Ulipur", "Ulipur", "5620", "25.6", "89.6")));

        String csv = service.exportUnmappedFacilitiesCsv(49);

        assertThat(csv.split("\r\n")).containsExactly(
                "uhis_organization_id,uhis_health_facility_id,facility_name,facility_type,facility_code,district,district_code,upazila,address,"
                        + "city,postal_code,latitude,longitude",
                "600,11,Ulipur UHC,UHC,UL-1,Kurigram,49,Ulipur,\"Main road, Ulipur\",Ulipur,5620,25.6,89.6");
        verify(links, never()).link(anyInt(), anyBoolean(), anyString(), anyList());
    }

    @Test
    void theCsvCanCoverEveryDistrict_butAnUnknownDistrictIs404() {
        when(repository.unmappedFacilities(null)).thenReturn(List.of());

        assertThat(service.exportUnmappedFacilitiesCsv(null)).startsWith("uhis_organization_id,").endsWith("longitude\r\n");
        assertThatThrownBy(() -> service.exportUnmappedFacilitiesCsv(12))
                .isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        assertThatThrownBy(() -> service.exportUnmappedFacilitiesCsv(0)).isInstanceOf(SimpleAppIntegrationException.class);
    }

    @Test
    void csvCellsAreQuoted_andFormulasAreDefused() {
        assertThat(SimpleAppSpiceFacilityServiceImpl.csvCell(null)).isEmpty();
        assertThat(SimpleAppSpiceFacilityServiceImpl.csvCell("plain")).isEqualTo("plain");
        assertThat(SimpleAppSpiceFacilityServiceImpl.csvCell("say \"hi\"")).isEqualTo("\"say \"\"hi\"\"\"");
        assertThat(SimpleAppSpiceFacilityServiceImpl.csvCell("a\nb")).isEqualTo("\"a\nb\"");
        assertThat(SimpleAppSpiceFacilityServiceImpl.csvCell("=HYPERLINK(1)")).isEqualTo("'=HYPERLINK(1)");
        assertThat(SimpleAppSpiceFacilityServiceImpl.csvCell("-1,2")).isEqualTo("\"'-1,2\"");
    }
}
