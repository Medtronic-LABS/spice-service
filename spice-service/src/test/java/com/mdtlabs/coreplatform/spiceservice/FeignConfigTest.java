package com.mdtlabs.coreplatform.spiceservice;

import feign.Request;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.TestConstants;

/**
 * <p>
 * FeignConfigTest class used to test all possible positive
 * and negative cases for all methods and conditions used in FeignConfig class.
 * </p>
 *
 * @author Tamilarasi Shanmugasundaram created on July 2, 2024
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FeignConfigTest {

    @InjectMocks
    FeignConfig feignConfig;

    @AfterEach
    void clearRequestContext() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void requestOptions() {
        ReflectionTestUtils.setField(feignConfig, TestConstants.READ_TIME_OUT, TestConstants.INT_ONE);
        ReflectionTestUtils.setField(feignConfig, TestConstants.CONNECTION_TIME_OUT, TestConstants.INT_ONE);
        Request.Options options = feignConfig.requestOptions();
        assertEquals(TestConstants.INT_ONE, options.connectTimeoutMillis());
        assertEquals(TestConstants.INT_ONE, options.readTimeoutMillis());
    }

    @Test
    void spiceUserIdHeaderForwardingInterceptor_headerPresent_forwardsItOntoTheOutboundRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(Constants.HEADER_SPICE_USER_ID, "394");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        RequestInterceptor interceptor = feignConfig.spiceUserIdHeaderForwardingInterceptor();
        RequestTemplate requestTemplate = new RequestTemplate();

        interceptor.apply(requestTemplate);

        assertTrue(requestTemplate.headers().containsKey(Constants.HEADER_SPICE_USER_ID));
        assertEquals("394", requestTemplate.headers().get(Constants.HEADER_SPICE_USER_ID).iterator().next());
    }

    @Test
    void spiceUserIdHeaderForwardingInterceptor_headerAbsent_doesNotAddIt() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        RequestInterceptor interceptor = feignConfig.spiceUserIdHeaderForwardingInterceptor();
        RequestTemplate requestTemplate = new RequestTemplate();

        interceptor.apply(requestTemplate);

        assertTrue(requestTemplate.headers().isEmpty());
    }

    @Test
    void spiceUserIdHeaderForwardingInterceptor_noRequestContext_doesNotThrow() {
        // e.g. the RabbitMQ consumer thread itself calling out with no inbound HTTP request at all.
        RequestInterceptor interceptor = feignConfig.spiceUserIdHeaderForwardingInterceptor();
        RequestTemplate requestTemplate = new RequestTemplate();

        interceptor.apply(requestTemplate);

        assertTrue(requestTemplate.headers().isEmpty());
    }

    @Test
    void upazilaIdHeaderInterceptor_holderSet_attachesHeader() {
        com.mdtlabs.coreplatform.spiceservice.common.UpazilaScopeContextHolder.set(4L);
        try {
            RequestTemplate requestTemplate = new RequestTemplate();

            feignConfig.upazilaIdHeaderInterceptor().apply(requestTemplate);

            assertEquals("4", requestTemplate.headers()
                    .get(com.mdtlabs.coreplatform.spiceservice.common.Constants.HEADER_UPAZILA_ID).iterator().next());
        } finally {
            com.mdtlabs.coreplatform.spiceservice.common.UpazilaScopeContextHolder.clear();
        }
    }

    @Test
    void upazilaIdHeaderInterceptor_noUpazila_addsNothing() {
        RequestTemplate requestTemplate = new RequestTemplate();

        feignConfig.upazilaIdHeaderInterceptor().apply(requestTemplate);

        assertTrue(requestTemplate.headers().isEmpty());
    }
}
