package kz.shapshan.configuration;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.*;

import java.util.concurrent.atomic.AtomicInteger;

class GuestSecurityFilterTest {
    @Test
    void limitsDirectIpAndDoesNotTrustForwardedHeaders() throws Exception {
        var filter = new GuestSecurityFilter(2);
        var called = new AtomicInteger();
        for (int i = 0; i < 3; i++) {
            var request = new MockHttpServletRequest("GET", "/api/v1/search");
            request.setRemoteAddr("127.0.0.1");
            request.addHeader("X-Forwarded-For", "203.0.113." + i);
            var response = new MockHttpServletResponse();
            filter.doFilter(request, response, (req, res) -> called.incrementAndGet());
            if (i == 2) {
                assertThat(response.getStatus()).isEqualTo(429);
                assertThat(response.getHeader("Retry-After")).isEqualTo("60");
            }
        }
        assertThat(called).hasValue(2);
    }

    @Test
    void rejectsOversizedJsonAndNonJsonMutations() throws Exception {
        var filter = new GuestSecurityFilter(60);
        for (String type : new String[] {"application/json", "text/plain"}) {
            var request = new MockHttpServletRequest("POST", "/api/v1/catalog/books/resolve");
            request.addHeader("X-ShapShan-Guest", "1");
            request.setContentType(type);
            request.setContent(new byte[5000]);
            var response = new MockHttpServletResponse();
            filter.doFilter(
                    request,
                    response,
                    (req, res) -> {
                        throw new AssertionError("Unsafe request reached API");
                    });
            assertThat(response.getStatus()).isEqualTo(type.equals("application/json") ? 413 : 403);
        }
    }

    @Test
    void independentDirectClientsHaveSeparateQuotasAndReceiveHeaders() throws Exception {
        var filter = new GuestSecurityFilter(1);
        for (String ip : new String[] {"127.0.0.1", "127.0.0.2"}) {
            var request = new MockHttpServletRequest("GET", "/api/v1/health");
            request.setRemoteAddr(ip);
            var response = new MockHttpServletResponse();
            filter.doFilter(request, response, (req, res) -> {});
            assertThat(response.getStatus()).isEqualTo(200);
            assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
            assertThat(response.getHeader("Content-Security-Policy"))
                    .contains("frame-ancestors 'none'");
        }
    }
}
