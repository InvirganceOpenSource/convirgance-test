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

import java.io.InputStream;
import java.io.Reader;
import java.math.BigDecimal;
import java.net.URL;
import java.sql.Array;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Date;
import java.sql.NClob;
import java.sql.ParameterMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSetMetaData;
import java.sql.Ref;
import java.sql.RowId;
import java.sql.SQLException;
import java.sql.SQLXML;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

/**
 * A {@link PreparedStatement} test double implementing the contract convirgance's
 * {@code DBMS} exercises: {@code setObject} parameter recording,
 * {@code executeQuery}/{@code execute}/{@code executeUpdate}, and JDBC batching
 * ({@code addBatch}/{@code clearBatch}/{@code executeBatch}). It extends
 * {@link TestStatement}, inheriting the {@code Statement} members. Typed setters
 * ({@code setString}, {@code setInt}, …) are not supported — {@code setObject}
 * covers everything convirgance uses.
 *
 * @author jbanes
 */
public class TestPreparedStatement extends TestStatement implements PreparedStatement
{
    private final String sql;
    private Object[] parameters;
    private final List<Object[]> batch;

    TestPreparedStatement(TestDatabase database, TestConnection connection, String sql)
    {
        super(database, connection);
        this.sql = sql;
        this.parameters = new Object[0];
        this.batch = new ArrayList<>();
    }

    /**
     * The bindings currently set on this statement, positioned against the
     * {@code ?} placeholders (unset positions are {@code null}). Exposed for
     * diagnostics; the authoritative audit trail is
     * {@link TestDatabase#getQuerySubmissions()}.
     *
     * @return A copy of the current bindings
     */
    public Object[] getBindings()
    {
        return parameters.clone();
    }

    /**
     * The SQL this statement was prepared with.
     *
     * @return The SQL
     */
    public String getSql()
    {
        return sql;
    }

    @Override
    public void setObject(int parameterIndex, Object x) throws SQLException
    {
        setParam(parameterIndex, x);
    }

    @Override
    public void setObject(int parameterIndex, Object x, int targetSqlType) throws SQLException
    {
        setParam(parameterIndex, x);
    }

    @Override
    public void setObject(int parameterIndex, Object x, int targetSqlType, int scaleOrLength) throws SQLException
    {
        setParam(parameterIndex, x);
    }

    @Override
    public void clearParameters() throws SQLException
    {
        checkClosed();
        this.parameters = new Object[0];
    }

    @Override
    public java.sql.ResultSet executeQuery() throws SQLException
    {
        checkClosed();
        database.record(sql, parameters, TestQuerySubmission.Kind.QUERY);

        return toResultSet(database.resolve(sql, parameters));
    }

    @Override
    public int executeUpdate() throws SQLException
    {
        checkClosed();
        database.record(sql, parameters, TestQuerySubmission.Kind.UPDATE);

        return toUpdateCount(database.resolve(sql, parameters));
    }

    @Override
    public boolean execute() throws SQLException
    {
        checkClosed();
        database.record(sql, parameters, TestQuerySubmission.Kind.EXECUTE);

        return setExecuteResult(database.resolve(sql, parameters));
    }

    @Override
    public void addBatch() throws SQLException
    {
        checkClosed();
        batch.add(parameters.clone());
    }

    @Override
    public void clearBatch() throws SQLException
    {
        checkClosed();
        batch.clear();
    }

    @Override
    public int[] executeBatch() throws SQLException
    {
        int[] counts;
        TestDatabase.Payload payload;

        checkClosed();
        database.record(sql, null, TestQuerySubmission.Kind.BATCH);

        counts = new int[batch.size()];
        for(int i = 0; i < batch.size(); i++)
        {
            payload = database.resolve(sql, batch.get(i));
            counts[i] = payload == null ? 1 : (payload.rows ? 0 : payload.updateCount);
        }

        batch.clear();

        return counts;
    }

    @Override
    public String toString()
    {
        return "TestPreparedStatement[" + sql + "] " + Arrays.toString(parameters);
    }

    private void setParam(int parameterIndex, Object value) throws SQLException
    {
        Object[] grown;

        checkClosed();
        if(parameterIndex < 1) throw new SQLException("Parameter index must be 1 or greater: " + parameterIndex);

        if(parameterIndex > parameters.length)
        {
            grown = new Object[parameterIndex];
            System.arraycopy(parameters, 0, grown, 0, parameters.length);
            this.parameters = grown;
        }

        this.parameters[parameterIndex - 1] = value;
    }

