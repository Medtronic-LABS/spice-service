package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppDistrictGateConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppIntegrationConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppDistrictGateResponse;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppDistrictGateRepository;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppDistrictGateRepository.Gate;
import com.mdtlabs.coreplatform.adminservice.service.SimpleAppDistrictGateService;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppAuditLogger;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppOperatorAccess;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;

/**
 * <p>
 * Implementation of {@link SimpleAppDistrictGateService}, with the same rules as fhir-server's {@code DistrictGateService} and
 * {@code DistrictCutoffService} (which still own the meaning of the gate and the cutoff). A district is keyed by FHIR partition
 * id, which in UHIS is the district code. A change locks the district row and, in one transaction, writes what changed with one
 * audit row per change (GATE: previous and new mode; CUTOFF: previous and new cutoff; actor, reason, rows released). The same
 * mode and cutoff again (and no new label) write nothing.
 * <ul>
 *   <li>Going LIVE releases the outbox rows the gate parked ({@code (partition:N)}).</li>
 *   <li>Setting the cutoff releases the rows held because the district had none ({@code (cutoff:N)}). Moving an existing cutoff
 *       releases no EXCLUDED row (as in fhir-server): rows a corrected cutoff no longer covers are reprocessed explicitly. A
 *       cutoff in the future is refused: it would turn new data into history.</li>
 * </ul>
 * fhir-server's worker re-checks every other prerequisite before it sends a released row. The actor is the authenticated user.
 * Without a district code the district's name is used as the label, and a partition id that is no district is refused, so a
 * typo cannot open a gate nobody meant.
 * </p>
 *
 * @author UHIS Team
 * @since Nov 24, 2026
 */
@Service
public class SimpleAppDistrictGateServiceImpl implements SimpleAppDistrictGateService {

    private static final String FIELD = "Field '";

    private final SimpleAppDistrictGateRepository repository;
    private final ObjectMapper objectMapper;
    private final SimpleAppAuditLogger auditLogger;

