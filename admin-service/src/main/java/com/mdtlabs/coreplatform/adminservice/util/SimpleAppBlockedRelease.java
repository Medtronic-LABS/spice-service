package com.mdtlabs.coreplatform.adminservice.util;

import java.util.Collection;
import java.util.List;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppDistrictGateConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;

/**
 * <p>
 * Moves the BLOCKED outbox rows parked on any of many blockers back to PENDING, in one statement per {@code batchSize} markers.
 * A marker is a blocker token such as {@code (Patient/600)} that the worker wrote into {@code last_error}.
 * </p>
 * <p>
 * Each BLOCKED row's {@code (...)} tokens are extracted once and matched against the batch's markers (a hashed {@code IN}), so a
 * statement reads the BLOCKED rows once, whatever the number of markers. Releasing one marker at a time instead scanned every
 * BLOCKED row per marker: O(markers x BLOCKED) during a migration. Matching a whole token is the same as the earlier substring
 * match, because a marker is itself a complete {@code (...)} token.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 08, 2026
 */
public final class SimpleAppBlockedRelease {

    private static final String P_MARKERS = "markers";
    private static final String RELEASE_SQL = "UPDATE " + SimpleAppDistrictGateConstants.OUTBOX_TABLE + " o SET status = '"
            + SimpleAppDistrictGateConstants.OUTBOX_PENDING + "', retry_count = 0, next_retry_at = now(), last_error = NULL, updated_at = now()"
            + " FROM (SELECT DISTINCT b.outbox_id FROM " + SimpleAppDistrictGateConstants.OUTBOX_TABLE + " b"
            + " CROSS JOIN LATERAL regexp_matches(b.last_error, '" + SimpleAppSpiceLinkConstants.BLOCKER_TOKEN_PATTERN + "', 'g') AS t(token)"
            + " WHERE b.status = '" + SimpleAppDistrictGateConstants.OUTBOX_BLOCKED + "' AND t.token[1] IN (:" + P_MARKERS + ")) hit"
            + " WHERE o.outbox_id = hit.outbox_id AND o.status = '" + SimpleAppDistrictGateConstants.OUTBOX_BLOCKED + "'";

    private SimpleAppBlockedRelease() {
    }

    /**
     * @param markers   blocker tokens, e.g. {@code (Patient/600)}; duplicates and nulls are ignored
     * @param batchSize the most markers per statement, at least 1
     * @return the number of rows moved back to PENDING
     */
    public static int release(NamedParameterJdbcTemplate jdbc, Collection<String> markers, int batchSize) {
        int released = 0;
        for (List<String> chunk : SimpleAppBatches.chunks(markers, batchSize)) {
            released += jdbc.update(RELEASE_SQL, new MapSqlParameterSource(P_MARKERS, chunk));
        }
        return released;
    }
}
