package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceFacilityConstants;
import com.mdtlabs.coreplatform.adminservice.repository.SpiceFacilityLinkRepository.ActiveFacility;
import com.mdtlabs.coreplatform.adminservice.repository.SpiceFacilityLinkRepository.UhisFacility;
import com.mdtlabs.coreplatform.adminservice.service.impl.SimpleAppSpiceFacilityServiceImpl.SiteLine;
import com.mdtlabs.coreplatform.adminservice.service.impl.SpiceFacilityResolver.Decision;

import static org.assertj.core.api.Assertions.assertThat;

/** The SPICE facility name-matching rules, with the district's facilities passed in. */
class SpiceFacilityResolverTest {

    private static final UhisFacility ULIPUR = new UhisFacility(11, "Ulipur UHC", "600");
    private static final UhisFacility CHILMARI = new UhisFacility(12, "Chilmari Upazila Health Complex (UHC)", "601");

    private final SpiceFacilityResolver resolver = new SpiceFacilityResolver();

    @Test
    void anExactName_andTheMigrationNormalisation_linkTheSite() {
        Decision d = only(site(1, "chilmari - health_complex/UHC.", "c3-org", "SUCCESS"), List.of(ULIPUR, CHILMARI));

        assertThat(d.outcome()).isEqualTo(SimpleAppSpiceFacilityConstants.OUTCOME_LINKED);
        assertThat(d.uhisOrganizationId()).isEqualTo("601");
        assertThat(SpiceFacilityResolver.normalize("  Chilmari Upazila Health Complex (UHC) ")).isEqualTo("chilmari health complex uhc");
        assertThat(SpiceFacilityResolver.normalize(null)).isEmpty();
    }

    @Test
    void noName_severalNames_andAMissingOrganization_areRefused() {
        assertThat(only(site(1, "Unknown CC", "u", "SUCCESS"), List.of(ULIPUR)).outcome())
                .isEqualTo(SimpleAppSpiceFacilityConstants.OUTCOME_NO_MATCH);
        UhisFacility twin = new UhisFacility(14, "ulipur (uhc)", "603");
        assertThat(only(site(1, "Ulipur UHC", "a1", "SUCCESS"), List.of(ULIPUR, twin)).outcome())
                .isEqualTo(SimpleAppSpiceFacilityConstants.OUTCOME_MULTIPLE_MATCHES);
        assertThat(only(site(1, "Ulipur UHC", "a1", "SUCCESS"), List.of(new UhisFacility(15, "Ulipur UHC", null))).outcome())
                .isEqualTo(SimpleAppSpiceFacilityConstants.OUTCOME_NO_UHIS_ORGANIZATION);
    }

    @Test
    void aRepeatedId_anExistingMapping_andAFailureStatus_followTheOldRules() {
        List<Decision> both = resolver.resolve(List.of(site(1, "Ulipur UHC", "dup", "SUCCESS"), site(2, "Chilmari Health Complex UHC", "dup", "SUCCESS")),
                lookups(List.of(ULIPUR, CHILMARI), Map.of(), Map.of()));
        assertThat(both).extracting(Decision::outcome).containsExactly(SimpleAppSpiceFacilityConstants.OUTCOME_CONFLICT,
                SimpleAppSpiceFacilityConstants.OUTCOME_CONFLICT);

        Decision taken = resolver.resolve(List.of(site(1, "Ulipur UHC", "new-org", "SUCCESS")),
                lookups(List.of(ULIPUR), Map.of("Organization/600", new ActiveFacility("Organization/600", "old-org")), Map.of())).get(0);
        assertThat(taken.outcome()).isEqualTo(SimpleAppSpiceFacilityConstants.OUTCOME_CONFLICT);

        Decision again = resolver.resolve(List.of(site(1, "Ulipur UHC", "a1b2-org", "failure")),
                lookups(List.of(ULIPUR), Map.of("Organization/600", new ActiveFacility("Organization/600", "a1b2-org")),
                        Map.of("a1b2-org", new ActiveFacility("Organization/600", "a1b2-org")))).get(0);
        assertThat(again.outcome()).isEqualTo(SimpleAppSpiceFacilityConstants.OUTCOME_ALREADY_LINKED);
        assertThat(again.warning()).isEqualTo(SimpleAppSpiceFacilityConstants.WARNING_SPICE_SITE_STATUS_FAILURE);
    }

    private Decision only(SiteLine row, List<UhisFacility> facilities) {
        return resolver.resolve(List.of(row), lookups(facilities, Map.of(), Map.of())).get(0);
    }

    private SpiceFacilityResolver.Lookups lookups(List<UhisFacility> facilities, Map<String, ActiveFacility> byOrganization,
            Map<String, ActiveFacility> bySimpleApp) {
        return new SpiceFacilityResolver.Lookups(facilities, Set.of("600", "601", "602"),
                reference -> Optional.ofNullable(byOrganization.get(reference)), id -> Optional.ofNullable(bySimpleApp.get(id)));
    }

    private static SiteLine site(int line, String name, String organizationId, String status) {
        return new SiteLine(line, 700L + line, name, organizationId, status, null, null);
    }
}
