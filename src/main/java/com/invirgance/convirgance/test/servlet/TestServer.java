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

import com.invirgance.convirgance.test.servlet.TestHttpServletRequest;
import com.invirgance.convirgance.test.servlet.TestHttpServletResponse;
import com.invirgance.convirgance.test.servlet.TestServletContext;
import java.io.File;

/**
 *
 * @author jbanes
 */
public class TestServer
{
    private File root;

    public TestServer()
    {
        root = new File("src/main/webapp");
        
        if(!root.exists()) root = new File("src/test/webapp");
    }
    
    public TestServer(File root)
    {
        this.root = root;
    }
    
    public PreparedRequest getPreparedResponse(String path)
    {
        var context = new TestServletContext();
        var request = new TestHttpServletRequest();
        var response = new TestHttpServletResponse();
        
        context.setRealPathRoot(root);
        request.setServletContext(context);
        
        return new PreparedRequest(request, response);
    }
    
    public class PreparedRequest
    {
        public final TestHttpServletRequest request;
        public final TestHttpServletResponse response;

        private PreparedRequest(TestHttpServletRequest request, TestHttpServletResponse response)
        {
            this.request = request;
            this.response = response;
        }
    }
}
