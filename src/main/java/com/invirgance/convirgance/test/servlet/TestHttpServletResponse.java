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
package com.invirgance.convirgance.test.servlet;

import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.UnsupportedEncodingException;
import java.io.Writer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Supplier;

/**
 *
 * @author jbanes
 */
public class TestHttpServletResponse implements HttpServletResponse
{
    private static final String DEFAULT_CHARSET = StandardCharsets.UTF_8.name();
    private static final int DEFAULT_BUFFER_SIZE = 8192;

    private final Map<String, List<String>> headers = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final List<Cookie> cookies = new ArrayList<>();
    private final ByteArrayOutputStream binaryBody = new ByteArrayOutputStream();
    private final StringBuilder characterBody = new StringBuilder();

    private int status = SC_OK;
    private String errorMessage;
    private String characterEncoding;
    private Locale locale = Locale.getDefault();
    private int bufferSize = DEFAULT_BUFFER_SIZE;
    private boolean committed;
    private boolean finished;
    private boolean writerAccessed;
    private boolean outputStreamAccessed;
    private PrintWriter writer;
    private ServletOutputStream outputStream;
    private Supplier<Map<String, String>> trailerFields;

    // -----------------------------------------------------------------------
    // Test helpers (not part of HttpServletResponse)
    // -----------------------------------------------------------------------
    /**
     * Snapshot of bytes written to the response; does not commit or flush.
     */
    public byte[] getBodyBytes()
    {
        byte[] initial = binaryBody.toByteArray();
        byte[] text;
        byte[] result;
        
        if (characterBody.length() == 0) return initial;

        text = characterBody.toString().getBytes(bodyCharset());
        result = new byte[initial.length + text.length];
        
        System.arraycopy(initial, 0, result, 0, initial.length);
        System.arraycopy(text, 0, result, initial.length, text.length);
        
        return result;
    }

    /**
     * Decodes the captured body using the response's character encoding.
     */
    public String getBodyAsString()
    {
        return new String(getBodyBytes(), bodyCharset());
    }

    /**
     * Replace the body before a test. Does not change status or headers.
     */
    public void setBody(byte[] bytes)
    {
        Objects.requireNonNull(bytes, "bytes");
        
        ensureNotCommitted();
        resetBodyAndAccess();
        
        binaryBody.write(bytes, 0, bytes.length);
        
        checkBufferOverflow();
    }

    /**
     * Replace the body with text encoded using the configured charset.
     */
    public void setBody(String text)
    {
        Objects.requireNonNull(text, "text");
        
        setBody(text.getBytes(bodyCharset()));
    }

    /**
     * Copies the cookies added through addCookie; never exposes the live list.
     */
    public List<Cookie> getCookies()
    {
        List<Cookie> snapshot = new ArrayList<>();
        
        for(Cookie cookie : cookies)
        {
            snapshot.add((Cookie) cookie.clone());
        }
        
        return Collections.unmodifiableList(snapshot);
    }

    /**
     * Last error message passed to sendError(int, String), or null.
     */
    public String getErrorMessage()
    {
        return errorMessage;
    }

    /**
     * The Location header, if any.
     */
    public String getRedirectLocation()
    {
        return getHeader("Location");
    }

    /**
     * Override the commit state when setting up a test.
     */
    public void setCommitted(boolean value)
    {
        committed = value;
        
        if(!value) finished = false;
    }

    /**
     * Clear all response data for reuse (prefer constructing a fresh object).
     */
    public void clear()
    {
        committed = false;
        finished = false;
        
        reset();
    }

    /**
     * Remove all headers, leaving status and body unchanged.
     */
    public void clearHeaders()
    {
        if(!committed) headers.clear();
    }

    private Charset bodyCharset()
    {
        return Charset.forName(getCharacterEncoding());
    }

    private void ensureNotCommitted()
    {
        if(committed) throw new IllegalStateException("Response has already been committed");
    }

    private void ensureWritable() throws IOException
    {
        if(finished) throw new IOException("Response was completed by sendError/sendRedirect");
    }

