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

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import org.junit.jupiter.api.Test;

/**
 *
 * @author jbanes
 */
public class TestServletConfigTest
{

    @Test
    public void testConfig()
    {
        var context = new TestServletContext("/app");
        var config = new TestServletConfig(context, "services");

        assert config.getServletContext() == context;
        assert config.getServletName().equals("services");
        assert config.getInitParameter("methods") == null;
        assert !config.getInitParameterNames().hasMoreElements();

        config.setInitParameter("methods", "GET,POST");
        config.setInitParameter("debug", "true");

        assert config.getInitParameter("methods").equals("GET,POST");
        assert Collections.list(config.getInitParameterNames()).equals(Arrays.asList("methods", "debug"));

        // setInitParameter overwrites existing values
        config.setInitParameter("methods", "GET");
        assert config.getInitParameter("methods").equals("GET");

        var replacement = new LinkedHashMap<String, String>();
        replacement.put("only", "one");
        config.setInitParameters(replacement);
        assert Collections.list(config.getInitParameterNames()).equals(Arrays.asList("only"));

        config.removeInitParameter("only");
        assert config.getInitParameter("only") == null;
        assert !config.getInitParameterNames().hasMoreElements();

        var empty = new TestServletConfig();
        assert empty.getServletName().equals("");
        assert empty.getServletContext() == null;

        System.out.println("All servlet config test-double checks passed");
    }
}