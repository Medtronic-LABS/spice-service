package com.mdtlabs.coreplatform.adminservice.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
import java.util.OptionalInt;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.adminservice.AdminConstants;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

/**
 * Tests for {@link UploadWorkerSizing}: the worker-count formula, reading the Hikari pool maximum and a real Hikari
 * pool exercised with the "save connection + audit connection" pattern of an upload worker.
 */
class UploadWorkerSizingTest {

    private static final int CONFIGURED_WORKERS = 10;
    // Short on purpose: in the starvation test every second-connection request is expected to time out.
    private static final long STARVATION_TIMEOUT_MS = 500;

    // Generous on purpose: Hikari creates connections one at a time on a single background thread, so on a slow
    // CI runner filling a 21-connection pool can take longer than 500 ms even though no worker ever starves.
    private static final long NO_STARVATION_TIMEOUT_MS = 10_000;

    // ---- formula: (dbMaxPoolSize - 1) / 2 capped by the configured upper bound ----

    @Test
    void effectiveWorkers_dbPoolOfTen_givesFourWorkers() {
        assertEquals(4, UploadWorkerSizing.effectiveWorkers(CONFIGURED_WORKERS, 10));
    }

    @Test
    void effectiveWorkers_dbPoolOfTwentyOne_givesAllTenConfiguredWorkers() {
        assertEquals(10, UploadWorkerSizing.effectiveWorkers(CONFIGURED_WORKERS, 21));
    }

    @Test
    void effectiveWorkers_dbPoolAboveNeed_neverExceedsConfiguredWorkers() {
        assertEquals(10, UploadWorkerSizing.effectiveWorkers(CONFIGURED_WORKERS, 30));
        assertEquals(10, UploadWorkerSizing.effectiveWorkers(CONFIGURED_WORKERS, 1000));
    }

    @Test
    void effectiveWorkers_smallerConfiguredPool_remainsTheLimit() {
        assertEquals(3, UploadWorkerSizing.effectiveWorkers(3, 30));
        assertEquals(1, UploadWorkerSizing.effectiveWorkers(1, 30));
    }

    @Test
    void effectiveWorkers_smallestSupportedPool_givesOneWorker() {
        assertEquals(1, UploadWorkerSizing.effectiveWorkers(CONFIGURED_WORKERS, 3));
        assertEquals(1, UploadWorkerSizing.effectiveWorkers(CONFIGURED_WORKERS, 4));
        assertEquals(2, UploadWorkerSizing.effectiveWorkers(CONFIGURED_WORKERS, 5));
        assertEquals(3, UploadWorkerSizing.minimumPoolSize());
    }