    private void resetBodyAndAccess()
    {
        binaryBody.reset();
        characterBody.setLength(0);
        
        writerAccessed = false;
        outputStreamAccessed = false;
        writer = null;
        outputStream = null;
    }

    private void checkBufferOverflow()
    {
        if(!committed && getBodyBytes().length > bufferSize) committed = true;
    }

    private static String formatHttpDate(long epochMillis)
    {
        return DateTimeFormatter.RFC_1123_DATE_TIME.format(Instant.ofEpochMilli(epochMillis).atZone(ZoneOffset.UTC));
    }

    private static String charsetFromContentType(String contentType)
    {
        String[] parts;
        String part;
        String value;
        
        int equals;
        
        if(contentType == null) return null;
        
        parts = contentType.split(";");
        
        for(int i = 1; i < parts.length; i++)
        {
            part = parts[i].trim();
            equals = part.indexOf('=');
            
            if(equals < 0 || !"charset".equalsIgnoreCase(part.substring(0, equals).trim())) continue;
            
            value = part.substring(equals + 1).trim();
            
            if(value.length() > 1 && value.startsWith("\"") && value.endsWith("\""))
            {
                value = value.substring(1, value.length() - 1);
            }
            
            return value.isEmpty() ? null : value;
        }
        
        return null;
    }

    private static String withCharset(String contentType, String charset)
    {
        String[] parts;
        StringBuilder updated;
        String part;
        int equals;
        
        if(contentType == null || charset == null)
        {
            return contentType;
        }
        
        parts = contentType.split(";");
        updated = new StringBuilder(parts[0].trim());
        
        for(int i = 1; i < parts.length; i++)
        {
            part = parts[i].trim();
            equals = part.indexOf('=');
            
            if(equals >= 0 && "charset".equalsIgnoreCase(part.substring(0, equals).trim())) continue;
            if(!part.isEmpty()) updated.append("; ").append(part);
        }
        
        return updated.append(";charset=").append(charset).toString();
    }

    private void replaceHeader(String name, String value)
    {
        List<String> values;
        
        if(value == null)
        {
            headers.remove(name);
        }
        else
        {
            values = new ArrayList<>();
            
            values.add(value);
            headers.put(name, values);
        }
    }

    /**
     * Content-Type is special: its charset controls getWriter's encoding.
     */
    private void updateContentTypeFromHeader(String value)
    {
        String charset = charsetFromContentType(value);
        
        if(charset != null && !writerAccessed) characterEncoding = charset;
    }

    private static String cookieHeader(Cookie cookie)
    {
        StringBuilder result = new StringBuilder(cookie.getName()).append('=');
        String value;
        
        if(cookie.getValue() != null) result.append(cookie.getValue());
        
        for(Map.Entry<String, String> entry : cookie.getAttributes().entrySet())
        {
            result.append("; ").append(entry.getKey());
           
            value = entry.getValue();
            
            if(value != null && !value.isEmpty())
            {
                result.append('=').append(value);
            }
        }
        
        return result.toString();
    }

    // -----------------------------------------------------------------------
    // HttpServletResponse
    // -----------------------------------------------------------------------
    @Override
    public void addCookie(Cookie cookie)
    {
        Cookie copy;
        
        Objects.requireNonNull(cookie, "cookie");
        
        if(committed) return;
        
        copy = (Cookie) cookie.clone();
        
        cookies.add(copy);
        addHeader("Set-Cookie", cookieHeader(copy));
    }

    @Override
    public boolean containsHeader(String name)
    {
        return headers.containsKey(name);
    }

    /**
     * No session-URL rewriting: the test double returns the given URL.
     */
    @Override
    public String encodeURL(String url)
    {
        return url;
    }

    @Override
    public String encodeRedirectURL(String url)
    {
        return url;
    }

    @Override
    public void sendError(int code, String message) throws IOException
    {
        ensureNotCommitted();
        resetBuffer();
        
        status = code;
        errorMessage = message;
        committed = true;
        finished = true;
    }

