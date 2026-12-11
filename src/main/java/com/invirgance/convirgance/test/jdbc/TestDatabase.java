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

import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.DriverPropertyInfo;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.UUID;
import java.util.logging.Logger;
import javax.sql.DataSource;

/**
 * An in-memory mock database for tests. A single {@code TestDatabase} instance
 * is both a {@link javax.sql.DataSource} and a {@link java.sql.Driver}: pass it
 * directly wherever a {@code DataSource} is expected (for example
 * {@code new DBMS(database)}), or register it with {@link java.sql.DriverManager}
 * and connect through its {@link #getUrl() URL} for raw-JDBC code paths.
 *
 * <p>Tests register expected results with {@link #register(String, Map[])},
 * {@link #enqueue(String, Map[])}, {@link #registerUpdate(String, int)}, and
 * {@link #registerFailure(String, SQLException)}; when the code under test
 * submits a matching query, the registered results are returned. Every
 * submission is recorded for inspection via {@link #getQuerySubmissions()}.</p>
 *
 * <p>The class holds no global state: create one instance per test and discard
 * it. The only static members are the pure {@link #row(Object...)} and
 * {@link #parameters(Object...)} factories.</p>
 *
 * @author jbanes
 */
public class TestDatabase implements java.sql.Driver, DataSource
{
    /**
     * The URL prefix this database answers to. The full URL is
     * {@code jdbc:convirgance-test:<name>}.
     */
    public static final String URL_PREFIX = "jdbc:convirgance-test:";

    /**
     * Matches the non-injectable bindings of a query. Bindings are positional
     * (injected values are baked into the SQL text by convirgance's
     * {@code Query} and never reach the driver), so a matcher sees only the
     * values bound to {@code ?} placeholders.
     */
    @FunctionalInterface
    public interface ParameterMatcher
    {
        /**
         * @param bindings The non-injectable bindings, positioned against the
         *                 {@code ?} placeholders in the submitted SQL
         * @return {@code true} if this registration applies to those bindings
         */
        boolean matches(Object[] bindings);
    }

    /**
     * What happens when submitted SQL matches no registration.
     */
    public enum UnregisteredQueryPolicy
    {
        /** Throw an {@link SQLException} naming the unregistered SQL (default). */
        THROW,
        /** Return an empty result set / zero update count. */
        EMPTY
    }

    private final String name;
    private final String url;
    private final List<Entry> entries = Collections.synchronizedList(new ArrayList<>());
    private final List<TestQuerySubmission> submissions = Collections.synchronizedList(new ArrayList<>());
    private volatile UnregisteredQueryPolicy policy = UnregisteredQueryPolicy.THROW;
    private PrintWriter logWriter;
    private int loginTimeout;

    /**
     * Creates a database with a randomly generated unique name.
     */
    public TestDatabase()
    {
        this("db-" + UUID.randomUUID());
    }

    /**
     * Creates a database with an explicit name, which fixes its
     * {@linkplain #getUrl() URL}.
     *
     * @param name The database name (appended to the URL prefix)
     */
    public TestDatabase(String name)
    {
        this.name = name;
        this.url = URL_PREFIX + name;
    }

    /**
     * @return The database name
     */
    public String getName()
    {
        return name;
    }

    /**
     * The JDBC URL for this database: {@code jdbc:convirgance-test:<name>}.
     *
     * @return The connection URL
     */
    public String getUrl()
    {
        return url;
    }

    // ------------------------------------------------------------------
    // Result registration
    // ------------------------------------------------------------------

    /**
     * Registers a result set for the given SQL. The rows form a single result
     * (one row per map); column order is the first row's key order, and every
     * row must have an identical key set.
     *
     * @param sql  The SQL, as written (named {@code :param} style is fine)
     * @param rows The result rows
     */
    @SafeVarargs
    public final void register(String sql, Map<String, ?>... rows)
    {
        entryFor(sql, null, false).payload = toRowsPayload(Arrays.asList(rows));
    }

