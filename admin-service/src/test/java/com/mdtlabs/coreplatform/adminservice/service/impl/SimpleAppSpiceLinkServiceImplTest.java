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
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppSpiceReportRepository;
import com.mdtlabs.coreplatform.adminservice.service.impl.SimpleAppSpiceLinkServiceImpl.PatientLine;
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
 * The SPICE patient link API (upload and report): the checks of the operator, the request and every record, and the hand-over
 * to {@link SpicePatientLinkProcessor} (fhir-server matching). simple-app-service is not called.
 * </p>
 *
 * @author UHIS Team
 * @since Nov 27, 2026
 */
class SimpleAppSpiceLinkServiceImplTest {

    private SimpleAppSpiceUploadSupport uploads;
    private SpicePatientLinkProcessor links;
    private SimpleAppSpiceLinkServiceImpl service;

    @BeforeEach
    void setUp() {
        uploads = mock(SimpleAppSpiceUploadSupport.class);
        links = mock(SpicePatientLinkProcessor.class);
        service = new SimpleAppSpiceLinkServiceImpl(uploads, links, new ObjectMapper(), 3);
        UserContextHolder.setUserDto(user("superuser@test.com", "SUPER_ADMIN"));
        when(uploads.requireDistrict(49)).thenReturn("Kurigram");
        when(uploads.requireDistrict(12)).thenThrow(new SimpleAppIntegrationException(HttpStatus.NOT_FOUND,
                SimpleAppIntegrationConstants.ERR_NOT_FOUND, "No district has the code 12"));
        when(links.link(anyInt(), anyBoolean(), anyString(), anyList()))
                .thenAnswer(inv -> new SimpleAppSpiceUploadResponse(inv.getArgument(0), null, inv.getArgument(1),
                        ((List<?>) inv.getArgument(3)).size(), Map.of(), Map.of(), List.of(), null));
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
        return "{\"partition_id\":49,\"dry_run\":true,\"records\":" + records + "}";
    }

    @SuppressWarnings("unchecked")
    private List<PatientLine> sentLines() {
        ArgumentCaptor<List<PatientLine>> captor = ArgumentCaptor.forClass(List.class);
        verify(links).link(eq(49), anyBoolean(), eq("superuser@test.com"), captor.capture());
        return captor.getValue();
    }

    private static String recordJson(int patientId, String extra) {
        return "{\"patient_id\":" + patientId + ",\"spice_legacy_fhir_id\":\"9" + patientId + "\",\"fhir_resource_type\":\"Patient\","
                + "\"simple_app_status\":\"SUCCESS\"" + extra + "}";
    }

    @Test
    void everyRecordIsMatched_asTheSuperAdmin_andTheDryRunFlagWithIt() {
        SimpleAppSpiceUploadResponse response = service.upload(json(upload("[{\"patient_id\":43846,\"spice_legacy_fhir_id\":\"752892\","
                + "\"fhir_resource_type\":\"Patient\",\"simple_app_status\":\"success\",\"national_id\":\"4191964792\"},"
                + "{\"patient_id\":\"43847\",\"spice_legacy_fhir_id\":752893,\"fhir_resource_type\":\"Patient\",\"simple_app_status\":\"FAILURE\",\"national_id\":null}]")));

        assertThat(response.district()).isEqualTo("Kurigram");
        assertThat(response.dryRun()).isTrue();
        assertThat(response.recordCount()).isEqualTo(2);
        verify(links).link(anyInt(), eq(true), anyString(), anyList());
        assertThat(sentLines()).containsExactly(
                new PatientLine(1, 43846L, "752892", "Patient", "SUCCESS", "4191964792", null, null),
                new PatientLine(2, 43847L, "752893", "Patient", "FAILURE", null, null, null));
    }

    @Test
    void invalidRecordsArePassedOnAsInvalid_withTheirReason() {
        service.upload(json(upload("[{\"patient_id\":0,\"fhir_resource_type\":\"Patient\"},"
                + "{\"patient_id\":5,\"spice_legacy_fhir_id\":\"abc\",\"fhir_resource_type\":\"Patient\"},"
                + "{\"patient_id\":6,\"fhir_resource_type\":\"Patient\",\"simple_app_status\":\"MAYBE\"}]")));

        assertThat(sentLines()).extracting(PatientLine::outcome).containsOnly("INVALID");
        assertThat(sentLines()).allMatch(l -> l.reason() != null);
    }

    @Test
    void theLegacyIdAndThePushStatusAreMandatory_theNationalIdIsNot() {
        service = new SimpleAppSpiceLinkServiceImpl(uploads, links, new ObjectMapper(), 10);
        service.upload(json(upload("[{\"patient_id\":1,\"fhir_resource_type\":\"Patient\",\"simple_app_status\":\"SUCCESS\"},"
                + "{\"patient_id\":2,\"spice_legacy_fhir_id\":\"92\",\"fhir_resource_type\":\"Patient\"},"
                + "{\"patient_id\":3,\"spice_legacy_fhir_id\":\"\",\"fhir_resource_type\":\"Patient\",\"simple_app_status\":\"SUCCESS\"},"
                + recordJson(4, "") + "]")));

        List<PatientLine> lines = sentLines();
        assertThat(lines.get(0).reason()).contains("spice_legacy_fhir_id is required");
        assertThat(lines.get(1).reason()).contains("simple_app_status is required");
        assertThat(lines.get(2).reason()).contains("spice_legacy_fhir_id is required");
        assertThat(lines.get(3).outcome()).as("no national_id: still valid").isNull();
    }

