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

import jakarta.servlet.MultipartConfigElement;
import jakarta.servlet.Servlet;
import jakarta.servlet.ServletRegistration;
import jakarta.servlet.ServletSecurityElement;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * A recording {@link ServletRegistration.Dynamic} test double. Every mutation
 * (mappings, init parameters, load-on-startup, async support, security,
 * multipart configuration) is captured so tests can assert on it; nothing is
 * actually deployed.
 *
 * @author jbanes
 */
public class TestServletRegistration implements ServletRegistration.Dynamic
{
    private final String name;
    private final String className;
    private final Servlet servlet;
    private final Class<? extends Servlet> servletClass;
    private final Set<String> mappings = new LinkedHashSet<>();
    private final Map<String, String> initParameters = new LinkedHashMap<>();
    private String runAsRole;
    private int loadOnStartup = -1;
    private boolean asyncSupported;
    private MultipartConfigElement multipartConfig;
    private ServletSecurityElement servletSecurity;

    public TestServletRegistration(String name, String className)
    {
        this.name = name;
        this.className = className;
        this.servlet = null;
        this.servletClass = null;
    }

    public TestServletRegistration(String name, Servlet servlet)
    {
        this.name = name;
        this.className = servlet.getClass().getName();
        this.servlet = servlet;
        this.servletClass = null;
    }

    public TestServletRegistration(String name, Class<? extends Servlet> servletClass)
    {
        this.name = name;
        this.className = servletClass.getName();
        this.servlet = null;
        this.servletClass = servletClass;
    }

    @Override
    public String getName()
    {
        return name;
    }

    @Override
    public String getClassName()
    {
        return className;
    }

    @Override
    public Set<String> addMapping(String... urlPatterns)
    {
        Set<String> added = new LinkedHashSet<>();

        if(urlPatterns != null)
        {
            for(String urlPattern : urlPatterns)
            {
                if(mappings.add(urlPattern)) added.add(urlPattern);
            }
        }

        return added;
    }

    @Override
    public Collection<String> getMappings()
    {
        return Collections.unmodifiableSet(mappings);
    }

    @Override
    public String getRunAsRole()
    {
        return runAsRole;
    }

    @Override
    public void setLoadOnStartup(int loadOnStartup)
    {
        if(loadOnStartup < -1) throw new IllegalArgumentException("Load-on-startup cannot be negative: " + loadOnStartup);

        this.loadOnStartup = loadOnStartup;
    }

    @Override
    public Set<String> setServletSecurity(ServletSecurityElement security)
    {
        this.servletSecurity = security;

        if(security == null) return Collections.emptySet();
        else return new HashSet<>(security.getMethodNames());
    }

    @Override
    public void setMultipartConfig(MultipartConfigElement config)
    {
        this.multipartConfig = config;
    }

    @Override
    public void setRunAsRole(String role)
    {
        this.runAsRole = role;
    }

    @Override
    public void setAsyncSupported(boolean asyncSupported)
    {
        this.asyncSupported = asyncSupported;
    }

    @Override
    public boolean setInitParameter(String name, String value)
    {
        if(initParameters.containsKey(name)) return false;

        initParameters.put(name, value);

        return true;
    }

    @Override
    public Set<String> setInitParameters(Map<String, String> parameters)
    {
        Set<String> notSet = new LinkedHashSet<>();

        if(parameters != null)
        {
            for(var entry : parameters.entrySet())
            {
                if(initParameters.containsKey(entry.getKey())) notSet.add(entry.getKey());
                else initParameters.put(entry.getKey(), entry.getValue());
            }
        }

        return notSet;
    }

    @Override
    public String getInitParameter(String name)
    {
        return initParameters.get(name);
    }

    @Override
    public Map<String, String> getInitParameters()
    {
        return Collections.unmodifiableMap(initParameters);
    }

    /**
     * The servlet instance this registration was created from, if any.
     *
     * @return the servlet instance or null
     */
    public Servlet getServlet()
    {
        return servlet;
    }

    /**
     * The servlet class this registration was created from, if any.
     *
     * @return the servlet class or null
     */
    public Class<? extends Servlet> getServletClass()
    {
        return servletClass;
    }

    public int getLoadOnStartup()
    {
        return loadOnStartup;
    }

    public boolean isAsyncSupported()
    {
        return asyncSupported;
    }

    public MultipartConfigElement getMultipartConfig()
    {
        return multipartConfig;
    }

    public ServletSecurityElement getServletSecurity()
    {
        return servletSecurity;
    }
}