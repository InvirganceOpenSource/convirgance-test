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

import jakarta.servlet.AsyncContext;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.ReadListener;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletConnection;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletMapping;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpUpgradeHandler;
import jakarta.servlet.http.Part;
import jakarta.servlet.http.PushBuilder;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;


/**
 *
 * @author jbanes
 */
public class TestHttpServletRequest implements HttpServletRequest
{
    private final Map<String, Object> attributes = new LinkedHashMap<>();
    private final Map<String, String[]> parameters = new LinkedHashMap<>();
    private final Map<String, List<String>> headers = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final Map<String, RequestDispatcher> dispatchers = new LinkedHashMap<>();
    private final Map<String, Part> parts = new LinkedHashMap<>();
    private final Map<String, String> trailers = new LinkedHashMap<>();
    private final Set<String> roles = new LinkedHashSet<>();
    private final List<Locale> locales = new ArrayList<>(List.of(Locale.getDefault()));

    private String method = "GET";
    private String protocol = "HTTP/1.1";
    private String scheme = "http";
    private String serverName = "localhost";
    private int serverPort = 80;
    private String remoteAddr = "127.0.0.1";
    private String remoteHost = "localhost";
    private int remotePort = 12345;
    private String localAddr = "127.0.0.1";
    private String localName = "localhost";
    private int localPort = 80;
    private Boolean secureOverride;

    private String requestURI = "/";
    private String requestURLOverride;
    private String contextPath = "";
    private String servletPath = "";
    private String pathInfo;
    private String pathTranslated;
    private String queryString;
    private Cookie[] cookies;

    private String characterEncoding = "utf-8";
    private byte[] body = new byte[0];
    private boolean bodySet;
    private Long contentLengthOverride;
    private ServletInputStream inputStream;
    private BufferedReader reader;
    private boolean inputStreamAccessed;
    private boolean readerAccessed;

    private String authType;
    private String remoteUser;
    private Principal principal;
    private String requestedSessionId;
    private boolean requestedSessionIdValid;
    private boolean requestedSessionIdFromCookie;
    private boolean requestedSessionIdFromURL;
    private HttpSession session;

    private ServletContext servletContext;
    private AsyncContext asyncContext;
    private boolean asyncSupported;
    private boolean asyncStarted;
    private DispatcherType dispatcherType = DispatcherType.REQUEST;
    private HttpServletMapping httpServletMapping;
    private PushBuilder pushBuilder;
    private boolean trailerFieldsReady = true;
    private String requestId = UUID.randomUUID().toString();
    private String protocolRequestId = "";
    private ServletConnection servletConnection;

    // ------------------------------------------------------------------
    // Test setup: every ordinary request property is configurable.
    // ------------------------------------------------------------------
    public void setMethod(String value)
    {
        method = Objects.requireNonNull(value);
    }

    public void setProtocol(String value)
    {
        protocol = value;
    }

    public void setScheme(String value)
    {
        scheme = value;
    }

    public void setServerName(String value)
    {
        serverName = value;
    }

    public void setServerPort(int value)
    {
        serverPort = value;
    }

    public void setRemoteAddr(String value)
    {
        remoteAddr = value;
    }

    public void setRemoteHost(String value)
    {
        remoteHost = value;
    }

    public void setRemotePort(int value)
    {
        remotePort = value;
    }

    public void setLocalAddr(String value)
    {
        localAddr = value;
    }

    public void setLocalName(String value)
    {
        localName = value;
    }

    public void setLocalPort(int value)
    {
        localPort = value;
    }

    public void setSecure(boolean value)
    {
        secureOverride = value;
    }

    public void setRequestURI(String value)
    {
        requestURI = value;
    }

    public void setRequestURL(String value)
    {
        requestURLOverride = value;
    }

    public void setContextPath(String value)
    {
        contextPath = value;
    }

    public void setServletPath(String value)
    {
        servletPath = value;
    }

