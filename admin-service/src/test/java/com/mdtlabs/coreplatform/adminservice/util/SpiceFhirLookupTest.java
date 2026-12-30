package com.mdtlabs.coreplatform.adminservice.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;

import com.mdtlabs.coreplatform.adminservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.adminservice.model.dto.SpiceMemberLookupRequest;
import com.mdtlabs.coreplatform.adminservice.model.dto.SpiceMemberLookupResponse;
import com.mdtlabs.coreplatform.adminservice.model.dto.SpiceMemberLookupResponse.Member;
import com.mdtlabs.coreplatform.adminservice.model.dto.SpiceOrganizationLookupRequest;
import com.mdtlabs.coreplatform.adminservice.model.dto.SpiceOrganizationLookupResponse;
import com.mdtlabs.coreplatform.adminservice.model.dto.SpicePatientLookupRequest;
import com.mdtlabs.coreplatform.adminservice.model.dto.SpicePatientLookupResponse;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;

import feign.FeignException;
import feign.Request;
import feign.RetryableException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p>
 * The SPICE uploads read FHIR through fhir-mapper: the district code and the ids in batches, the answers merged, and a
 * failed or unreachable fhir-mapper turned into 502 / 503.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
class SpiceFhirLookupTest {

    private final FhirServiceApiInterface fhirMapper = mock(FhirServiceApiInterface.class);
    private static final int ORGANIZATION_REQUEST_SIZE = 100;

    private final SpiceFhirLookup lookup = new SpiceFhirLookup(fhirMapper, ORGANIZATION_REQUEST_SIZE);

    @BeforeEach
    void signIn() {
        UserContextDTO user = new UserContextDTO();
        user.setClient("web");
        UserContextHolder.setUserDto(user);
    }

    @AfterEach
    void clear() {
        UserContextHolder.setUserDto(null);
    }

    private static Request request() {
        return Request.create(Request.HttpMethod.POST, "http://fhir-mapper/spice-link", Map.of(), null, null, null);
    }

    @Test
    void patientsAreLookedUpInTheDistrict_withTheCallersClient_andTheNationalIdsComeBackWithThem() {
        when(fhirMapper.spicePatientsByBaseEntityId(any(), any(), eq("web"), any())).thenReturn(new SpicePatientLookupResponse(
                Map.of("43846", Set.of("600")), Map.of("600", Set.of("4191964792")), Map.of("43846", Set.of("501"), "43847", Set.of("502"))));

        SpiceFhirLookup.PatientMatches matches = lookup.patientsByBaseEntityId(49, List.of("43846", " 43846 ", "", "43847"));

        assertThat(matches.patientsByMarker()).containsEntry("43846", Set.of("600")).doesNotContainKey("43847");
        assertThat(matches.nationalIdsByPatient()).containsEntry("600", Set.of("4191964792"));
        assertThat(matches.membersByMarker()).containsEntry("43847", Set.of("502"));
        ArgumentCaptor<SpicePatientLookupRequest> sent = ArgumentCaptor.forClass(SpicePatientLookupRequest.class);
        verify(fhirMapper).spicePatientsByBaseEntityId(any(), any(), eq("web"), sent.capture());
        assertThat(sent.getValue().districtCode()).isEqualTo("49");
        assertThat(sent.getValue().baseEntityIds()).containsExactly("43846", "43847");
    }

    @Test
    void aLargeDistrictIsSentInBatches_andTheAnswersAreMerged() {
        List<String> ids = new ArrayList<>(IntStream.range(0, SimpleAppSpiceLinkConstants.SPICE_LOOKUP_REQUEST_SIZE + 1)
                .mapToObj(String::valueOf).toList());
        when(fhirMapper.spicePatientsByBaseEntityId(any(), any(), any(), any()))
                .thenReturn(new SpicePatientLookupResponse(Map.of("0", Set.of("1")), Map.of(), Map.of("0", Set.of("8"))))
                .thenReturn(new SpicePatientLookupResponse(Map.of("0", Set.of("2")), null, null));

        SpiceFhirLookup.PatientMatches matches = lookup.patientsByBaseEntityId(49, ids);

        verify(fhirMapper, times(2)).spicePatientsByBaseEntityId(any(), any(), any(), any());
        assertThat(matches.patientsByMarker().get("0")).containsExactlyInAnyOrder("1", "2");
    }

