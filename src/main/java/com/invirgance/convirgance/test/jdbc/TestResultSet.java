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
import java.sql.Ref;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.RowId;
import java.sql.SQLException;
import java.sql.SQLWarning;
import java.sql.SQLXML;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.Calendar;
import java.util.List;
import java.util.Map;

/**
 * A read-only, forward-only {@link ResultSet} over registered rows. This is the
 * only cursor shape convirgance's {@code DBMS} requests
 * ({@code TYPE_FORWARD_ONLY}/{@code CONCUR_READ_ONLY}), so the cursor, metadata,
 * and value-accessor members are real; the remaining ~155 members (updatable
 * cursor operations, scrolling, stream/SQL-value getters) throw
 * {@link UnsupportedOperationException}.
 *
 * <p>{@link #getObject(int)} passes the registered value through unchanged —
 * the path {@code DBMS} uses — so registered {@code Integer}s, {@code String}s,
 * and other objects surface in query results exactly as registered. Typed
 * getters convert best-effort ({@code null} yields the Java zero/false with
 * {@link #wasNull()} set; unconvertible values raise {@link SQLException}).</p>
 *
 * @author jbanes
 */
public class TestResultSet implements ResultSet
{
    private final String[] columns;
    private final List<Object[]> rows;
    private final TestResultSetMetaData metaData;
    private int position = -1;
    private boolean closed;
    private boolean wasNull;

    TestResultSet(String[] columns, List<Object[]> rows)
    {
        this.columns = columns;
        this.rows = rows;
        this.metaData = new TestResultSetMetaData(columns, rows.isEmpty() ? null : rows.get(0));
    }