    public void setPathInfo(String value)
    {
        pathInfo = value;
    }

    public void setPathTranslated(String value)
    {
        pathTranslated = value;
    }

    public void setQueryString(String value)
    {
        queryString = value;
    }

    public void setCookies(Cookie... value)
    {
        cookies = value == null ? null : value.clone();
    }

    public void setContentType(String value)
    {
        setHeader("Content-Type", value);
    }

    public void setContentLengthLong(Long value)
    {
        contentLengthOverride = value;
    }

    public void setParameter(String name, String... values)
    {
        Objects.requireNonNull(name);
        
        if(values == null)
        {
            parameters.remove(name);
        }
        else
        {
            parameters.put(name, values.clone());
        }
    }

    public void addParameter(String name, String value)
    {
        Objects.requireNonNull(name);
        String[] current = parameters.get(name);
        String[] next;
        
        if(current == null)
        {
            setParameter(name, value);
        }
        else
        {
            next = Arrays.copyOf(current, current.length + 1);
            next[current.length] = value;
            
            parameters.put(name, next);
        }
    }

    public void setParameterMap(Map<String, String[]> values)
    {
        parameters.clear();
        
        values.forEach(this::setParameter);
    }

    public void clearParameters()
    {
        parameters.clear();
    }

    /**
     * Header names are case-insensitive, and repeated values are p
     * @param name Header name.
     * @param value Header value
     */
    public void setHeader(String name, String value)
    {
        Objects.requireNonNull(name);
        
        if(value == null)
        {
            headers.remove(name);
        }
        else
        {
            headers.put(name, new ArrayList<>(List.of(value)));
        }
    }

    //TODO: Headers should be case insensitive
    public void addHeader(String name, String value)
    {
        Objects.requireNonNull(name);
        headers.computeIfAbsent(name, ignored -> new ArrayList<>()).add(Objects.requireNonNull(value));
    }

    public void clearHeaders()
    {
        headers.clear();
    }

    /**
     * Copies the request body and resets reader/stream consumption state.
     * 
     * @param value
     */
    public void setBody(byte[] value)
    {
        this.body = Objects.requireNonNull(value).clone();
        this.bodySet = true;
        this.contentLengthOverride = null;
        this.inputStream = null;
        this.reader = null;
        this.inputStreamAccessed = false;
        this.readerAccessed = false;
    }

    /**
     * Sets UTF-8 text content; setContentType separately, if needed.
     * 
     * @param value
     */
    public void setBody(String value)
    {
        this.characterEncoding = StandardCharsets.UTF_8.name();
        
        setBody(value.getBytes(StandardCharsets.UTF_8));
    }

    public void setLocales(Locale... values)
    {
        locales.clear();
        
        if(values != null)
        {
            locales.addAll(Arrays.asList(values));
        }
    }

    public void setAuthType(String value)
    {
        authType = value;
    }

    public void setRemoteUser(String value)
    {
        remoteUser = value;
    }

    public void setUserPrincipal(Principal value)
    {
        principal = value;
    }

    public void setRoles(String... values)
    {
        roles.clear();
        roles.addAll(Arrays.asList(values));
    }

    public void setRequestedSessionId(String value)
    {
        requestedSessionId = value;
    }

    public void setRequestedSessionIdValid(boolean value)
    {
        requestedSessionIdValid = value;
    }

    public void setRequestedSessionIdFromCookie(boolean value)
    {
        requestedSessionIdFromCookie = value;
    }

    public void setRequestedSessionIdFromURL(boolean value)
    {
        requestedSessionIdFromURL = value;
    }

    public void setSession(HttpSession value)
    {
        session = value;
    }

    public void setServletContext(ServletContext value)
    {
        servletContext = value;
    }

    public void setRequestDispatcher(String path, RequestDispatcher value)
    {
        if(value == null)
        {
            dispatchers.remove(path);
        }
        else
        {
            dispatchers.put(path, value);
        }
    }

