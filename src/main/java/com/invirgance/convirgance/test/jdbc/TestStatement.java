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

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLWarning;
import java.sql.Statement;
import java.util.ArrayList;

/**
 * A minimal {@link Statement} test double. The no-argument SQL methods
 * ({@code execute}/{@code executeQuery}/{@code executeUpdate}) route through
 * the owning {@link TestDatabase} with no bindings; lifecycle and fetch-size
 * members behave sensibly. Everything else throws
 * {@link UnsupportedOperationException} — use {@link TestPreparedStatement}
 * for parameterized and batch work.
 *
 * @author jbanes
 */
public class TestStatement implements Statement
{
    final TestDatabase database;
    final TestConnection connection;
    boolean closed;
    int fetchSize;
    ResultSet lastResultSet;
    int lastUpdateCount;

    TestStatement(TestDatabase database, TestConnection connection)
    {
        this.database = database;
        this.connection = connection;
    }

    @Override
    public ResultSet executeQuery(String sql) throws SQLException
    {
        checkClosed();
        database.record(sql, null, TestQuerySubmission.Kind.QUERY);

        return toResultSet(database.resolve(sql, null));
    }

    @Override
    public int executeUpdate(String sql) throws SQLException
    {
        checkClosed();
        database.record(sql, null, TestQuerySubmission.Kind.UPDATE);

        return toUpdateCount(database.resolve(sql, null));
    }

    @Override
    public boolean execute(String sql) throws SQLException
    {
        checkClosed();
        database.record(sql, null, TestQuerySubmission.Kind.EXECUTE);

        return setExecuteResult(database.resolve(sql, null));
    }

    @Override
    public ResultSet getResultSet() throws SQLException
    {
        return lastResultSet;
    }

    @Override
    public int getUpdateCount() throws SQLException
    {
        return lastUpdateCount;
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
    public SQLWarning getWarnings() throws SQLException
    {
        return null;
    }

    @Override
    public void clearWarnings() throws SQLException
    {
    }

    @Override
    public void setFetchSize(int rows) throws SQLException
    {
        checkClosed();
        this.fetchSize = rows;
    }

    @Override
    public int getFetchSize() throws SQLException
    {
        return fetchSize;
    }

    @Override
    public Connection getConnection() throws SQLException
    {
        return connection;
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

        throw new SQLException(iface.getName() + " is not a wrapper for TestStatement");
    }

    void checkClosed() throws SQLException
    {
        if(closed) throw new SQLException("Statement is closed");
    }

    ResultSet toResultSet(TestDatabase.Payload payload)
    {
        if(payload == null || !payload.rows) return new TestResultSet(new String[0], new ArrayList<>());

        return new TestResultSet(payload.columns, payload.data);
    }

    int toUpdateCount(TestDatabase.Payload payload)
    {
        if(payload == null || payload.rows) return 0;

        return payload.updateCount;
    }

    boolean setExecuteResult(TestDatabase.Payload payload)
    {
        if(payload == null || !payload.rows)
        {
            lastResultSet = null;
            lastUpdateCount = payload == null ? 0 : payload.updateCount;
            return false;
        }

        lastResultSet = new TestResultSet(payload.columns, payload.data);
        lastUpdateCount = 0;
        return true;
    }

    @Override
    public int getMaxFieldSize() throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support getMaxFieldSize");
    }

    @Override
    public void setMaxFieldSize(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support setMaxFieldSize");
    }

    @Override
    public int getMaxRows() throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support getMaxRows");
    }

    @Override
    public void setMaxRows(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support setMaxRows");
    }

    @Override
    public void setEscapeProcessing(boolean arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support setEscapeProcessing");
    }

    @Override
    public int getQueryTimeout() throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support getQueryTimeout");
    }

    @Override
    public void setQueryTimeout(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support setQueryTimeout");
    }

    @Override
    public void cancel() throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support cancel");
    }

    @Override
    public void setCursorName(String arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support setCursorName");
    }

    @Override
    public boolean getMoreResults() throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support getMoreResults");
    }

    @Override
    public void setFetchDirection(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support setFetchDirection");
    }

    @Override
    public int getFetchDirection() throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support getFetchDirection");
    }

    @Override
    public int getResultSetConcurrency() throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support getResultSetConcurrency");
    }

    @Override
    public int getResultSetType() throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support getResultSetType");
    }

    @Override
    public void addBatch(String arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support addBatch");
    }

    @Override
    public void clearBatch() throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support clearBatch");
    }

    @Override
    public int[] executeBatch() throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support executeBatch");
    }

    @Override
    public boolean getMoreResults(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support getMoreResults");
    }

    @Override
    public ResultSet getGeneratedKeys() throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support getGeneratedKeys");
    }

    @Override
    public int executeUpdate(String arg0, int arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support executeUpdate");
    }

    @Override
    public int executeUpdate(String arg0, int[] arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support executeUpdate");
    }

    @Override
    public int executeUpdate(String arg0, String[] arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support executeUpdate");
    }

    @Override
    public boolean execute(String arg0, int arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support execute");
    }

    @Override
    public boolean execute(String arg0, int[] arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support execute");
    }

    @Override
    public boolean execute(String arg0, String[] arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support execute");
    }

    @Override
    public int getResultSetHoldability() throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support getResultSetHoldability");
    }

    @Override
    public void setPoolable(boolean arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support setPoolable");
    }

    @Override
    public boolean isPoolable() throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support isPoolable");
    }

    @Override
    public void closeOnCompletion() throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support closeOnCompletion");
    }

    @Override
    public boolean isCloseOnCompletion() throws SQLException
    {
        throw new UnsupportedOperationException("TestStatement does not support isCloseOnCompletion");
    }
}