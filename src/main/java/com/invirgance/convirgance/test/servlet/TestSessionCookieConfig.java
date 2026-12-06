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

import jakarta.servlet.SessionCookieConfig;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * An in-memory {@link SessionCookieConfig} test double with container-like
 * defaults (cookie name <code>JSESSIONID</code>, path <code>/</code>).
 *
 * @author jbanes
 */
public class TestSessionCookieConfig implements SessionCookieConfig
{
    private String name = "JSESSIONID";
    private String domain;
    private String path = "/";
    private String comment;
    private boolean httpOnly;
    private boolean secure;
    private int maxAge = -1;
    private final Map<String, String> attributes = new LinkedHashMap<>();

    @Override
    public void setName(String name)
    {
        this.name = name;
    }

    @Override
    public String getName()
    {
        return name;
    }

    @Override
    public void setDomain(String domain)
    {
        this.domain = domain;
    }

    @Override
    public String getDomain()
    {
        return domain;
    }

    @Override
    public void setPath(String path)
    {
        this.path = path;
    }

    @Override
    public String getPath()
    {
        return path;
    }

    @Override
    public void setComment(String comment)
    {
        this.comment = comment;
    }

    @Override
    public String getComment()
    {
        return comment;
    }

    @Override
    public void setHttpOnly(boolean httpOnly)
    {
        this.httpOnly = httpOnly;
    }

    @Override
    public boolean isHttpOnly()
    {
        return httpOnly;
    }

    @Override
    public void setSecure(boolean secure)
    {
        this.secure = secure;
    }

    @Override
    public boolean isSecure()
    {
        return secure;
    }

    @Override
    public void setMaxAge(int maxAge)
    {
        this.maxAge = maxAge;
    }

    @Override
    public int getMaxAge()
    {
        return maxAge;
    }

    @Override
    public void setAttribute(String name, String value)
    {
        attributes.put(name, value);
    }

    @Override
    public String getAttribute(String name)
    {
        return attributes.get(name);
    }

    @Override
    public Map<String, String> getAttributes()
    {
        return Collections.unmodifiableMap(attributes);
    }
}