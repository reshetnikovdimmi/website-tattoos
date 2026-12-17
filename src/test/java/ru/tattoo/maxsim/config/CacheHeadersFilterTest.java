package ru.tattoo.maxsim.config;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class CacheHeadersFilterTest {

    private final CacheHeadersFilter filter = new CacheHeadersFilter();

    @Test
    void dynamicPagesAreNotCached() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/lk");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(response.getHeader("Pragma")).isEqualTo("no-cache");
        verify(chain).doFilter(request, response);
    }

    @Test
    void staticAssetsKeepResourceHandlerCaching() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/static/css/main.css");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(response.getHeader("Cache-Control")).isNull();
        verify(chain).doFilter(request, response);
    }

    @Test
    void uploadedImagesAreLeftToResourceHandler() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/images/tattoo.jpg");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(response.getHeader("Cache-Control")).isNull();
        verify(chain).doFilter(request, response);
    }
}
