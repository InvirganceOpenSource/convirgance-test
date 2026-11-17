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
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/**
 *
 * @author jbanes
 */
public class TestHttpServletResponseTest
{
    
    private static void writeJson(HttpServletResponse response) throws IOException 
    {
        response.getWriter().write("{\"message\":\"Hello 🌎\"}");
    }
    
    @Test
    public void testResponse() throws Exception
    {
        var response = new TestHttpServletResponse();
        var cookie = new Cookie("session", "abc123");
        
        response.setStatus(HttpServletResponse.SC_CREATED);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");
        response.setHeader("X-Request-Id", "req-123");
        response.addHeader("X-Tag", "first");
        response.addHeader("x-tag", "second");

        cookie.setHttpOnly(true);
        cookie.setSecure(true);
        response.addCookie(cookie);

        // Code under test uses the normal Servlet API:
        writeJson(response);

        assert response.getStatus() == 201;
        assert response.getCharacterEncoding().equals("UTF-8");
        assert response.getContentType().contains("charset=UTF-8");
        assert response.getHeader("x-request-id").equals("req-123");
        assert response.getHeaders("X-TAG").size() == 2;
        assert response.getHeaders("Set-Cookie").size() == 1;
        assert response.getCookies().get(0).isHttpOnly();
        assert response.getBodyAsString().equals("{\"message\":\"Hello 🌎\"}");
        assert !response.isCommitted(); // inspection does NOT flush/commit

        response.getWriter().flush();
        assert response.isCommitted();

        var binary = new TestHttpServletResponse();
        binary.getOutputStream().write(new byte[] { 1, 2, 3 });
        assert Arrays.equals(binary.getBodyBytes(), new byte[] { 1, 2, 3 });
        binary.resetBuffer();
        assert binary.getBodyBytes().length == 0;
        binary.getOutputStream().write(4);
        assert Arrays.equals(binary.getBodyBytes(), new byte[] { 4 });

        var redirect = new TestHttpServletResponse();
        redirect.setBody("discard me");
        redirect.sendRedirect("/login");
        assert redirect.getStatus() == 302;
        assert redirect.getRedirectLocation().equals("/login");
        assert redirect.getBodyBytes().length == 0;
        assert redirect.isCommitted();

        var error = new TestHttpServletResponse();
        error.getWriter().print("discard me");
        error.sendError(404, "Not found");
        assert error.getBodyAsString().isEmpty();
        assert error.getErrorMessage().equals("Not found");

        System.out.println("All response test-double checks passed");
    }
}
