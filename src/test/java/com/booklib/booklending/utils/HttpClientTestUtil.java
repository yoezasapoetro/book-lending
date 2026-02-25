package com.booklib.booklending.utils;

import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Utility class for API key authentication in tests.
 * Provides helper methods to include API key headers in MockMvc requests.
 */
public class HttpClientTestUtil {
    
    private static final String API_KEY_HEADER = "X-API-Key";
    private static final String DUMMY_API_KEY = "dummy-test-key";
    private static final String MEMBER_API_KEY = "dummy-test-key-1";
    
    /**
     * Creates a GET request with API key header.
     */
    public static MockHttpServletRequestBuilder getWithApiKey(String url, Object... uriVars) {
        return get(url, uriVars)
                .header(API_KEY_HEADER, DUMMY_API_KEY)
                .contentType(MediaType.APPLICATION_JSON);
    }
    
    /**
     * Creates a GET request with MEMBER role API key header.
     */
    public static MockHttpServletRequestBuilder getWithMemberApiKey(String url, Object... uriVars) {
        return get(url, uriVars)
                .header(API_KEY_HEADER, MEMBER_API_KEY)
                .contentType(MediaType.APPLICATION_JSON);
    }
    
    /**
     * Creates a POST request with API key header.
     */
    public static MockHttpServletRequestBuilder postWithApiKey(String url, Object content, Object... uriVars) {
        return post(url, uriVars)
                .header(API_KEY_HEADER, DUMMY_API_KEY)
                .contentType(MediaType.APPLICATION_JSON)
                .content(content != null ? content.toString() : "");
    }
    
    /**
     * Creates a PUT request with API key header.
     */
    public static MockHttpServletRequestBuilder putWithApiKey(String url, Object content, Object... uriVars) {
        return put(url, uriVars)
                .header(API_KEY_HEADER, DUMMY_API_KEY)
                .contentType(MediaType.APPLICATION_JSON)
                .content(content != null ? content.toString() : "");
    }
    
    /**
     * Creates a DELETE request with API key header.
     */
    public static MockHttpServletRequestBuilder deleteWithApiKey(String url, Object... uriVars) {
        return delete(url, uriVars)
                .header(API_KEY_HEADER, DUMMY_API_KEY)
                .contentType(MediaType.APPLICATION_JSON);
    }
    
    /**
     * Creates a PATCH request with API key header.
     */
    public static MockHttpServletRequestBuilder patchWithApiKey(String url, Object content, Object... uriVars) {
        return patch(url, uriVars)
                .header(API_KEY_HEADER, DUMMY_API_KEY)
                .contentType(MediaType.APPLICATION_JSON)
                .content(content != null ? content.toString() : "");
    }
    
    /**
     * Gets the dummy API key for direct header usage.
     */
    public static String getDummyApiKey() {
        return DUMMY_API_KEY;
    }
    
    /**
     * Gets the API key header name.
     */
    public static String getApiKeyHeader() {
        return API_KEY_HEADER;
    }
}