    /**
     * Registers a result set materialized from an iterable of row maps. The
     * iterable is drained once, eagerly, at registration time (so a one-shot
     * {@code Input} cursor is fully consumed and the fixture is reusable across
     * any number of submissions). An empty iterable registers an empty result
     * set.
     *
     * @param sql  The SQL, as written
     * @param rows The result rows (consumed eagerly)
     */
    public void register(String sql, Iterable<? extends Map<String, ?>> rows)
    {
        List<Map<String, ?>> materialized = new ArrayList<>();
        
        for(Map<String, ?> row : rows) materialized.add(row);
        
        entryFor(sql, null, false).payload = toRowsPayload(materialized);
    }

    /**
     * Registers a result set with explicit column order.
     *
     * @param sql     The SQL, as written
     * @param columns The column labels, in order
     * @param rows    The result rows, each aligned to {@code columns}
     */
    public void register(String sql, String[] columns, List<Object[]> rows)
    {
        entryFor(sql, null, false).payload = Payload.rows(columns, new ArrayList<>(rows));
    }

    /**
     * Registers a result set that applies only when the non-injectable bindings
     * satisfy the given matcher.
     *
     * @param sql     The SQL, as written
     * @param matcher The binding matcher
     * @param rows    The result rows
     */
    @SafeVarargs
    public final void register(String sql, ParameterMatcher matcher, Map<String, ?>... rows)
    {
        entryFor(sql, matcher, false).payload = toRowsPayload(Arrays.asList(rows));
    }

    /**
     * Like {@link #register(String, Map[])}, but also registers a structural
     * (de-literalized) key for literal-only SQL, so the fixture matches
     * submissions whose injected values differ. Use when a literal SQL fixture
     * should behave like a {@code :param} fixture.
     *
     * @param sql  The SQL, as written
     * @param rows The result rows
     */
    @SafeVarargs
    public final void registerStructural(String sql, Map<String, ?>... rows)
    {
        entryFor(sql, null, true).payload = toRowsPayload(Arrays.asList(rows));
    }

    /**
     * Scripts sequential responses for the given SQL. Each row map becomes one
     * queued result (a single-row result set), consumed by successive
     * submissions in order — ideal for sequence generation, where each fetch
     * needs a different value. Once the queue is empty, the persistent
     * {@link #register} result (if any) is reused; if there is none, the
     * unregistered-query policy applies.
     *
     * @param sql  The SQL, as written
     * @param rows One row per queued result
     */
    @SafeVarargs
    public final void enqueue(String sql, Map<String, ?>... rows)
    {
        Entry entry = entryFor(sql, null, false);
        
        for(Map<String, ?> row : rows) entry.queue.add(toRowsPayload(Collections.singletonList(row)));
    }

    /**
     * Registers the update count returned by {@code executeUpdate} /
     * {@code executeBatch} for the given write SQL (default when unregistered
     * under the {@link UnregisteredQueryPolicy#EMPTY} policy is 0; a matched
     * write with no explicit count reports 1).
     *
     * @param sql         The write SQL, as written
     * @param updateCount The update count to report
     */
    public void registerUpdate(String sql, int updateCount)
    {
        entryFor(sql, null, false).payload = Payload.update(updateCount);
    }

    /**
     * Makes the given SQL throw the supplied {@link SQLException} when
     * submitted, to exercise error-wrapping paths.
     *
     * @param sql     The SQL, as written
     * @param failure The exception to throw
     */
    public void registerFailure(String sql, SQLException failure)
    {
        entryFor(sql, null, false).failure = failure;
    }

    /**
     * Sets what happens when submitted SQL matches no registration.
     *
     * @param policy The policy ({@link UnregisteredQueryPolicy#THROW} by default)
     */
    public void setUnregisteredQueryPolicy(UnregisteredQueryPolicy policy)
    {
        this.policy = policy;
    }

    // ------------------------------------------------------------------
    // Recording
    // ------------------------------------------------------------------

