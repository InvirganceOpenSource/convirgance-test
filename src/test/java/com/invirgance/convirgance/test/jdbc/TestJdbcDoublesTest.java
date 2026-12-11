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

import java.sql.DriverManager;
import java.sql.SQLException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the JDBC test doubles: {@link TestResultSet}, {@link
 * TestPreparedStatement}, {@link TestConnection}, and the {@code Driver} /
 * {@code DataSource} roles of {@link TestDatabase}.
 *
 * @author jbanes
 */
public class TestJdbcDoublesTest
{
    private TestDatabase database;

    @BeforeEach
    public void setUp()
    {
        database = new TestDatabase("doubles");
    }

    // ---- TestDatabase as DataSource / Driver ----

    @Test
    public void testUrlAndAcceptsURL() throws SQLException
    {
        var db = new TestDatabase("mydb");

        assertEquals("jdbc:convirgance-test:mydb", db.getUrl());
        assertTrue(db.acceptsURL("jdbc:convirgance-test:mydb"));
        assertFalse(db.acceptsURL("jdbc:convirgance-test:other"));
        assertFalse(db.acceptsURL("jdbc:h2:mem:test"));
    }

    @Test
    public void testConnectRejectsForeignURL() throws SQLException
    {
        var db = new TestDatabase("mydb");

        assertNull(db.connect("jdbc:h2:mem:test", null));
        assertNotNull(db.connect(db.getUrl(), null));
    }

    @Test
    public void testDriverManagerRoundTrip() throws SQLException
    {
        var db = new TestDatabase("dm");
        db.register("select v from t", TestDatabase.row("v", 1));

        DriverManager.registerDriver(db);
        try
        {
            var connection = DriverManager.getConnection(db.getUrl());
            var results = connection.prepareStatement("select v from t").executeQuery();

            assertTrue(results.next());
            assertEquals(1, results.getInt("v"));
        }
        finally
        {
            DriverManager.deregisterDriver(db);
        }
    }

    // ---- TestResultSet ----

    @Test
    public void testGetObjectPassesThroughUnchanged() throws SQLException
    {
        var value = new Object();
        database.register("select v from t", TestDatabase.row("v", value));

        var results = database.getConnection().prepareStatement("select v from t").executeQuery();
        assertTrue(results.next());
        assertEquals(value, results.getObject("v"));
    }

    @Test
    public void testTypedGettersConvert() throws SQLException
    {
        database.register("select a, b, c from t", TestDatabase.row("a", 42, "b", "hello", "c", 3.5));

        var results = database.getConnection().prepareStatement("select a, b, c from t").executeQuery();
        assertTrue(results.next());
        assertEquals(42, results.getInt("a"));
        assertEquals("hello", results.getString("b"));
        assertEquals(3.5, results.getDouble("c"), 0.0001);
        assertEquals(42, results.getInt(1));
    }

    @Test
    public void testWasNull() throws SQLException
    {
        database.register("select v from t", TestDatabase.row("v", null));

        var results = database.getConnection().prepareStatement("select v from t").executeQuery();
        assertTrue(results.next());
        assertNull(results.getObject("v"));
        assertTrue(results.wasNull());
    }

    @Test
    public void testMetaDataLabels() throws SQLException
    {
        database.register("select id, name from t", TestDatabase.row("id", 1, "name", "x"));

        var meta = database.getConnection().prepareStatement("select id, name from t").executeQuery().getMetaData();

        assertEquals(2, meta.getColumnCount());
        assertEquals("id", meta.getColumnLabel(1));
        assertEquals("name", meta.getColumnName(2));
    }

    @Test
    public void testCursorEndsAfterRows() throws SQLException
    {
        database.register("select v from t", TestDatabase.row("v", 1));

        var results = database.getConnection().prepareStatement("select v from t").executeQuery();
        assertTrue(results.next());
        assertFalse(results.next());
    }

    @Test
    public void testClosedResultSetThrows() throws SQLException
    {
        database.register("select v from t", TestDatabase.row("v", 1));

        var results = database.getConnection().prepareStatement("select v from t").executeQuery();
        results.close();
        assertTrue(results.isClosed());
        assertThrows(SQLException.class, results::next);
    }

    @Test
    public void testUnsupportedResultSetOperations() throws SQLException
    {
        database.register("select v from t", TestDatabase.row("v", 1));

        var results = database.getConnection().prepareStatement("select v from t").executeQuery();

        assertThrows(UnsupportedOperationException.class, results::moveToCurrentRow);
        assertThrows(UnsupportedOperationException.class, () -> results.updateString(1, "x"));
        assertThrows(UnsupportedOperationException.class, results::getStatement);
    }

    // ---- TestPreparedStatement ----

    @Test
    public void testExecuteReturnsTrueForResultSet() throws SQLException
    {
        database.register("select v from t", TestDatabase.row("v", 1));

        var statement = database.getConnection().prepareStatement("select v from t");
        assertTrue(statement.execute());
        assertTrue(statement.getResultSet().next());
    }

    @Test
    public void testExecuteBatchCounts() throws SQLException
    {
        database.registerUpdate("insert into t (a) values (?)", 1);

        var statement = database.getConnection().prepareStatement("insert into t (a) values (?)");
        statement.setObject(1, "x");
        statement.addBatch();
        statement.setObject(1, "y");
        statement.addBatch();

        var counts = statement.executeBatch();

        assertEquals(2, counts.length);
        assertEquals(1, counts[0]);
        assertEquals(1, counts[1]);
    }

    @Test
    public void testRecordedBindingsIncludeSetValues() throws SQLException
    {
        database.registerUpdate("insert into t (a) values (?)", 1);

        var statement = database.getConnection().prepareStatement("insert into t (a) values (?)");
        statement.setObject(1, "bound");
        statement.executeUpdate();

        var submission = database.getQuerySubmissions().get(0);
        assertEquals(1, submission.getBindings().length);
        assertEquals("bound", submission.getBindings()[0]);
    }

    // ---- TestConnection ----

    @Test
    public void testConnectionLifecycleRecording() throws SQLException
    {
        var connection = (TestConnection) database.getConnection();
        connection.setAutoCommit(false);
        connection.commit();
        connection.commit();
        connection.rollback();

        assertEquals(2, connection.getCommitCount());
        assertEquals(1, connection.getRollbackCount());
        assertFalse(connection.getAutoCommit());
    }

    @Test
    public void testClosedConnectionRejectsStatements() throws SQLException
    {
        var connection = database.getConnection();
        connection.close();

        assertTrue(connection.isClosed());
        assertThrows(SQLException.class, () -> connection.prepareStatement("select 1"));
    }
}