    @Test
    void membersAreLookedUpInTheDistrict_inBatches_andMerged() {
        List<String> ids = new ArrayList<>(IntStream.range(0, SimpleAppSpiceLinkConstants.SPICE_LOOKUP_REQUEST_SIZE + 1)
                .mapToObj(String::valueOf).toList());
        Member first = new Member(true, Set.of(), Set.of("600"));
        Member second = new Member(false, Set.of("9"), Set.of());
        when(fhirMapper.spiceMembersById(any(), any(), eq("web"), any()))
                .thenReturn(new SpiceMemberLookupResponse(Map.of("0", first), Map.of("600", Set.of("4191964792"))))
                .thenReturn(new SpiceMemberLookupResponse(Map.of("500", second), null));

        SpiceFhirLookup.Members members = lookup.membersById(49, ids);

        assertThat(members.byId()).containsOnly(Map.entry("0", first), Map.entry("500", second));
        assertThat(members.nationalIdsByPatient()).containsOnly(Map.entry("600", Set.of("4191964792")));
        ArgumentCaptor<SpiceMemberLookupRequest> sent = ArgumentCaptor.forClass(SpiceMemberLookupRequest.class);
        verify(fhirMapper, times(2)).spiceMembersById(any(), any(), eq("web"), sent.capture());
        assertThat(sent.getAllValues()).allSatisfy(request -> assertThat(request.districtCode()).isEqualTo("49"))
                .extracting(request -> request.memberIds().size()).containsExactly(SimpleAppSpiceLinkConstants.SPICE_LOOKUP_REQUEST_SIZE, 1);
    }

