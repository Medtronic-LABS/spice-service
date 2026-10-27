package com.mdtlabs.coreplatform.adminservice;

import feign.Request;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.mdtlabs.coreplatform.adminservice.util.TestConstants;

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

    @Test
    void requestOptions() {
        ReflectionTestUtils.setField(feignConfig, TestConstants.READ_TIME_OUT, TestConstants.INT_ONE);
        ReflectionTestUtils.setField(feignConfig, TestConstants.CONNECTION_TIME_OUT, TestConstants.INT_ONE);
        Request.Options options = feignConfig.requestOptions();
        assertEquals(TestConstants.INT_ONE, options.connectTimeoutMillis());
        assertEquals(TestConstants.INT_ONE, options.readTimeoutMillis());
    }

    /**
     * An unreachable backend must fail inside a few seconds instead of parking a Tomcat thread for the
     * length of a TCP connect give-up (UHIS-2987). The defaults stay overridable per environment.
     */
    @Test
    void feignTimeoutsDefaultToFastFailAndStayOverridableByEnvironment() {
        YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new ClassPathResource("application.yml"));

        assertEquals("${FEIGN_CONNECT_TIMEOUT_MS:5000}", yaml.getObject().getProperty("app.connectionTimeOut"));
        assertEquals("${FEIGN_READ_TIMEOUT_MS:60000}", yaml.getObject().getProperty("app.readTimeOut"));
    }

    /**
     * Calls such as /organization/activate-deactivate fan out from user-service into bulk FHIR writes, so this
     * caller has to outlast that leg and keeps a longer read timeout. Spring Cloud OpenFeign applies this
     * property after {@link FeignConfig#requestOptions()}, and the connect timeout it leaves unset still comes
     * from that bean - so the fast-fail connect behaviour is not lost for this client.
     */
    @Test
    void userServiceClientOverridesOnlyTheReadTimeout() {
        YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new ClassPathResource("application.yml"));

        assertEquals("${USER_SERVICE_READ_TIMEOUT_MS:120000}",
                yaml.getObject().getProperty("spring.cloud.openfeign.client.config.user-service.read-timeout"));
        assertNull(yaml.getObject().getProperty("spring.cloud.openfeign.client.config.user-service.connect-timeout"));
    }
}