    @Override
    public void sendError(int code) throws IOException
    {
        sendError(code, null);
    }

    /**
     * Records Location verbatim; does not resolve relative URLs.
     */
    @Override
    public void sendRedirect(String location) throws IOException
    {
        Objects.requireNonNull(location, "location");
        
        ensureNotCommitted();
        resetBuffer();
        
        status = SC_FOUND;
        errorMessage = null;
        
        replaceHeader("Location", location);
        
        committed = true;
        finished = true;
    }

    @Override
    public void setDateHeader(String name, long date)
    {
        setHeader(name, formatHttpDate(date));
    }

    @Override
    public void addDateHeader(String name, long date)
    {
        addHeader(name, formatHttpDate(date));
    }

    @Override
    public void setHeader(String name, String value)
    {
        Objects.requireNonNull(name, "name");
        
        if(committed) return;
        
        replaceHeader(name, value);
        
        if("Content-Type".equalsIgnoreCase(name)) updateContentTypeFromHeader(value);
    }

    @Override
    public void addHeader(String name, String value)
    {
        List<String> values;
        
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(value, "value");
        
        if(committed) return;
        
        values = headers.get(name);
        
        if(values == null)
        {
            values = new ArrayList<>();
            headers.put(name, values);
        }
        
        values.add(value);
        
        if("Content-Type".equalsIgnoreCase(name) && values.size() == 1)
        {
            updateContentTypeFromHeader(value);
        }
    }

    @Override
    public void setIntHeader(String name, int value)
    {
        setHeader(name, Integer.toString(value));
    }

    @Override
    public void addIntHeader(String name, int value)
    {
        addHeader(name, Integer.toString(value));
    }

    @Override
    public void setStatus(int code)
    {
        if(!committed)
        {
            status = code;
            errorMessage = null;
        }
    }

    @Override
    public int getStatus()
    {
        return status;
    }

    @Override
    public String getHeader(String name)
    {
        List<String> values = headers.get(name);
        
        return values == null || values.isEmpty() ? null : values.get(0);
    }

    @Override
    public Collection<String> getHeaders(String name)
    {
        List<String> values = headers.get(name);
        
        if(values == null) return Collections.emptyList();
        
        return Collections.unmodifiableList(new ArrayList<>(values));
    }

    @Override
    public Collection<String> getHeaderNames()
    {
        return Collections.unmodifiableList(new ArrayList<>(headers.keySet()));
    }

    @Override
    public void setTrailerFields(Supplier<Map<String, String>> supplier)
    {
        if(!committed) trailerFields = supplier;
    }

    @Override
    public Supplier<Map<String, String>> getTrailerFields()
    {
        return trailerFields;
    }

    // -----------------------------------------------------------------------
    // ServletResponse
    // -----------------------------------------------------------------------
    @Override
    public String getCharacterEncoding()
    {
        return characterEncoding == null ? DEFAULT_CHARSET : characterEncoding;
    }

    @Override
    public String getContentType()
    {
        return getHeader("Content-Type");
    }

    @Override
    public ServletOutputStream getOutputStream() throws IOException
    {
        if(writerAccessed) throw new IllegalStateException("getWriter() was already called");
        if(outputStream == null) outputStream = new CapturingServletOutputStream();
        
        outputStreamAccessed = true;
        
        return outputStream;
    }

    @Override
    public PrintWriter getWriter() throws IOException
    {
        UnsupportedEncodingException failure;
                
        if(outputStreamAccessed) throw new IllegalStateException("getOutputStream() was already called");
        
        // Validate the encoding now, matching the Servlet API's IOException contract.
        try
        {
            bodyCharset();
        }
        catch (IllegalArgumentException invalidCharset)
        {
            failure = new UnsupportedEncodingException(getCharacterEncoding());
            
            failure.initCause(invalidCharset);
            
            throw failure;
        }
        
        if(writer == null) writer = new PrintWriter(new CapturingWriter());
        
        writerAccessed = true;
        
        return writer;
    }