    @Test
    void noMemberIds_noCall_anEmptyAnswerIsNoMember_andAnUnreachableFhirMapperFailsTheUpload() {
        assertThat(lookup.membersById(49, List.of()).byId()).isEmpty();
        verify(fhirMapper, never()).spiceMembersById(any(), any(), any(), any());

        List<String> one = List.of("1");
        when(fhirMapper.spiceMembersById(any(), any(), any(), any())).thenReturn(null)
                .thenReturn(new SpiceMemberLookupResponse(null, null))
                .thenThrow(new RetryableException(-1, "connect timed out", Request.HttpMethod.POST, (Long) null, request()));
        assertThat(lookup.membersById(49, one).byId()).isEmpty();
        assertThat(lookup.membersById(49, one).byId()).isEmpty();
        assertThatThrownBy(() -> lookup.membersById(49, one)).isInstanceOfSatisfying(SimpleAppIntegrationException.class,
                e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }

    @Test
    void organizations_areSentInTheirOwnSmallerBatches_soOneMapperCallStaysInsideTheReadTimeout() {
        List<String> ids = new ArrayList<>(IntStream.range(0, ORGANIZATION_REQUEST_SIZE * 2 + 1).mapToObj(String::valueOf).toList());
        when(fhirMapper.spiceLiveOrganizations(any(), any(), any(), any()))
                .thenReturn(new SpiceOrganizationLookupResponse(Set.of("0")))
                .thenReturn(new SpiceOrganizationLookupResponse(Set.of("150")))
                .thenReturn(new SpiceOrganizationLookupResponse(null));

        Set<String> live = lookup.liveOrganizationIds(ids);

        ArgumentCaptor<SpiceOrganizationLookupRequest> sent = ArgumentCaptor.forClass(SpiceOrganizationLookupRequest.class);
        verify(fhirMapper, times(3)).spiceLiveOrganizations(any(), any(), any(), sent.capture());
        assertThat(sent.getAllValues()).extracting(request -> request.organizationIds().size())
                .containsExactly(ORGANIZATION_REQUEST_SIZE, ORGANIZATION_REQUEST_SIZE, 1);
        assertThat(live).containsExactlyInAnyOrder("0", "150");
    }

    @Test
    void patients_keepTheirOwnBatchSize_independentOfTheOrganizationOne() {
        List<String> ids = new ArrayList<>(IntStream.range(0, SimpleAppSpiceLinkConstants.SPICE_LOOKUP_REQUEST_SIZE)
                .mapToObj(String::valueOf).toList());
        when(fhirMapper.spicePatientsByBaseEntityId(any(), any(), any(), any())).thenReturn(new SpicePatientLookupResponse(Map.of(), Map.of(), Map.of()));

        lookup.patientsByBaseEntityId(49, ids);

        verify(fhirMapper, times(1)).spicePatientsByBaseEntityId(any(), any(), any(), any());
    }

    @Test
    void anOrganizationBatchSizeOutsideWhatFhirMapperAccepts_stopsTheStart() {
        for (int size : new int[] {0, -1, SimpleAppSpiceLinkConstants.SPICE_LOOKUP_MAX_REQUEST_SIZE + 1}) {
            assertThatThrownBy(() -> new SpiceFhirLookup(fhirMapper, size)).isInstanceOf(IllegalArgumentException.class)
                    .hasMessage(SimpleAppSpiceLinkConstants.MSG_ORGANIZATION_LOOKUP_REQUEST_SIZE + size);
        }
        assertThat(new SpiceFhirLookup(fhirMapper, SimpleAppSpiceLinkConstants.SPICE_LOOKUP_MAX_REQUEST_SIZE)).isNotNull();
    }

    @Test
    void noIds_noCall() {
        assertThat(lookup.patientsByBaseEntityId(49, List.of()).patientsByMarker()).isEmpty();
        assertThat(lookup.liveOrganizationIds(List.of())).isEmpty();
        verify(fhirMapper, never()).spicePatientsByBaseEntityId(any(), any(), any(), any());
        verify(fhirMapper, never()).spiceLiveOrganizations(any(), any(), any(), any());
    }

    @Test
    void liveOrganizationsAreAskedOfFhirMapper() {
        when(fhirMapper.spiceLiveOrganizations(any(), any(), any(), any())).thenReturn(new SpiceOrganizationLookupResponse(Set.of("888341")));

        assertThat(lookup.liveOrganizationIds(List.of("888341", "888342"))).containsExactly("888341");
        ArgumentCaptor<SpiceOrganizationLookupRequest> sent = ArgumentCaptor.forClass(SpiceOrganizationLookupRequest.class);
        verify(fhirMapper).spiceLiveOrganizations(any(), any(), any(), sent.capture());
        assertThat(sent.getValue().organizationIds()).containsExactly("888341", "888342");
    }

    @Test
    void anEmptyAnswer_isNoMatch() {
        when(fhirMapper.spicePatientsByBaseEntityId(any(), any(), any(), any())).thenReturn(null);
        when(fhirMapper.spiceLiveOrganizations(any(), any(), any(), any())).thenReturn(new SpiceOrganizationLookupResponse(null));

        assertThat(lookup.patientsByBaseEntityId(49, List.of("1")).patientsByMarker()).isEmpty();
        assertThat(lookup.liveOrganizationIds(List.of("1"))).isEmpty();
    }

    @Test
    void anUnreachableFhirMapper_is503_andARefusal_is502() {
        List<String> one = List.of("1");
        when(fhirMapper.spicePatientsByBaseEntityId(any(), any(), any(), any()))
                .thenThrow(new RetryableException(-1, "connect timed out", Request.HttpMethod.POST, (Long) null, request()));
        when(fhirMapper.spiceLiveOrganizations(any(), any(), any(), any()))
                .thenThrow(FeignException.errorStatus("spiceLiveOrganizations", feign.Response.builder().status(500).reason("boom")
                        .request(request()).headers(Map.of()).build()));

        assertThatThrownBy(() -> lookup.patientsByBaseEntityId(49, one)).isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> {
            assertThat(e.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
            assertThat(e.getCode()).isEqualTo(SimpleAppSpiceLinkConstants.ERR_FHIR_SERVICE);
        });
        assertThatThrownBy(() -> lookup.liveOrganizationIds(one))
                .isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY));
    }
}
