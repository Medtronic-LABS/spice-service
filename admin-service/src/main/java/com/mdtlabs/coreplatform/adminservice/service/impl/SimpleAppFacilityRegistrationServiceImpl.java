package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.sql.SQLException;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppIntegrationConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppFacilityRegistrationResponse;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppFacilityRegistrationRepository;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppFacilityRegistrationRepository.Facility;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppFacilityRegistrationRepository.OpenRegistration;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppFacilityRegistrationRepository.Row;
import com.mdtlabs.coreplatform.adminservice.service.SimpleAppFacilityRegistrationService;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppAuditLogger;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppOperatorAccess;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppRequestBodies;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;

import static com.mdtlabs.coreplatform.adminservice.constants.SimpleAppFacilityRegistrationConstants.*;

/**
 * <p>
 * Records the manual SimpleApp registration of a UHIS health facility on the facility identity map:
 * </p>
 * <ol>
 *   <li>a facility is created: when {@code record-on-create} is on, a pending row (CANDIDATE, no SimpleApp id, FAILURE) is
 *       added after the facility's transaction committed, in its own transaction, so it can never undo or fail the facility
 *       creation (off: nothing is written; the registration API adds the row when the facility is registered);</li>
 *   <li>an operator created it in SimpleApp's dashboard and calls the API with the SimpleApp facility id: the open row gets the id
 *       and SUCCESS (a facility without an open row gets a new one);</li>
 *   <li>fhir-server's facility registration job validates the row (VALIDATED), which releases the patients parked on the
 *       facility, or marks it INVALID (REGISTRATION_REFUSED) when the identity rules refuse it.</li>
 * </ol>
 * <p>
 * The obvious refusals are answered at once (409): the facility is already mapped to another SimpleApp facility (that needs a
 * correction), or the SimpleApp facility is already mapped to another UHIS facility. This service never activates a mapping
 * itself: activation and the release of parked rows stay in fhir-server. Every row it writes is audited in {@code audit_log}.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 01, 2026
 */
@Service
public class SimpleAppFacilityRegistrationServiceImpl implements SimpleAppFacilityRegistrationService {

    private final SimpleAppFacilityRegistrationRepository repository;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate ownTransaction;
    private final SimpleAppAuditLogger auditLogger;
    private final boolean recordOnCreate;

