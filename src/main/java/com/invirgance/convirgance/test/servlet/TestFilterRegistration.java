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

import jakarta.servlet.DispatcherType;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterRegistration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A recording {@link FilterRegistration.Dynamic} test double. URL pattern and
 * servlet name mappings (including their dispatchers) are captured so tests
 * can assert on them; no filter chain is actually assembled.
 *
 * @author jbanes
 */
public class TestFilterRegistration implements FilterRegistration.Dynamic
{
    /**
     * A single recorded filter mapping.
     *
     * @param target the URL pattern or servlet name being mapped
     * @param isMatcher true for exact matches, false for extension/prefix matches
     * @param dispatchers the dispatcher types the filter applies to
     */
    public record FilterMapping(String target, boolean isMatcher, EnumSet<DispatcherType> dispatchers)
    {
    }

    private final String name;
    private final String className;
    private final Filter filter;
    private final Class<? extends Filter> filterClass;
    private final List<FilterMapping> urlPatternMappings = new ArrayList<>();
    private final List<FilterMapping> servletNameMappings = new ArrayList<>();
    private final Map<String, String> initParameters = new LinkedHashMap<>();
    private boolean asyncSupported;

    public TestFilterRegistration(String name, String className)
    {
        this.name = name;
        this.className = className;
        this.filter = null;
        this.filterClass = null;
    }

    public TestFilterRegistration(String name, Filter filter)
    {
        this.name = name;
        this.className = filter.getClass().getName();
        this.filter = filter;
        this.filterClass = null;
    }

    public TestFilterRegistration(String name, Class<? extends Filter> filterClass)
    {
        this.name = name;
        this.className = filterClass.getName();
        this.filter = null;
        this.filterClass = filterClass;
    }

    @Override
    public void addMappingForServletNames(EnumSet<DispatcherType> dispatchers, boolean isMatcher, String... servletNames)
    {
        validateDispatchers(dispatchers);

        if(!urlPatternMappings.isEmpty()) throw new IllegalArgumentException("Filter " + name + " is already mapped to URL patterns");

        if(servletNames != null)
        {
            for(String servletName : servletNames)
            {
                servletNameMappings.add(new FilterMapping(servletName, isMatcher, EnumSet.copyOf(dispatchers)));
            }
        }
    }

    @Override
    public Collection<String> getServletNameMappings()
    {
        List<String> names = new ArrayList<>();

        for(var mapping : servletNameMappings) names.add(mapping.target());

        return Collections.unmodifiableList(names);
    }

    @Override
    public void addMappingForUrlPatterns(EnumSet<DispatcherType> dispatchers, boolean isMatcher, String... urlPatterns)
    {
        validateDispatchers(dispatchers);

        if(!servletNameMappings.isEmpty()) throw new IllegalArgumentException("Filter " + name + " is already mapped to servlet names");

        if(urlPatterns != null)
        {
            for(String urlPattern : urlPatterns)
            {
                urlPatternMappings.add(new FilterMapping(urlPattern, isMatcher, EnumSet.copyOf(dispatchers)));
            }
        }
    }

    @Override
    public Collection<String> getUrlPatternMappings()
    {
        List<String> patterns = new ArrayList<>();

        for(var mapping : urlPatternMappings) patterns.add(mapping.target());

        return Collections.unmodifiableList(patterns);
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

    /**
     * The filter instance this registration was created from, if any.
     *
     * @return the filter instance or null
     */
    public Filter getFilter()
    {
        return filter;
    }

    /**
     * The filter class this registration was created from, if any.
     *
     * @return the filter class or null
     */
    public Class<? extends Filter> getFilterClass()
    {
        return filterClass;
    }

    public boolean isAsyncSupported()
    {
        return asyncSupported;
    }

    /**
     * The full recorded URL pattern mappings, including dispatchers.
     *
     * @return the recorded mappings
     */
    public List<FilterMapping> getRecordedUrlPatternMappings()
    {
        return Collections.unmodifiableList(urlPatternMappings);
    }

    /**
     * The full recorded servlet name mappings, including dispatchers.
     *
     * @return the recorded mappings
     */
    public List<FilterMapping> getRecordedServletNameMappings()
    {
        return Collections.unmodifiableList(servletNameMappings);
    }

    private static void validateDispatchers(EnumSet<DispatcherType> dispatchers)
    {
        if(dispatchers == null || dispatchers.isEmpty()) throw new IllegalArgumentException("Dispatcher types cannot be null or empty");
    }
}