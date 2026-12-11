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

import java.time.Instant;
import java.util.Arrays;

/**
 * An immutable record of a single SQL submission made against a
 * {@link TestDatabase}. Tests inspect {@link TestDatabase#getQuerySubmissions()}
 * to assert what the code under test sent to the "database" — the SQL as it
 * arrived (which may contain injected literals or {@code ?} placeholders), the
 * non-injectable bindings, the operation kind, and when it happened.
 *
 * @author jbanes
 */
public class TestQuerySubmission
{
    /**
     * The kind of JDBC operation that produced this submission.
     */
    public enum Kind
    {
        /** {@link java.sql.Statement#executeQuery(String)} / {@code executeQuery()} */
        QUERY,
        /** {@link java.sql.Statement#executeUpdate(String)} / {@code executeUpdate()} */
        UPDATE,
        /** {@link java.sql.Statement#execute(String)} / {@code execute()} */
        EXECUTE,
        /** {@link java.sql.Statement#executeBatch()} / {@code executeBatch()} */
        BATCH
    }

    private final String sql;
    private final Object[] bindings;
    private final Kind kind;
    private final Instant timestamp;

    /**
     * Creates a submission record. Package-private: submissions are recorded by
     * {@link TestDatabase} when a statement executes, not by callers.
     *
     * @param sql The SQL exactly as the caller submitted it
     * @param bindings The non-injectable bindings (may be null or empty)
     * @param kind The operation kind
     */
    TestQuerySubmission(String sql, Object[] bindings, Kind kind)
    {
        this.sql = sql;
        this.bindings = bindings == null ? new Object[0] : bindings.clone();
        this.kind = kind;
        this.timestamp = Instant.now();
    }

    /**
     * The SQL exactly as submitted to the driver. For convirgance queries this
     * is the post-injection form: named parameters may appear as inlined
     * literals or as {@code ?} placeholders.
     *
     * @return The submitted SQL
     */
    public String getSql()
    {
        return sql;
    }

    /**
     * A defensive copy of the non-injectable bindings, positioned against the
     * {@code ?} placeholders in the submitted SQL. Injectable values are baked
     * into {@link #getSql()} and never appear here.
     *
     * @return The bindings (never null)
     */
    public Object[] getBindings()
    {
        return bindings.clone();
    }

    /**
     * The kind of operation that produced this submission.
     *
     * @return The operation kind
     */
    public Kind getKind()
    {
        return kind;
    }

    /**
     * When this submission was recorded.
     *
     * @return The submission timestamp
     */
    public Instant getTimestamp()
    {
        return timestamp;
    }

    @Override
    public String toString()
    {
        return kind + " [" + sql + "] " + Arrays.toString(bindings);
    }
}