    @Override
    public boolean next() throws SQLException
    {
        checkOpen();
        position++;

        return position < rows.size();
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
    public boolean wasNull() throws SQLException
    {
        return wasNull;
    }

    @Override
    public ResultSetMetaData getMetaData() throws SQLException
    {
        checkOpen();

        return metaData;
    }

    @Override
    public int findColumn(String columnLabel) throws SQLException
    {
        checkOpen();

        for(int i = 0; i < columns.length; i++)
        {
            if(columns[i].equalsIgnoreCase(columnLabel)) return i + 1;
        }

        throw new SQLException("Column not found: " + columnLabel);
    }

    @Override
    public Object getObject(int columnIndex) throws SQLException
    {
        return current(columnIndex);
    }

    @Override
    public Object getObject(String columnLabel) throws SQLException
    {
        return getObject(findColumn(columnLabel));
    }

    @Override
    public String getString(int columnIndex) throws SQLException
    {
        Object value = current(columnIndex);

        return value == null ? null : value.toString();
    }

    @Override
    public String getString(String columnLabel) throws SQLException
    {
        return getString(findColumn(columnLabel));
    }

    @Override
    public boolean getBoolean(int columnIndex) throws SQLException
    {
        Object value = current(columnIndex);
        if(value == null) return false;
        if(value instanceof Boolean) return (Boolean) value;
        if(value instanceof Number) return ((Number) value).intValue() != 0;
        if(value instanceof String) return Boolean.parseBoolean((String) value);

        throw new SQLException("Cannot convert to boolean: " + value + " (column " + columnIndex + ")");
    }

    @Override
    public boolean getBoolean(String columnLabel) throws SQLException
    {
        return getBoolean(findColumn(columnLabel));
    }

    @Override
    public byte getByte(int columnIndex) throws SQLException
    {
        Object value = current(columnIndex);
        if(value == null) return 0;

        return asNumber(value, columnIndex, "byte").byteValue();
    }

    @Override
    public byte getByte(String columnLabel) throws SQLException
    {
        return getByte(findColumn(columnLabel));
    }

    @Override
    public short getShort(int columnIndex) throws SQLException
    {
        Object value = current(columnIndex);
        if(value == null) return 0;

        return asNumber(value, columnIndex, "short").shortValue();
    }

    @Override
    public short getShort(String columnLabel) throws SQLException
    {
        return getShort(findColumn(columnLabel));
    }

    @Override
    public int getInt(int columnIndex) throws SQLException
    {
        Object value = current(columnIndex);
        if(value == null) return 0;

        return asNumber(value, columnIndex, "int").intValue();
    }

    @Override
    public int getInt(String columnLabel) throws SQLException
    {
        return getInt(findColumn(columnLabel));
    }

    @Override
    public long getLong(int columnIndex) throws SQLException
    {
        Object value = current(columnIndex);
        if(value == null) return 0;

        return asNumber(value, columnIndex, "long").longValue();
    }

    @Override
    public long getLong(String columnLabel) throws SQLException
    {
        return getLong(findColumn(columnLabel));
    }

    @Override
    public float getFloat(int columnIndex) throws SQLException
    {
        Object value = current(columnIndex);
        if(value == null) return 0;

        return asNumber(value, columnIndex, "float").floatValue();
    }

    @Override
    public float getFloat(String columnLabel) throws SQLException
    {
        return getFloat(findColumn(columnLabel));
    }

    @Override
    public double getDouble(int columnIndex) throws SQLException
    {
        Object value = current(columnIndex);
        if(value == null) return 0;

        return asNumber(value, columnIndex, "double").doubleValue();
    }

    @Override
    public double getDouble(String columnLabel) throws SQLException
    {
        return getDouble(findColumn(columnLabel));
    }

    @Override
    public BigDecimal getBigDecimal(int columnIndex) throws SQLException
    {
        Object value = current(columnIndex);
        if(value == null) return null;
        if(value instanceof BigDecimal) return (BigDecimal) value;
        if(value instanceof Number) return new BigDecimal(value.toString());
        if(value instanceof String)
        {
            try
            {
                return new BigDecimal((String) value);
            }
            catch(NumberFormatException e)
            {
                throw new SQLException("Cannot convert to BigDecimal: '" + value + "' (column " + columnIndex + ")", e);
            }
        }

        throw new SQLException("Cannot convert to BigDecimal: " + value + " (column " + columnIndex + ")");
    }

    @Override
    public BigDecimal getBigDecimal(String columnLabel) throws SQLException
    {
        return getBigDecimal(findColumn(columnLabel));
    }

    @Override
    public Date getDate(int columnIndex) throws SQLException
    {
        Object value = current(columnIndex);
        if(value == null) return null;
        if(value instanceof Date) return (Date) value;
        if(value instanceof java.util.Date) return new Date(((java.util.Date) value).getTime());
        if(value instanceof String)
        {
            try
            {
                return Date.valueOf((String) value);
            }
            catch(IllegalArgumentException e)
            {
                throw new SQLException("Cannot convert to Date: '" + value + "' (column " + columnIndex + ")", e);
            }
        }

        throw new SQLException("Cannot convert to Date: " + value + " (column " + columnIndex + ")");
    }

    @Override
    public Date getDate(String columnLabel) throws SQLException
    {
        return getDate(findColumn(columnLabel));
    }

    @Override
    public Time getTime(int columnIndex) throws SQLException
    {
        Object value = current(columnIndex);
        if(value == null) return null;
        if(value instanceof Time) return (Time) value;
        if(value instanceof java.util.Date) return new Time(((java.util.Date) value).getTime());
        if(value instanceof String)
        {
            try
            {
                return Time.valueOf((String) value);
            }
            catch(IllegalArgumentException e)
            {
                throw new SQLException("Cannot convert to Time: '" + value + "' (column " + columnIndex + ")", e);
            }
        }

        throw new SQLException("Cannot convert to Time: " + value + " (column " + columnIndex + ")");
    }

    @Override
    public Time getTime(String columnLabel) throws SQLException
    {
        return getTime(findColumn(columnLabel));
    }

    @Override
    public Timestamp getTimestamp(int columnIndex) throws SQLException
    {
        Object value = current(columnIndex);
        if(value == null) return null;
        if(value instanceof Timestamp) return (Timestamp) value;
        if(value instanceof java.util.Date) return new Timestamp(((java.util.Date) value).getTime());
        if(value instanceof String)
        {
            try
            {
                return Timestamp.valueOf((String) value);
            }
            catch(IllegalArgumentException e)
            {
                throw new SQLException("Cannot convert to Timestamp: '" + value + "' (column " + columnIndex + ")", e);
            }
        }

        throw new SQLException("Cannot convert to Timestamp: " + value + " (column " + columnIndex + ")");
    }

    @Override
    public Timestamp getTimestamp(String columnLabel) throws SQLException
    {
        return getTimestamp(findColumn(columnLabel));
    }

    @Override
    public byte[] getBytes(int columnIndex) throws SQLException
    {
        Object value = current(columnIndex);
        if(value == null) return null;
        if(value instanceof byte[]) return (byte[]) value;
        if(value instanceof String) return ((String) value).getBytes();

        throw new SQLException("Cannot convert to byte[]: " + value + " (column " + columnIndex + ")");
    }

    @Override
    public byte[] getBytes(String columnLabel) throws SQLException
    {
        return getBytes(findColumn(columnLabel));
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

        throw new SQLException(iface.getName() + " is not a wrapper for TestResultSet");
    }

    private void checkOpen() throws SQLException
    {
        if(closed) throw new SQLException("ResultSet is closed");
    }

    private Object current(int columnIndex) throws SQLException
    {
        Object value;

        checkOpen();
        if(position < 0 || position >= rows.size()) throw new SQLException("Invalid cursor position; call next() first");
        if(columnIndex < 1 || columnIndex > columns.length) throw new SQLException("Invalid column index: " + columnIndex);

        value = rows.get(position)[columnIndex - 1];
        wasNull = value == null;

        return value;
    }

    private static BigDecimal asNumber(Object value, int columnIndex, String type) throws SQLException
    {
        if(value instanceof Number) return new BigDecimal(value.toString());
        if(value instanceof String)
        {
            try
            {
                return new BigDecimal((String) value);
            }
            catch(NumberFormatException e)
            {
                throw new SQLException("Cannot convert to " + type + ": '" + value + "' (column " + columnIndex + ")", e);
            }
        }

        throw new SQLException("Cannot convert to " + type + ": " + value + " (column " + columnIndex + ")");
    }

    @Override
    public BigDecimal getBigDecimal(int arg0, int arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getBigDecimal");
    }

    @Override
    public InputStream getAsciiStream(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getAsciiStream");
    }

    @Override
    public InputStream getUnicodeStream(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getUnicodeStream");
    }

    @Override
    public InputStream getBinaryStream(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getBinaryStream");
    }

    @Override
    public BigDecimal getBigDecimal(String arg0, int arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getBigDecimal");
    }

    @Override
    public InputStream getAsciiStream(String arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getAsciiStream");
    }

    @Override
    public InputStream getUnicodeStream(String arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getUnicodeStream");
    }

    @Override
    public InputStream getBinaryStream(String arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getBinaryStream");
    }

    @Override
    public SQLWarning getWarnings() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getWarnings");
    }

