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

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;

/**
 * A {@link ResultSetMetaData} over the columns of a {@link TestResultSet}.
 * Column labels come from the registration; {@code getColumnType} and
 * {@code getColumnClassName} are inferred from the first row's values. The
 * remaining metadata members are not supported by this read-only mock.
 *
 * @author jbanes
 */
public class TestResultSetMetaData implements ResultSetMetaData
{
    private final String[] columns;
    private final Object[] sampleRow;

    /**
     * @param columns   The column labels, in order
     * @param sampleRow The first row's values (for type inference), or null
     */
    TestResultSetMetaData(String[] columns, Object[] sampleRow)
    {
        this.columns = columns;
        this.sampleRow = sampleRow;
    }

    @Override
    public int getColumnCount() throws SQLException
    {
        return columns.length;
    }

    @Override
    public String getColumnLabel(int column) throws SQLException
    {
        return columns[column - 1];
    }

    @Override
    public String getColumnName(int column) throws SQLException
    {
        return columns[column - 1];
    }

    @Override
    public int getColumnDisplaySize(int column) throws SQLException
    {
        return 0;
    }

    @Override
    public int isNullable(int column) throws SQLException
    {
        return columnNullable;
    }

    @Override
    public boolean isAutoIncrement(int column) throws SQLException
    {
        return false;
    }

    @Override
    public boolean isSearchable(int column) throws SQLException
    {
        return true;
    }

    @Override
    public boolean isCurrency(int column) throws SQLException
    {
        return false;
    }

    @Override
    public boolean isSigned(int column) throws SQLException
    {
        return true;
    }

    @Override
    public boolean isCaseSensitive(int column) throws SQLException
    {
        return true;
    }

    @Override
    public String getSchemaName(int column) throws SQLException
    {
        return "";
    }

    @Override
    public String getTableName(int column) throws SQLException
    {
        return "";
    }

    @Override
    public int getColumnType(int column) throws SQLException
    {
        return inferSqlType(sampleValue(column));
    }

    @Override
    public String getColumnClassName(int column) throws SQLException
    {
        Object value = sampleValue(column);

        return value == null ? Object.class.getName() : value.getClass().getName();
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

        throw new SQLException(iface.getName() + " is not a wrapper for TestResultSetMetaData");
    }

    private Object sampleValue(int column)
    {
        if(sampleRow == null || column < 1 || column > sampleRow.length) return null;

        return sampleRow[column - 1];
    }

    private static int inferSqlType(Object value)
    {
        if(value == null) return Types.OTHER;
        if(value instanceof Integer) return Types.INTEGER;
        if(value instanceof Long) return Types.BIGINT;
        if(value instanceof Short) return Types.SMALLINT;
        if(value instanceof Byte) return Types.TINYINT;
        if(value instanceof Double) return Types.DOUBLE;
        if(value instanceof Float) return Types.REAL;
        if(value instanceof BigDecimal) return Types.DECIMAL;
        if(value instanceof Boolean) return Types.BOOLEAN;
        if(value instanceof String) return Types.VARCHAR;
        if(value instanceof Date) return Types.DATE;
        if(value instanceof Time) return Types.TIME;
        if(value instanceof Timestamp) return Types.TIMESTAMP;
        if(value instanceof byte[]) return Types.VARBINARY;

        return Types.OTHER;
    }

    @Override
    public int getPrecision(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSetMetaData does not support getPrecision");
    }

    @Override
    public int getScale(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSetMetaData does not support getScale");
    }

    @Override
    public String getCatalogName(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSetMetaData does not support getCatalogName");
    }

    @Override
    public String getColumnTypeName(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSetMetaData does not support getColumnTypeName");
    }

    @Override
    public boolean isReadOnly(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSetMetaData does not support isReadOnly");
    }

    @Override
    public boolean isWritable(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSetMetaData does not support isWritable");
    }

    @Override
    public boolean isDefinitelyWritable(int arg0) throws SQLException
    {
        throw new UnsupportedOperationException("TestResultSetMetaData does not support isDefinitelyWritable");
    }
}