    public void setAsyncContext(AsyncContext value)
    {
        asyncContext = value;
        asyncStarted = value != null;
    }

    public void setAsyncSupported(boolean value)
    {
        asyncSupported = value;
    }

    public void setAsyncStarted(boolean value)
    {
        asyncStarted = value;
    }

    public void setDispatcherType(DispatcherType value)
    {
        dispatcherType = value;
    }

    public void setHttpServletMapping(HttpServletMapping value)
    {
        httpServletMapping = value;
    }

    public void setPushBuilder(PushBuilder value)
    {
        pushBuilder = value;
    }

    public void setPart(Part value)
    {
        parts.put(value.getName(), value);
    }

    public void clearParts()
    {
        parts.clear();
    }

    public void setTrailerField(String name, String value)
    {
        trailers.put(name, value);
    }

    public void setTrailerFieldsReady(boolean value)
    {
        trailerFieldsReady = value;
    }

    public void setRequestId(String value)
    {
        requestId = value;
    }

    public void setProtocolRequestId(String value)
    {
        protocolRequestId = value;
    }

    public void setServletConnection(ServletConnection value)
    {
        servletConnection = value;
    }

    // ------------------------------------------------------------------
    // ServletRequest
    // ------------------------------------------------------------------
    @Override
    public Object getAttribute(String name)
    {
        return attributes.get(name);
    }

    @Override
    public Enumeration<String> getAttributeNames()
    {
        return Collections.enumeration(new ArrayList<>(attributes.keySet()));
    }

    @Override
    public void setAttribute(String name, Object value)
    {
        Objects.requireNonNull(name);
        if (value == null)
        {
            attributes.remove(name);
        }
        else
        {
            attributes.put(name, value);
        }
    }

    @Override
    public void removeAttribute(String name)
    {
        attributes.remove(name);
    }

    @Override
    public String getCharacterEncoding()
    {
        return characterEncoding;
    }

    @Override
    public void setCharacterEncoding(String value)
    {
        if (!readerAccessed && !inputStreamAccessed)
        {
            characterEncoding = value;
        }
    }

    @Override
    public long getContentLengthLong()
    {
        return contentLengthOverride != null ? contentLengthOverride : (bodySet ? body.length : -1);
    }

    @Override
    public int getContentLength()
    {
        long length = getContentLengthLong();
        return length > Integer.MAX_VALUE ? -1 : (int) length;
    }

    @Override
    public String getContentType()
    {
        return getHeader("Content-Type");
    }

    @Override
    public ServletInputStream getInputStream()
    {
        if(readerAccessed) throw new IllegalStateException("getReader() has already been called");
        if(inputStream == null) inputStream = new ByteArrayServletInputStream(body);
        
        inputStreamAccessed = true;
        
        return inputStream;
    }

    @Override
    public BufferedReader getReader()
    {
        Charset charset;
         
        if(inputStreamAccessed) throw new IllegalStateException("getInputStream() has already been called");
        
        if(reader == null)
        {
            charset = characterEncoding == null ? StandardCharsets.UTF_8 : Charset.forName(characterEncoding);
            this.reader = new BufferedReader(new InputStreamReader(new ByteArrayInputStream(body), charset));
        }
        
        readerAccessed = true;
        
        return reader;
    }

    @Override
    public String getParameter(String name)
    {
        String[] values = parameters.get(name);
        
        return values == null || values.length == 0 ? null : values[0];
    }

    @Override
    public Enumeration<String> getParameterNames()
    {
        return Collections.enumeration(new ArrayList<>(parameters.keySet()));
    }

    @Override
    public String[] getParameterValues(String name)
    {
        String[] values = parameters.get(name);
        
        return values == null ? null : values.clone();
    }

    @Override
    public Map<String, String[]> getParameterMap()
    {
        Map<String, String[]> copy = new LinkedHashMap<>();
        
        parameters.forEach((name, values) -> copy.put(name, values.clone()));
        
        return Collections.unmodifiableMap(copy);
    }

