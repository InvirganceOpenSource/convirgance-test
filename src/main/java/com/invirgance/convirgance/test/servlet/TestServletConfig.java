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

import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletContext;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * An in-memory {@link ServletConfig} test double. Initialization parameters,
 * the servlet name, and the backing {@link ServletContext} can all be
 * configured directly, which makes it suitable for driving servlet lifecycles
 * (e.g. <code>servlet.init(config)</code>) in unit tests.
 *
 * @author jbanes
 */
public class TestServletConfig implements ServletConfig
{
    private ServletContext servletContext;
    private String servletName;
    private final Map<String, String> initParameters = new LinkedHashMap<>();

    public TestServletConfig()
    {
        this(null, "");
    }

    public TestServletConfig(ServletContext servletContext)
    {
        this(servletContext, "");
    }

    public TestServletConfig(ServletContext servletContext, String servletName)
    {
        this.servletContext = servletContext;
        this.servletName = servletName;
    }

    public void setServletContext(ServletContext value)
    {
        this.servletContext = value;
    }

    public void setServletName(String value)
    {
        this.servletName = value;
    }

    /**
     * Sets (or replaces) an initialization parameter. Unlike
     * {@link jakarta.servlet.Registration#setInitParameter(String, String)},
     * this method always overwrites any existing value.
     *
     * @param name the parameter name
     * @param value the parameter value
     */
    public void setInitParameter(String name, String value)
    {
        initParameters.put(name, value);
    }

    /**
     * Replaces all initialization parameters with the given values.
     *
     * @param values the parameters to install, or null to clear
     */
    public void setInitParameters(Map<String, String> values)
    {
        initParameters.clear();

        if(values != null) initParameters.putAll(values);
    }

    public void removeInitParameter(String name)
    {
        initParameters.remove(name);
    }

    @Override
    public String getServletName()
    {
        return servletName;
    }

    @Override
    public ServletContext getServletContext()
    {
        return servletContext;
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
}