    /**
     * @param recordOnCreate whether a facility creation adds its pending row ({@code app.simpleapp-facility-registration.record-on-create})
     */
    public SimpleAppFacilityRegistrationServiceImpl(SimpleAppFacilityRegistrationRepository repository, ObjectMapper objectMapper,
            PlatformTransactionManager transactionManager, SimpleAppAuditLogger auditLogger, @Value(PROP_RECORD_ON_CREATE) boolean recordOnCreate) {
        this.repository = repository;
        this.recordOnCreate = recordOnCreate;
        this.objectMapper = objectMapper;
        this.auditLogger = auditLogger;
        this.ownTransaction = new TransactionTemplate(transactionManager);
        this.ownTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    // ---- facility created in UHIS -------------------------------------------------------------------------------------

    @Override
    public void recordCreatedInUhis(String fhirId) {
        if (!recordOnCreate) {
            return;
        }
        if (fhirId == null || !FHIR_ID.matcher(fhirId.trim()).matches()) {
            Logger.logWarn("SimpleApp registration: a health facility was created without a valid FHIR id ("
                    + (fhirId == null || fhirId.isBlank() ? "blank" : "malformed") + "); no pending row is recorded."
                    + " Register it through the registration API once it has one");
            return;
        }
        String reference = ORGANIZATION_REFERENCE_PREFIX + fhirId.trim();
        String actor = currentActor();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    recordPendingRow(reference, actor);
                }
            });
        } else {
            recordPendingRow(reference, actor);
        }
    }

    private void recordPendingRow(String reference, String actor) {
        try {
            Long added = ownTransaction.execute(status -> {
                Optional<Long> mappingId = repository.recordCreatedInUhis(reference, actor, REASON_FAILURE);
                mappingId.ifPresent(id -> auditLogger.facilityRowCreated(id, STATUS_FAILURE, null, actor, REASON_FAILURE));
                return mappingId.orElse(null);
            });
            if (added != null) {
                Logger.logInfo("SimpleApp registration: " + reference + " recorded as not registered in SimpleApp yet ("
                        + STATUS_FAILURE + ")");
            }
        } catch (RuntimeException e) {
            String sqlState = sqlState(e);
            Logger.logError("SimpleApp registration: the pending row of " + reference + " could not be recorded ("
                    + e.getClass().getSimpleName() + (sqlState == null ? "" : ", SQLSTATE " + sqlState) + ")"
                    + (SQL_STATE_UNDEFINED_TABLE.equals(sqlState)
                            ? ": the SimpleApp tables are missing; deploy user-service (Flyway) before admin-service, or turn "
                                    + ENV_RECORD_ON_CREATE + " off"
                            : "; the registration API still works without it"));
        }
    }

    /** The SQLSTATE of the database error behind {@code e}, if any (no values of the failed statement are logged). */
    private static String sqlState(RuntimeException e) {
        Throwable cause = NestedExceptionUtils.getMostSpecificCause(e);
        return cause instanceof SQLException sql ? sql.getSQLState() : null;
    }

    private static String currentActor() {
        UserContextDTO user = UserContextHolder.getUserDto();
        String username = user == null ? null : user.getUsername();
        if (username == null || username.isBlank()) {
            return ACTOR_FACILITY_CREATION;
        }
        return username.length() > SimpleAppSpiceLinkConstants.MAX_ACTOR_LENGTH
                ? username.substring(0, SimpleAppSpiceLinkConstants.MAX_ACTOR_LENGTH) : username;
    }

    // ---- operator API ---------------------------------------------------------------------------------------------------

    @Override
    @Transactional
    public SimpleAppFacilityRegistrationResponse register(String fhirId, byte[] body) {
        String actor = SimpleAppOperatorAccess.requireSuperAdmin(SimpleAppSpiceLinkConstants.MAX_ACTOR_LENGTH);
        String id = requireFhirId(fhirId);
        JsonNode request = SimpleAppRequestBodies.parseObject(objectMapper, body, REGISTER_FIELDS);
        String simpleAppId = requireSimpleAppFacilityId(request);
        String reason = SimpleAppRequestBodies.requireText(request, FIELD_REASON, SimpleAppSpiceLinkConstants.MAX_REASON_LENGTH);
        Facility facility = findFacility(id);
        String reference = ORGANIZATION_REFERENCE_PREFIX + id;

        Optional<Row> active = active(repository.currentRows(reference));
        if (active.isPresent()) {
            if (simpleAppId.equals(active.get().simpleAppFacilityId())) {
                return response(id, facility, false);
            }
            throw new SimpleAppIntegrationException(HttpStatus.CONFLICT, ERR_ALREADY_MAPPED, reference
                    + " is already mapped to another SimpleApp facility; a different SimpleApp facility needs a correction");
        }
        Optional<String> owner = repository.findActiveOwner(simpleAppId);
        if (owner.isPresent() && !owner.get().equals(reference)) {
            throw new SimpleAppIntegrationException(HttpStatus.CONFLICT, ERR_SIMPLEAPP_FACILITY_TAKEN,
                    "SimpleApp facility " + simpleAppId + " is already mapped to " + owner.get());
        }
        try {
            if (!store(reference, simpleAppId, actor, reason)) {
                return response(id, facility, false);
            }
        } catch (DuplicateKeyException _) {
            throw new SimpleAppIntegrationException(HttpStatus.CONFLICT, ERR_REGISTRATION_CONFLICT, "The registration of " + reference
                    + " conflicts with another row (the same SimpleApp facility is already a candidate for this facility, or another"
                    + " registration was made at the same time); check the facility and retry");
        }
        Logger.logInfo("SimpleApp registration: " + reference + " registered as SimpleApp facility " + simpleAppId + " by " + actor);
        return response(id, facility, true);
    }

    /** Returns false when the open row already has exactly this registration (nothing written). */
    private boolean store(String reference, String simpleAppId, String actor, String reason) {
        Optional<OpenRegistration> open = repository.lockOpenRegistration(reference);
        if (open.isEmpty()) {
            long mappingId = repository.insertRegistered(reference, simpleAppId, actor, reason);
            auditLogger.facilityRowCreated(mappingId, STATUS_SUCCESS, simpleAppId, actor, reason);
            return true;
        }
        OpenRegistration row = open.get();
        if (STATUS_SUCCESS.equals(row.registrationStatus()) && simpleAppId.equals(row.simpleAppFacilityId())) {
            return false;
        }
        if (!repository.markRegistered(row.mappingId(), simpleAppId, actor, reason)) {
            throw new SimpleAppIntegrationException(HttpStatus.CONFLICT, ERR_REGISTRATION_CONFLICT,
                    "The registration row of " + reference + " changed meanwhile; retry");
        }
        auditLogger.facilityRegistered(row.mappingId(), row.registrationStatus(), row.simpleAppFacilityId(), simpleAppId, actor, reason);
        return true;
    }

    @Override
    public SimpleAppFacilityRegistrationResponse get(String fhirId) {
        SimpleAppOperatorAccess.requireSuperAdmin(SimpleAppSpiceLinkConstants.MAX_ACTOR_LENGTH);
        String id = requireFhirId(fhirId);
        return response(id, findFacility(id), null);
    }

    // ---- helpers --------------------------------------------------------------------------------------------------------

    private static String requireFhirId(String fhirId) {
        String id = fhirId == null ? "" : fhirId.trim();
        if (!FHIR_ID.matcher(id).matches()) {
            throw SimpleAppRequestBodies.invalid("fhirId must be the health facility's FHIR Organization id (1-64 letters, digits, '-' or '.')");
        }
        return id;
    }

    private static String requireSimpleAppFacilityId(JsonNode request) {
        String value = SimpleAppRequestBodies.scalar(request.get(FIELD_SIMPLEAPP_FACILITY_ID));
        if (value == null || value.length() > MAX_SIMPLEAPP_FACILITY_ID_LENGTH || !SIMPLEAPP_FACILITY_ID.matcher(value).matches()) {
            throw SimpleAppRequestBodies.invalid(FIELD_SIMPLEAPP_FACILITY_ID + " is required: the facility's identifier in SimpleApp (1-"
                    + MAX_SIMPLEAPP_FACILITY_ID_LENGTH + " characters, no spaces)");
        }
        return value;
    }

    private Facility findFacility(String fhirId) {
        return repository.findFacility(fhirId).orElseThrow(() -> new SimpleAppIntegrationException(HttpStatus.NOT_FOUND,
                SimpleAppIntegrationConstants.ERR_NOT_FOUND, "No health facility has the FHIR Organization id " + fhirId));
    }

    private static Optional<Row> active(List<Row> rows) {
        return rows.stream().filter(r -> ACTIVE_MAPPINGS.contains(r.mappingStatus())).findFirst();
    }

    /**
     * The row that best describes the registration: the active mapping, else the open registration, else the latest refused
     * registration (a SPICE upload's INVALID row of the facility is not a registration).
     */
    private static Optional<Row> describing(List<Row> rows) {
        Optional<Row> active = active(rows);
        if (active.isPresent()) {
            return active;
        }
        Optional<Row> open = rows.stream()
                .filter(r -> MAPPING_CANDIDATE.equals(r.mappingStatus()) && r.registrationStatus() != null).findFirst();
        if (open.isPresent()) {
            return open;
        }
        return rows.stream().filter(r -> MAPPING_INVALID.equals(r.mappingStatus()) && r.registrationStatus() != null)
                .max(Comparator.comparingLong(Row::mappingId));
    }

    private SimpleAppFacilityRegistrationResponse response(String fhirId, Facility facility, Boolean changed) {
        Optional<Row> row = describing(repository.currentRows(ORGANIZATION_REFERENCE_PREFIX + fhirId));
        boolean synchronised = row.map(r -> ACTIVE_MAPPINGS.contains(r.mappingStatus())).orElse(false);
        Row r = row.orElse(null);
        return new SimpleAppFacilityRegistrationResponse(fhirId, facility.id(), facility.name(), facility.districtCode(),
                r == null ? null : r.registrationStatus(), r == null ? null : r.mappingStatus(), r == null ? null : r.simpleAppFacilityId(),
                synchronised, r == null ? null : r.registrationUpdatedBy(), r == null ? null : r.registrationReason(),
                r == null ? null : r.registrationUpdatedAt(), r == null ? null : r.errorCode(), r == null ? null : r.errorMessage(),
                nextStep(r, synchronised), changed);
    }

    private static String nextStep(Row row, boolean synchronised) {
        if (synchronised) {
            return NEXT_DONE;
        }
        if (row == null) {
            return NEXT_REGISTER;
        }
        if (MAPPING_INVALID.equals(row.mappingStatus())) {
            return NEXT_REFUSED;
        }
        if (STATUS_SUCCESS.equals(row.registrationStatus())) {
            return NEXT_WAIT;
        }
        return row.simpleAppFacilityId() == null ? NEXT_REGISTER : NEXT_APPROVE_SPICE_LINK;
    }
}
