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

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link TestDatabase} registration, two-tier SQL matching,
 * normalization, policies, and submission recording.
 *
 * @author jbanes
 */
public class TestDatabaseTest
{
    private TestDatabase database;

    @BeforeEach
    public void setUp()
    {
        database = new TestDatabase("test");
    }

    private List<Map<String, Object>> run(String sql) throws SQLException
    {
        var results = database.getConnection().prepareStatement(sql).executeQuery();
        var columns = results.getMetaData();
        var rows = new ArrayList<Map<String, Object>>();
        while(results.next())
        {
            var row = new LinkedHashMap<String, Object>();
            for(int i = 1; i <= columns.getColumnCount(); i++) row.put(columns.getColumnLabel(i), results.getObject(i));
            rows.add(row);
        }
        return rows;
    }

    @Test
    public void testRegisterAndQuery() throws SQLException
    {
        database.register("select id, name from customers",
                TestDatabase.row("id", 1, "name", "Alice"),
                TestDatabase.row("id", 2, "name", "Bob"));

        var rows = run("select id, name from customers");

        assertEquals(2, rows.size());
        assertEquals(1, rows.get(0).get("id"));
        assertEquals("Alice", rows.get(0).get("name"));
        assertEquals("Bob", rows.get(1).get("name"));
    }

    @Test
    public void testStructuralTierMatchesInjectedListeral() throws SQLException
    {
        database.register("select id from t where name = :name", TestDatabase.row("id", 1));

        var rows = run("select id from t where name = 'Alice'");

        assertEquals(1, rows.size());
        assertEquals(1, rows.get(0).get("id"));
    }

    @Test
    public void testStructuralTierMatchesBooleanAndNumberLiterals() throws SQLException
    {
        database.register("select id from t where active = :active and id = :id", TestDatabase.row("id", 9));

        assertEquals(1, run("select id from t where active = TRUE and id = 42").size());
        assertEquals(1, run("select id from t where active = false and id = 7").size());
    }

    @Test
    public void testStructuralTierCollapsesInjectedListParameters() throws SQLException
    {
        database.register("select id from t where id in :ids", TestDatabase.row("id", 1));

        assertEquals(1, run("select id from t where id in (1, 2, 3)").size());
    }

    @Test
    public void testExactFixtureShadowsStructural() throws SQLException
    {
        database.register("select v from t where name = 'Alice'", TestDatabase.row("v", "exact"));
        database.register("select v from t where name = :name", TestDatabase.row("v", "structural"));

        assertEquals("exact", run("select v from t where name = 'Alice'").get(0).get("v"));
        assertEquals("structural", run("select v from t where name = 'Bob'").get(0).get("v"));
    }

    @Test
    public void testLiteralOnlyFixtureFailsFastForOtherValues() throws SQLException
    {
        database.register("select v from t where id = 42", TestDatabase.row("v", "x"));

        assertEquals(1, run("select v from t where id = 42").size());
        assertThrows(SQLException.class, () -> run("select v from t where id = 43"));
    }

    @Test
    public void testRegisterStructuralOptsLiteralSqlIntoStructuralTier() throws SQLException
    {
        database.registerStructural("select v from t where id = 42", TestDatabase.row("v", "x"));

        assertEquals(1, run("select v from t where id = 43").size());
    }

    @Test
    public void testMatchingIsWhitespaceAndCaseInsensitive() throws SQLException
    {
        database.register("select id from t where name = :name", TestDatabase.row("id", 1));

        var rows = run("SELECT   ID\n  FROM T\nWHERE NAME = 'Alice'");

        assertEquals(1, rows.size());
    }

    @Test
    public void testTrailingSemicolonIgnored() throws SQLException
    {
        database.register("select id from t;", TestDatabase.row("id", 1));

        assertEquals(1, run("select id from t").size());
    }

    @Test
    public void testEnqueueServesSequentialResults() throws SQLException
    {
        database.enqueue("select nextval('s')", TestDatabase.row("v", 101), TestDatabase.row("v", 102));

        assertEquals(101, run("select nextval('s')").get(0).get("v"));
        assertEquals(102, run("select nextval('s')").get(0).get("v"));
    }

    @Test
    public void testEnqueueFallsBackToPersistentRegister() throws SQLException
    {
        database.register("select v from t", TestDatabase.row("v", "persistent"));
        database.enqueue("select v from t", TestDatabase.row("v", "queued"));

        assertEquals("queued", run("select v from t").get(0).get("v"));
        assertEquals("persistent", run("select v from t").get(0).get("v"));
    }