    @Test
    void effectiveWorkers_poolTooSmallForOneWorker_failsWithClearMessage() {
        for (int tooSmall : new int[]{2, 1, 0, -5}) {
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> UploadWorkerSizing.effectiveWorkers(CONFIGURED_WORKERS, tooSmall));
            assertEquals(String.format(AdminConstants.MSG_UPLOAD_DB_POOL_TOO_SMALL, 3, tooSmall), e.getMessage());
        }
    }

    @Test
    void effectiveWorkers_neverReturnsZeroOrNegative_evenForInvalidConfiguredValue() {
        assertEquals(1, UploadWorkerSizing.effectiveWorkers(0, 30));
        assertEquals(1, UploadWorkerSizing.effectiveWorkers(-4, 30));
    }

    // ---- reading the pool maximum from the data source ----

    @Test
    void maxPoolSize_readsHikariDataSource() {
        try (HikariDataSource hikari = new HikariDataSource()) {
            hikari.setMaximumPoolSize(17);

            assertEquals(OptionalInt.of(17), UploadWorkerSizing.maxPoolSize(hikari));
        }
    }

    @Test
    void maxPoolSize_unwrapsWrappedHikariDataSource() throws SQLException {
        try (HikariDataSource hikari = new HikariDataSource()) {
            hikari.setMaximumPoolSize(12);
            DataSource wrapper = mock(DataSource.class);
            when(wrapper.isWrapperFor(HikariDataSource.class)).thenReturn(true);
            when(wrapper.unwrap(HikariDataSource.class)).thenReturn(hikari);

            assertEquals(OptionalInt.of(12), UploadWorkerSizing.maxPoolSize(wrapper));
        }
    }

    @Test
    void maxPoolSize_isEmptyForNullNonHikariOrFailingDataSource() throws SQLException {
        DataSource plain = mock(DataSource.class);
        DataSource failing = mock(DataSource.class);
        when(failing.isWrapperFor(HikariDataSource.class)).thenThrow(new SQLException("boom"));

        assertEquals(OptionalInt.empty(), UploadWorkerSizing.maxPoolSize(null));
        assertEquals(OptionalInt.empty(), UploadWorkerSizing.maxPoolSize(plain));
        assertEquals(OptionalInt.empty(), UploadWorkerSizing.maxPoolSize(failing));
    }

    // ---- a real Hikari pool with the connection pattern of an upload worker ----

    /**
     * Runs {@code workers} threads that each hold one connection and, once all of them hold one, ask for a second
     * (the audit write in {@code afterCommit}). Returns how many second-connection requests timed out within
     * {@code connectionTimeoutMs}.
     */
    private static int connectionTimeouts(int dbMaxPoolSize, int workers, long connectionTimeoutMs)
            throws Exception {
        Connection connection = mock(Connection.class);
        when(connection.isValid(anyInt())).thenReturn(true);
        DataSource backing = mock(DataSource.class);
        when(backing.getConnection()).thenReturn(connection);
        HikariConfig config = new HikariConfig();
        config.setDataSource(backing);
        config.setMaximumPoolSize(dbMaxPoolSize);
        config.setMinimumIdle(0);
        config.setConnectionTimeout(connectionTimeoutMs);
        config.setInitializationFailTimeout(-1);
        AtomicInteger timeouts = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(workers);
        try (HikariDataSource hikari = new HikariDataSource(config)) {
            CyclicBarrier allHoldFirst = new CyclicBarrier(workers);
            CountDownLatch done = new CountDownLatch(workers);
            for (int i = 0; i < workers; i++) {
                pool.execute(() -> {
                    try (Connection ignored = hikari.getConnection()) {
                        allHoldFirst.await(10, TimeUnit.SECONDS);
                        try (Connection second = hikari.getConnection()) {
                            assertTrue(second.isValid(1));
                        }
                    } catch (SQLTransientConnectionException _) {
                        timeouts.incrementAndGet();
                    } catch (Exception e) {
                        throw new IllegalStateException(e);
                    } finally {
                        done.countDown();
                    }
                });
            }
            assertTrue(done.await(30, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
        return timeouts.get();
    }

    @Test
    void hikariPool_asManyWorkersAsConnections_starvesOnTheSecondConnection() throws Exception {
        // the failure the cap prevents: every worker holds a connection and waits for a second one
        assertTrue(connectionTimeouts(10, CONFIGURED_WORKERS, STARVATION_TIMEOUT_MS) > 0);
    }

    @Test
    void hikariPool_cappedWorkerCount_neverTimesOut() throws Exception {
        assertEquals(0, connectionTimeouts(10, UploadWorkerSizing.effectiveWorkers(CONFIGURED_WORKERS, 10),
                NO_STARVATION_TIMEOUT_MS));
        assertEquals(0, connectionTimeouts(21, UploadWorkerSizing.effectiveWorkers(CONFIGURED_WORKERS, 21),
                NO_STARVATION_TIMEOUT_MS));
        assertEquals(0, connectionTimeouts(3, UploadWorkerSizing.effectiveWorkers(CONFIGURED_WORKERS, 3),
                NO_STARVATION_TIMEOUT_MS));
    }
}