    @Override
    public void setCharacterEncoding(String charset)
    {
        String contentType;
        
        if(committed || writerAccessed) return;

        characterEncoding = charset;
        contentType = getContentType();
        
        if(contentType != null && charset != null)
        {
            replaceHeader("Content-Type", withCharset(contentType, charset));
        }
    }

    @Override
    public void setContentLength(int length)
    {
        setContentLengthLong(length);
    }

    @Override
    public void setContentLengthLong(long length)
    {
        if(length < 0)
        {
            throw new IllegalArgumentException("length must not be negative");
        }
        
        setHeader("Content-Length", Long.toString(length));
    }

    @Override
    public void setContentType(String type)
    {
        String supplied;
        String updated;
        
        if(committed) return;
        
        if(type == null)
        {
            replaceHeader("Content-Type", null);
            return;
        }
        
        supplied = charsetFromContentType(type);
        
        // TODO: Unnecessary checks?
        if(supplied != null && !writerAccessed) characterEncoding = supplied;

        updated = type;
        
        if(characterEncoding != null && supplied == null)
        {
            updated = withCharset(type, characterEncoding);
        }
        
        replaceHeader("Content-Type", updated);
    }

    @Override
    public void setBufferSize(int size)
    {
        ensureNotCommitted();
        
        if(binaryBody.size() != 0 || characterBody.length() != 0)
        {
            throw new IllegalStateException("Content has already been written");
        }
        
        if(size <= 0)
        {
            throw new IllegalArgumentException("Buffer size must be positive");
        }
        
        bufferSize = size;
    }

    @Override
    public int getBufferSize()
    {
        return bufferSize;
    }

    @Override
    public void flushBuffer() throws IOException
    {
        committed = true;
    }

    @Override
    public void resetBuffer()
    {
        ensureNotCommitted();
        binaryBody.reset();
        characterBody.setLength(0);
        // Do not discard the writer/stream selection (Servlet semantics).
    }

    @Override
    public boolean isCommitted()
    {
        return committed;
    }

    @Override
    public void reset()
    {
        ensureNotCommitted();
        resetBodyAndAccess();
        
        headers.clear();
        cookies.clear();
        
        status = SC_OK;
        errorMessage = null;
        characterEncoding = null;
        locale = Locale.getDefault();
        trailerFields = null;
        finished = false;
    }

    @Override
    public void setLocale(Locale value)
    {
        Objects.requireNonNull(value, "locale");
        
        if(committed)  return;

        locale = value;
        replaceHeader("Content-Language", value.toLanguageTag());
    }

    @Override
    public Locale getLocale()
    {
        return locale;
    }

    private final class CapturingServletOutputStream extends ServletOutputStream
    {

        @Override
        public void write(int value) throws IOException
        {
            ensureWritable();
            binaryBody.write(value);
            checkBufferOverflow();
        }

        @Override
        public void write(byte[] data, int offset, int length) throws IOException
        {
            ensureWritable();
            binaryBody.write(data, offset, length);
            checkBufferOverflow();
        }

        @Override
        public void flush() throws IOException
        {
            committed = true;
        }

        @Override
        public void close() throws IOException
        {
            committed = true;
        }

        @Override
        public boolean isReady()
        {
            return true;
        }

        @Override
        public void setWriteListener(WriteListener listener)
        {
            throw new UnsupportedOperationException("Nonblocking WriteListener is not supported");
        }
    }

    private final class CapturingWriter extends Writer
    {

        @Override
        public void write(char[] characters, int offset, int length) throws IOException
        {
            ensureWritable();
            Objects.checkFromIndexSize(offset, length, characters.length);
            characterBody.append(characters, offset, length);
            checkBufferOverflow();
        }

        @Override
        public void write(String value, int offset, int length) throws IOException
        {
            ensureWritable();
            characterBody.append(value, offset, offset + length);
            checkBufferOverflow();
        }

        @Override
        public void flush() throws IOException
        {
            committed = true;
        }

        @Override
        public void close() throws IOException
        {
            committed = true;
        }
    }
}
