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

import jakarta.servlet.Filter;
import jakarta.servlet.FilterRegistration;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.Servlet;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRegistration;
import jakarta.servlet.SessionCookieConfig;
import jakarta.servlet.SessionTrackingMode;
import jakarta.servlet.descriptor.JspConfigDescriptor;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Enumeration;
import java.util.EventListener;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * An in-memory {@link ServletContext} test double. Attributes, initialization
 * parameters, servlet/filter registrations, listeners, and deployment
 * settings are all stored in memory so tests can configure and inspect them.
 * File-based resources ({@link #getResource(String)},
 * {@link #getResourceAsStream(String)}, {@link #getRealPath(String)},
 * {@link #getResourcePaths(String)}) resolve against a configurable webapp
 * root directory.
 *
 * @author jbanes
 */
public class TestServletContext implements ServletContext
{
    private static final Map<String, String> MIME_TYPES = Map.ofEntries(
        Map.entry("html", "text/html"),
        Map.entry("htm", "text/html"),
        Map.entry("txt", "text/plain"),
        Map.entry("csv", "text/csv"),
        Map.entry("css", "text/css"),
        Map.entry("js", "application/javascript"),
        Map.entry("json", "application/json"),
        Map.entry("xml", "application/xml"),
        Map.entry("pdf", "application/pdf"),
        Map.entry("png", "image/png"),
        Map.entry("gif", "image/gif"),
        Map.entry("jpg", "image/jpeg"),
        Map.entry("jpeg", "image/jpeg"),
        Map.entry("svg", "image/svg+xml"),
        Map.entry("ico", "image/vnd.microsoft.icon"),
        Map.entry("woff", "font/woff"),
        Map.entry("woff2", "font/woff2")
    );

    private String contextPath;
    private String contextName = "";
    private String serverInfo = "Convirgance Test Server";
    private String virtualServerName = "localhost";
    
    private File root = new File("src/main/webapp");
    
    private int majorVersion = 6;
    private int minorVersion = 0;
    private int effectiveMajorVersion = -1;
    private int effectiveMinorVersion = -1;
    private int sessionTimeout = 30;
    
    private String requestCharacterEncoding = "UTF-8";
    private String responseCharacterEncoding = "UTF-8";
    
    private Set<SessionTrackingMode> defaultSessionTrackingModes = EnumSet.of(SessionTrackingMode.COOKIE);
    private Set<SessionTrackingMode> sessionTrackingModes = EnumSet.of(SessionTrackingMode.COOKIE);
    
    private final Map<String, String> initParameters = new LinkedHashMap<>();
    private final Map<String, Object> attributes = new LinkedHashMap<>();
    private final Map<String, TestServletRegistration> servletRegistrations = new LinkedHashMap<>();
    private final Map<String, TestFilterRegistration> filterRegistrations = new LinkedHashMap<>();
    
    private final List<String> listenerClassNames = new ArrayList<>();
    private final List<Class<? extends EventListener>> listenerClasses = new ArrayList<>();
    private final List<EventListener> listeners = new ArrayList<>();
    
    private final Set<String> declaredRoles = new LinkedHashSet<>();
    private final TestSessionCookieConfig sessionCookieConfig = new TestSessionCookieConfig();

    public TestServletContext()
    {
        this("");
    }

    public TestServletContext(String contextPath)
    {
        this.contextPath = contextPath;
    }

    public void setContextPath(String contextPath)
    {
        this.contextPath = contextPath;
    }

    @Override
    public String getContextPath()
    {
        return contextPath;
    }

    /**
     * This test double does not support cross-context lookups.
     *
     * @param contextPath the context path to look up
     * @return always null
     */
    @Override
    public ServletContext getContext(String contextPath)
    {
        return null;
    }

    @Override
    public int getMajorVersion()
    {
        return majorVersion;
    }

    public void setMajorVersion(int majorVersion)
    {
        this.majorVersion = majorVersion;
    }

    @Override
    public int getMinorVersion()
    {
        return minorVersion;
    }

    public void setMinorVersion(int minorVersion)
    {
        this.minorVersion = minorVersion;
    }

    @Override
    public int getEffectiveMajorVersion()
    {
        if(effectiveMajorVersion >= 0) return effectiveMajorVersion;
        else return majorVersion;
    }

    /**
     * Overrides the effective major version. A value of -1 (the default)
     * means the effective version follows {@link #getMajorVersion()}.
     *
     * @param effectiveMajorVersion the effective major version, or -1
     */
    public void setEffectiveMajorVersion(int effectiveMajorVersion)
    {
        this.effectiveMajorVersion = effectiveMajorVersion;
    }

    @Override
    public int getEffectiveMinorVersion()
    {
        if(effectiveMinorVersion >= 0) return effectiveMinorVersion;
        else return minorVersion;
    }

    /**
     * Overrides the effective minor version. A value of -1 (the default)
     * means the effective version follows {@link #getMinorVersion()}.
     *
     * @param effectiveMinorVersion the effective minor version, or -1
     */
    public void setEffectiveMinorVersion(int effectiveMinorVersion)
    {
        this.effectiveMinorVersion = effectiveMinorVersion;
    }

    @Override
    public String getMimeType(String file)
    {
        if(file == null) return null;

        int index = file.lastIndexOf('.');

        if(index < 0 || index == file.length() - 1) return null;

        return MIME_TYPES.get(file.substring(index + 1).toLowerCase());
    }

    @Override
    public Set<String> getResourcePaths(String path)
    {
        Path base = root.toPath().toAbsolutePath().normalize();
        Path directory = base.resolve(path == null ? "" : path.replaceFirst("^/+", "")).normalize();

        if(!directory.startsWith(base) || !Files.isDirectory(directory)) return null;

        Set<String> result = new TreeSet<>();

        try(var stream = Files.walk(directory))
        {
            for(Path entry : stream.toList())
            {
                if(entry.equals(directory)) continue;

                String resource = "/" + base.relativize(entry).toString().replace(File.separatorChar, '/');

                if(Files.isDirectory(entry)) resource += "/";

                result.add(resource);
            }
        }
        catch(IOException e) { throw new UncheckedIOException(e); }

        return result;
    }

    @Override
    public URL getResource(String path) throws MalformedURLException
    {
        var file = new File(getRealPath(path));

        return file.toURI().toURL();
    }

    @Override
    public InputStream getResourceAsStream(String path)
    {
        var file = new File(getRealPath(path));

        if(!file.exists()) return null;

        try
        {
            return new FileInputStream(file);
        }
        catch(IOException e) { throw new IllegalStateException(e); }
    }

    @Override
    public RequestDispatcher getRequestDispatcher(String path)
    {
        throw new UnsupportedOperationException("Request dispatchers are not modeled yet; see TestRequestDispatcher (planned)");
    }

    @Override
    public RequestDispatcher getNamedDispatcher(String name)
    {
        throw new UnsupportedOperationException("Named dispatchers are not modeled yet; see TestRequestDispatcher (planned)");
    }

    @Override
    public void log(String message)
    {
        System.out.println(message);
    }

    @Override
    public void log(String message, Throwable e)
    {
        System.out.println(message);
        e.printStackTrace(System.out);
    }

    @Override
    public String getRealPath(String path)
    {
        Path base = root.toPath().toAbsolutePath().normalize();
        Path resolved = base.resolve(path.replaceFirst("^/+", "")).normalize();

        if(!resolved.startsWith(base)) return null;

        return resolved.toString();
    }

    public File getRealPathRoot()
    {
        return root;
    }

    public void setRealPathRoot(File root)
    {
        this.root = root;
    }

    @Override
    public String getServerInfo()
    {
        return serverInfo;
    }

    public void setServerInfo(String serverInfo)
    {
        this.serverInfo = serverInfo;
    }

    @Override
    public String getInitParameter(String name)
    {
        return initParameters.get(name);
    }

    @Override
    public Enumeration<String> getInitParameterNames()
    {
        return Collections.enumeration(initParameters.keySet());
    }

    @Override
    public boolean setInitParameter(String name, String value)
    {
        if(initParameters.containsKey(name)) return false;

        initParameters.put(name, value);

        return true;
    }

    @Override
    public Object getAttribute(String name)
    {
        return attributes.get(name);
    }

    @Override
    public Enumeration<String> getAttributeNames()
    {
        return Collections.enumeration(attributes.keySet());
    }

    @Override
    public void setAttribute(String name, Object value)
    {
        if(value == null)
        {
            attributes.remove(name);

            return;
        }

        attributes.put(name, value);
    }

    @Override
    public void removeAttribute(String name)
    {
        attributes.remove(name);
    }

    @Override
    public String getServletContextName()
    {
        return contextName;
    }

    public void setServletContextName(String contextName)
    {
        this.contextName = contextName;
    }

    @Override
    public ServletRegistration.Dynamic addServlet(String name, String className)
    {
        var registration = new TestServletRegistration(name, className);

        servletRegistrations.put(name, registration);

        return registration;
    }

    @Override
    public ServletRegistration.Dynamic addServlet(String name, Servlet servlet)
    {
        var registration = new TestServletRegistration(name, servlet);

        servletRegistrations.put(name, registration);

        return registration;
    }

    @Override
    public ServletRegistration.Dynamic addServlet(String name, Class<? extends Servlet> type)
    {
        var registration = new TestServletRegistration(name, type);

        servletRegistrations.put(name, registration);

        return registration;
    }

    @Override
    public ServletRegistration.Dynamic addJspFile(String name, String jspFile)
    {
        var registration = new TestServletRegistration(name, jspFile);

        servletRegistrations.put(name, registration);

        return registration;
    }

    @Override
    public <T extends Servlet> T createServlet(Class<T> type) throws ServletException
    {
        return createInstance("servlet", type);
    }

    private static <T> T createInstance(String kind, Class<T> type) throws ServletException
    {
        try
        {
            var constructor = type.getDeclaredConstructor();

            constructor.setAccessible(true);

            return constructor.newInstance();
        }
        catch(ReflectiveOperationException e)
        {
            throw new ServletException("Could not create " + kind + " of type " + type.getName(), e);
        }
    }

    @Override
    public ServletRegistration getServletRegistration(String name)
    {
        return servletRegistrations.get(name);
    }

    @Override
    public Map<String, ? extends ServletRegistration> getServletRegistrations()
    {
        return Collections.unmodifiableMap(servletRegistrations);
    }

    @Override
    public FilterRegistration.Dynamic addFilter(String name, String className)
    {
        var registration = new TestFilterRegistration(name, className);

        filterRegistrations.put(name, registration);

        return registration;
    }

    @Override
    public FilterRegistration.Dynamic addFilter(String name, Filter filter)
    {
        var registration = new TestFilterRegistration(name, filter);

        filterRegistrations.put(name, registration);

        return registration;
    }

    @Override
    public FilterRegistration.Dynamic addFilter(String name, Class<? extends Filter> type)
    {
        var registration = new TestFilterRegistration(name, type);

        filterRegistrations.put(name, registration);

        return registration;
    }

    @Override
    public <T extends Filter> T createFilter(Class<T> type) throws ServletException
    {
        return createInstance("filter", type);
    }

    @Override
    public FilterRegistration getFilterRegistration(String name)
    {
        return filterRegistrations.get(name);
    }

    @Override
    public Map<String, ? extends FilterRegistration> getFilterRegistrations()
    {
        return Collections.unmodifiableMap(filterRegistrations);
    }

    @Override
    public SessionCookieConfig getSessionCookieConfig()
    {
        return sessionCookieConfig;
    }

    @Override
    public void setSessionTrackingModes(Set<SessionTrackingMode> modes)
    {
        if(modes == null || modes.isEmpty()) throw new IllegalArgumentException("Session tracking modes cannot be null or empty");

        sessionTrackingModes = EnumSet.copyOf(modes);
    }

    @Override
    public Set<SessionTrackingMode> getDefaultSessionTrackingModes()
    {
        return Collections.unmodifiableSet(defaultSessionTrackingModes);
    }

    public void setDefaultSessionTrackingModes(Set<SessionTrackingMode> modes)
    {
        if(modes == null || modes.isEmpty()) throw new IllegalArgumentException("Session tracking modes cannot be null or empty");

        defaultSessionTrackingModes = EnumSet.copyOf(modes);
        sessionTrackingModes = EnumSet.copyOf(modes);
    }

    @Override
    public Set<SessionTrackingMode> getEffectiveSessionTrackingModes()
    {
        return Collections.unmodifiableSet(sessionTrackingModes);
    }

    @Override
    public void addListener(String className)
    {
        listenerClassNames.add(className);
    }

    @Override
    public <T extends EventListener> void addListener(T listener)
    {
        listeners.add(listener);
    }

    @Override
    public void addListener(Class<? extends EventListener> type)
    {
        listenerClasses.add(type);
    }

    /**
     * Listener instances registered via {@link #addListener(String)},
     * {@link #addListener(EventListener)}, and
     * {@link #addListener(Class)}.
     *
     * @return the registered listener class names
     */
    public List<String> getListenerClassNames()
    {
        return Collections.unmodifiableList(listenerClassNames);
    }

    /**
     * Listener classes registered via {@link #addListener(Class)}.
     *
     * @return the registered listener classes
     */
    public List<Class<? extends EventListener>> getListenerClasses()
    {
        return Collections.unmodifiableList(listenerClasses);
    }

    /**
     * Listener instances registered via {@link #addListener(EventListener)}.
     *
     * @return the registered listener instances
     */
    public List<EventListener> getListeners()
    {
        return Collections.unmodifiableList(listeners);
    }

    @Override
    public <T extends EventListener> T createListener(Class<T> type) throws ServletException
    {
        return createInstance("listener", type);
    }

    /**
     * This test double has no JSP configuration.
     *
     * @return always null
     */
    @Override
    public JspConfigDescriptor getJspConfigDescriptor()
    {
        return null;
    }

    @Override
    public ClassLoader getClassLoader()
    {
        return getClass().getClassLoader();
    }

    @Override
    public void declareRoles(String... roles)
    {
        if(roles == null) return;

        for(String role : roles)
        {
            if(role != null) declaredRoles.add(role);
        }
    }

    /**
     * The roles declared via {@link #declareRoles(String...)}.
     *
     * @return the declared roles
     */
    public Set<String> getDeclaredRoles()
    {
        return Collections.unmodifiableSet(declaredRoles);
    }

    @Override
    public String getVirtualServerName()
    {
        return virtualServerName;
    }

    public void setVirtualServerName(String virtualServerName)
    {
        this.virtualServerName = virtualServerName;
    }

    @Override
    public int getSessionTimeout()
    {
        return sessionTimeout;
    }

    @Override
    public void setSessionTimeout(int timeout)
    {
        this.sessionTimeout = timeout;
    }

    @Override
    public String getRequestCharacterEncoding()
    {
        return requestCharacterEncoding;
    }

    @Override
    public void setRequestCharacterEncoding(String encoding)
    {
        this.requestCharacterEncoding = encoding;
    }

    @Override
    public String getResponseCharacterEncoding()
    {
        return responseCharacterEncoding;
    }

    @Override
    public void setResponseCharacterEncoding(String encoding)
    {
        this.responseCharacterEncoding = encoding;
    }

}