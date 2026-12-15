package com.mdtlabs.coreplatform.adminservice.repository;

import org.mockito.stubbing.Answer;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ParameterMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A {@link DataSource} for unit tests of the JDBC repositories, without a database: every prepared statement is recorded
 * with its bound parameters (one map per batch entry), queries return the rows queued with {@link #returns}, and updates
 * return the counts queued with {@link #updates} (1 when none is queued). The SQL itself is not executed.
 */
public final class FakeJdbc {

	/** One prepared statement: its SQL, its parameters by index, and one parameter map per batch entry. */
	public record Call(String sql, Map<Integer, Object> params, List<Map<Integer, Object>> batch) {
		public List<Object> values() {
			return new ArrayList<>(params.values());
		}
	}

	private final List<Call> calls = new ArrayList<>();
	private final Deque<List<Map<String, Object>>> results = new ArrayDeque<>();
	private final Deque<Integer> updateCounts = new ArrayDeque<>();
	private final DataSource dataSource = mock(DataSource.class);

	public FakeJdbc() {
		try {
			Connection connection = mock(Connection.class);
			DatabaseMetaData metaData = mock(DatabaseMetaData.class);
			when(metaData.supportsBatchUpdates()).thenReturn(true);
			when(metaData.getDatabaseProductName()).thenReturn("PostgreSQL");
			when(metaData.getDriverName()).thenReturn("PostgreSQL JDBC Driver");
			when(connection.getMetaData()).thenReturn(metaData);
			when(connection.prepareStatement(anyString())).thenAnswer(inv -> statement(connection, inv.getArgument(0)));
			when(dataSource.getConnection()).thenReturn(connection);
		} catch (SQLException e) {
			throw new IllegalStateException(e);
		}
	}

	/** A row with its columns in order (index access follows this order). */
	public static Map<String, Object> row(Object... columnsAndValues) {
		Map<String, Object> row = new LinkedHashMap<>();
		for (int i = 0; i < columnsAndValues.length; i += 2) {
			row.put((String) columnsAndValues[i], columnsAndValues[i + 1]);
		}
		return row;
	}

	/** A transaction template whose transactions are not real; the status of the last one is stored in {@code lastStatus[0]}. */
	public static TransactionTemplate transactions(SimpleTransactionStatus[] lastStatus) {
		PlatformTransactionManager manager = mock(PlatformTransactionManager.class);
		when(manager.getTransaction(any())).thenAnswer(inv -> {
			lastStatus[0] = new SimpleTransactionStatus();
			return lastStatus[0];
		});
		return new TransactionTemplate(manager);
	}

	@SafeVarargs
	public final FakeJdbc returns(Map<String, Object>... rows) {
		results.add(List.of(rows));
		return this;
	}

	public FakeJdbc updates(int... counts) {
		for (int count : counts) {
			updateCounts.add(count);
		}
		return this;
	}

	public DataSource dataSource() {
		return dataSource;
	}

	public List<Call> calls() {
		return calls;
	}

	public Call call(int index) {
		return calls.get(index);
	}

	public Call last() {
		return calls.get(calls.size() - 1);
	}

	private PreparedStatement statement(Connection connection, String sql) throws SQLException {
		Map<Integer, Object> params = new TreeMap<>();
		List<Map<Integer, Object>> batch = new ArrayList<>();
		calls.add(new Call(sql, params, batch));
		PreparedStatement ps = mock(PreparedStatement.class);
		Answer<Void> capture = inv -> {
			params.put(inv.getArgument(0), inv.getArgument(1));
			return null;
		};
		doAnswer(capture).when(ps).setObject(anyInt(), any());
		doAnswer(capture).when(ps).setObject(anyInt(), any(), anyInt());
		doAnswer(capture).when(ps).setString(anyInt(), any());
		doAnswer(capture).when(ps).setInt(anyInt(), anyInt());
		doAnswer(capture).when(ps).setLong(anyInt(), anyLong());
		doAnswer(capture).when(ps).setBoolean(anyInt(), anyBoolean());
		doAnswer(capture).when(ps).setTimestamp(anyInt(), any());
		doAnswer(inv -> {
			params.put(inv.getArgument(0), null);
			return null;
		}).when(ps).setNull(anyInt(), anyInt());
		doAnswer(inv -> {
			batch.add(new TreeMap<>(params));
			return null;
		}).when(ps).addBatch();
		ParameterMetaData parameterMetaData = mock(ParameterMetaData.class);
		when(parameterMetaData.getParameterType(anyInt())).thenReturn(Types.VARCHAR);
		when(ps.getParameterMetaData()).thenReturn(parameterMetaData);
		when(ps.getConnection()).thenReturn(connection);
		when(ps.executeQuery()).thenAnswer(inv -> resultSet(results.isEmpty() ? List.of() : results.poll()));
		when(ps.executeUpdate()).thenAnswer(inv -> updateCounts.isEmpty() ? 1 : updateCounts.poll());
		when(ps.executeBatch()).thenAnswer(inv -> {
			int[] counts = new int[batch.size()];
			java.util.Arrays.fill(counts, 1);
			return counts;
		});
		return ps;
	}

	private static ResultSet resultSet(List<Map<String, Object>> rows) throws SQLException {
		ResultSet rs = mock(ResultSet.class);
		int[] position = {-1};
		boolean[] wasNull = {false};
		java.util.function.Function<Object, Object> value = key -> {
			Map<String, Object> row = rows.get(position[0]);
			Object v = key instanceof Integer index ? new ArrayList<>(row.values()).get(index - 1) : row.get((String) key);
			wasNull[0] = v == null;
			return v;
		};
		when(rs.next()).thenAnswer(inv -> ++position[0] < rows.size());
		when(rs.wasNull()).thenAnswer(inv -> wasNull[0]);
		when(rs.getString(anyString())).thenAnswer(inv -> text(value.apply(inv.getArgument(0))));
		when(rs.getString(anyInt())).thenAnswer(inv -> text(value.apply(inv.getArgument(0))));
		when(rs.getLong(anyString())).thenAnswer(inv -> number(value.apply(inv.getArgument(0))).longValue());
		when(rs.getLong(anyInt())).thenAnswer(inv -> number(value.apply(inv.getArgument(0))).longValue());
		when(rs.getInt(anyString())).thenAnswer(inv -> number(value.apply(inv.getArgument(0))).intValue());
		when(rs.getInt(anyInt())).thenAnswer(inv -> number(value.apply(inv.getArgument(0))).intValue());
		when(rs.getBoolean(anyString())).thenAnswer(inv -> Boolean.TRUE.equals(value.apply(inv.getArgument(0))));
		when(rs.getBoolean(anyInt())).thenAnswer(inv -> Boolean.TRUE.equals(value.apply(inv.getArgument(0))));
		when(rs.getTimestamp(anyString())).thenAnswer(inv -> (Timestamp) value.apply(inv.getArgument(0)));
		when(rs.getObject(anyString())).thenAnswer(inv -> value.apply(inv.getArgument(0)));
		when(rs.getObject(anyInt())).thenAnswer(inv -> value.apply(inv.getArgument(0)));
		when(rs.getObject(anyString(), eq(Long.class))).thenAnswer(inv -> {
			Object v = value.apply(inv.getArgument(0));
			return v == null ? null : number(v).longValue();
		});
		when(rs.getObject(anyString(), eq(java.time.OffsetDateTime.class))).thenAnswer(inv -> value.apply(inv.getArgument(0)));
		ResultSetMetaData metaData = mock(ResultSetMetaData.class);
		when(metaData.getColumnCount()).thenReturn(rows.isEmpty() ? 1 : rows.get(0).size());
		when(rs.getMetaData()).thenReturn(metaData);
		return rs;
	}

	private static String text(Object value) {
		return value == null ? null : value.toString();
	}

	private static Number number(Object value) {
		return value == null ? 0 : (Number) value;
	}
}
