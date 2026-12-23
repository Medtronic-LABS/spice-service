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
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.concurrent.CopyOnWriteArrayList;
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

    // Short on purpose: in the starvation test the second-connection requests are expected to time out.
    private static final long STARVATION_TIMEOUT_MS = 500;

    // Generous on purpose: in the capped test a timeout must only ever mean real pool exhaustion, never a slow runner.
    private static final long NO_STARVATION_TIMEOUT_MS = 10_000;

    // Limits for the set-up phases (filling the pool, the workers waiting for each other). Both are well above
    // NO_STARVATION_TIMEOUT_MS, so a slow set-up fails the test instead of hiding a timeout.
    private static final long WARM_UP_TIMEOUT_MS = 30_000;
    private static final long BARRIER_TIMEOUT_MS = 30_000;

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
     * (the audit write in {@code afterCommit}). Returns how many of those second-connection requests timed out
     * within {@code connectionTimeoutMs}; the caller picks that budget to say what it expects (short: starvation,
     * generous: no starvation).
     * <p>
     * The pool is filled before the workers start, so a slow runner creating connections cannot cause a timeout.
     * Every worker keeps its first connection until all workers have tried for a second one, so no connection is
     * freed while another worker is still waiting and the count is exact. Anything that stops a worker before its
     * second request (a first-connection timeout, a broken barrier) fails the test instead of being counted as a
     * timeout or passing silently.
     */
    private static int secondConnectionTimeouts(int dbMaxPoolSize, int workers, long connectionTimeoutMs)
            throws Exception {
        Connection connection = mock(Connection.class);
        when(connection.isValid(anyInt())).thenReturn(true);
        DataSource backing = mock(DataSource.class);
        when(backing.getConnection()).thenReturn(connection);
        HikariConfig config = new HikariConfig();
        config.setDataSource(backing);
        config.setMaximumPoolSize(dbMaxPoolSize);
        config.setMinimumIdle(dbMaxPoolSize);
        config.setConnectionTimeout(connectionTimeoutMs);
        config.setInitializationFailTimeout(-1);
        AtomicInteger secondTimeouts = new AtomicInteger();
        List<Exception> workerFailures = new CopyOnWriteArrayList<>();
        ExecutorService pool = Executors.newFixedThreadPool(workers);
        try (HikariDataSource hikari = new HikariDataSource(config)) {
            fillPool(hikari, dbMaxPoolSize);
            CyclicBarrier allHoldFirst = new CyclicBarrier(workers);
            CyclicBarrier allTriedSecond = new CyclicBarrier(workers);
            CountDownLatch done = new CountDownLatch(workers);
            for (int i = 0; i < workers; i++) {
                pool.execute(() -> {
                    try {
                        holdOneThenAskForASecond(hikari, allHoldFirst, allTriedSecond, secondTimeouts);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        workerFailures.add(e);
                        pool.shutdownNow();
                    } catch (Exception e) {
                        // stop the other workers at once instead of letting them wait out the barrier timeout
                        workerFailures.add(e);
                        pool.shutdownNow();
                    } finally {
                        done.countDown();
                    }
                });
            }
            // a worker can wait at both barriers and for its second connection
            assertTrue(done.await(2 * BARRIER_TIMEOUT_MS + connectionTimeoutMs, TimeUnit.MILLISECONDS),
                    "workers did not finish");
        } finally {
            pool.shutdownNow();
        }
        assertTrue(workerFailures.isEmpty(), () -> "a worker never made its second request: " + workerFailures);
        return secondTimeouts.get();
    }

    /**
     * One upload worker: hold the "save" connection, wait for all workers, ask for the "audit" connection, then keep
     * the "save" connection until every worker has asked.
     */
    private static void holdOneThenAskForASecond(HikariDataSource hikari, CyclicBarrier allHoldFirst,
            CyclicBarrier allTriedSecond, AtomicInteger secondTimeouts) throws Exception {
        try (var _ = hikari.getConnection()) {
            allHoldFirst.await(BARRIER_TIMEOUT_MS, TimeUnit.MILLISECONDS);
            try (Connection second = hikari.getConnection()) {
                if (!second.isValid(1)) {
                    throw new IllegalStateException("second connection is not valid");
                }
            } catch (SQLTransientConnectionException _) {
                secondTimeouts.incrementAndGet();
            }
            allTriedSecond.await(BARRIER_TIMEOUT_MS, TimeUnit.MILLISECONDS);
        }
    }

    /**
     * Takes every connection the pool can hold once, then gives them all back, so the measured phase only ever uses
     * existing connections. Hikari creates connections one at a time, so on a slow runner a request here may time
     * out; it is retried until roughly {@link #WARM_UP_TIMEOUT_MS} has passed (the last request can add one
     * connection timeout on top).
     */
    private static void fillPool(HikariDataSource hikari, int dbMaxPoolSize) throws SQLException {
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(WARM_UP_TIMEOUT_MS);
        List<Connection> held = new ArrayList<>();
        try {
            while (held.size() < dbMaxPoolSize) {
                try {
                    held.add(hikari.getConnection());
                } catch (SQLTransientConnectionException e) {
                    if (System.nanoTime() - deadline > 0) {
                        throw e;
                    }
                }
            }
        } finally {
            for (Connection c : held) {
                c.close();
            }
        }
    }

    @Test
    void hikariPool_asManyWorkersAsConnections_starvesOnTheSecondConnection() throws Exception {
        // the failure the cap prevents: every worker holds a connection and waits for a second one, so all of them
        // time out
        assertEquals(CONFIGURED_WORKERS, secondConnectionTimeouts(10, CONFIGURED_WORKERS, STARVATION_TIMEOUT_MS));
    }

    @Test
    void hikariPool_cappedWorkerCount_neverTimesOut() throws Exception {
        assertEquals(0, secondConnectionTimeouts(10, UploadWorkerSizing.effectiveWorkers(CONFIGURED_WORKERS, 10),
                NO_STARVATION_TIMEOUT_MS));
        assertEquals(0, secondConnectionTimeouts(21, UploadWorkerSizing.effectiveWorkers(CONFIGURED_WORKERS, 21),
                NO_STARVATION_TIMEOUT_MS));
        assertEquals(0, secondConnectionTimeouts(3, UploadWorkerSizing.effectiveWorkers(CONFIGURED_WORKERS, 3),
                NO_STARVATION_TIMEOUT_MS));
    }
}
