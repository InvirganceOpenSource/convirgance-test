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
import jakarta.servlet.FilterConfig;
import jakarta.servlet.Servlet;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.SessionTrackingMode;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 *
 * @author jbanes
 */
public class TestServletContextTest
{

    private static class SampleServlet implements Servlet
    {
        @Override
        public void init(ServletConfig config)
        {
        }

        @Override
        public ServletConfig getServletConfig()
        {
            return null;
        }

        @Override
        public void service(ServletRequest request, ServletResponse response)
        {
        }

        @Override
        public String getServletInfo()
        {
            return "sample";
        }

        @Override
        public void destroy()
        {
        }
    }

    private static class SampleFilter implements Filter
    {
        @Override
        public void init(FilterConfig filterConfig)
        {
        }

        @Override
        public void doFilter(ServletRequest request, ServletResponse response, jakarta.servlet.FilterChain chain) throws IOException
        {
        }

        @Override
        public void destroy()
        {
        }
    }

    private static class SampleListener implements ServletContextListener
    {
        @Override
        public void contextInitialized(ServletContextEvent sce)
        {
        }

        @Override
        public void contextDestroyed(ServletContextEvent sce)
        {
        }
    }

    @Test
    public void testAttributesAndInitParameters()
    {
        var context = new TestServletContext("/app");

        assert context.getContextPath().equals("/app");
        assert context.getAttribute("missing") == null;

        context.setAttribute("counter", 1);
        context.setAttribute("flag", "yes");
        context.setAttribute("counter", null); // null values remove the attribute

        assert context.getAttribute("counter") == null;
        assert context.getAttribute("flag").equals("yes");
        assert Collections.list(context.getAttributeNames()).equals(Arrays.asList("flag"));

        context.removeAttribute("flag");
        assert !context.getAttributeNames().hasMoreElements();

        assert context.setInitParameter("db.url", "jdbc:h2:mem:test");
        assert !context.setInitParameter("db.url", "jdbc:h2:mem:other"); // already set
        assert context.getInitParameter("db.url").equals("jdbc:h2:mem:test");
        assert Collections.list(context.getInitParameterNames()).equals(Arrays.asList("db.url"));

        System.out.println("All context attribute/init-parameter checks passed");
    }

    @Test
    public void testVersionsAndSettings()
    {
        var context = new TestServletContext();

        assert context.getMajorVersion() == 6;
        assert context.getMinorVersion() == 0;
        assert context.getEffectiveMajorVersion() == 6;
        assert context.getEffectiveMinorVersion() == 0;

        context.setEffectiveMajorVersion(5);
        assert context.getEffectiveMajorVersion() == 5;
        assert context.getMajorVersion() == 6;

        context.setServletContextName("demo");
        assert context.getServletContextName().equals("demo");
        assert context.getServerInfo().contains("Convirgance");
        assert context.getVirtualServerName().equals("localhost");

        context.setSessionTimeout(5);
        assert context.getSessionTimeout() == 5;

        assert context.getRequestCharacterEncoding().equals("UTF-8");
        context.setRequestCharacterEncoding("ISO-8859-1");
        assert context.getRequestCharacterEncoding().equals("ISO-8859-1");
        context.setResponseCharacterEncoding("UTF-16");
        assert context.getResponseCharacterEncoding().equals("UTF-16");

        assert context.getDefaultSessionTrackingModes().equals(EnumSet.of(SessionTrackingMode.COOKIE));
        context.setSessionTrackingModes(EnumSet.of(SessionTrackingMode.COOKIE, SessionTrackingMode.URL));
        assert context.getEffectiveSessionTrackingModes().equals(EnumSet.of(SessionTrackingMode.COOKIE, SessionTrackingMode.URL));

        assertThrows(IllegalArgumentException.class, () -> context.setSessionTrackingModes(Collections.emptySet()));

        context.declareRoles("admin", "user", null);
        assert context.getDeclaredRoles().equals(Set.of("admin", "user"));

        assert context.getContext("/anything") == null;
        assert context.getJspConfigDescriptor() == null;
        assert context.getClassLoader() != null;

        System.out.println("All context version/setting checks passed");
    }