    /**
     * Every SQL submission made against this database, in order.
     *
     * @return An unmodifiable snapshot of the recorded submissions
     */
    public List<TestQuerySubmission> getQuerySubmissions()
    {
        synchronized(submissions)
        {
            return Collections.unmodifiableList(new ArrayList<>(submissions));
        }
    }

    /**
     * Clears the recorded submissions (registrations are unaffected).
     */
    public void clearQuerySubmissions()
    {
        submissions.clear();
    }

    /**
     * Clears all registrations and submissions and resets the policy, returning
     * this database to a pristine state.
     */
    public void reset()
    {
        entries.clear();
        submissions.clear();
        
        policy = UnregisteredQueryPolicy.THROW;
    }

    // ------------------------------------------------------------------
    // Static factories (pure)
    // ------------------------------------------------------------------

    /**
     * Builds an ordered row map from alternating key/value arguments.
     *
     * @param keyValues Alternating column names and values
     * @return An insertion-ordered row map
     */
    public static Map<String, Object> row(Object... keyValues)
    {
        var row = new LinkedHashMap<String, Object>();

        if(keyValues.length % 2 != 0) throw new IllegalArgumentException("row() requires an even number of arguments (key/value pairs)");
        
        for(int i = 0; i < keyValues.length; i += 2) row.put((String) keyValues[i], keyValues[i + 1]);

        return row;
    }

    /**
     * Builds an exact positional {@link ParameterMatcher}: it matches only when
     * the bindings have the same length and every element is {@link Objects#equals}
     * to the corresponding expected value (nulls allowed).
     *
     * @param expected The expected binding values, in order
     * @return A matcher over non-injectable bindings
     */
    public static ParameterMatcher parameters(Object... expected)
    {
        final Object[] expectedCopy = expected == null ? new Object[0] : expected.clone();

        return bindings -> {
            Object[] actual = bindings == null ? new Object[0] : bindings;
            
            if(actual.length != expectedCopy.length) return false;
            
            for(int i = 0; i < expectedCopy.length; i++) 
            {
                if(!Objects.equals(actual[i], expectedCopy[i])) return false;
            }
            
            return true;
        };
    }

    // ------------------------------------------------------------------
    // java.sql.Driver
    // ------------------------------------------------------------------

    @Override
    public Connection connect(String url, Properties info) throws SQLException
    {
        if(!acceptsURL(url)) return null;

        return new TestConnection(this);
    }

    @Override
    public boolean acceptsURL(String url) throws SQLException
    {
        return url != null && url.startsWith(URL_PREFIX) && url.substring(URL_PREFIX.length()).equals(name);
    }

    @Override
    public DriverPropertyInfo[] getPropertyInfo(String url, Properties info) throws SQLException
    {
        return new DriverPropertyInfo[0];
    }

    @Override
    public int getMajorVersion()
    {
        return 1;
    }

    @Override
    public int getMinorVersion()
    {
        return 0;
    }

    @Override
    public boolean jdbcCompliant()
    {
        return true;
    }

    @Override
    public Logger getParentLogger() throws SQLFeatureNotSupportedException
    {
        return null;
    }

    // ------------------------------------------------------------------
    // javax.sql.DataSource
    // ------------------------------------------------------------------

    @Override
    public Connection getConnection() throws SQLException
    {
        return new TestConnection(this);
    }

    @Override
    public Connection getConnection(String username, String password) throws SQLException
    {
        return new TestConnection(this);
    }

    @Override
    public PrintWriter getLogWriter() throws SQLException
    {
        return logWriter;
    }

    @Override
    public void setLogWriter(PrintWriter out) throws SQLException
    {
        this.logWriter = out;
    }

    @Override
    public void setLoginTimeout(int seconds) throws SQLException
    {
        this.loginTimeout = seconds;
    }

    @Override
    public int getLoginTimeout() throws SQLException
    {
        return loginTimeout;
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

        throw new SQLException(iface.getName() + " is not a wrapper for TestDatabase");
    }

    // ------------------------------------------------------------------
    // Internal: resolution used by the statement mocks
    // ------------------------------------------------------------------

