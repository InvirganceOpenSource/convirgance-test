/*
 * The MIT License
 *
 * Copyright 2026 INVIRGANCE LLC.
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package com.invirgance.convirgance.test.jdbc;

import java.sql.Array;
import java.sql.Blob;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.Clob;
import java.sql.DatabaseMetaData;
import java.sql.NClob;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.SQLClientInfoException;
import java.sql.SQLWarning;
import java.sql.SQLXML;
import java.sql.Savepoint;
import java.sql.Statement;
import java.sql.Struct;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.Executor;

/**
 * A {@link Connection} test double backed by a {@link TestDatabase}. It records
 * transaction activity (commit/rollback counts, auto-commit state) and the
 * statements created from it, so tests can assert on lifecycle behavior. The
 * statement-creation and lifecycle members are real; the rest of the
 * {@code Connection} surface throws {@link UnsupportedOperationException}.
 *
 * <p>{@code beginRequest()}/{@code endRequest()} are deliberately not
 * overridden — they are default no-ops on {@code java.sql.Connection}, so
 * {@code DBMS.update} works unchanged.</p>
 *
 * @author jbanes
 */
public class TestConnection implements Connection
{
    private final TestDatabase database;
    private final List<Statement> statements = new ArrayList<>();
    private boolean closed;
    private boolean autoCommit = true;
    private int commitCount;
    private int rollbackCount;

    TestConnection(TestDatabase database)
    {
        this.database = database;
    }

    /**
     * The database this connection serves.
     *
     * @return The owning {@link TestDatabase}
     */
    public TestDatabase getDatabase()
    {
        return database;
    }

    /**
     * The number of {@link #commit()} calls on this connection.
     *
     * @return The commit count
     */
    public int getCommitCount()
    {
        return commitCount;
    }

    /**
     * The number of {@link #rollback()} calls on this connection.
     *
     * @return The rollback count
     */
    public int getRollbackCount()
    {
        return rollbackCount;
    }

    /**
     * The statements created from this connection, in order.
     *
     * @return An unmodifiable snapshot of the created statements
     */
    public List<Statement> getCreatedStatements()
    {
        synchronized(statements)
        {
            return Collections.unmodifiableList(new ArrayList<>(statements));
        }
    }

    @Override
    public Statement createStatement() throws SQLException
    {
        TestStatement statement;

        checkClosed();
        statement = new TestStatement(database, this);
        statements.add(statement);

        return statement;
    }

    @Override
    public PreparedStatement prepareStatement(String sql) throws SQLException
    {
        PreparedStatement statement;

        checkClosed();
        statement = new TestPreparedStatement(database, this, sql);
        statements.add(statement);

        return statement;
    }

    @Override
    public PreparedStatement prepareStatement(String sql, int resultSetType, int resultSetConcurrency) throws SQLException
    {
        return prepareStatement(sql);
    }

    @Override
    public PreparedStatement prepareStatement(String sql, int resultSetType, int resultSetConcurrency, int resultSetHoldability) throws SQLException
    {
        return prepareStatement(sql);
    }

    @Override
    public void setAutoCommit(boolean autoCommit) throws SQLException
    {
        checkClosed();
        this.autoCommit = autoCommit;
    }

    @Override
    public boolean getAutoCommit() throws SQLException
    {
        return autoCommit;
    }

    @Override
    public void commit() throws SQLException
    {
        checkClosed();
        commitCount++;
    }

    @Override
    public void rollback() throws SQLException
    {
        checkClosed();
        rollbackCount++;
    }

    @Override
    public void close() throws SQLException
    {
        closed = true;
    }

    @Override
    public boolean isClosed() throws SQLException
    {
        return closed;
    }

    @Override
    public boolean isValid(int timeout) throws SQLException
    {
        return !closed;
    }

    @Override
    public SQLWarning getWarnings() throws SQLException
    {
        return null;
    }

    @Override
    public void clearWarnings() throws SQLException
    {
    }

