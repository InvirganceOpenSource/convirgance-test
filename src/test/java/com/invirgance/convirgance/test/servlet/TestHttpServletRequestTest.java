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

import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 *
 * @author jbanes
 */
public class TestHttpServletRequestTest
{

    @Test
    public void testRequest() throws Exception
    {
        var request = new TestHttpServletRequest();
        
        request.setMethod("POST");
        request.setScheme("https");
        request.setServerPort(443);
        request.setRequestURI("/api/customers");
        request.setQueryString("active=true");
        request.setHeader("Content-Type", "application/json");
        request.addHeader("X-Request-Id", "abc");
        request.setParameter("id", "42");
        request.setCookies(new Cookie("testing", "true"));
        request.setBody("{\"name\":\"Example\"}");
        request.setAttribute("source", "test");
        request.getSession().setAttribute("userId", 123);

        assert request.getMethod().equals("POST");
        assert request.getRequestURL().toString().equals("https://localhost/api/customers");
        assert request.getParameter("id").equals("42");
        assert request.getHeader("content-type").equals("application/json");
        assert request.getSession().getAttribute("userId").equals(123);
        assert request.getInputStream().readAllBytes().length == "{\"name\":\"Example\"}".getBytes(StandardCharsets.UTF_8).length;
        
        System.out.println("All test assertions passed");
    }
    
}
