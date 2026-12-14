package com.mdtlabs.coreplatform.adminservice.util;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import com.mdtlabs.coreplatform.adminservice.repository.FakeJdbc;

import static org.assertj.core.api.Assertions.assertThat;

/** One release statement per chunk of blocker markers, matching whole {@code (...)} tokens of BLOCKED rows only. */
class SimpleAppBlockedReleaseTest {

    private final FakeJdbc jdbc = new FakeJdbc();
    private final NamedParameterJdbcTemplate template = new NamedParameterJdbcTemplate(jdbc.dataSource());

    @Test
    void markersAreReleasedInOneStatementPerChunk_andTheCountsAreAdded() {
        jdbc.updates(4, 1);

        int released = SimpleAppBlockedRelease.release(template, Arrays.asList("(Patient/1)", "(Patient/2)", null, "(Patient/1)", "(Patient/3)"), 2);

        assertThat(released).isEqualTo(5);
        assertThat(jdbc.calls()).hasSize(2);
        assertThat(jdbc.call(0).values()).containsExactly("(Patient/1)", "(Patient/2)");
        assertThat(jdbc.call(1).values()).containsExactly("(Patient/3)");
    }

    @Test
    void theStatementMatchesTheTokensOfBlockedRows_andResetsThemToPending() {
        SimpleAppBlockedRelease.release(template, List.of("(Organization/888341)"), 1000);

        assertThat(jdbc.last().sql()).startsWith("UPDATE simple_app_integration_outbox o SET status = 'PENDING'")
                .contains("retry_count = 0").contains("last_error = NULL")
                .contains("regexp_matches(b.last_error, '\\([^()]+\\)', 'g')")
                .contains("b.status = 'BLOCKED' AND t.token[1] IN (?)")
                .endsWith("AND o.status = 'BLOCKED'")
                .doesNotContain("position(");
    }

    @Test
    void noMarkers_noStatement() {
        assertThat(SimpleAppBlockedRelease.release(template, List.of(), 1000)).isZero();
        assertThat(jdbc.calls()).isEmpty();
    }
}