    @Override
    public boolean isWrapperFor(Class<?> iface) throws SQLException
    {
        return iface.isInstance(this);
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T> T unwrap(Class<T> iface) throws SQLException
    {
        if(iface.isInstance(this)) return (T) this;
        if(iface.isInstance(database)) return (T) database;

        throw new SQLException(iface.getName() + " is not a wrapper for TestConnection");
    }

    void checkClosed() throws SQLException
    {
        if(closed) throw new SQLException("Connection is closed");
    }

    @Override
    public CallableStatement prepareCall(String arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support prepareCall");
    }

    @Override
    public String nativeSQL(String arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support nativeSQL");
    }

    @Override
    public DatabaseMetaData getMetaData() throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support getMetaData");
    }

    @Override
    public void setReadOnly(boolean arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support setReadOnly");
    }

    @Override
    public boolean isReadOnly() throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support isReadOnly");
    }

    @Override
    public void setCatalog(String arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support setCatalog");
    }

    @Override
    public String getCatalog() throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support getCatalog");
    }

    @Override
    public void setTransactionIsolation(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support setTransactionIsolation");
    }

    @Override
    public int getTransactionIsolation() throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support getTransactionIsolation");
    }

    @Override
    public Statement createStatement(int arg0, int arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support createStatement");
    }

    @Override
    public CallableStatement prepareCall(String arg0, int arg1, int arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support prepareCall");
    }

    @Override
    public Map<String, Class<?>> getTypeMap() throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support getTypeMap");
    }

    @Override
    public void setTypeMap(Map<String, Class<?>> arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support setTypeMap");
    }

    @Override
    public void setHoldability(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support setHoldability");
    }

    @Override
    public int getHoldability() throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support getHoldability");
    }

    @Override
    public Savepoint setSavepoint() throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support setSavepoint");
    }

    @Override
    public Savepoint setSavepoint(String arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support setSavepoint");
    }

    @Override
    public void rollback(Savepoint arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support rollback");
    }

    @Override
    public void releaseSavepoint(Savepoint arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support releaseSavepoint");
    }

    @Override
    public Statement createStatement(int arg0, int arg1, int arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support createStatement");
    }

    @Override
    public CallableStatement prepareCall(String arg0, int arg1, int arg2, int arg3) throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support prepareCall");
    }

    @Override
    public PreparedStatement prepareStatement(String arg0, int arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support prepareStatement");
    }

    @Override
    public PreparedStatement prepareStatement(String arg0, int[] arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support prepareStatement");
    }

    @Override
    public PreparedStatement prepareStatement(String arg0, String[] arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support prepareStatement");
    }

    @Override
    public Clob createClob() throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support createClob");
    }

    @Override
    public Blob createBlob() throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support createBlob");
    }

    @Override
    public NClob createNClob() throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support createNClob");
    }

    @Override
    public SQLXML createSQLXML() throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support createSQLXML");
    }

    @Override
    public void setClientInfo(String arg0, String arg1) throws SQLClientInfoException
    {
        throw new UnsupportedOperationException("TestConnection does not support setClientInfo");
    }

    @Override
    public void setClientInfo(Properties arg0) throws SQLClientInfoException
    {
        throw new UnsupportedOperationException("TestConnection does not support setClientInfo");
    }

    @Override
    public String getClientInfo(String arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support getClientInfo");
    }

    @Override
    public Properties getClientInfo() throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support getClientInfo");
    }

    @Override
    public Array createArrayOf(String arg0, Object[] arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support createArrayOf");
    }

    @Override
    public Struct createStruct(String arg0, Object[] arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support createStruct");
    }

    @Override
    public void setSchema(String arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support setSchema");
    }

    @Override
    public String getSchema() throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support getSchema");
    }

    @Override
    public void abort(Executor arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support abort");
    }

    @Override
    public void setNetworkTimeout(Executor arg0, int arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support setNetworkTimeout");
    }

    @Override
    public int getNetworkTimeout() throws SQLException
    {
        throw new UnsupportedOperationException("TestConnection does not support getNetworkTimeout");
    }
}