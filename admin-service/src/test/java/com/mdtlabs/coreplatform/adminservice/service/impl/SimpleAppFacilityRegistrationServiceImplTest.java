package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppFacilityRegistrationConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppIntegrationConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppFacilityRegistrationResponse;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppFacilityRegistrationRepository;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppAuditLogger;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppFacilityRegistrationRepository.Facility;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppFacilityRegistrationRepository.OpenRegistration;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppFacilityRegistrationRepository.Row;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Role;

import static com.mdtlabs.coreplatform.adminservice.constants.SimpleAppFacilityRegistrationConstants.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SimpleAppFacilityRegistrationServiceImplTest {

    private static final String REF = "Organization/888341";
    private static final Facility FACILITY = new Facility(200, "Dinajpur", "27");
    private static final String BODY = "{\"simpleapp_facility_id\":\"927002\",\"reason\":\"created in the SimpleApp dashboard\"}";

    private SimpleAppFacilityRegistrationRepository repository;
    private SimpleAppFacilityRegistrationServiceImpl service;
    private SimpleAppAuditLogger auditLogger;
    private PlatformTransactionManager transactions;

    @BeforeEach
    void setUp() {
        repository = mock(SimpleAppFacilityRegistrationRepository.class);
        transactions = mock(PlatformTransactionManager.class);
        when(transactions.getTransaction(any())).thenAnswer(inv -> new SimpleTransactionStatus());
        auditLogger = mock(SimpleAppAuditLogger.class);
        service = new SimpleAppFacilityRegistrationServiceImpl(repository, new ObjectMapper(), transactions, auditLogger, true);
        UserContextHolder.setUserDto(user("superuser@test.com", "SUPER_ADMIN"));
        when(repository.findFacility("888341")).thenReturn(Optional.of(FACILITY));
    }

    @AfterEach
    void clear() {
        UserContextHolder.setUserDto(null);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    private static UserContextDTO user(String name, String roleName) {
        UserContextDTO user = new UserContextDTO();
        user.setUsername(name);
        user.setId(1L);
        Role role = new Role();
        role.setName(roleName);
        user.setRoles(List.of(role));
        return user;
    }

    private static byte[] json(String body) {
        return body.getBytes(StandardCharsets.UTF_8);
    }

    private static Row row(long id, String simpleAppId, String mappingStatus, String registrationStatus) {
        return new Row(id, simpleAppId, mappingStatus, registrationStatus, "superuser@test.com", "r", "2026-12-01T10:55:42Z",
                "INVALID".equals(mappingStatus) ? "REGISTRATION_REFUSED" : null, "INVALID".equals(mappingStatus) ? "taken" : null);
    }

    private static HttpStatus statusOf(Runnable call) {
        try {
            call.run();
        } catch (SimpleAppIntegrationException e) {
            return e.getStatus();
        }
        return null;
    }

    // ---- facility created in UHIS -------------------------------------------------------------------------------------

    @Test
    void withoutATransaction_thePendingRowIsRecordedAtOnce_asTheAuthenticatedUser() {
        when(repository.recordCreatedInUhis(anyString(), anyString(), anyString())).thenReturn(Optional.of(5L));

        service.recordCreatedInUhis(" 888341 ");

        verify(repository).recordCreatedInUhis(REF, "superuser@test.com", REASON_FAILURE);
        verify(auditLogger).facilityRowCreated(5L, STATUS_FAILURE, null, "superuser@test.com", REASON_FAILURE);
    }

    @Test
    void aFacilityThatAlreadyHasARow_getsNoSecondOne_andNoAudit() {
        when(repository.recordCreatedInUhis(anyString(), anyString(), anyString())).thenReturn(Optional.empty());

        service.recordCreatedInUhis("888341");

        verify(auditLogger, never()).facilityRowCreated(anyLong(), anyString(), any(), anyString(), anyString());
    }

    @Test
    void insideATransaction_thePendingRowWaitsForTheCommit() {
        TransactionSynchronizationManager.initSynchronization();
        when(repository.recordCreatedInUhis(anyString(), anyString(), anyString())).thenReturn(Optional.of(5L));

        service.recordCreatedInUhis("888341");

        verify(repository, never()).recordCreatedInUhis(anyString(), anyString(), anyString());
        List<TransactionSynchronization> synchronizations = TransactionSynchronizationManager.getSynchronizations();
        assertThat(synchronizations).hasSize(1);
        synchronizations.get(0).afterCommit();
        verify(repository).recordCreatedInUhis(REF, "superuser@test.com", REASON_FAILURE);
    }

    @Test
    void aFacilityWithoutAFhirOrganization_recordsNothing() {
        service.recordCreatedInUhis(null);
        service.recordCreatedInUhis(" ");
        service.recordCreatedInUhis("Organization/1");

        verify(repository, never()).recordCreatedInUhis(anyString(), anyString(), anyString());
    }

    @Test
    void withTheFlagOff_aFacilityCreationRecordsNothing_andRegistersNoCommitHook() {
        SimpleAppFacilityRegistrationServiceImpl off = new SimpleAppFacilityRegistrationServiceImpl(repository, new ObjectMapper(),
                transactions, auditLogger, false);
        TransactionSynchronizationManager.initSynchronization();

        off.recordCreatedInUhis("888341");
        TransactionSynchronizationManager.clearSynchronization();
        off.recordCreatedInUhis("888342");

        verifyNoInteractions(repository, auditLogger, transactions);
    }

    @Test
    void theMissingSimpleAppTables_neverFailTheFacilityCreation() {
        when(repository.recordCreatedInUhis(anyString(), anyString(), anyString())).thenThrow(new BadSqlGrammarException("record",
                "INSERT INTO simple_app_facility_identity_map", new SQLException("relation does not exist", SQL_STATE_UNDEFINED_TABLE)));

        service.recordCreatedInUhis("888341");

        verify(repository).recordCreatedInUhis(REF, "superuser@test.com", REASON_FAILURE);
        verifyNoInteractions(auditLogger);
    }

    @Test
    void theFlagIsOffByDefault() {
        assertThat(PROP_RECORD_ON_CREATE).isEqualTo("${app.simpleapp-facility-registration.record-on-create:false}");
        assertThat(ENV_RECORD_ON_CREATE).isEqualTo("SIMPLEAPP_FACILITY_REGISTRATION_RECORD_ON_CREATE");
    }

    @Test
    void aFailureToRecord_neverFailsTheFacilityCreation() {
        when(repository.recordCreatedInUhis(anyString(), anyString(), anyString())).thenThrow(new DataAccessResourceFailureException("down"));

        service.recordCreatedInUhis("888341");

        verify(repository).recordCreatedInUhis(REF, "superuser@test.com", REASON_FAILURE);
    }

    @Test
    void withoutAnAuthenticatedUser_theActorIsTheSystem_andALongNameIsCut() {
        UserContextHolder.setUserDto(null);
        service.recordCreatedInUhis("888341");
        verify(repository).recordCreatedInUhis(REF, ACTOR_FACILITY_CREATION, REASON_FAILURE);

        UserContextHolder.setUserDto(user("u".repeat(250), "SUPER_ADMIN"));
        service.recordCreatedInUhis("888342");
        verify(repository).recordCreatedInUhis("Organization/888342", "u".repeat(200), REASON_FAILURE);
    }

    // ---- register -----------------------------------------------------------------------------------------------------

    @Test
    void thePendingRowGetsTheSimpleAppId_isAudited_andTheAnswerSaysToWait() {
        when(repository.currentRows(REF)).thenReturn(List.of(row(3, null, MAPPING_CANDIDATE, STATUS_FAILURE)),
                List.of(row(3, "927002", MAPPING_CANDIDATE, STATUS_SUCCESS)));
        when(repository.lockOpenRegistration(REF)).thenReturn(Optional.of(new OpenRegistration(3, null, STATUS_FAILURE)));
        when(repository.markRegistered(3, "927002", "superuser@test.com", "created in the SimpleApp dashboard")).thenReturn(true);

        SimpleAppFacilityRegistrationResponse answer = service.register("888341", json(BODY));

        assertThat(answer.changed()).isTrue();
        assertThat(answer.registrationStatus()).isEqualTo(STATUS_SUCCESS);
        assertThat(answer.simpleAppFacilityId()).isEqualTo("927002");
        assertThat(answer.synchronised()).isFalse();
        assertThat(answer.nextStep()).isEqualTo(NEXT_WAIT);
        assertThat(answer.facilityName()).isEqualTo("Dinajpur");
        verify(auditLogger).facilityRegistered(3, STATUS_FAILURE, null, "927002", "superuser@test.com", "created in the SimpleApp dashboard");
    }

    @Test
    void aFacilityWithoutAnOpenRow_getsANewRegisteredRow() {
        when(repository.currentRows(REF)).thenReturn(List.of());
        when(repository.lockOpenRegistration(REF)).thenReturn(Optional.empty());
        when(repository.insertRegistered(REF, "927002", "superuser@test.com", "created in the SimpleApp dashboard")).thenReturn(9L);

        assertThat(service.register("888341", json(BODY)).changed()).isTrue();

        verify(auditLogger).facilityRowCreated(9, STATUS_SUCCESS, "927002", "superuser@test.com", "created in the SimpleApp dashboard");
    }

    @Test
    void theSameRegistrationAgain_writesNothing() {
        when(repository.currentRows(REF)).thenReturn(List.of(row(3, "927002", MAPPING_CANDIDATE, STATUS_SUCCESS)));
        when(repository.lockOpenRegistration(REF)).thenReturn(Optional.of(new OpenRegistration(3, "927002", STATUS_SUCCESS)));

        assertThat(service.register("888341", json(BODY)).changed()).isFalse();

        verify(repository, never()).markRegistered(anyLong(), anyString(), anyString(), anyString());
        verifyNoInteractions(auditLogger);
    }

    @Test
    void anOpenRegistrationWithAnotherId_isReplacedByTheNewOne() {
        when(repository.currentRows(REF)).thenReturn(List.of(row(3, "927009", MAPPING_CANDIDATE, STATUS_SUCCESS)));
        when(repository.lockOpenRegistration(REF)).thenReturn(Optional.of(new OpenRegistration(3, "927009", STATUS_SUCCESS)));
        when(repository.markRegistered(3, "927002", "superuser@test.com", "created in the SimpleApp dashboard")).thenReturn(true);

        assertThat(service.register("888341", json(BODY)).changed()).isTrue();

        verify(auditLogger).facilityRegistered(3, STATUS_SUCCESS, "927009", "927002", "superuser@test.com", "created in the SimpleApp dashboard");
    }

    @Test
    void aFacilityAlreadyMappedToThatId_isUnchanged_andSynchronised() {
        when(repository.currentRows(REF)).thenReturn(List.of(row(1, "927002", "VALIDATED", STATUS_SUCCESS)));

        SimpleAppFacilityRegistrationResponse answer = service.register("888341", json(BODY));

        assertThat(answer.changed()).isFalse();
        assertThat(answer.synchronised()).isTrue();
        assertThat(answer.nextStep()).isEqualTo(NEXT_DONE);
        verify(repository, never()).lockOpenRegistration(anyString());
    }

    @Test
    void aFacilityMappedToAnotherSimpleAppFacility_isAConflict_itNeedsACorrection() {
        when(repository.currentRows(REF)).thenReturn(List.of(row(1, "927001", "CORRECTED", null)));

        assertThatThrownBy(() -> service.register("888341", json(BODY)))
                .isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(e.getCode()).isEqualTo(ERR_ALREADY_MAPPED);
                });
    }

    @Test
    void aSimpleAppFacilityOfAnotherUhisFacility_isAConflict() {
        when(repository.currentRows(REF)).thenReturn(List.of());
        when(repository.findActiveOwner("927002")).thenReturn(Optional.of("Organization/867942"));

        assertThatThrownBy(() -> service.register("888341", json(BODY)))
                .isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> {
                    assertThat(e.getCode()).isEqualTo(ERR_SIMPLEAPP_FACILITY_TAKEN);
                    assertThat(e.getMessage()).contains("Organization/867942");
                });
        verify(repository, never()).lockOpenRegistration(anyString());
    }

    @Test
    void anOwnerThatIsTheFacilityItself_isNoConflict() {
        when(repository.currentRows(REF)).thenReturn(List.of());
        when(repository.findActiveOwner("927002")).thenReturn(Optional.of(REF));
        when(repository.lockOpenRegistration(REF)).thenReturn(Optional.empty());
        when(repository.insertRegistered(REF, "927002", "superuser@test.com", "created in the SimpleApp dashboard")).thenReturn(9L);

        assertThat(service.register("888341", json(BODY)).changed()).isTrue();
    }

    @Test
    void aDatabaseConflictOrARowThatChanged_isAConflict() {
        when(repository.currentRows(REF)).thenReturn(List.of());
        when(repository.lockOpenRegistration(REF)).thenReturn(Optional.empty());
        when(repository.insertRegistered(anyString(), anyString(), anyString(), anyString())).thenThrow(new DuplicateKeyException("uq"));

        assertThatThrownBy(() -> service.register("888341", json(BODY)))
                .isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> assertThat(e.getCode()).isEqualTo(ERR_REGISTRATION_CONFLICT));

        when(repository.lockOpenRegistration(REF)).thenReturn(Optional.of(new OpenRegistration(3, null, STATUS_FAILURE)));
        when(repository.markRegistered(anyLong(), anyString(), anyString(), anyString())).thenReturn(false);

        assertThatThrownBy(() -> service.register("888341", json(BODY)))
                .isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> assertThat(e.getCode()).isEqualTo(ERR_REGISTRATION_CONFLICT));
    }

    @Test
    void badRequestsAreRefused_beforeAnythingIsWritten() {
        assertThat(statusOf(() -> service.register("Organization/888341", json(BODY)))).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(statusOf(() -> service.register(null, json(BODY)))).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(statusOf(() -> service.register("888341", json("{\"reason\":\"r\"}")))).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(statusOf(() -> service.register("888341", json("{\"simpleapp_facility_id\":\"has space\",\"reason\":\"r\"}"))))
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(statusOf(() -> service.register("888341",
                json("{\"simpleapp_facility_id\":\"" + "x".repeat(101) + "\",\"reason\":\"r\"}")))).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(statusOf(() -> service.register("888341", json("{\"simpleapp_facility_id\":\"927002\"}")))).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(statusOf(() -> service.register("888341", json("{\"simpleapp_facility_id\":\"927002\",\"reason\":\"r\",\"x\":1}"))))
                .isEqualTo(HttpStatus.BAD_REQUEST);
        verify(repository, never()).lockOpenRegistration(anyString());
    }

    @Test
    void anUnknownFacilityIsNotFound() {
        when(repository.findFacility("1")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.register("1", json(BODY)))
                .isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(e.getCode()).isEqualTo(SimpleAppIntegrationConstants.ERR_NOT_FOUND);
                });
    }

    @Test
    void onlyASuperAdminMayRegisterOrRead() {
        UserContextHolder.setUserDto(user("nurse", "NURSE"));

        assertThat(statusOf(() -> service.register("888341", json(BODY)))).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(statusOf(() -> service.get("888341"))).isEqualTo(HttpStatus.FORBIDDEN);
    }

    // ---- get ----------------------------------------------------------------------------------------------------------

    @Test
    void aFacilityNeverTracked_isToBeRegistered() {
        when(repository.currentRows(REF)).thenReturn(List.of());

        SimpleAppFacilityRegistrationResponse answer = service.get("888341");

        assertThat(answer.registrationStatus()).isNull();
        assertThat(answer.synchronised()).isFalse();
        assertThat(answer.nextStep()).isEqualTo(NEXT_REGISTER);
        assertThat(answer.changed()).isNull();
    }

    @Test
    void aPendingFacility_isToBeRegistered() {
        when(repository.currentRows(REF)).thenReturn(List.of(row(3, null, MAPPING_CANDIDATE, STATUS_FAILURE)));

        SimpleAppFacilityRegistrationResponse answer = service.get("888341");

        assertThat(answer.registrationStatus()).isEqualTo(STATUS_FAILURE);
        assertThat(answer.nextStep()).isEqualTo(NEXT_REGISTER);
    }

    @Test
    void aRefusedRegistration_showsItsReason_andTheOpenRowWinsOverIt() {
        when(repository.currentRows(REF)).thenReturn(List.of(row(3, "927001", "INVALID", STATUS_SUCCESS)));

        SimpleAppFacilityRegistrationResponse refused = service.get("888341");

        assertThat(refused.mappingStatus()).isEqualTo("INVALID");
        assertThat(refused.errorCode()).isEqualTo("REGISTRATION_REFUSED");
        assertThat(refused.nextStep()).isEqualTo(NEXT_REFUSED);

        when(repository.currentRows(REF)).thenReturn(List.of(row(3, "927001", "INVALID", STATUS_SUCCESS),
                row(4, "927002", MAPPING_CANDIDATE, STATUS_SUCCESS)));

        assertThat(service.get("888341").nextStep()).isEqualTo(NEXT_WAIT);
    }

    @Test
    void aPendingRowThatASpiceFacilityUploadFilled_isToBeApproved() {
        when(repository.currentRows(REF)).thenReturn(List.of(row(3, "927002", MAPPING_CANDIDATE, STATUS_FAILURE)));

        SimpleAppFacilityRegistrationResponse answer = service.get("888341");

        assertThat(answer.simpleAppFacilityId()).isEqualTo("927002");
        assertThat(answer.nextStep()).isEqualTo(NEXT_APPROVE_SPICE_LINK);
    }

    @Test
    void aSpiceLinkedCandidateWithoutARegistrationStatus_isNotTheRegistration() {
        when(repository.currentRows(REF)).thenReturn(List.of(row(2, "927001", MAPPING_CANDIDATE, null)));

        assertThat(service.get("888341").nextStep()).isEqualTo(SimpleAppFacilityRegistrationConstants.NEXT_REGISTER);
    }

    @Test
    void aSpiceUploadsInvalidRow_isNotARefusedRegistration() {
        when(repository.currentRows(REF)).thenReturn(List.of(row(5, null, "INVALID", null)));

        SimpleAppFacilityRegistrationResponse answer = service.get("888341");

        assertThat(answer.mappingStatus()).isNull();
        assertThat(answer.nextStep()).isEqualTo(SimpleAppFacilityRegistrationConstants.NEXT_REGISTER);
    }
}