    @Override
    public void clearWarnings() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support clearWarnings");
    }

    @Override
    public String getCursorName() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getCursorName");
    }

    @Override
    public Reader getCharacterStream(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getCharacterStream");
    }

    @Override
    public Reader getCharacterStream(String arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getCharacterStream");
    }

    @Override
    public boolean isBeforeFirst() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support isBeforeFirst");
    }

    @Override
    public boolean isAfterLast() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support isAfterLast");
    }

    @Override
    public boolean isFirst() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support isFirst");
    }

    @Override
    public boolean isLast() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support isLast");
    }

    @Override
    public void beforeFirst() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support beforeFirst");
    }

    @Override
    public void afterLast() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support afterLast");
    }

    @Override
    public boolean first() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support first");
    }

    @Override
    public boolean last() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support last");
    }

    @Override
    public int getRow() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getRow");
    }

    @Override
    public boolean absolute(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support absolute");
    }

    @Override
    public boolean relative(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support relative");
    }

    @Override
    public boolean previous() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support previous");
    }

    @Override
    public void setFetchDirection(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support setFetchDirection");
    }

    @Override
    public int getFetchDirection() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getFetchDirection");
    }

    @Override
    public void setFetchSize(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support setFetchSize");
    }

    @Override
    public int getFetchSize() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getFetchSize");
    }

    @Override
    public int getType() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getType");
    }

    @Override
    public int getConcurrency() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getConcurrency");
    }

    @Override
    public boolean rowUpdated() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support rowUpdated");
    }

    @Override
    public boolean rowInserted() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support rowInserted");
    }

    @Override
    public boolean rowDeleted() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support rowDeleted");
    }

    @Override
    public void updateNull(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateNull");
    }

    @Override
    public void updateBoolean(int arg0, boolean arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateBoolean");
    }

    @Override
    public void updateByte(int arg0, byte arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateByte");
    }

    @Override
    public void updateShort(int arg0, short arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateShort");
    }

    @Override
    public void updateInt(int arg0, int arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateInt");
    }

    @Override
    public void updateLong(int arg0, long arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateLong");
    }

    @Override
    public void updateFloat(int arg0, float arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateFloat");
    }

    @Override
    public void updateDouble(int arg0, double arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateDouble");
    }

    @Override
    public void updateBigDecimal(int arg0, BigDecimal arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateBigDecimal");
    }

    @Override
    public void updateString(int arg0, String arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateString");
    }

    @Override
    public void updateBytes(int arg0, byte[] arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateBytes");
    }

    @Override
    public void updateDate(int arg0, Date arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateDate");
    }

    @Override
    public void updateTime(int arg0, Time arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateTime");
    }

    @Override
    public void updateTimestamp(int arg0, Timestamp arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateTimestamp");
    }

    @Override
    public void updateAsciiStream(int arg0, InputStream arg1, int arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateAsciiStream");
    }

    @Override
    public void updateBinaryStream(int arg0, InputStream arg1, int arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateBinaryStream");
    }

    @Override
    public void updateCharacterStream(int arg0, Reader arg1, int arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateCharacterStream");
    }

    @Override
    public void updateObject(int arg0, Object arg1, int arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateObject");
    }

    @Override
    public void updateObject(int arg0, Object arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateObject");
    }

    @Override
    public void updateNull(String arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateNull");
    }

    @Override
    public void updateBoolean(String arg0, boolean arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateBoolean");
    }

    @Override
    public void updateByte(String arg0, byte arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateByte");
    }

    @Override
    public void updateShort(String arg0, short arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateShort");
    }

    @Override
    public void updateInt(String arg0, int arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateInt");
    }

    @Override
    public void updateLong(String arg0, long arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateLong");
    }

    @Override
    public void updateFloat(String arg0, float arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateFloat");
    }

    @Override
    public void updateDouble(String arg0, double arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateDouble");
    }

    @Override
    public void updateBigDecimal(String arg0, BigDecimal arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateBigDecimal");
    }

    @Override
    public void updateString(String arg0, String arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateString");
    }

    @Override
    public void updateBytes(String arg0, byte[] arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateBytes");
    }

    @Override
    public void updateDate(String arg0, Date arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateDate");
    }

    @Override
    public void updateTime(String arg0, Time arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateTime");
    }

    @Override
    public void updateTimestamp(String arg0, Timestamp arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateTimestamp");
    }

    @Override
    public void updateAsciiStream(String arg0, InputStream arg1, int arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateAsciiStream");
    }

    @Override
    public void updateBinaryStream(String arg0, InputStream arg1, int arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateBinaryStream");
    }

    @Override
    public void updateCharacterStream(String arg0, Reader arg1, int arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateCharacterStream");
    }

    @Override
    public void updateObject(String arg0, Object arg1, int arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateObject");
    }

    @Override
    public void updateObject(String arg0, Object arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateObject");
    }

    @Override
    public void insertRow() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support insertRow");
    }

    @Override
    public void updateRow() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateRow");
    }

    @Override
    public void deleteRow() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support deleteRow");
    }

    @Override
    public void refreshRow() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support refreshRow");
    }

    @Override
    public void cancelRowUpdates() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support cancelRowUpdates");
    }

    @Override
    public void moveToInsertRow() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support moveToInsertRow");
    }

    @Override
    public void moveToCurrentRow() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support moveToCurrentRow");
    }

    @Override
    public Statement getStatement() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getStatement");
    }

    @Override
    public Object getObject(int arg0, Map<String, Class<?>> arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getObject");
    }

    @Override
    public Ref getRef(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getRef");
    }

    @Override
    public Blob getBlob(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getBlob");
    }

    @Override
    public Clob getClob(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getClob");
    }

    @Override
    public Array getArray(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getArray");
    }

    @Override
    public Object getObject(String arg0, Map<String, Class<?>> arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getObject");
    }

    @Override
    public Ref getRef(String arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getRef");
    }

    @Override
    public Blob getBlob(String arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getBlob");
    }

    @Override
    public Clob getClob(String arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getClob");
    }

    @Override
    public Array getArray(String arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getArray");
    }

    @Override
    public Date getDate(int arg0, Calendar arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getDate");
    }

    @Override
    public Date getDate(String arg0, Calendar arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getDate");
    }

    @Override
    public Time getTime(int arg0, Calendar arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getTime");
    }

    @Override
    public Time getTime(String arg0, Calendar arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getTime");
    }

    @Override
    public Timestamp getTimestamp(int arg0, Calendar arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getTimestamp");
    }

    @Override
    public Timestamp getTimestamp(String arg0, Calendar arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getTimestamp");
    }

    @Override
    public URL getURL(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getURL");
    }

    @Override
    public URL getURL(String arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getURL");
    }

    @Override
    public void updateRef(int arg0, Ref arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateRef");
    }

    @Override
    public void updateRef(String arg0, Ref arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateRef");
    }

    @Override
    public void updateBlob(int arg0, Blob arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateBlob");
    }

    @Override
    public void updateBlob(String arg0, Blob arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateBlob");
    }

    @Override
    public void updateClob(int arg0, Clob arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateClob");
    }

    @Override
    public void updateClob(String arg0, Clob arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateClob");
    }

    @Override
    public void updateArray(int arg0, Array arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateArray");
    }

    @Override
    public void updateArray(String arg0, Array arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateArray");
    }

    @Override
    public RowId getRowId(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getRowId");
    }

    @Override
    public RowId getRowId(String arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getRowId");
    }

    @Override
    public void updateRowId(int arg0, RowId arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateRowId");
    }

    @Override
    public void updateRowId(String arg0, RowId arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateRowId");
    }

    @Override
    public int getHoldability() throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getHoldability");
    }

    @Override
    public void updateNString(int arg0, String arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateNString");
    }

    @Override
    public void updateNString(String arg0, String arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateNString");
    }

    @Override
    public void updateNClob(int arg0, NClob arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateNClob");
    }

    @Override
    public void updateNClob(String arg0, NClob arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateNClob");
    }

    @Override
    public NClob getNClob(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getNClob");
    }

    @Override
    public NClob getNClob(String arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getNClob");
    }

    @Override
    public SQLXML getSQLXML(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getSQLXML");
    }

    @Override
    public SQLXML getSQLXML(String arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getSQLXML");
    }

    @Override
    public void updateSQLXML(int arg0, SQLXML arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateSQLXML");
    }

    @Override
    public void updateSQLXML(String arg0, SQLXML arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateSQLXML");
    }

    @Override
    public String getNString(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getNString");
    }

    @Override
    public String getNString(String arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getNString");
    }

    @Override
    public Reader getNCharacterStream(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getNCharacterStream");
    }

    @Override
    public Reader getNCharacterStream(String arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getNCharacterStream");
    }

    @Override
    public void updateNCharacterStream(int arg0, Reader arg1, long arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateNCharacterStream");
    }

    @Override
    public void updateNCharacterStream(String arg0, Reader arg1, long arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateNCharacterStream");
    }

    @Override
    public void updateAsciiStream(int arg0, InputStream arg1, long arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateAsciiStream");
    }

    @Override
    public void updateBinaryStream(int arg0, InputStream arg1, long arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateBinaryStream");
    }

    @Override
    public void updateCharacterStream(int arg0, Reader arg1, long arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateCharacterStream");
    }

    @Override
    public void updateAsciiStream(String arg0, InputStream arg1, long arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateAsciiStream");
    }

    @Override
    public void updateBinaryStream(String arg0, InputStream arg1, long arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateBinaryStream");
    }

    @Override
    public void updateCharacterStream(String arg0, Reader arg1, long arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateCharacterStream");
    }

    @Override
    public void updateBlob(int arg0, InputStream arg1, long arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateBlob");
    }

    @Override
    public void updateBlob(String arg0, InputStream arg1, long arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateBlob");
    }

    @Override
    public void updateClob(int arg0, Reader arg1, long arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateClob");
    }

    @Override
    public void updateClob(String arg0, Reader arg1, long arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateClob");
    }

    @Override
    public void updateNClob(int arg0, Reader arg1, long arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateNClob");
    }

    @Override
    public void updateNClob(String arg0, Reader arg1, long arg2) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateNClob");
    }

    @Override
    public void updateNCharacterStream(int arg0, Reader arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateNCharacterStream");
    }

    @Override
    public void updateNCharacterStream(String arg0, Reader arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateNCharacterStream");
    }

    @Override
    public void updateAsciiStream(int arg0, InputStream arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateAsciiStream");
    }

    @Override
    public void updateBinaryStream(int arg0, InputStream arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateBinaryStream");
    }

    @Override
    public void updateCharacterStream(int arg0, Reader arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateCharacterStream");
    }

    @Override
    public void updateAsciiStream(String arg0, InputStream arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateAsciiStream");
    }

    @Override
    public void updateBinaryStream(String arg0, InputStream arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateBinaryStream");
    }

    @Override
    public void updateCharacterStream(String arg0, Reader arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateCharacterStream");
    }

    @Override
    public void updateBlob(int arg0, InputStream arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateBlob");
    }

    @Override
    public void updateBlob(String arg0, InputStream arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateBlob");
    }

    @Override
    public void updateClob(int arg0, Reader arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateClob");
    }

    @Override
    public void updateClob(String arg0, Reader arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateClob");
    }

    @Override
    public void updateNClob(int arg0, Reader arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateNClob");
    }

    @Override
    public void updateNClob(String arg0, Reader arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support updateNClob");
    }

    @Override
    public <T> T getObject(int arg0, Class<T> arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getObject");
    }

    @Override
    public <T> T getObject(String arg0, Class<T> arg1) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSet does not support getObject");
    }
}