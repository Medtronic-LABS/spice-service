package com.mdtlabs.coreplatform.spiceservice;

import feign.Request;
import feign.RequestInterceptor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.InternalAssertionContextHolder;
import com.mdtlabs.coreplatform.spiceservice.common.UpazilaScopeContextHolder;

/**
 * Configuration class for Feign client settings.
 *
 * @author Praveen Created on 13th May 2024
 */
@Configuration
public class FeignConfig {

    @Value("${app.connectionTimeOut:30000}")
    private Integer connectionTimeOut;

    @Value("${app.readTimeOut:30000}")
    private Integer readTimeOut;

    /**
     * Provides custom configuration for Feign client request options.
     *
     * @return Request.Options object
     */
    @Bean
    public Request.Options requestOptions() {
        return new Request.Options(connectionTimeOut, readTimeOut); // Connect and read timeout in milliseconds
    }

    /**
     * Forwards {@link Constants#HEADER_SPICE_USER_ID} - when present on the current inbound
     * request - onto this service's own outbound Feign calls (notably to fhir-mapper). Set by
     * offline-service's async offline-sync consumer (which authenticates as the shared JOB_USER
     * account and has no security context of its own to forward) to identify the real target user
     * a given async call is acting on behalf of, so fhir-mapper can resolve and use that user's own
     * FHIR read-partition district instead of JOB_USER's. Absent on every other call path - a
     * strict no-op then, and harmless to forward on calls to services that don't recognize it.
     */
    @Bean
    public RequestInterceptor spiceUserIdHeaderForwardingInterceptor() {
        return requestTemplate -> {
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes servletRequestAttributes) {
                String spiceUserId = servletRequestAttributes.getRequest().getHeader(Constants.HEADER_SPICE_USER_ID);
                if (StringUtils.isNotBlank(spiceUserId)) {
                    requestTemplate.header(Constants.HEADER_SPICE_USER_ID, spiceUserId);
                }
            }
        };
    }

    /**
     * Attaches the TeleCounsellor request's Upazila id (from {@link UpazilaScopeContextHolder}) to outbound
     * Feign calls, so fhir-mapper scopes their FHIR reads to the Upazila's district partition instead of
     * {@code _ALL}. Nothing is attached when no Upazila is set, so every other flow is unchanged.
     */
    @Bean
    public RequestInterceptor upazilaIdHeaderInterceptor() {
        return requestTemplate -> {
            Long upazilaId = UpazilaScopeContextHolder.get();
            if (upazilaId != null) {
                requestTemplate.header(com.mdtlabs.coreplatform.spiceservice.common.Constants.HEADER_UPAZILA_ID,
                        String.valueOf(upazilaId));
            }
        };
    }

    /**
     * Attaches {@link Constants#HEADER_INTERNAL_ASSERTION} - when {@link InternalAssertionContextHolder}
     * has been set for the current thread - onto this outbound Feign call, so fhir-mapper can
     * authenticate the request via {@code AuthenticationFilter}'s internal-assertion fast path instead
     * of round-tripping to auth-service for a full token validation on every parallel call.
     */
    @Bean
    public RequestInterceptor internalAssertionHeaderInterceptor() {
        return requestTemplate -> {
            String internalAssertion = InternalAssertionContextHolder.get();
            if (StringUtils.isNotBlank(internalAssertion)) {
                requestTemplate.header(Constants.HEADER_INTERNAL_ASSERTION, internalAssertion);
            }
        };
    }
}