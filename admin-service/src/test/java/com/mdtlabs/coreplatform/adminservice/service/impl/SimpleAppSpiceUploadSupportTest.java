package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppSpiceReportResponse;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppSpiceReportRepository;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppSpiceReportRepository.Kind;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p>
 * What the SPICE upload APIs share: the district check and the report.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
class SimpleAppSpiceUploadSupportTest {

    private SimpleAppSpiceReportRepository reports;
    private SimpleAppSpiceUploadSupport support;

    @BeforeEach
    void setUp() {
        reports = mock(SimpleAppSpiceReportRepository.class);
        support = new SimpleAppSpiceUploadSupport(reports);
    }

    @Test
    void theDistrictMustExist() {
        when(reports.districtNameOf(49)).thenReturn(Optional.of("Kurigram"));
        when(reports.districtNameOf(12)).thenReturn(Optional.empty());

        assertThat(support.requireDistrict(49)).isEqualTo("Kurigram");
        assertThatThrownBy(() -> support.requireDistrict(12))
                .isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void thePathsDistrictIsAPositiveNumber() {
        assertThat(SimpleAppSpiceUploadSupport.requirePartitionId("49")).isEqualTo(49);
        for (String bad : new String[] {null, "", "abc", "-1", "1234567890"}) {
            assertThatThrownBy(() -> SimpleAppSpiceUploadSupport.requirePartitionId(bad)).isInstanceOf(SimpleAppIntegrationException.class);
        }
    }

    @Test
    void theReportCombinesTheCountsAndAPageOfRows() {
        SimpleAppSpiceReportResponse.Row row = new SimpleAppSpiceReportResponse.Row(1, "92", "Patient/5", "92", "INVALID", "CONFLICT", "m", "t");
        when(reports.statusCounts(Kind.PATIENT, 49)).thenReturn(Map.of("INVALID:CONFLICT", 1L));
        when(reports.rows(Kind.PATIENT, 49, "INVALID", "CONFLICT", 0, SimpleAppSpiceLinkConstants.DEFAULT_ROW_LIMIT)).thenReturn(List.of(row));

        SimpleAppSpiceReportResponse report = support.report(Kind.PATIENT, 49, "Kurigram", " invalid ", "conflict", null, null);

        assertThat(report).isEqualTo(new SimpleAppSpiceReportResponse(49, "Kurigram", Map.of("INVALID:CONFLICT", 1L),
                "INVALID", "CONFLICT", 0, SimpleAppSpiceLinkConstants.DEFAULT_ROW_LIMIT, List.of(row)));
    }

    @Test
    void badPagingOrFilters_areRefused_beforeAnyRead() {
        assertThatThrownBy(() -> support.report(Kind.FACILITY, 49, "K", null, null, -1, null)).isInstanceOf(SimpleAppIntegrationException.class);
        assertThatThrownBy(() -> support.report(Kind.FACILITY, 49, "K", null, null, 0, 0)).isInstanceOf(SimpleAppIntegrationException.class);
        assertThatThrownBy(() -> support.report(Kind.FACILITY, 49, "K", null, null, 0, SimpleAppSpiceLinkConstants.MAX_ROW_LIMIT + 1))
                .isInstanceOf(SimpleAppIntegrationException.class);
        assertThatThrownBy(() -> support.report(Kind.FACILITY, 49, "K", "LINKED", null, null, null)).isInstanceOf(SimpleAppIntegrationException.class);
        assertThatThrownBy(() -> support.report(Kind.FACILITY, 49, "K", null, "no match!", null, null))
                .isInstanceOf(SimpleAppIntegrationException.class);
        verify(reports, never()).rows(any(), anyInt(), any(), any(), anyInt(), anyInt());
    }
}
