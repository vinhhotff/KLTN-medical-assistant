package com.mediassist.common;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ClientRequestInfoTest {

    @Test
    @DisplayName("clientIp prioritizes CF-Connecting-IP over X-Forwarded-For, X-Real-IP, and remoteAddr")
    void clientIp_PrioritizesCloudflareHeader() {
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.addHeader("CF-Connecting-IP", "42.114.21.69");
        req.addHeader("X-Forwarded-For", "1.2.3.4, 172.18.0.1");
        req.addHeader("X-Real-IP", "172.18.0.1");
        req.setRemoteAddr("127.0.0.1");

        assertEquals("42.114.21.69", ClientRequestInfo.clientIp(req));
    }

    @Test
    @DisplayName("clientIp falls back cleanly when CF-Connecting-IP is absent")
    void clientIp_FallbackChain() {
        MockHttpServletRequest req1 = new MockHttpServletRequest();
        req1.addHeader("X-Forwarded-For", "14.191.111.84, 172.18.0.1");
        req1.setRemoteAddr("127.0.0.1");
        assertEquals("14.191.111.84", ClientRequestInfo.clientIp(req1));

        MockHttpServletRequest req2 = new MockHttpServletRequest();
        req2.addHeader("X-Real-IP", "192.168.1.50");
        req2.setRemoteAddr("127.0.0.1");
        assertEquals("192.168.1.50", ClientRequestInfo.clientIp(req2));

        MockHttpServletRequest req3 = new MockHttpServletRequest();
        req3.setRemoteAddr("127.0.0.1");
        assertEquals("127.0.0.1", ClientRequestInfo.clientIp(req3));

        assertNull(ClientRequestInfo.clientIp(null));
    }
}