    @Test
    void duplicatesUnknownFieldsAndMissingType_areInvalid() {
        service = new SimpleAppSpiceLinkServiceImpl(uploads, links, new ObjectMapper(), 10);
        service.upload(json(upload("[" + recordJson(1, "") + "," + recordJson(1, "") + "," + recordJson(2, ",\"extra\":1")
                + ",{\"patient_id\":3,\"spice_legacy_fhir_id\":\"93\",\"simple_app_status\":\"SUCCESS\"},\"text\","
                + recordJson(4, ",\"national_id\":\"" + "9".repeat(41) + "\"") + "]")));

        List<PatientLine> lines = sentLines();
        assertThat(lines.get(0).outcome()).isNull();
        assertThat(lines.get(1).reason()).contains("duplicate of entry 1");
        assertThat(lines.get(2).reason()).contains("unknown field 'extra'");
        assertThat(lines.get(3).reason()).contains("fhir_resource_type is required");
        assertThat(lines.get(4).reason()).contains("not a JSON object");
        assertThat(lines.get(5).reason()).contains("national_id is longer");
    }

    @Test
    void anEmptyRecordList_isAccepted_forADistrictWithoutSpicePatients() {
        assertThat(service.upload(json(upload("[]"))).recordCount()).isZero();
    }

    @Test
    void malformedRequestsAreRefused_andNothingIsHandedOver() {
        assertCode("not json", SimpleAppIntegrationConstants.ERR_INVALID_JSON, HttpStatus.BAD_REQUEST);
        assertCode("[]", SimpleAppIntegrationConstants.ERR_NOT_AN_OBJECT, HttpStatus.BAD_REQUEST);
        assertCode("{\"partition_id\":49,\"records\":{}}", SimpleAppSpiceLinkConstants.ERR_NOT_AN_ARRAY, HttpStatus.BAD_REQUEST);
        assertCode("{\"partition_id\":\"49\",\"records\":[]}", SimpleAppIntegrationConstants.ERR_INVALID_REQUEST, HttpStatus.BAD_REQUEST);
        assertCode("{\"partition_id\":49,\"dry_run\":\"yes\",\"records\":[]}", SimpleAppIntegrationConstants.ERR_INVALID_REQUEST,
                HttpStatus.BAD_REQUEST);
        assertCode("{\"partition_id\":49,\"run_label\":\"a\",\"records\":[]}", SimpleAppIntegrationConstants.ERR_INVALID_REQUEST,
                HttpStatus.BAD_REQUEST);
        assertCode("{\"partition_id\":12,\"records\":[]}", SimpleAppIntegrationConstants.ERR_NOT_FOUND, HttpStatus.NOT_FOUND);
        assertCode(upload("[{},{},{},{}]"), SimpleAppSpiceLinkConstants.ERR_TOO_MANY_RECORDS, HttpStatus.PAYLOAD_TOO_LARGE);
        verify(links, never()).link(anyInt(), anyBoolean(), anyString(), anyList());
    }

    @Test
    void onlyASuperAdminMayUploadOrRead() {
        UserContextHolder.setUserDto(user("nurse01", "NURSE"));

        assertCode(upload("[]"), SimpleAppIntegrationConstants.ERR_FORBIDDEN, HttpStatus.FORBIDDEN);
        assertThatThrownBy(() -> service.getReport("49", null, null, null, null)).isInstanceOf(SimpleAppIntegrationException.class);
    }

    @Test
    void theReportIsTheDistrictsPatientRows() {
        SimpleAppSpiceReportResponse report = new SimpleAppSpiceReportResponse(49, "Kurigram", Map.of(), "INVALID", null, 0,
                100, List.of());
        when(uploads.report(SimpleAppSpiceReportRepository.Kind.PATIENT, 49, "Kurigram", "INVALID", null, null, null)).thenReturn(report);

        assertThat(service.getReport("49", "INVALID", null, null, null)).isSameAs(report);
        assertThatThrownBy(() -> service.getReport("abc", null, null, null, null)).isInstanceOf(SimpleAppIntegrationException.class);
    }

    private void assertCode(String body, String code, HttpStatus status) {
        byte[] request = json(body);
        assertThatThrownBy(() -> service.upload(request)).isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> {
            assertThat(e.getCode()).isEqualTo(code);
            assertThat(e.getStatus()).isEqualTo(status);
        });
    }

    @Test
    void aMissingDistrictInThePath_isRefused() {
        assertThatThrownBy(() -> service.getReport(null, null, null, null, null)).isInstanceOf(SimpleAppIntegrationException.class);
        verify(uploads, never()).report(any(), anyInt(), any(), any(), any(), any(), any());
    }
}
