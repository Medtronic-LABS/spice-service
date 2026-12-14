package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppBackfillConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppIntegrationConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppBackfillRunResponse;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppBackfillRepository;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Role;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SimpleAppBackfillServiceImplTest {

    private SimpleAppBackfillRepository repository;
    private SimpleAppBackfillServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = mock(SimpleAppBackfillRepository.class);
        service = new SimpleAppBackfillServiceImpl(repository, new ObjectMapper(), " Patient, Condition ,Patient");
        UserContextHolder.setUserDto(user("SUPER_ADMIN"));
        when(repository.districtNameOf(27)).thenReturn(Optional.of("DINAJPUR"));
        when(repository.activeRun(27)).thenReturn(Optional.empty());
        when(repository.hasCutoff(27)).thenReturn(true);
        when(repository.insertRequested(anyInt(), any(), anyInt(), anyInt(), anyString(), anyString())).thenReturn(run("REQUESTED"));
    }

    @AfterEach
    void clear() {
        UserContextHolder.setUserDto(null);
    }

    private static UserContextDTO user(String roleName) {
        UserContextDTO user = new UserContextDTO();
        user.setUsername("superuser@test.com");
        user.setId(1L);
        Role role = new Role();
        role.setName(roleName);
        user.setRoles(List.of(role));
        return user;
    }

    private static SimpleAppBackfillRunResponse run(String status) {
        return new SimpleAppBackfillRunResponse(12, 27, List.of("Condition", "Patient"), status, 500, 0, "superuser@test.com", "go-live", 0, 0, 0,
                0, 0, 0, 0, 0, 0, 0, 0, null, "t", "t", null);
    }

    private static byte[] json(String body) {
        return body.getBytes(StandardCharsets.UTF_8);
    }

    private SimpleAppIntegrationException refused(String body) {
        try {
            service.request(json(body));
        } catch (SimpleAppIntegrationException e) {
            return e;
        }
        throw new AssertionError("expected a refusal");
    }

    @Test
    void aValidRequestIsStoredRequested_withTheConfiguredTypes_defaults_andTheActor() {
        SimpleAppBackfillRunResponse run = service.request(json("{\"partition_id\":27,\"reason\":\"DINAJPUR go-live\"}"));

        assertThat(run.status()).isEqualTo("REQUESTED");
        verify(repository).insertRequested(27, List.of("Patient", "Condition"), SimpleAppBackfillConstants.DEFAULT_BATCH_SIZE,
                SimpleAppBackfillConstants.DEFAULT_MAX_BATCHES, "superuser@test.com", "DINAJPUR go-live");
    }

    @Test
    void batchSizeAndMaxBatchesComeFromTheBody() {
        service.request(json("{\"partition_id\":27,\"batch_size\":100,\"max_batches\":3,\"reason\":\"r\"}"));

        verify(repository).insertRequested(27, List.of("Patient", "Condition"), 100, 3, "superuser@test.com", "r");
    }

    @Test
    void malformedRequestsAreRefused_andNothingIsStored() {
        assertThat(refused("{\"partition_id\":27,\"resource_types\":[\"Patient\"],\"reason\":\"r\"}").getDetails())
                .as("the types come from the configuration, never from the body").anyMatch(d -> d.contains("resource_types"));
        assertThat(refused("{\"reason\":\"r\"}").getMessage()).contains("partition_id");
        assertThat(refused("{\"partition_id\":27,\"batch_size\":0,\"reason\":\"r\"}").getMessage())
                .contains("batch_size");
        assertThat(refused("{\"partition_id\":27,\"max_batches\":-1,\"reason\":\"r\"}").getMessage())
                .contains("max_batches");
        assertThat(refused("{\"partition_id\":27}").getMessage()).contains("reason");
        assertThat(refused("{\"partition_id\":27,\"reason\":\"r\",\"run_on_startup\":true}").getStatus())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        verify(repository, never()).insertRequested(anyInt(), any(), anyInt(), anyInt(), anyString(), anyString());
    }

    @Test
    void anUnknownDistrictIs404() {
        assertThat(refused("{\"partition_id\":99,\"reason\":\"r\"}").getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void aRequestLosingTheRaceToTheOneActiveRunIndexIs409() {
        when(repository.insertRequested(anyInt(), any(), anyInt(), anyInt(), anyString(), anyString()))
                .thenThrow(new org.springframework.dao.DuplicateKeyException(SimpleAppBackfillConstants.ONE_ACTIVE_RUN_INDEX));

        SimpleAppIntegrationException e = refused("{\"partition_id\":27,\"reason\":\"r\"}");

        assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(e.getCode()).isEqualTo(SimpleAppBackfillConstants.ERR_BACKFILL_IN_PROGRESS);
        assertThat(e.getMessage()).contains("District 27");
    }

    @Test
    void aDistrictWithABackfillWaitingOrRunningIs409() {
        when(repository.activeRun(27)).thenReturn(Optional.of(run("RUNNING")));

        SimpleAppIntegrationException e = refused("{\"partition_id\":27,\"reason\":\"r\"}");

        assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(e.getCode()).isEqualTo(SimpleAppBackfillConstants.ERR_BACKFILL_IN_PROGRESS);
    }

    @Test
    void clinicalTypesNeedTheDistrictsCutoff_patientsDoNot() {
        when(repository.hasCutoff(27)).thenReturn(false);

        SimpleAppIntegrationException e = refused("{\"partition_id\":27,\"reason\":\"r\"}");
        assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(e.getCode()).isEqualTo(SimpleAppBackfillConstants.ERR_CUTOFF_MISSING);

        SimpleAppBackfillServiceImpl patientsOnly = new SimpleAppBackfillServiceImpl(repository, new ObjectMapper(), "Patient");
        patientsOnly.request(json("{\"partition_id\":27,\"reason\":\"r\"}"));
        verify(repository).insertRequested(27, List.of("Patient"), 500, 0, "superuser@test.com", "r");
    }

    @Test
    void runsAreReadById_andListed() {
        when(repository.find(12)).thenReturn(Optional.of(run("COMPLETED")));
        assertThat(service.getRun("12").status()).isEqualTo("COMPLETED");
        assertThatThrownBy(() -> service.getRun("13")).isInstanceOfSatisfying(SimpleAppIntegrationException.class,
                e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        assertThatThrownBy(() -> service.getRun("x")).isInstanceOf(SimpleAppIntegrationException.class);

        when(repository.recent(27, 20)).thenReturn(List.of(run("COMPLETED")));
        assertThat(service.listRuns("27", null)).hasSize(1);
        service.listRuns(null, 5);
        verify(repository).recent(null, 5);
        assertThatThrownBy(() -> service.listRuns("27", 0)).isInstanceOf(SimpleAppIntegrationException.class);
        assertThatThrownBy(() -> service.listRuns("abc", 5)).isInstanceOf(SimpleAppIntegrationException.class);
    }

    @Test
    void theConfiguredTypesAreCheckedAtStartup() {
        assertThat(SimpleAppBackfillServiceImpl.parseResourceTypes("Patient, Observation,,Patient")).containsExactly("Patient", "Observation");
        for (String bad : new String[] {"", " , ", null, "Patient,Medication", "patient"}) {
            assertThatThrownBy(() -> SimpleAppBackfillServiceImpl.parseResourceTypes(bad)).as(String.valueOf(bad))
                    .isInstanceOf(IllegalStateException.class).hasMessageContaining("SIMPLEAPP_BACKFILL_RESOURCE_TYPES");
        }
    }

    @Test
    void everyOperationIsSuperAdminOnly() {
        UserContextHolder.setUserDto(user("NURSE"));

        for (Runnable call : List.<Runnable>of(() -> service.request(json("{}")), () -> service.getRun("12"), () -> service.listRuns(null, null))) {
            assertThatThrownBy(call::run).isInstanceOfSatisfying(SimpleAppIntegrationException.class,
                    e -> assertThat(e.getCode()).isEqualTo(SimpleAppIntegrationConstants.ERR_FORBIDDEN));
        }
    }
}
