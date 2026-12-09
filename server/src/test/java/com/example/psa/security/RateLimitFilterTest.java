package com.example.psa.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimitFilterTest {

    private static MockHttpServletRequest request(String path) {
        MockHttpServletRequest req = new MockHttpServletRequest("POST", path);
        req.setServletPath(path);
        req.setRemoteAddr("203.0.113.1");   // the proxy
        return req;
    }

    @Test
    void noHeaderConfigured_usesTheConnectionAddress() {
        var filter = new RateLimitFilter("", "");
        var req = request("/api/x");
        req.addHeader("X-Client-IP", "198.51.100.7");
        assertThat(filter.clientIp(req)).isEqualTo("203.0.113.1");
    }

    @Test
    void headerConfigured_withoutSecret_usesTheHeader() {
        var filter = new RateLimitFilter("X-Client-IP", "");
        var req = request("/api/x");
        req.addHeader("X-Client-IP", "198.51.100.7");
        assertThat(filter.clientIp(req)).isEqualTo("198.51.100.7");
    }

    @Test
    void headerConfigured_withSecret_trustsTheHeaderOnlyWithTheRightSecret() {
        var filter = new RateLimitFilter("X-Client-IP", "s3cret");

        var good = request("/api/x");
        good.addHeader("X-Client-IP", "198.51.100.7");
        good.addHeader(RateLimitFilter.PROXY_SECRET_HEADER, "s3cret");
        assertThat(filter.clientIp(good)).isEqualTo("198.51.100.7");

        var wrong = request("/api/x");
        wrong.addHeader("X-Client-IP", "198.51.100.7");
        wrong.addHeader(RateLimitFilter.PROXY_SECRET_HEADER, "guess");
        assertThat(filter.clientIp(wrong)).isEqualTo("203.0.113.1");

        var missing = request("/api/x");
        missing.addHeader("X-Client-IP", "198.51.100.7");
        assertThat(filter.clientIp(missing)).isEqualTo("203.0.113.1");
    }

    @Test
    void forwardedForList_usesTheLastEntry() {
        var filter = new RateLimitFilter("X-Forwarded-For", "");
        var req = request("/api/x");
        req.addHeader("X-Forwarded-For", "1.1.1.1, 198.51.100.7");
        assertThat(filter.clientIp(req)).isEqualTo("198.51.100.7");
    }

    @Test
    void sixthLoginInAMinute_fromOneClient_is429_butAnotherClientIsFine() throws Exception {
        var filter = new RateLimitFilter("X-Client-IP", "");

        for (int i = 0; i < 5; i++) {
            assertThat(run(filter, "198.51.100.7")).isEqualTo(200);
        }
        assertThat(run(filter, "198.51.100.7")).isEqualTo(429);
        assertThat(run(filter, "198.51.100.8")).isEqualTo(200);
    }

    private static int run(RateLimitFilter filter, String clientIp) throws Exception {
        var req = request("/api/auth/login");
        req.addHeader("X-Client-IP", clientIp);
        var res = new MockHttpServletResponse();
        filter.doFilter(req, res, new MockFilterChain());
        return res.getStatus();
    }
}
