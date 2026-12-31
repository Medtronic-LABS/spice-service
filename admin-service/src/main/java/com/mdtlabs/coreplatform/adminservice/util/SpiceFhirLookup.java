package com.mdtlabs.coreplatform.adminservice.util;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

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
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;

import feign.FeignException;
import feign.RetryableException;

/**
 * <p>
 * The FHIR reads of the SPICE uploads, through fhir-mapper (the only service that talks to fhir-server). fhir-mapper owns
 * the FHIR search, the identifier systems and the district partition; this sends the ids in batches of
 * {@link SimpleAppSpiceLinkConstants#SPICE_LOOKUP_REQUEST_SIZE} (patients and members) or {@code organization-lookup-request-size}
 * (Organizations) and merges the answers. Nothing is written. A lookup that
 * fails fails the whole upload before anything is stored.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
@Component
public class SpiceFhirLookup {

    /**
     * @param patientsByMarker     SPICE patient id to the UHIS Patient ids whose member carries it (absent when none)
     * @param nationalIdsByPatient UHIS Patient id to its national ids
     * @param membersByMarker      SPICE patient id to the UHIS members that carry it, also when no Patient links to the member
     */
    public record PatientMatches(Map<String, Set<String>> patientsByMarker, Map<String, Set<String>> nationalIdsByPatient,
            Map<String, Set<String>> membersByMarker) {
    }

    /**
     * @param byId                 UHIS member id to the member; absent when it does not exist in the district
     * @param nationalIdsByPatient the national ids of the members' Patients
     */
    public record Members(Map<String, Member> byId, Map<String, Set<String>> nationalIdsByPatient) {
    }

    private final FhirServiceApiInterface fhirMapper;
    private final int organizationRequestSize;

    /**
     * @param organizationRequestSize ids per live-Organization call, 1 to
     *                                {@link SimpleAppSpiceLinkConstants#SPICE_LOOKUP_MAX_REQUEST_SIZE}; anything else stops the start
     */
    public SpiceFhirLookup(FhirServiceApiInterface fhirMapper,
            @Value(SimpleAppSpiceLinkConstants.PROP_ORGANIZATION_LOOKUP_REQUEST_SIZE) int organizationRequestSize) {
        if (organizationRequestSize < 1 || organizationRequestSize > SimpleAppSpiceLinkConstants.SPICE_LOOKUP_MAX_REQUEST_SIZE) {
            throw new IllegalArgumentException(SimpleAppSpiceLinkConstants.MSG_ORGANIZATION_LOOKUP_REQUEST_SIZE + organizationRequestSize);
        }
        this.fhirMapper = fhirMapper;
        this.organizationRequestSize = organizationRequestSize;
    }

    /** Every UHIS Patient of the district whose member carries each SPICE patient id, and their national ids. */
    public PatientMatches patientsByBaseEntityId(int partitionId, Collection<String> markers) {
        Map<String, Set<String>> patients = new HashMap<>();
        Map<String, Set<String>> nationalIds = new HashMap<>();
        Map<String, Set<String>> members = new HashMap<>();
        for (List<String> batch : batches(markers, SimpleAppSpiceLinkConstants.SPICE_LOOKUP_REQUEST_SIZE)) {
            SpicePatientLookupResponse answer = call(() -> fhirMapper.spicePatientsByBaseEntityId(CommonUtil.getAuthToken(),
                    CommonUtil.getAuthCookie(), client(), new SpicePatientLookupRequest(String.valueOf(partitionId), batch)));
            merge(answer == null ? null : answer.patientIdsByBaseEntityId(), patients);
            merge(answer == null ? null : answer.nationalIdsByPatientId(), nationalIds);
            merge(answer == null ? null : answer.memberIdsByBaseEntityId(), members);
        }
        return new PatientMatches(patients, nationalIds, members);
    }

    /** The given UHIS members (RelatedPerson ids) as they are in the district, with the Patients that link to them. */
    public Members membersById(int partitionId, Collection<String> memberIds) {
        Map<String, Member> members = new HashMap<>();
        Map<String, Set<String>> nationalIds = new HashMap<>();
        for (List<String> batch : batches(memberIds, SimpleAppSpiceLinkConstants.SPICE_LOOKUP_REQUEST_SIZE)) {
            SpiceMemberLookupResponse answer = call(() -> fhirMapper.spiceMembersById(CommonUtil.getAuthToken(), CommonUtil.getAuthCookie(),
                    client(), new SpiceMemberLookupRequest(String.valueOf(partitionId), batch)));
            if (answer != null && answer.members() != null) {
                members.putAll(answer.members());
            }
            merge(answer == null ? null : answer.nationalIdsByPatientId(), nationalIds);
        }
        return new Members(members, nationalIds);
    }

    /** The given Organization ids (no {@code Organization/} prefix) that the FHIR server still serves. */
    public Set<String> liveOrganizationIds(Collection<String> organizationIds) {
        Set<String> live = new HashSet<>();
        for (List<String> batch : batches(organizationIds, organizationRequestSize)) {
            SpiceOrganizationLookupResponse answer = call(() -> fhirMapper.spiceLiveOrganizations(CommonUtil.getAuthToken(),
                    CommonUtil.getAuthCookie(), client(), new SpiceOrganizationLookupRequest(batch)));
            if (answer != null && answer.liveOrganizationIds() != null) {
                live.addAll(answer.liveOrganizationIds());
            }
        }
        return live;
    }

    private static <T> T call(Supplier<T> lookup) {
        try {
            return lookup.get();
        } catch (RetryableException _) {
            Logger.logError("fhir-mapper could not be reached or did not answer in time for a SPICE lookup");
            throw new SimpleAppIntegrationException(HttpStatus.SERVICE_UNAVAILABLE, SimpleAppSpiceLinkConstants.ERR_FHIR_SERVICE,
                    "fhir-mapper could not be reached or did not answer in time; repeating the upload is safe");
        } catch (FeignException e) {
            Logger.logError("fhir-mapper refused a SPICE lookup with HTTP " + e.status());
            throw new SimpleAppIntegrationException(HttpStatus.BAD_GATEWAY, SimpleAppSpiceLinkConstants.ERR_FHIR_SERVICE,
                    "fhir-mapper could not complete the FHIR lookup (HTTP " + e.status() + "); nothing was stored");
        }
    }

    private static void merge(Map<String, Set<String>> from, Map<String, Set<String>> into) {
        if (from == null) {
            return;
        }
        from.forEach((key, values) -> {
            if (key != null && values != null) {
                into.computeIfAbsent(key, k -> new HashSet<>()).addAll(values);
            }
        });
    }

    private static List<List<String>> batches(Collection<String> ids, int size) {
        Set<String> distinct = new LinkedHashSet<>();
        if (ids != null) {
            ids.stream().filter(Objects::nonNull).map(String::trim).filter(id -> !id.isEmpty()).forEach(distinct::add);
        }
        List<String> all = new ArrayList<>(distinct);
        List<List<String>> batches = new ArrayList<>();
        for (int from = 0; from < all.size(); from += size) {
            batches.add(new ArrayList<>(all.subList(from, Math.min(all.size(), from + size))));
        }
        return batches;
    }

    private static String client() {
        UserContextDTO user = UserContextHolder.getUserDto();
        return user == null ? null : user.getClient();
    }
}
