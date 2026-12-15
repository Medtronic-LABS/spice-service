package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppBackfillConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppDistrictGateConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppIntegrationConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppBackfillRunResponse;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppBackfillRepository;
import com.mdtlabs.coreplatform.adminservice.service.SimpleAppBackfillService;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppOperatorAccess;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppRequestBodies;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;

/**
 * <p>
 * Requests a backfill of one district: validates the request body (district, batch size, batch limit, reason), takes the
 * resource types from the configuration ({@code SIMPLEAPP_BACKFILL_RESOURCE_TYPES}, checked at startup), refuses a district
 * that already has a backfill waiting or running (also when two requests race: the database allows one such run per district),
 * and refuses clinical types for a district without a migration cutoff
 * (fhir-server would refuse the run anyway; this answers at once). The run is stored REQUESTED; fhir-server's backfill job works through it.
 * The actor is the authenticated SUPER_ADMIN.
 * </p>
 *
 * @author UHIS Team
 * @since Nov 30, 2026
 */
@Service
public class SimpleAppBackfillServiceImpl implements SimpleAppBackfillService {

    private final SimpleAppBackfillRepository repository;
    private final ObjectMapper objectMapper;
    private final List<String> resourceTypes;

    /**
     * @param resourceTypes the configured types (comma-separated); refused at startup when empty or naming an unknown type
     */
    public SimpleAppBackfillServiceImpl(SimpleAppBackfillRepository repository, ObjectMapper objectMapper,
            @Value(SimpleAppBackfillConstants.PROP_RESOURCE_TYPES) String resourceTypes) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.resourceTypes = parseResourceTypes(resourceTypes);
    }

    @Override
    @Transactional
    public SimpleAppBackfillRunResponse request(byte[] body) {
        String actor = SimpleAppOperatorAccess.requireSuperAdmin(SimpleAppBackfillConstants.MAX_ACTOR_LENGTH);
        JsonNode request = SimpleAppRequestBodies.parseObject(objectMapper, body, SimpleAppBackfillConstants.REQUEST_FIELDS);
        int partition = SimpleAppRequestBodies.requirePartition(request);
        List<String> types = resourceTypes;
        int batchSize = optionalInt(request, SimpleAppBackfillConstants.FIELD_BATCH_SIZE, SimpleAppBackfillConstants.DEFAULT_BATCH_SIZE,
                SimpleAppBackfillConstants.MIN_BATCH_SIZE, SimpleAppBackfillConstants.MAX_BATCH_SIZE);
        int maxBatches = optionalInt(request, SimpleAppBackfillConstants.FIELD_MAX_BATCHES, SimpleAppBackfillConstants.DEFAULT_MAX_BATCHES, 0,
                Integer.MAX_VALUE);
        String reason = SimpleAppRequestBodies.requireText(request, SimpleAppBackfillConstants.FIELD_REASON,
                SimpleAppBackfillConstants.MAX_REASON_LENGTH);

        if (repository.districtNameOf(partition).isEmpty()) {
            throw new SimpleAppIntegrationException(HttpStatus.NOT_FOUND, SimpleAppIntegrationConstants.ERR_NOT_FOUND,
                    "No district has the code " + partition + ": partition_id is the district's code (its FHIR partition id)");
        }
        Optional<SimpleAppBackfillRunResponse> active = repository.activeRun(partition);
        if (active.isPresent()) {
            throw new SimpleAppIntegrationException(HttpStatus.CONFLICT, SimpleAppBackfillConstants.ERR_BACKFILL_IN_PROGRESS,
                    "District " + partition + " already has backfill run " + active.get().runId() + " (" + active.get().status()
                            + "); wait for it to finish");
        }
        boolean needsCutoff = types.stream().anyMatch(type -> !SimpleAppBackfillConstants.TYPES_WITHOUT_CUTOFF.contains(type));
        if (needsCutoff && !repository.hasCutoff(partition)) {
            throw new SimpleAppIntegrationException(HttpStatus.CONFLICT, SimpleAppBackfillConstants.ERR_CUTOFF_MISSING,
                    "District " + partition + " has no migration cutoff: clinical types need it, so migrated history is never queued."
                            + " Set it first with PUT " + SimpleAppDistrictGateConstants.BASE_PATH + "/" + partition + " ('"
                            + SimpleAppDistrictGateConstants.FIELD_MIGRATION_CUTOFF + "'), or configure Patient only");
        }
        SimpleAppBackfillRunResponse run;
        try {
            run = repository.insertRequested(partition, types, batchSize, maxBatches, actor, reason);
        } catch (DuplicateKeyException _) {
            // Another request for the district was stored between the check above and this insert (unique index
            // ONE_ACTIVE_RUN_INDEX); the transaction is rolled back with this answer.
            throw new SimpleAppIntegrationException(HttpStatus.CONFLICT, SimpleAppBackfillConstants.ERR_BACKFILL_IN_PROGRESS,
                    "District " + partition + " already has a backfill run waiting or running (another request stored it first);"
                            + " wait for it to finish");
        }
        Logger.logInfo("Backfill run " + run.runId() + " requested for partition " + partition + " by " + actor + ": types " + types
                + ", batch size " + batchSize + ", max batches " + maxBatches);
        return run;
    }

    @Override
    public SimpleAppBackfillRunResponse getRun(String runId) {
        SimpleAppOperatorAccess.requireSuperAdmin(SimpleAppBackfillConstants.MAX_ACTOR_LENGTH);
        long id = SimpleAppRequestBodies.requireRunId(runId);
        return repository.find(id).orElseThrow(() -> new SimpleAppIntegrationException(HttpStatus.NOT_FOUND,
                SimpleAppIntegrationConstants.ERR_NOT_FOUND, "No backfill run " + id));
    }

    @Override
    public List<SimpleAppBackfillRunResponse> listRuns(String partitionId, Integer limit) {
        SimpleAppOperatorAccess.requireSuperAdmin(SimpleAppBackfillConstants.MAX_ACTOR_LENGTH);
        Integer partition = null;
        if (partitionId != null && !partitionId.isBlank()) {
            long value = SimpleAppRequestBodies.requireRunId(partitionId.trim());
            if (value < 1 || value > Integer.MAX_VALUE) {
                throw SimpleAppRequestBodies.invalid("partition_id must be the district's code (its FHIR partition id), a positive number");
            }
            partition = (int) value;
        }
        int size = limit == null ? SimpleAppBackfillConstants.DEFAULT_LIST_LIMIT : limit;
        if (size < 1 || size > SimpleAppBackfillConstants.MAX_LIST_LIMIT) {
            throw SimpleAppRequestBodies.invalid("limit must be 1-" + SimpleAppBackfillConstants.MAX_LIST_LIMIT);
        }
        return repository.recent(partition, size);
    }

    /** The configured comma-separated types: distinct, each one the outbox synchronises; anything else is a startup error. */
    static List<String> parseResourceTypes(String configured) {
        Set<String> types = new LinkedHashSet<>();
        List<String> unknown = new ArrayList<>();
        for (String name : (configured == null ? "" : configured).split(SimpleAppBackfillConstants.LIST_SEPARATOR)) {
            String type = name.trim();
            if (type.isEmpty()) {
                continue;
            }
            if (SimpleAppBackfillConstants.RESOURCE_TYPES.contains(type)) {
                types.add(type);
            } else {
                unknown.add(type);
            }
        }
        if (types.isEmpty() || !unknown.isEmpty()) {
            throw new IllegalStateException("SIMPLEAPP_BACKFILL_RESOURCE_TYPES (app.simpleapp-backfill.resource-types) must list one or more of "
                    + new TreeSet<>(SimpleAppBackfillConstants.RESOURCE_TYPES) + (unknown.isEmpty() ? "" : "; unknown: " + unknown));
        }
        return List.copyOf(types);
    }

    private static int optionalInt(JsonNode request, String field, int defaultValue, int min, int max) {
        JsonNode value = request.get(field);
        if (value == null || value.isNull()) {
            return defaultValue;
        }
        if (!value.isIntegralNumber() || !value.canConvertToInt() || value.asInt() < min || value.asInt() > max) {
            throw SimpleAppRequestBodies.invalid("Field '" + field + "' must be a whole number " + min + "-" + max);
        }
        return value.asInt();
    }
}