    @Override
    public String getProtocol()
    {
        return protocol;
    }

    @Override
    public String getScheme()
    {
        return scheme;
    }

    @Override
    public String getServerName()
    {
        return serverName;
    }

    @Override
    public int getServerPort()
    {
        return serverPort;
    }

    @Override
    public String getRemoteAddr()
    {
        return remoteAddr;
    }

    @Override
    public String getRemoteHost()
    {
        return remoteHost;
    }

    @Override
    public int getRemotePort()
    {
        return remotePort;
    }

    @Override
    public String getLocalName()
    {
        return localName;
    }

    @Override
    public String getLocalAddr()
    {
        return localAddr;
    }

    @Override
    public int getLocalPort()
    {
        return localPort;
    }

    @Override
    public boolean isSecure()
    {
        return secureOverride != null ? secureOverride : "https".equalsIgnoreCase(scheme);
    }

    @Override
    public Locale getLocale()
    {
        return locales.isEmpty() ? Locale.getDefault() : locales.get(0);
    }

    @Override
    public Enumeration<Locale> getLocales()
    {
        return Collections.enumeration(locales.isEmpty() ? List.of(Locale.getDefault()) : List.copyOf(locales));
    }

    @Override
    public RequestDispatcher getRequestDispatcher(String path)
    {
        RequestDispatcher dispatcher = dispatchers.get(path);
        
        return dispatcher != null ? dispatcher : (servletContext == null ? null : servletContext.getRequestDispatcher(path));
    }

    @Override
    public ServletContext getServletContext()
    {
        return servletContext;
    }

    @Override
    public AsyncContext startAsync()
    {
        throw new UnsupportedOperationException("Async execution requires an injected AsyncContext");
    }

    @Override
    public AsyncContext startAsync(ServletRequest request, ServletResponse response)
    {
        throw new UnsupportedOperationException("Async execution requires an injected AsyncContext");
    }

    @Override
    public boolean isAsyncStarted()
    {
        return asyncStarted;
    }

    @Override
    public boolean isAsyncSupported()
    {
        return asyncSupported;
    }

    @Override
    public AsyncContext getAsyncContext()
    {
        if (!asyncStarted || asyncContext == null)
        {
            throw new IllegalStateException("No active AsyncContext");
        }
        return asyncContext;
    }

    @Override
    public DispatcherType getDispatcherType()
    {
        return dispatcherType;
    }

    @Override
    public String getRequestId()
    {
        return requestId;
    }

    @Override
    public String getProtocolRequestId()
    {
        return protocolRequestId;
    }

    @Override
    public ServletConnection getServletConnection()
    {
        return servletConnection;
    }

    // ------------------------------------------------------------------
    // HttpServletRequest
    // ------------------------------------------------------------------
    @Override
    public String getAuthType()
    {
        return authType;
    }

    @Override
    public Cookie[] getCookies()
    {
        return cookies == null ? null : cookies.clone();
    }

    @Override
    public long getDateHeader(String name)
    {
        String value = getHeader(name);
        
        if (value == null)
        {
            return -1;
        }
        
        try
        {
            return ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli();
        }
        catch (DateTimeParseException ex)
        {
            throw new IllegalArgumentException("Invalid HTTP date header: " + name + "=" + value, ex);
        }
    }

    @Override
    public String getHeader(String name)
    {
        List<String> values = headers.get(name);
        
        return values == null || values.isEmpty() ? null : values.get(0);
    }

    @Override
    public Enumeration<String> getHeaders(String name)
    {
        List<String> values = headers.get(name);
        
        return Collections.enumeration(values == null ? List.of() : List.copyOf(values));
    }

    @Override
    public Enumeration<String> getHeaderNames()
    {
        return Collections.enumeration(new ArrayList<>(headers.keySet()));
    }