    @Test
    public void testRegistrationsAndListeners() throws Exception
    {
        var context = new TestServletContext();

        var servletReg = (TestServletRegistration) context.addServlet("services", SampleServlet.class);
        assert servletReg.getName().equals("services");
        assert servletReg.getClassName().equals(SampleServlet.class.getName());
        assert servletReg.getServletClass() == SampleServlet.class;
        assert servletReg.addMapping("/services/*", "/api/*").size() == 2;
        assert servletReg.addMapping("/services/*").isEmpty(); // already mapped
        assert servletReg.getMappings().equals(Set.of("/services/*", "/api/*"));

        servletReg.setLoadOnStartup(1);
        assert servletReg.getLoadOnStartup() == 1;
        assertThrows(IllegalArgumentException.class, () -> servletReg.setLoadOnStartup(-2));
        servletReg.setAsyncSupported(true);
        assert servletReg.isAsyncSupported();
        servletReg.setRunAsRole("guest");
        assert servletReg.getRunAsRole().equals("guest");
        assert servletReg.setInitParameter("methods", "GET");
        assert !servletReg.setInitParameter("methods", "POST"); // already set
        assert servletReg.getInitParameter("methods").equals("GET");
        assert servletReg.getInitParameters().equals(Map.of("methods", "GET"));

        assert context.getServletRegistration("services") == servletReg;
        assert context.getServletRegistrations().containsKey("services");
        assert context.getServletRegistration("missing") == null;

        var instanceReg = (TestServletRegistration) context.addServlet("instance", new SampleServlet());
        assert instanceReg.getServlet() instanceof SampleServlet;

        var jspReg = context.addJspFile("home", "/index.jsp");
        assert jspReg.getClassName().equals("/index.jsp");

        assert context.createServlet(SampleServlet.class) instanceof SampleServlet;

        var filterReg = (TestFilterRegistration) context.addFilter("auth", SampleFilter.class);
        assert filterReg.getClassName().equals(SampleFilter.class.getName());
        filterReg.addMappingForUrlPatterns(EnumSet.of(DispatcherType.REQUEST), true, "/secure/*");
        assert filterReg.getUrlPatternMappings().equals(List.of("/secure/*"));
        assert filterReg.getRecordedUrlPatternMappings().get(0).dispatchers().equals(EnumSet.of(DispatcherType.REQUEST));
        assertThrows(IllegalArgumentException.class, () -> filterReg.addMappingForUrlPatterns(null, true, "/x/*"));
        assertThrows(IllegalArgumentException.class, () -> filterReg.addMappingForServletNames(EnumSet.of(DispatcherType.REQUEST), true, "services"));

        var servletNameReg = (TestFilterRegistration) context.addFilter("names", "com.example.Filter");
        servletNameReg.addMappingForServletNames(EnumSet.allOf(DispatcherType.class), false, "services");
        assert servletNameReg.getServletNameMappings().equals(List.of("services"));
        assert servletNameReg.getFilterClass() == null;

        assert context.getFilterRegistration("auth") == filterReg;
        assert context.getFilterRegistrations().containsKey("names");
        assert context.createFilter(SampleFilter.class) instanceof SampleFilter;

        var listener = new SampleListener();
        context.addListener(listener);
        context.addListener(SampleListener.class);
        context.addListener("com.example.Listener");
        assert context.getListeners().equals(List.of(listener));
        assert context.getListenerClasses().equals(List.of(SampleListener.class));
        assert context.getListenerClassNames().equals(List.of("com.example.Listener"));
        assert context.createListener(SampleListener.class) instanceof SampleListener;

        System.out.println("All context registration/listener checks passed");
    }

    @Test
    public void testResourcesAndMimeTypes(@TempDir Path temp) throws Exception
    {
        Files.createDirectories(temp.resolve("css"));
        Files.writeString(temp.resolve("index.html"), "<html></html>");
        Files.writeString(temp.resolve("css/main.css"), "body { }");

        var context = new TestServletContext();
        context.setRealPathRoot(temp.toFile());

        var paths = context.getResourcePaths("/");
        assert paths.contains("/index.html");
        assert paths.contains("/css/");
        assert paths.contains("/css/main.css");

        var cssPaths = context.getResourcePaths("/css");
        assert cssPaths.contains("/css/main.css");
        assert !cssPaths.contains("/index.html");

        assert context.getResourcePaths("/missing") == null;
        assert context.getResourcePaths("/../../outside") == null;

        assert context.getMimeType("index.HTML").equals("text/html");
        assert context.getMimeType("main.css").equals("text/css");
        assert context.getMimeType("data.unknown") == null;
        assert context.getMimeType("noextension") == null;

        var real = context.getRealPath("/index.html");
        assert real != null && real.endsWith("index.html");

        try(var stream = context.getResourceAsStream("/index.html"))
        {
            assert stream != null;
            assert new String(stream.readAllBytes()).equals("<html></html>");
        }

        assert context.getResourceAsStream("/missing.txt") == null;

        System.out.println("All context resource/MIME checks passed");
    }

    @Test
    public void testSessionCookieConfig()
    {
        var context = new TestServletContext();

        var cookie = context.getSessionCookieConfig();
        assert cookie.getName().equals("JSESSIONID");
        assert cookie.getPath().equals("/");
        assert cookie.getDomain() == null;
        assert !cookie.isHttpOnly();
        assert !cookie.isSecure();
        assert cookie.getMaxAge() == -1;

        cookie.setName("SESSION");
        cookie.setHttpOnly(true);
        cookie.setSecure(true);
        cookie.setMaxAge(3600);
        cookie.setAttribute("SameSite", "Strict");

        // the same instance is handed out every time
        assert context.getSessionCookieConfig().getName().equals("SESSION");
        assert context.getSessionCookieConfig().isHttpOnly();
        assert context.getSessionCookieConfig().isSecure();
        assert context.getSessionCookieConfig().getMaxAge() == 3600;
        assert context.getSessionCookieConfig().getAttribute("SameSite").equals("Strict");

        System.out.println("All context session-cookie checks passed");
    }
}