    @Test
    public void testParameterMatcherSelectsByBinding() throws SQLException
    {
        database.register("select v from t where x = ?", TestDatabase.parameters(7), TestDatabase.row("v", "seven"));
        database.register("select v from t where x = ?", TestDatabase.parameters(8), TestDatabase.row("v", "eight"));

        var s7 = database.getConnection().prepareStatement("select v from t where x = ?");
        s7.setObject(1, 7);
        var r7 = s7.executeQuery();
        assertTrue(r7.next());
        assertEquals("seven", r7.getString("v"));

        var s8 = database.getConnection().prepareStatement("select v from t where x = ?");
        s8.setObject(1, 8);
        var r8 = s8.executeQuery();
        assertTrue(r8.next());
        assertEquals("eight", r8.getString("v"));
    }

    @Test
    public void testUnregisteredQueryThrowsByDefault()
    {
        assertThrows(SQLException.class, () -> run("select v from missing"));
    }

    @Test
    public void testUnregisteredQueryReturnsEmptyUnderEmptyPolicy() throws SQLException
    {
        database.setUnregisteredQueryPolicy(TestDatabase.UnregisteredQueryPolicy.EMPTY);

        assertEquals(0, run("select v from missing").size());
    }

    @Test
    public void testRegisterFailureThrows()
    {
        var failure = new SQLException("boom");
        database.registerFailure("select v from t", failure);

        var thrown = assertThrows(SQLException.class, () -> run("select v from t"));
        assertEquals("boom", thrown.getMessage());
    }

    @Test
    public void testRegisterUpdateReturnsCount() throws SQLException
    {
        database.registerUpdate("insert into t (a) values (?)", 3);

        var statement = database.getConnection().prepareStatement("insert into t (a) values (?)");
        assertEquals(3, statement.executeUpdate());
    }

    @Test
    public void testRowKeySetValidationFails()
    {
        assertThrows(IllegalArgumentException.class,
                () -> database.register("select v from t",
                        TestDatabase.row("a", 1),
                        TestDatabase.row("b", 2)));
    }

    @Test
    public void testIterableRegistrationMaterializesEagerly() throws SQLException
    {
        var rows = new ArrayList<Map<String, Object>>();
        rows.add(TestDatabase.row("id", 1));
        rows.add(TestDatabase.row("id", 2));

        database.register("select id from t", rows);

        assertEquals(2, run("select id from t").size());
    }

    @Test
    public void testSubmissionsAreRecorded() throws SQLException
    {
        database.registerUpdate("insert into t (a, b) values (?, ?)", 1);

        var statement = database.getConnection().prepareStatement("insert into t (a, b) values (?, ?)");
        statement.setObject(1, "x");
        statement.setObject(2, 5);
        statement.executeUpdate();

        var submissions = database.getQuerySubmissions();
        assertEquals(1, submissions.size());
        assertEquals(TestQuerySubmission.Kind.UPDATE, submissions.get(0).getKind());
        assertEquals("insert into t (a, b) values (?, ?)", submissions.get(0).getSql());
        assertEquals(2, submissions.get(0).getBindings().length);
        assertEquals("x", submissions.get(0).getBindings()[0]);
        assertEquals(5, submissions.get(0).getBindings()[1]);
    }

    @Test
    public void testInstancesAreIndependent() throws SQLException
    {
        var other = new TestDatabase("other");
        database.register("select v from t", TestDatabase.row("v", "mine"));

        assertThrows(SQLException.class, () -> other.getConnection().prepareStatement("select v from t").executeQuery());
    }

    @Test
    public void testNormalizeTier1()
    {
        assertEquals("select * from t where name = ?", TestDatabase.normalizeTier1("SELECT * FROM t WHERE name = :name"));
        assertEquals("select * from t where x = ?::int", TestDatabase.normalizeTier1("select * from t where x = :v::int"));
        assertEquals("select 'a:b' from t", TestDatabase.normalizeTier1("select 'a:b' from t"));
    }

    @Test
    public void testToStructural()
    {
        assertEquals("select * from t where name = ?", TestDatabase.toStructural("select * from t where name = 'alice'"));
        assertEquals("select * from t where id = ?", TestDatabase.toStructural("select * from t where id = 42"));
        assertEquals("select * from t where flag = ?", TestDatabase.toStructural("select * from t where flag = true"));
        assertEquals("select * from t where id in ?", TestDatabase.toStructural("select * from t where id in (1, 2, 3)"));
    }
}