    @Override
    public int getIntHeader(String name)
    {
        String value = getHeader(name);
        
        return value == null ? -1 : Integer.parseInt(value);
    }

    @Override
    public String getMethod()
    {
        return method;
    }

    @Override
    public String getPathInfo()
    {
        return pathInfo;
    }

    @Override
    public String getPathTranslated()
    {
        return pathTranslated;
    }

    @Override
    public String getContextPath()
    {
        return contextPath;
    }

    @Override
    public String getQueryString()
    {
        return queryString;
    }

    @Override
    public String getRemoteUser()
    {
        return remoteUser != null ? remoteUser : (principal == null ? null : principal.getName());
    }

    // TODO: What is this doing?
    @Override
    public boolean isUserInRole(String role)
    {
        if("*".equals(role))
        {
            return false;
        }
        
        if("**".equals(role) && !roles.contains("**"))
        {
            return principal != null;
        }
        
        return principal != null && roles.contains(role);
    }

    @Override
    public Principal getUserPrincipal()
    {
        return principal;
    }

    @Override
    public String getRequestedSessionId()
    {
        return requestedSessionId;
    }

    @Override
    public String getRequestURI()
    {
        return requestURI;
    }

    @Override
    public StringBuffer getRequestURL()
    {
        StringBuilder url = new StringBuilder().append(scheme).append("://").append(serverName);
        boolean defaultPort = ("http".equalsIgnoreCase(scheme) && serverPort == 80) || ("https".equalsIgnoreCase(scheme) && serverPort == 443);
        
        if(requestURLOverride != null) return new StringBuffer(requestURLOverride);
        if(!defaultPort) url.append(':').append(serverPort);
        
        url.append(requestURI);
        
        return new StringBuffer(url.toString());
    }

    @Override
    public String getServletPath()
    {
        return servletPath;
    }

    @Override
    public HttpSession getSession(boolean create)
    {
        if(session instanceof TestSession && !((TestSession) session).valid)
        {
            session = null;
        }
        
        if(session == null && create)
        {
            session = new TestSession(servletContext);
        }
        
        return session;
    }

    @Override
    public HttpSession getSession()
    {
        return getSession(true);
    }

    //TODO: Double check if this needs to be tracked
    @Override
    public String changeSessionId()
    {
        HttpSession existing = getSession(false);
        TestSession test;
        
        if(existing == null)
        {
            throw new IllegalStateException("No session exists");
        }
        
        if(!(existing instanceof TestSession))
        {
            throw new UnsupportedOperationException("Cannot change the ID of an injected HttpSession");
        }
        
        test = (TestSession) existing;
        test.id = UUID.randomUUID().toString();
        
        return test.id;
    }

    @Override
    public boolean isRequestedSessionIdValid()
    {
        return requestedSessionIdValid;
    }

    @Override
    public boolean isRequestedSessionIdFromCookie()
    {
        return requestedSessionIdFromCookie;
    }

    @Override
    public boolean isRequestedSessionIdFromURL()
    {
        return requestedSessionIdFromURL;
    }

    @Override
    public boolean authenticate(HttpServletResponse response) throws IOException, ServletException
    {
        return principal != null;
    }

    @Override
    public void login(String username, String password) throws ServletException
    {
        principal = () -> username;
        remoteUser = username;
        authType = FORM_AUTH;
    }

    @Override
    public void logout() throws ServletException
    {
        principal = null;
        remoteUser = null;
        authType = null;
        roles.clear();
    }

    @Override
    public Collection<Part> getParts() throws IOException, ServletException
    {
        return Collections.unmodifiableList(new ArrayList<>(parts.values()));
    }

    @Override
    public Part getPart(String name) throws IOException, ServletException
    {
        return parts.get(name);
    }

    @Override
    public <T extends HttpUpgradeHandler> T upgrade(Class<T> handlerClass) throws IOException, ServletException
    {
        throw new UnsupportedOperationException("HTTP upgrade requires a servlet container");
    }