    /**
     * Records a submission. Package-private: called by the statement mocks.
     *
     * @param sql      The SQL as submitted
     * @param bindings The non-injectable bindings
     * @param kind     The operation kind
     */
    void record(String sql, Object[] bindings, TestQuerySubmission.Kind kind)
    {
        submissions.add(new TestQuerySubmission(sql, bindings, kind));
    }

    /**
     * Finds the registration matching the given SQL and bindings, applies the
     * unregistered-query policy, and returns the resolved payload. A registered
     * failure is thrown. Package-private: called by the statement mocks.
     *
     * @param sql      The SQL as submitted
     * @param bindings The non-injectable bindings
     * @return The resolved payload, or {@code null} under the EMPTY policy when
     *         nothing is registered
     * @throws SQLException If nothing is registered under the THROW policy, or a
     *                      failure is registered for the SQL
     */
    Payload resolve(String sql, Object[] bindings) throws SQLException
    {
        Entry winner = findWinner(sql, bindings);

        if(winner == null)
        {
            if(policy == UnregisteredQueryPolicy.THROW) throw new SQLException("No results registered for query: " + sql + " bindings=" + Arrays.toString(bindings));
            
            return null;
        }

        if(!winner.queue.isEmpty()) return winner.queue.poll();
        if(winner.payload != null) return winner.payload;
        if(winner.failure != null) throw winner.failure;

        return null;
    }

    private Entry findWinner(String sql, Object[] bindings)
    {
        String tier1 = normalizeTier1(sql);
        String tier2 = toStructural(tier1);

        synchronized(entries)
        {
            for(Entry entry : entries) 
            {
                if(entry.tier1Key.equals(tier1) && matches(entry, bindings) && entry.canProduce()) return entry;
            }
            
            for(Entry entry : entries) 
            {
                if(entry.tier2Key != null && entry.tier2Key.equals(tier2) && matches(entry, bindings) && entry.canProduce()) return entry;
            }
        }

        return null;
    }

    private static boolean matches(Entry entry, Object[] bindings)
    {
        return entry.matcher == null || entry.matcher.matches(bindings);
    }

    private Entry entryFor(String sql, ParameterMatcher matcher, boolean forceStructural)
    {
        String tier1 = normalizeTier1(sql);
        Entry entry = findEntry(tier1, matcher);

        if(entry == null)
        {
            entry = new Entry(tier1, matcher);
            entries.add(entry);
        }

        if(forceStructural || tier1.contains("?")) entry.tier2Key = toStructural(tier1);

        return entry;
    }

    private Entry findEntry(String tier1Key, ParameterMatcher matcher)
    {
        synchronized(entries)
        {
            for(Entry entry : entries)
            {
                if(entry.tier1Key.equals(tier1Key) && entry.matcher == matcher) return entry;
            }
        }

        return null;
    }

    private static Payload toRowsPayload(List<? extends Map<String, ?>> rowMaps)
    {
        Map<String, ?> first;
        String[] columns;
        List<Object[]> rows = new ArrayList<>();
        Object[] row;

        if(rowMaps.isEmpty()) return Payload.rows(new String[0], new ArrayList<>());

        first = rowMaps.get(0);
        columns = first.keySet().toArray(new String[0]);

        for(Map<String, ?> rowMap : rowMaps)
        {
            if(!rowMap.keySet().equals(first.keySet())) throw new IllegalArgumentException("All rows registered for a query must have identical column sets; expected " + first.keySet() + " but got " + rowMap.keySet());

            row = new Object[columns.length];
            
            for(int i = 0; i < columns.length; i++) row[i] = rowMap.get(columns[i]);
            
            rows.add(row);
        }

        return Payload.rows(columns, rows);
    }

    // ------------------------------------------------------------------
    // Internal: SQL canonicalization
    // ------------------------------------------------------------------

