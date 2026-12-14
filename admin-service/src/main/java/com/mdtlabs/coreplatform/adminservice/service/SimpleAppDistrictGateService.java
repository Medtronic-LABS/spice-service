package com.mdtlabs.coreplatform.adminservice.service;

import java.util.List;

import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppDistrictGateResponse;

/**
 * <p>
 * The SimpleApp district gate and migration cutoff: per district (FHIR partition = district code) go-live control of the
 * synchronisation that fhir-server's outbox worker checks before it sends anything (no gate means HOLD), and the district's
 * migration cutoff that separates migrated history (never sent) from new data (no cutoff means clinical work is held).
 * </p>
 *
 * @author UHIS Team
 * @since Nov 24, 2026
 */
public interface SimpleAppDistrictGateService {

    /**
     * <p>
     * Creates or changes the gate and/or the migration cutoff of one district. Idempotent (the same mode and cutoff again write
     * nothing), audited per change, one transaction. Going LIVE releases the outbox rows the gate parked; going to HOLD touches no
     * outbox row; setting the cutoff releases the rows held because the district had none.
     * </p>
     *
     * @param partitionId the district's FHIR partition id (its district code), as given in the path
     * @param body        JSON {@code {"mode": "LIVE"|"HOLD", "migration_cutoff": "2026-06-17T23:59:59Z", "reason": "...",
     *                    "district_code": "..." (optional)}}: {@code mode}, {@code migration_cutoff} or both
     * @return the gate after the call, with {@code changed} and {@code released_rows}
     */
    SimpleAppDistrictGateResponse setGate(String partitionId, byte[] body);

    /**
     * <p>
     * Creates the gate of a district that has none yet (audited, one transaction; LIVE releases what the missing gate held).
     * Refused with 409 {@code GATE_EXISTS} when the district already has a gate: change that one with {@link #setGate}.
     * </p>
     *
     * @param body JSON {@code {"partition_id": 47, "mode": "LIVE"|"HOLD", "reason": "...", "migration_cutoff": "..." (optional),
     *             "district_code": "..." (optional)}}
     * @return the created gate, with {@code changed=true} and {@code released_rows}
     */
    SimpleAppDistrictGateResponse createGate(byte[] body);

    /**
     * @return every district with a gate or a cutoff, by partition id
     */
    List<SimpleAppDistrictGateResponse> getGates();
}
