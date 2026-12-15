package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.http.HttpStatus;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppDistrictGateConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppIntegrationConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppDistrictGateResponse;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppDistrictGateRepository;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppAuditLogger;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppDistrictGateRepository.Gate;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Role;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p>
 * The district gate rules with the repository mocked (the SQL is in {@code SimpleAppDistrictGateRepositoryTest}): validation,
 * the default label, idempotence, the release on LIVE only, the migration cutoff (alone, with a mode, moved, refused), the audit
 * rows and the actor.
 * </p>
 *
 * @author UHIS Team
 * @since Nov 24, 2026
 */
class SimpleAppDistrictGateServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-11-24T11:00:00Z");

    private SimpleAppDistrictGateRepository repository;
    private SimpleAppDistrictGateServiceImpl service;
    private SimpleAppAuditLogger auditLogger;

    @BeforeEach
    void setUp() {
        repository = mock(SimpleAppDistrictGateRepository.class);
        auditLogger = mock(SimpleAppAuditLogger.class);
        service = new SimpleAppDistrictGateServiceImpl(repository, new ObjectMapper(), auditLogger);
        UserContextHolder.setUserDto(superAdmin("admin.user"));
        when(repository.districtNameOf(47)).thenReturn(Optional.of("KHULNA"));
    }

    @AfterEach
    void clearContext() {
        UserContextHolder.setUserDto(null);
    }

    private static byte[] json(String body) {
        return body.getBytes(StandardCharsets.UTF_8);
    }

    private static final Instant CUTOFF = Instant.parse("2026-11-20T18:00:00Z");

    private static Gate gate(String mode, String label) {
        return new Gate(47, label, mode, "admin.user", "why", NOW);
    }

    private static Gate district(String mode, Instant cutoff) {
        return new Gate(47, "KHULNA", mode, mode == null ? null : "admin.user", mode == null ? null : "why", mode == null ? null : NOW, cutoff,
                cutoff == null ? null : "admin.user", cutoff == null ? null : "export", cutoff == null ? null : NOW);
    }

    @Test
    void openingANewDistrict_createsTheGateLabelledWithTheDistrictName_releasesItsParkedRows_andAudits() {
        when(repository.findForUpdate(47)).thenReturn(Optional.empty());
        when(repository.upsert(47, "KHULNA", "LIVE", "admin.user", "go-live")).thenReturn(gate("LIVE", "KHULNA"));
        when(repository.releaseParked(47)).thenReturn(5);

        SimpleAppDistrictGateResponse response = service.setGate("47", json("{\"mode\":\"LIVE\",\"reason\":\"go-live\"}"));

        assertThat(response.mode()).isEqualTo("LIVE");
        assertThat(response.districtCode()).isEqualTo("KHULNA");
        assertThat(response.changed()).isTrue();
        assertThat(response.releasedRows()).isEqualTo(5);
        assertThat(response.configured()).isTrue();
        verify(auditLogger).districtGate(47, "KHULNA", null, "LIVE", "admin.user", "go-live", 5);
    }

    @Test
    void closingADistrict_releasesNothing_andRecordsThePreviousMode() {
        when(repository.findForUpdate(47)).thenReturn(Optional.of(gate("LIVE", "KHULNA")));
        when(repository.upsert(47, "KHULNA", "HOLD", "admin.user", "pause")).thenReturn(gate("HOLD", "KHULNA"));

        SimpleAppDistrictGateResponse response = service.setGate("47", json("{\"mode\":\"HOLD\",\"reason\":\"pause\"}"));

        assertThat(response.releasedRows()).isZero();
        verify(repository, never()).releaseParked(anyInt());
        verify(auditLogger).districtGate(47, "KHULNA", "LIVE", "HOLD", "admin.user", "pause", 0);
    }

    @Test
    void theSameModeAgain_writesNothing() {
        when(repository.findForUpdate(47)).thenReturn(Optional.of(gate("LIVE", "KHULNA")));

        SimpleAppDistrictGateResponse response = service.setGate("47", json("{\"mode\":\"LIVE\",\"reason\":\"again\"}"));

        assertThat(response.changed()).isFalse();
        assertThat(response.releasedRows()).isZero();
        verify(repository, never()).upsert(anyInt(), anyString(), anyString(), anyString(), anyString());
        verify(repository, never()).releaseParked(anyInt());
    }

    @Test
    void aGivenDistrictCode_replacesTheLabel_evenWithTheSameMode() {
        when(repository.findForUpdate(47)).thenReturn(Optional.of(gate("LIVE", "KHULNA")));
        when(repository.upsert(47, "KHU", "LIVE", "admin.user", "relabel")).thenReturn(gate("LIVE", "KHU"));

        assertThat(service.setGate("47", json("{\"mode\":\"LIVE\",\"reason\":\"relabel\",\"district_code\":\" KHU \"}")).changed()).isTrue();
    }

    // ---- migration cutoff --------------------------------------------------------------------------------------------------

    @Test
    void aCutoffAlone_setsItWithoutAGateDecision_releasesTheRowsHeldForIt_andAuditsACutoffChange() {
        when(repository.findForUpdate(47)).thenReturn(Optional.empty());
        when(repository.upsertCutoff(47, "KHULNA", CUTOFF, "admin.user", "export")).thenReturn(district(null, CUTOFF));
        when(repository.releaseCutoffHeld(47)).thenReturn(4);

        SimpleAppDistrictGateResponse response = service.setGate("47", json("{\"migration_cutoff\":\"2026-11-20T18:00:00Z\",\"reason\":\"export\"}"));

        assertThat(response.migrationCutoff()).isEqualTo(CUTOFF.toString());
        assertThat(response.cutoffUpdatedBy()).isEqualTo("admin.user");
        assertThat(response.mode()).isNull();
        assertThat(response.configured()).isFalse();
        assertThat(response.changed()).isTrue();
        assertThat(response.releasedRows()).isEqualTo(4);
        verify(auditLogger).districtCutoff(47, "KHULNA", null, CUTOFF, "admin.user", "export", 4);
        verify(repository, never()).upsert(anyInt(), anyString(), anyString(), anyString(), anyString());
        verify(repository, never()).releaseParked(anyInt());
    }

    @Test
    void aCutoffAndLiveInOneCall_writeBoth_withOneAuditRowEach_andAddUpTheReleasedRows() {
        when(repository.findForUpdate(47)).thenReturn(Optional.of(district("HOLD", null)));
        when(repository.upsertCutoff(47, "KHULNA", CUTOFF, "admin.user", "go-live")).thenReturn(district("HOLD", CUTOFF));
        when(repository.releaseCutoffHeld(47)).thenReturn(2);
        when(repository.upsert(47, "KHULNA", "LIVE", "admin.user", "go-live")).thenReturn(district("LIVE", CUTOFF));
        when(repository.releaseParked(47)).thenReturn(5);

        SimpleAppDistrictGateResponse response = service.setGate("47",
                json("{\"mode\":\"LIVE\",\"migration_cutoff\":\"2026-11-21T00:00:00+06:00\",\"reason\":\"go-live\"}"));

        assertThat(response.mode()).isEqualTo("LIVE");
        assertThat(response.migrationCutoff()).isEqualTo(CUTOFF.toString());
        assertThat(response.releasedRows()).isEqualTo(7);
        InOrder order = inOrder(repository, auditLogger);
        order.verify(auditLogger).districtCutoff(47, "KHULNA", null, CUTOFF, "admin.user", "go-live", 2);
        order.verify(auditLogger).districtGate(47, "KHULNA", "HOLD", "LIVE", "admin.user", "go-live", 5);
    }

    @Test
    void theSameCutoffAgain_writesNothing_butANewModeIsStillApplied() {
        when(repository.findForUpdate(47)).thenReturn(Optional.of(district("HOLD", CUTOFF)));

        SimpleAppDistrictGateResponse same = service.setGate("47", json("{\"migration_cutoff\":\"2026-11-20T18:00:00Z\",\"reason\":\"again\"}"));
        assertThat(same.changed()).isFalse();
        assertThat(same.releasedRows()).isZero();
        verify(repository, never()).upsertCutoff(anyInt(), anyString(), any(), anyString(), anyString());
        verify(repository, never()).releaseCutoffHeld(anyInt());

        when(repository.upsert(47, "KHULNA", "LIVE", "admin.user", "go")).thenReturn(district("LIVE", CUTOFF));
        assertThat(service.setGate("47", json("{\"mode\":\"LIVE\",\"migration_cutoff\":\"2026-11-20T18:00:00Z\",\"reason\":\"go\"}"))
                .changed()).isTrue();
        verify(auditLogger, never()).districtCutoff(anyInt(), anyString(), any(), any(), anyString(), anyString(), anyInt());
    }

    @Test
    void movingACutoff_recordsThePreviousOne() {
        Instant earlier = Instant.parse("2026-11-01T00:00:00Z");
        when(repository.findForUpdate(47)).thenReturn(Optional.of(district("LIVE", earlier)));
        when(repository.upsertCutoff(47, "KHULNA", CUTOFF, "admin.user", "corrected export time")).thenReturn(district("LIVE", CUTOFF));

        assertThat(service.setGate("47", json("{\"migration_cutoff\":\"2026-11-20T18:00:00Z\",\"reason\":\"corrected export time\"}"))
                .changed()).isTrue();
        verify(auditLogger).districtCutoff(47, "KHULNA", earlier, CUTOFF, "admin.user", "corrected export time", 0);
        verify(repository, never()).upsert(anyInt(), anyString(), anyString(), anyString(), anyString());
    }

    @Test
    void anInvalidOrFutureCutoff_orNeitherModeNorCutoff_isRefusedWith400() {
        assertCode("47", "{\"reason\":\"x\"}", SimpleAppIntegrationConstants.ERR_INVALID_REQUEST);
        assertCode("47", "{\"mode\":null,\"migration_cutoff\":null,\"reason\":\"x\"}", SimpleAppIntegrationConstants.ERR_INVALID_REQUEST);
        for (String bad : new String[] {"\"2026-11-20\"", "\"2026-11-20T18:00:00\"", "\"yesterday\"", "1763661600", "\"2999-01-01T00:00:00Z\""}) {
            assertCode("47", "{\"migration_cutoff\":" + bad + ",\"reason\":\"x\"}", SimpleAppIntegrationConstants.ERR_INVALID_REQUEST);
        }
        assertCode("47", "{\"migration_cutoff\":\"2026-11-20T18:00:00Z\"}", SimpleAppIntegrationConstants.ERR_INVALID_REQUEST);
        verify(repository, never()).findForUpdate(anyInt());
    }

    @Test
    void aCreationMaySetTheCutoffToo_butStillNeedsAMode() {
        when(repository.insertIfAbsent(47, "KHULNA", "HOLD", "admin.user", "prepare")).thenReturn(Optional.of(district("HOLD", null)));
        when(repository.upsertCutoff(47, "KHULNA", CUTOFF, "admin.user", "prepare")).thenReturn(district("HOLD", CUTOFF));
        when(repository.releaseCutoffHeld(47)).thenReturn(1);

        SimpleAppDistrictGateResponse response = service.createGate(
                json("{\"partition_id\":47,\"mode\":\"HOLD\",\"migration_cutoff\":\"2026-11-20T18:00:00Z\",\"reason\":\"prepare\"}"));

        assertThat(response.migrationCutoff()).isEqualTo(CUTOFF.toString());
        assertThat(response.releasedRows()).isEqualTo(1);
        verify(auditLogger).districtGate(47, "KHULNA", null, "HOLD", "admin.user", "prepare", 0);
        verify(auditLogger).districtCutoff(47, "KHULNA", null, CUTOFF, "admin.user", "prepare", 1);
        assertCreateCode("{\"partition_id\":47,\"migration_cutoff\":\"2026-11-20T18:00:00Z\",\"reason\":\"x\"}", HttpStatus.BAD_REQUEST,
                SimpleAppIntegrationConstants.ERR_INVALID_REQUEST);
    }

    @Test
    void aDistrictWithOnlyACutoff_isListedAsNotConfigured() {
        when(repository.findAll()).thenReturn(List.of(district(null, CUTOFF)));

        assertThat(service.getGates()).singleElement().satisfies(g -> {
            assertThat(g.configured()).isFalse();
            assertThat(g.mode()).isNull();
            assertThat(g.migrationCutoff()).isEqualTo(CUTOFF.toString());
            assertThat(g.cutoffReason()).isEqualTo("export");
            assertThat(g.cutoffUpdatedAt()).isEqualTo(NOW.toString());
        });
    }

    @Test
    void aPartitionThatIsNoDistrict_isRefusedWith404() {
        when(repository.districtNameOf(999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.setGate("999", json("{\"mode\":\"LIVE\",\"reason\":\"x\"}")))
                .isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(e.getCode()).isEqualTo(SimpleAppIntegrationConstants.ERR_NOT_FOUND);
                });
        verify(repository, never()).findForUpdate(anyInt());
    }

    @Test
    void invalidRequests_areRefusedWith400_andTheirCode() {
        assertCode("abc", "{\"mode\":\"LIVE\",\"reason\":\"x\"}", SimpleAppIntegrationConstants.ERR_INVALID_REQUEST);
        assertCode("-1", "{\"mode\":\"LIVE\",\"reason\":\"x\"}", SimpleAppIntegrationConstants.ERR_INVALID_REQUEST);
        assertCode("47", "{\"mode\":", SimpleAppIntegrationConstants.ERR_INVALID_JSON);
        assertCode("47", "", SimpleAppIntegrationConstants.ERR_NOT_AN_OBJECT);
        assertCode("47", "[]", SimpleAppIntegrationConstants.ERR_NOT_AN_OBJECT);
        assertCode("47", "{\"mode\":\"OPEN\",\"reason\":\"x\"}", SimpleAppIntegrationConstants.ERR_INVALID_REQUEST);
        assertCode("47", "{\"mode\":1,\"reason\":\"x\"}", SimpleAppIntegrationConstants.ERR_INVALID_REQUEST);
        assertCode("47", "{\"mode\":\"LIVE\"}", SimpleAppIntegrationConstants.ERR_INVALID_REQUEST);
        assertCode("47", "{\"mode\":\"LIVE\",\"reason\":\"  \"}", SimpleAppIntegrationConstants.ERR_INVALID_REQUEST);
        assertCode("47", "{\"mode\":\"LIVE\",\"reason\":\"x\",\"district_code\":7}", SimpleAppIntegrationConstants.ERR_INVALID_REQUEST);
        assertCode("47", "{\"mode\":\"LIVE\",\"reason\":\"" + "r".repeat(4001) + "\"}", SimpleAppIntegrationConstants.ERR_INVALID_REQUEST);
    }

    @Test
    void anUnknownField_isNamedInTheDetails() {
        assertThatThrownBy(() -> service.setGate("47", json("{\"mode\":\"LIVE\",\"reason\":\"x\",\"gate\":1}")))
                .isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> assertThat(e.getDetails()).containsExactly("unknown field 'gate'"));
    }

    @Test
    void configuredGates_areReturned() {
        when(repository.findAll()).thenReturn(List.of(gate("LIVE", "KHULNA")));

        assertThat(service.getGates()).singleElement().satisfies(g -> {
            assertThat(g.partitionId()).isEqualTo(47);
            assertThat(g.updatedAt()).isEqualTo(NOW.toString());
            assertThat(g.releasedRows()).isNull();
            assertThat(g.changed()).isNull();
        });
    }

    // ---- creation (POST) ------------------------------------------------------------------------------------------------

    @Test
    void creatingTheGateOfADistrictWithoutOne_insertsIt_releasesWhenLive_andAudits() {
        when(repository.insertIfAbsent(47, "KHULNA", "LIVE", "admin.user", "go-live")).thenReturn(Optional.of(gate("LIVE", "KHULNA")));
        when(repository.releaseParked(47)).thenReturn(2);

        SimpleAppDistrictGateResponse response = service.createGate(json("{\"partition_id\":47,\"mode\":\"LIVE\",\"reason\":\"go-live\"}"));

        assertThat(response.changed()).isTrue();
        assertThat(response.releasedRows()).isEqualTo(2);
        verify(auditLogger).districtGate(47, "KHULNA", null, "LIVE", "admin.user", "go-live", 2);
    }

    @Test
    void creatingAClosedGate_releasesNothing_andTakesTheGivenLabelAndAStringPartition() {
        when(repository.insertIfAbsent(47, "KHU", "HOLD", "admin.user", "prepare")).thenReturn(Optional.of(gate("HOLD", "KHU")));

        SimpleAppDistrictGateResponse response = service.createGate(
                json("{\"partition_id\":\"47\",\"mode\":\"HOLD\",\"reason\":\"prepare\",\"district_code\":\"KHU\"}"));

        assertThat(response.releasedRows()).isZero();
        verify(repository, never()).releaseParked(anyInt());
        verify(auditLogger).districtGate(47, "KHU", null, "HOLD", "admin.user", "prepare", 0);
    }

    @Test
    void creatingTheGateOfADistrictThatHasOne_is409_andWritesNothingElse() {
        when(repository.insertIfAbsent(47, "KHULNA", "LIVE", "admin.user", "again")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createGate(json("{\"partition_id\":47,\"mode\":\"LIVE\",\"reason\":\"again\"}")))
                .isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(e.getCode()).isEqualTo(SimpleAppDistrictGateConstants.ERR_GATE_EXISTS);
                });
        verify(repository, never()).releaseParked(anyInt());
        verify(auditLogger, never()).districtGate(anyInt(), anyString(), anyString(), anyString(), anyString(), anyString(), anyInt());
    }

    @Test
    void aCreationNeedsAValidPartitionIdInTheBody_andADistrictWithThatCode() {
        assertCreateCode("{\"mode\":\"LIVE\",\"reason\":\"x\"}", HttpStatus.BAD_REQUEST, SimpleAppIntegrationConstants.ERR_INVALID_REQUEST);
        assertCreateCode("{\"partition_id\":-1,\"mode\":\"LIVE\",\"reason\":\"x\"}", HttpStatus.BAD_REQUEST,
                SimpleAppIntegrationConstants.ERR_INVALID_REQUEST);
        assertCreateCode("{\"partition_id\":4.7,\"mode\":\"LIVE\",\"reason\":\"x\"}", HttpStatus.BAD_REQUEST,
                SimpleAppIntegrationConstants.ERR_INVALID_REQUEST);
        assertCreateCode("{\"partition_id\":\"abc\",\"mode\":\"LIVE\",\"reason\":\"x\"}", HttpStatus.BAD_REQUEST,
                SimpleAppIntegrationConstants.ERR_INVALID_REQUEST);
        assertCreateCode("{\"partition_id\":47,\"mode\":\"LIVE\",\"reason\":\"x\",\"extra\":1}", HttpStatus.BAD_REQUEST,
                SimpleAppIntegrationConstants.ERR_INVALID_REQUEST);
        when(repository.districtNameOf(999)).thenReturn(Optional.empty());
        assertCreateCode("{\"partition_id\":999,\"mode\":\"LIVE\",\"reason\":\"x\"}", HttpStatus.NOT_FOUND,
                SimpleAppIntegrationConstants.ERR_NOT_FOUND);
    }

    @Test
    void aChangeDoesNotAcceptThePartitionInTheBody() {
        assertCode("47", "{\"partition_id\":47,\"mode\":\"LIVE\",\"reason\":\"x\"}", SimpleAppIntegrationConstants.ERR_INVALID_REQUEST);
    }

    private void assertCreateCode(String body, HttpStatus status, String code) {
        assertThatThrownBy(() -> service.createGate(json(body)))
                .as(body)
                .isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(status);
                    assertThat(e.getCode()).isEqualTo(code);
                });
    }

    @Test
    void aLongUserNameOrDistrictName_isCutToTheColumnSize() {
        UserContextHolder.setUserDto(superAdmin("u".repeat(250)));
        when(repository.districtNameOf(47)).thenReturn(Optional.of("N".repeat(60)));
        when(repository.findForUpdate(47)).thenReturn(Optional.empty());
        when(repository.upsert(47, "N".repeat(50), "HOLD", "u".repeat(200), "x")).thenReturn(gate("HOLD", "N".repeat(50)));

        assertThat(service.setGate("47", json("{\"mode\":\"HOLD\",\"reason\":\"x\"}")).changed()).isTrue();
    }

    @Test
    void onlyASuperAdminMayUseTheGateApi() {
        UserContextDTO nurse = superAdmin("nurse01");
        Role role = new Role();
        role.setName("NURSE");
        nurse.setRoles(List.of(role));
        UserContextHolder.setUserDto(nurse);

        assertThatThrownBy(() -> service.getGates()).isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> {
            assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
            assertThat(e.getCode()).isEqualTo(SimpleAppIntegrationConstants.ERR_FORBIDDEN);
        });
        byte[] body = json("{\"mode\":\"HOLD\",\"reason\":\"x\"}");
        assertThatThrownBy(() -> service.setGate("47", body)).isInstanceOf(SimpleAppIntegrationException.class);
        verify(repository, never()).findAll();
    }

    private static UserContextDTO superAdmin(String username) {
        UserContextDTO user = new UserContextDTO();
        user.setUsername(username);
        user.setId(1L);
        Role role = new Role();
        role.setName("SUPER_ADMIN");
        user.setRoles(List.of(role));
        return user;
    }

    private void assertCode(String partition, String body, String code) {
        assertThatThrownBy(() -> service.setGate(partition, json(body)))
                .as(partition + " " + body)
                .isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(e.getCode()).isEqualTo(code);
                });
    }
}