    static String normalizeTier1(String sql)
    {
        var out = new StringBuilder();
        int length = sql.length();
        int i = 0;
        char c;
        char lc;
        char dc;

        while(i < length)
        {
            c = sql.charAt(i);

            if(c == '\'')
            {
                out.append(c);
                i++;
                while(i < length)
                {
                    lc = sql.charAt(i);
                    out.append(lc);
                    i++;
                    if(lc == '\'' && i < length && sql.charAt(i) == '\'')
                    {
                        out.append('\'');
                        i++;
                    }
                    else if(lc == '\'')
                    {
                        break;
                    }
                }
                continue;
            }

            if(c == '"')
            {
                out.append(c);
                i++;
                while(i < length)
                {
                    dc = sql.charAt(i);
                    out.append(dc);
                    i++;
                    if(dc == '"') break;
                }
                continue;
            }

            if(c == ':')
            {
                if(i + 1 < length && sql.charAt(i + 1) == ':')
                {
                    out.append("::");
                    i += 2;
                    continue;
                }
                if(i + 1 < length && isIdentifierStart(sql.charAt(i + 1)))
                {
                    out.append('?');
                    i++;
                    while(i < length && isIdentifierPart(sql.charAt(i))) i++;
                    continue;
                }
                out.append(c);
                i++;
                continue;
            }

            out.append(c);
            i++;
        }

        return finalize(out.toString());
    }

    static String toStructural(String tier1)
    {
        var out = new StringBuilder();
        int length = tier1.length();
        int i = 0;
        char c;
        char dc;
        int word;
        String token;

        while(i < length)
        {
            c = tier1.charAt(i);

            if(c == '\'')
            {
                i++;
                
                while(i < length)
                {
                    if(tier1.charAt(i) == '\'')
                    {
                        i++;
                        if(i < length && tier1.charAt(i) == '\'') i++;
                        else break;
                    }
                    
                    i++;
                }
                
                out.append('?');
                
                continue;
            }

            if(c == '"')
            {
                out.append(c);
                i++;
                
                while(i < length)
                {
                    dc = tier1.charAt(i);
                    
                    out.append(dc);
                    i++;
                    
                    if(dc == '"') break;
                }
                
                continue;
            }

            if(isWordStart(tier1, i))
            {
                word = wordLength(tier1, i);
                token = tier1.substring(i, i + word);
                
                if(token.equals("true") || token.equals("false") || token.equals("null"))
                {
                    out.append('?');
                    i += word;
                    
                    continue;
                }
            }

            if(isNumberStart(tier1, i))
            {
                i = consumeNumber(tier1, i);
                
                out.append('?');
                
                continue;
            }

            out.append(c);
            i++;
        }

        return collapseLiteralLists(out.toString());
    }

    private static String finalize(String sql)
    {
        String collapsed = collapseWhitespace(sql).trim();
        
        if(collapsed.endsWith(";")) collapsed = collapsed.substring(0, collapsed.length() - 1).trim();

        return collapsed.toLowerCase();
    }

    private static String collapseWhitespace(String sql)
    {
        var out = new StringBuilder();
        var lastSpace = false;
        char c;

        for(int i = 0; i < sql.length(); i++)
        {
            c = sql.charAt(i);
            if(Character.isWhitespace(c))
            {
                if(!lastSpace && out.length() > 0)
                {
                    out.append(' ');
                    lastSpace = true;
                }
            }
            else
            {
                out.append(c);
                lastSpace = false;
            }
        }

        return out.toString();
    }

    private static boolean isWordStart(String s, int i)
    {
        return i == 0 || !isWordChar(s.charAt(i - 1));
    }

    private static int wordLength(String s, int i)
    {
        int n = i;
        
        while(n < s.length() && isWordChar(s.charAt(n))) n++;
        
        return n - i;
    }

    private static boolean isNumberStart(String s, int i)
    {
        char c = s.charAt(i);
        boolean adjacentWord = i > 0 && isWordChar(s.charAt(i - 1));
        
        if(Character.isDigit(c)) return !adjacentWord;
        if((c == '-' || c == '+') && i + 1 < s.length() && Character.isDigit(s.charAt(i + 1))) return !adjacentWord;

        return false;
    }