    @Override
    public HttpServletMapping getHttpServletMapping()
    {
        return httpServletMapping == null ? HttpServletRequest.super.getHttpServletMapping() : httpServletMapping;
    }

    @Override
    public PushBuilder newPushBuilder()
    {
        return pushBuilder;
    }

    @Override
    public Map<String, String> getTrailerFields()
    {
        return Collections.unmodifiableMap(new LinkedHashMap<>(trailers));
    }

    @Override
    public boolean isTrailerFieldsReady()
    {
        return trailerFieldsReady;
    }

    /**
     * In-memory blocking input stream. Nonblocking ReadListener API is not
     * emulated.
     */
    private static final class ByteArrayServletInputStream extends ServletInputStream
    {
        private final ByteArrayInputStream input;

        private ByteArrayServletInputStream(byte[] data)
        {
            input = new ByteArrayInputStream(data);
        }

        @Override
        public int read()
        {
            return input.read();
        }

        @Override
        public int read(byte[] b, int off, int len)
        {
            return input.read(b, off, len);
        }

        @Override
        public int available()
        {
            return input.available();
        }

        @Override
        public boolean isFinished()
        {
            return input.available() == 0;
        }

        @Override
        public boolean isReady()
        {
            return true;
        }

        @Override
        public void setReadListener(ReadListener listener)
        {
            throw new UnsupportedOperationException("Nonblocking stream reads are not supported");
        }
    }

    /**
     * Minimal mutable session used by getSession(true) when no session was
     * injected.
     */
    public static final class TestSession implements HttpSession
    {

        private final Map<String, Object> attributes = new LinkedHashMap<>();
        private final long created = System.currentTimeMillis();
        private final ServletContext context;
        private String id = UUID.randomUUID().toString();
        private long lastAccessed = created;
        private int maxInactiveInterval = 1800;
        private boolean isNew = true;
        private boolean valid = true;

        public TestSession(ServletContext context)
        {
            this.context = context;
        }

        private void checkValid()
        {
            if(!valid) throw new IllegalStateException("Session invalidated");
        }

        public void setId(String value)
        {
            checkValid();
            
            id = value;
        }

        public void setLastAccessedTime(long value)
        {
            checkValid();
            
            lastAccessed = value;
        }

        public void setNew(boolean value)
        {
            checkValid();
            
            isNew = value;
        }

        @Override
        public long getCreationTime()
        {
            checkValid();
            
            return created;
        }

        @Override
        public String getId()
        {
            return id;
        }

        @Override
        public long getLastAccessedTime()
        {
            checkValid();
            
            return lastAccessed;
        }

        @Override
        public ServletContext getServletContext()
        {
            return context;
        }

        @Override
        public void setMaxInactiveInterval(int interval)
        {
            checkValid();
            
            maxInactiveInterval = interval;
        }

        @Override
        public int getMaxInactiveInterval()
        {
            checkValid();
            
            return maxInactiveInterval;
        }

        @Override
        public Object getAttribute(String name)
        {
            checkValid();
            
            return attributes.get(name);
        }

        @Override
        public Enumeration<String> getAttributeNames()
        {
            checkValid();
            
            return Collections.enumeration(new ArrayList<>(attributes.keySet()));
        }

        @Override
        public void setAttribute(String name, Object value)
        {
            checkValid();
            Objects.requireNonNull(name);
            
            if(value == null) attributes.remove(name);
            else attributes.put(name, value);
        }

        @Override
        public void removeAttribute(String name)
        {
            checkValid();
            
            attributes.remove(name);
        }

        @Override
        public void invalidate()
        {
            //TODO: Should an invalidate cause an exception?
            checkValid();
            attributes.clear();
            
            valid = false;
        }

        @Override
        public boolean isNew()
        {
            checkValid();
            
            return isNew;
        }
    }
}