    public SimpleAppDistrictGateServiceImpl(SimpleAppDistrictGateRepository repository, ObjectMapper objectMapper,
            SimpleAppAuditLogger auditLogger) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.auditLogger = auditLogger;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public SimpleAppDistrictGateResponse setGate(String partitionId, byte[] body) {
        String actor = SimpleAppOperatorAccess.requireSuperAdmin(SimpleAppDistrictGateConstants.MAX_ACTOR_LENGTH);
        int partition = partition(partitionId);
        JsonNode request = parse(body, SimpleAppDistrictGateConstants.REQUEST_FIELDS);
        String mode = optionalMode(request);
        Instant cutoff = optionalCutoff(request);
        if (mode == null && cutoff == null) {
            throw invalid("Give 'mode' (" + SimpleAppDistrictGateConstants.MODE_LIVE + " or " + SimpleAppDistrictGateConstants.MODE_HOLD
                    + "), '" + SimpleAppDistrictGateConstants.FIELD_MIGRATION_CUTOFF + "' (an ISO-8601 instant), or both");
        }
        String reason = requireText(request, SimpleAppDistrictGateConstants.FIELD_REASON, SimpleAppDistrictGateConstants.MAX_REASON_LENGTH);
        String label = optionalText(request, SimpleAppDistrictGateConstants.FIELD_DISTRICT_CODE,
                SimpleAppDistrictGateConstants.MAX_DISTRICT_CODE_LENGTH);
        String districtName = requireDistrictName(partition);

        Gate current = repository.findForUpdate(partition).orElse(null);
        String newLabel = label;
        if (newLabel == null) {
            newLabel = current != null && current.districtCode() != null ? current.districtCode() : labelOf(districtName);
        }
        Step step = new Step(current, false, 0);
        if (cutoff != null) {
            step = step.then(applyCutoff(partition, step.district(), cutoff, newLabel, actor, reason));
        }
        if (mode != null) {
            step = step.then(applyMode(partition, step.district(), mode, newLabel, actor, reason));
        }
        return response(step.district(), step.changed(), step.released());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public SimpleAppDistrictGateResponse createGate(byte[] body) {
        String actor = SimpleAppOperatorAccess.requireSuperAdmin(SimpleAppDistrictGateConstants.MAX_ACTOR_LENGTH);
        JsonNode request = parse(body, SimpleAppDistrictGateConstants.CREATE_FIELDS);
        int partition = requirePartition(request);
        String mode = optionalMode(request);
        if (mode == null) {
            throw invalid("Field 'mode' is required: " + SimpleAppDistrictGateConstants.MODE_LIVE + " or "
                    + SimpleAppDistrictGateConstants.MODE_HOLD);
        }
        Instant cutoff = optionalCutoff(request);
        String reason = requireText(request, SimpleAppDistrictGateConstants.FIELD_REASON, SimpleAppDistrictGateConstants.MAX_REASON_LENGTH);
        String label = optionalText(request, SimpleAppDistrictGateConstants.FIELD_DISTRICT_CODE,
                SimpleAppDistrictGateConstants.MAX_DISTRICT_CODE_LENGTH);
        String districtName = requireDistrictName(partition);
        Gate gate = repository.insertIfAbsent(partition, label != null ? label : labelOf(districtName), mode, actor, reason)
                .orElseThrow(() -> new SimpleAppIntegrationException(HttpStatus.CONFLICT, SimpleAppDistrictGateConstants.ERR_GATE_EXISTS,
                        "District " + partition + " already has a gate: change it with PUT "
                                + SimpleAppDistrictGateConstants.BASE_PATH + "/" + partition));
        Step step = new Step(gate, false, 0).then(modeWritten(gate, null, actor, reason));
        if (cutoff != null) {
            step = step.then(applyCutoff(partition, step.district(), cutoff, gate.districtCode(), actor, reason));
        }
        return response(step.district(), step.changed(), step.released());
    }

    /** The district row after a step, whether the step wrote anything, and the outbox rows released so far. */
    private record Step(Gate district, boolean changed, int released) {

        Step then(Step next) {
            return new Step(next.district(), changed || next.changed(), released + next.released());
        }
    }

    /** Sets the gate unless the district already has this mode and label. */
    private Step applyMode(int partition, Gate current, String mode, String label, String actor, String reason) {
        if (current != null && mode.equals(current.mode()) && label.equals(current.districtCode())) {
            return new Step(current, false, 0);
        }
        Gate gate = repository.upsert(partition, label, mode, actor, reason);
        return modeWritten(gate, current == null ? null : current.mode(), actor, reason);
    }

    /** After a written gate: release what it parked when it is LIVE, audit the change in {@code audit_log}. */
    private Step modeWritten(Gate gate, String previousMode, String actor, String reason) {
        int partition = gate.partitionId();
        int released = SimpleAppDistrictGateConstants.MODE_LIVE.equals(gate.mode()) ? repository.releaseParked(partition) : 0;
        auditLogger.districtGate(partition, gate.districtCode(), previousMode, gate.mode(), actor, reason, released);
        Logger.logInfo("SimpleApp district gate for partition " + partition + " set to " + gate.mode() + " by " + actor + "; " + released
                + " parked outbox row(s) released");
        return new Step(gate, true, released);
    }

    /**
     * Sets the migration cutoff unless the district already has this cutoff and label: releases the rows held for the missing
     * cutoff and audits the change in {@code audit_log}. Moving an existing cutoff is logged as a warning (EXCLUDED rows are not re-evaluated).
     */
    private Step applyCutoff(int partition, Gate current, Instant cutoff, String label, String actor, String reason) {
        Instant previous = current == null ? null : current.migrationCutoff();
        if (cutoff.equals(previous) && label.equals(current.districtCode())) {
            return new Step(current, false, 0);
        }
        Gate saved = repository.upsertCutoff(partition, label, cutoff, actor, reason);
        int released = repository.releaseCutoffHeld(partition);
        auditLogger.districtCutoff(partition, saved.districtCode(), previous, cutoff, actor, reason, released);
        if (previous != null) {
            Logger.logWarn("SimpleApp migration cutoff of partition " + partition + " changed from " + previous + " to " + cutoff + " by "
                    + actor + "; EXCLUDED outbox rows are NOT re-evaluated automatically: reprocess them if the change makes some of"
                    + " them new data");
        } else {
            Logger.logInfo("SimpleApp migration cutoff of partition " + partition + " set to " + cutoff + " by " + actor + "; " + released
                    + " held outbox row(s) released");
        }
        return new Step(saved, true, released);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<SimpleAppDistrictGateResponse> getGates() {
        SimpleAppOperatorAccess.requireSuperAdmin(SimpleAppDistrictGateConstants.MAX_ACTOR_LENGTH);
        return repository.findAll().stream().map(gate -> response(gate, null, null)).toList();
    }

    // ---- validation ---------------------------------------------------------------------------------------------------

    private static int partition(String partitionId) {
        try {
            int partition = Integer.parseInt(partitionId == null ? "" : partitionId.trim());
            if (partition >= 0) {
                return partition;
            }
        } catch (NumberFormatException _) {
            // answered below
        }
        throw invalid("Not a partition id (expected the district's code, a number of 0 or more)");
    }

    /** {@code partition_id} of a creation: a whole number of 0 or more (or such a number as a string). */
    private static int requirePartition(JsonNode request) {
        JsonNode value = request.get(SimpleAppDistrictGateConstants.FIELD_PARTITION_ID);
        if (value != null && value.isIntegralNumber() && value.canConvertToInt()) {
            return partition(String.valueOf(value.intValue()));
        }
        if (value != null && value.isString()) {
            return partition(value.asString());
        }
        throw invalid(FIELD + SimpleAppDistrictGateConstants.FIELD_PARTITION_ID
                + "' is required: the district's code (its FHIR partition id), a number of 0 or more");
    }

    private String requireDistrictName(int partition) {
        return repository.districtNameOf(partition).orElseThrow(() -> new SimpleAppIntegrationException(HttpStatus.NOT_FOUND,
                SimpleAppIntegrationConstants.ERR_NOT_FOUND, "No district has the code " + partition
                        + ": a district gate is keyed by the district's code (its FHIR partition id)"));
    }

    private JsonNode parse(byte[] body, Set<String> allowedFields) {
        JsonNode node;
        try {
            node = body == null || body.length == 0 ? null : objectMapper.readTree(body);
        } catch (JacksonException _) {
            throw new SimpleAppIntegrationException(HttpStatus.BAD_REQUEST, SimpleAppIntegrationConstants.ERR_INVALID_JSON,
                    "The request body is not valid JSON");
        }
        if (node == null || !node.isObject()) {
            throw new SimpleAppIntegrationException(HttpStatus.BAD_REQUEST, SimpleAppIntegrationConstants.ERR_NOT_AN_OBJECT,
                    "The request body must be a JSON object: {\"mode\": \"LIVE\" or \"HOLD\", \"reason\": \"...\"}");
        }
        List<String> unknown = new ArrayList<>();
        for (Iterator<String> names = node.propertyNames().iterator(); names.hasNext(); ) {
            String name = names.next();
            if (!allowedFields.contains(name)) {
                unknown.add("unknown field '" + name + "'");
            }
        }
        if (!unknown.isEmpty()) {
            throw new SimpleAppIntegrationException(HttpStatus.BAD_REQUEST, SimpleAppIntegrationConstants.ERR_INVALID_REQUEST,
                    "The request is not valid", unknown);
        }
        return node;
    }

    /** Null when absent or JSON null; refused when not LIVE or HOLD. */
    private static String optionalMode(JsonNode request) {
        JsonNode mode = request.get(SimpleAppDistrictGateConstants.FIELD_MODE);
        if (mode == null || mode.isNull()) {
            return null;
        }
        if (!mode.isString() || !SimpleAppDistrictGateConstants.MODES.contains(mode.asString().trim())) {
            throw invalid("Field 'mode' must be " + SimpleAppDistrictGateConstants.MODE_LIVE + " or " + SimpleAppDistrictGateConstants.MODE_HOLD);
        }
        return mode.asString().trim();
    }

    /** Null when absent or JSON null; refused when not an ISO-8601 instant with an explicit offset, or in the future. */
    private static Instant optionalCutoff(JsonNode request) {
        JsonNode value = request.get(SimpleAppDistrictGateConstants.FIELD_MIGRATION_CUTOFF);
        if (value == null || value.isNull()) {
            return null;
        }
        Instant cutoff;
        try {
            cutoff = value.isString() ? Instant.parse(value.asString().trim()) : null;
        } catch (DateTimeParseException _) {
            cutoff = null;
        }
        if (cutoff == null) {
            throw invalid(FIELD + SimpleAppDistrictGateConstants.FIELD_MIGRATION_CUTOFF + "' must be an ISO-8601 instant with an explicit"
                    + " offset, e.g. 2026-06-17T23:59:59Z (the district's SPICE export time)");
        }
        if (cutoff.isAfter(Instant.now())) {
            throw invalid(FIELD + SimpleAppDistrictGateConstants.FIELD_MIGRATION_CUTOFF + "' must not be in the future: data created"
                    + " before it would be treated as migrated history and never sent");
        }
        return cutoff;
    }

    private static String requireText(JsonNode request, String field, int maxLength) {
        String value = optionalText(request, field, maxLength);
        if (value == null) {
            throw invalid(FIELD + field + "' is required (1-" + maxLength + " characters)");
        }
        return value;
    }

    /** Null when absent or JSON null; refused when not a string, blank or too long. */
    private static String optionalText(JsonNode request, String field, int maxLength) {
        JsonNode value = request.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        String text = value.isString() ? value.asString().trim() : "";
        if (text.isEmpty() || text.length() > maxLength) {
            throw invalid(FIELD + field + "' must be a string of 1-" + maxLength + " characters");
        }
        return text;
    }

    private static SimpleAppIntegrationException invalid(String message) {
        return new SimpleAppIntegrationException(HttpStatus.BAD_REQUEST, SimpleAppIntegrationConstants.ERR_INVALID_REQUEST, message);
    }

    // ---- helpers ------------------------------------------------------------------------------------------------------

    /** The district name as the gate's label, cut to the column size. */
    private static String labelOf(String districtName) {
        String label = districtName.trim();
        return label.length() > SimpleAppDistrictGateConstants.MAX_DISTRICT_CODE_LENGTH
                ? label.substring(0, SimpleAppDistrictGateConstants.MAX_DISTRICT_CODE_LENGTH)
                : label;
    }

    private static SimpleAppDistrictGateResponse response(Gate gate, Boolean changed, Integer released) {
        return new SimpleAppDistrictGateResponse(gate.partitionId(), gate.districtCode(), gate.mode(), gate.mode() != null, gate.updatedBy(),
                gate.reason(), text(gate.updatedAt()), text(gate.migrationCutoff()), gate.cutoffUpdatedBy(), gate.cutoffReason(),
                text(gate.cutoffUpdatedAt()), changed, released);
    }

    private static String text(Instant instant) {
        return instant == null ? null : instant.toString();
    }
}