    private static int consumeNumber(String s, int i)
    {
        int n = s.length();
        int save;

        if(i < n && (s.charAt(i) == '-' || s.charAt(i) == '+')) i++;
        while(i < n && Character.isDigit(s.charAt(i))) i++;
        
        if(i < n && s.charAt(i) == '.')
        {
            i++;
            while(i < n && Character.isDigit(s.charAt(i))) i++;
        }
        
        if(i < n && (s.charAt(i) == 'e' || s.charAt(i) == 'E'))
        {
            save = i;
            
            i++;
            
            if(i < n && (s.charAt(i) == '-' || s.charAt(i) == '+')) i++;
            
            if(i < n && Character.isDigit(s.charAt(i)))
            {
                while(i < n && Character.isDigit(s.charAt(i))) i++;
            }
            else
            {
                i = save;
            }
        }

        return i;
    }

    private static String collapseLiteralLists(String sql)
    {
        boolean changed = true;
        boolean isCall;
        
        int open;
        int depth;
        int close;
        
        String result = sql;
        char c;

        while(changed)
        {
            changed = false;
            open = result.indexOf('(');

            while(open >= 0)
            {
                depth = 0;
                close = -1;

                for(int k = open; k < result.length(); k++)
                {
                    c = result.charAt(k);
                    
                    if(c == '(') 
                    {
                        depth++;
                    }
                    else if(c == ')')
                    {
                        depth--;
                        
                        if(depth == 0)
                        {
                            close = k;
                            break;
                        }
                    }
                }
                
                if(close < 0) break;

                isCall = open > 0 && isWordChar(result.charAt(open - 1));
                
                if(!isCall && isLiteralList(result.substring(open + 1, close)))
                {
                    result = result.substring(0, open) + "?" + result.substring(close + 1);
                    changed = true;
                    
                    break;
                }

                open = result.indexOf('(', close + 1);
            }
        }

        return result;
    }

    private static boolean isLiteralList(String inner)
    {
        boolean hasQuestion = false;
        char c;

        for(int i = 0; i < inner.length(); i++)
        {
            c = inner.charAt(i);
            
            if(c == '?') hasQuestion = true;
            else if(c != ',' && !Character.isWhitespace(c)) return false;
        }

        return hasQuestion;
    }

    private static boolean isWordChar(char c)
    {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    private static boolean isIdentifierStart(char c)
    {
        return Character.isLetter(c) || c == '_';
    }

    private static boolean isIdentifierPart(char c)
    {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    // ------------------------------------------------------------------
    // Internal: registration entry & payload
    // ------------------------------------------------------------------

    /**
     * A registered query: its canonical keys, optional matcher, FIFO queue of
     * enqueued results, persistent payload, and optional failure.
     */
    static final class Entry
    {
        final String tier1Key;
        final ParameterMatcher matcher;
        final ArrayDeque<Payload> queue = new ArrayDeque<>();
        
        String tier2Key;
        Payload payload;
        SQLException failure;

        Entry(String tier1Key, ParameterMatcher matcher)
        {
            this.tier1Key = tier1Key;
            this.matcher = matcher;
        }

        boolean canProduce()
        {
            return !queue.isEmpty() || payload != null || failure != null;
        }
    }

    /**
     * The resolved result of a query: either a row set or an update count.
     * Registered failures are thrown during {@link TestDatabase#resolve} and so
     * are not represented here.
     */
    static final class Payload
    {
        final boolean rows;
        final String[] columns;
        final List<Object[]> data;
        final int updateCount;

        private Payload(boolean rows, String[] columns, List<Object[]> data, int updateCount)
        {
            this.rows = rows;
            this.columns = columns;
            this.data = data;
            this.updateCount = updateCount;
        }

        static Payload rows(String[] columns, List<Object[]> data)
        {
            return new Payload(true, columns, data, 0);
        }

        static Payload update(int updateCount)
        {
            return new Payload(false, null, null, updateCount);
        }
    }
}