    @Override
    public void setNull(int arg0, int arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setNull");
    }

    @Override
    public void setBoolean(int arg0, boolean arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setBoolean");
    }

    @Override
    public void setByte(int arg0, byte arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setByte");
    }

    @Override
    public void setShort(int arg0, short arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setShort");
    }

    @Override
    public void setInt(int arg0, int arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setInt");
    }

    @Override
    public void setLong(int arg0, long arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setLong");
    }

    @Override
    public void setFloat(int arg0, float arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setFloat");
    }

    @Override
    public void setDouble(int arg0, double arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setDouble");
    }

    @Override
    public void setBigDecimal(int arg0, BigDecimal arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setBigDecimal");
    }

    @Override
    public void setString(int arg0, String arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setString");
    }

    @Override
    public void setBytes(int arg0, byte[] arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setBytes");
    }

    @Override
    public void setDate(int arg0, Date arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setDate");
    }

    @Override
    public void setTime(int arg0, Time arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setTime");
    }

    @Override
    public void setTimestamp(int arg0, Timestamp arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setTimestamp");
    }

    @Override
    public void setAsciiStream(int arg0, InputStream arg1, int arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setAsciiStream");
    }

    @Override
    public void setUnicodeStream(int arg0, InputStream arg1, int arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setUnicodeStream");
    }

    @Override
    public void setBinaryStream(int arg0, InputStream arg1, int arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setBinaryStream");
    }

    @Override
    public void setCharacterStream(int arg0, Reader arg1, int arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setCharacterStream");
    }

    @Override
    public void setRef(int arg0, Ref arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setRef");
    }

    @Override
    public void setBlob(int arg0, Blob arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setBlob");
    }

    @Override
    public void setClob(int arg0, Clob arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setClob");
    }

    @Override
    public void setArray(int arg0, Array arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setArray");
    }

    @Override
    public ResultSetMetaData getMetaData() throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support getMetaData");
    }

    @Override
    public void setDate(int arg0, Date arg1, Calendar arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setDate");
    }

    @Override
    public void setTime(int arg0, Time arg1, Calendar arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setTime");
    }

    @Override
    public void setTimestamp(int arg0, Timestamp arg1, Calendar arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setTimestamp");
    }

    @Override
    public void setNull(int arg0, int arg1, String arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setNull");
    }

    @Override
    public void setURL(int arg0, URL arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setURL");
    }

    @Override
    public ParameterMetaData getParameterMetaData() throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support getParameterMetaData");
    }

    @Override
    public void setRowId(int arg0, RowId arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setRowId");
    }

    @Override
    public void setNString(int arg0, String arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setNString");
    }

    @Override
    public void setNCharacterStream(int arg0, Reader arg1, long arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setNCharacterStream");
    }

    @Override
    public void setNClob(int arg0, NClob arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setNClob");
    }

    @Override
    public void setClob(int arg0, Reader arg1, long arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setClob");
    }

    @Override
    public void setBlob(int arg0, InputStream arg1, long arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setBlob");
    }

    @Override
    public void setNClob(int arg0, Reader arg1, long arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setNClob");
    }

    @Override
    public void setSQLXML(int arg0, SQLXML arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setSQLXML");
    }

    @Override
    public void setAsciiStream(int arg0, InputStream arg1, long arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setAsciiStream");
    }

    @Override
    public void setBinaryStream(int arg0, InputStream arg1, long arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setBinaryStream");
    }

    @Override
    public void setCharacterStream(int arg0, Reader arg1, long arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setCharacterStream");
    }

    @Override
    public void setAsciiStream(int arg0, InputStream arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setAsciiStream");
    }

    @Override
    public void setBinaryStream(int arg0, InputStream arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setBinaryStream");
    }

    @Override
    public void setCharacterStream(int arg0, Reader arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setCharacterStream");
    }

    @Override
    public void setNCharacterStream(int arg0, Reader arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setNCharacterStream");
    }

    @Override
    public void setClob(int arg0, Reader arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setClob");
    }

    @Override
    public void setBlob(int arg0, InputStream arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setBlob");
    }

    @Override
    public void setNClob(int arg0, Reader arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestPreparedStatement does not support setNClob");
    }
}