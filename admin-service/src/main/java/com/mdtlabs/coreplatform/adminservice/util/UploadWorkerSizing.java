package com.mdtlabs.coreplatform.adminservice.util;

import java.sql.SQLException;
import java.util.OptionalInt;

import javax.sql.DataSource;

import com.zaxxer.hikari.HikariConfigMXBean;
import com.zaxxer.hikari.HikariDataSource;

import com.mdtlabs.coreplatform.adminservice.AdminConstants;

/**
 * <p>
 * Works out how many region-upload workers the database connection pool can safely feed.
 * </p>
 * <p>
 * An upload worker holds one connection for its save transaction and, in {@code afterCommit}, needs a second one
 * for the audit write ({@link AdminConstants#UPLOAD_CONNECTIONS_PER_WORKER}). With as many workers as pool
 * connections every worker can hold its first connection while waiting for a second, and each then waits for
 * Hikari's connection timeout. The limit is therefore
 * {@code (maxPoolSize - reserved) / connectionsPerWorker}, rounded down, with
 * {@link AdminConstants#UPLOAD_RESERVED_CONNECTIONS} connection left for other requests.
 * </p>
 * <p>
 * Assumptions: the figure is per upload and does not account for several uploads running at once or for heavy
 * other traffic on the same pool; it keeps the worker count well below the pool size, it does not prove the
 * absence of connection starvation.
 * </p>
 */
public final class UploadWorkerSizing {

    private UploadWorkerSizing() {
    }

    /**
     * Number of workers to run: the configured value, capped by what the pool supports, and at least one.
     *
     * @param configuredWorkers requested worker count ({@code region.upload.thread-pool-size}); values below 1 count as 1
     * @param dbMaxPoolSize     maximum size of the database connection pool
     * @return the effective worker count, never below 1 and never above {@code configuredWorkers}
     * @throws IllegalStateException when the pool cannot support even one worker
     */
    public static int effectiveWorkers(int configuredWorkers, int dbMaxPoolSize) {
        int supported = (dbMaxPoolSize - AdminConstants.UPLOAD_RESERVED_CONNECTIONS)
                / AdminConstants.UPLOAD_CONNECTIONS_PER_WORKER;
        if (supported < 1) {
            throw new IllegalStateException(String.format(AdminConstants.MSG_UPLOAD_DB_POOL_TOO_SMALL,
                    minimumPoolSize(), dbMaxPoolSize));
        }
        return Math.min(Math.max(1, configuredWorkers), supported);
    }

    /** Smallest pool that supports one worker. */
    public static int minimumPoolSize() {
        return AdminConstants.UPLOAD_CONNECTIONS_PER_WORKER + AdminConstants.UPLOAD_RESERVED_CONNECTIONS;
    }

    /**
     * The effective maximum pool size of a Hikari data source, looking through wrappers and proxies.
     *
     * @return the pool maximum, or empty when {@code dataSource} is null or not backed by Hikari
     */
    public static OptionalInt maxPoolSize(DataSource dataSource) {
        if (dataSource == null) {
            return OptionalInt.empty();
        }
        if (dataSource instanceof HikariConfigMXBean hikari) {
            return OptionalInt.of(hikari.getMaximumPoolSize());
        }
        try {
            if (dataSource.isWrapperFor(HikariDataSource.class)) {
                return OptionalInt.of(dataSource.unwrap(HikariDataSource.class).getMaximumPoolSize());
            }
        } catch (SQLException e) {
            return OptionalInt.empty();
        }
        return OptionalInt.empty();
    }
}
