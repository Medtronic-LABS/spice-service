package com.mdtlabs.coreplatform.spiceservice.apiinterface;

import java.io.IOException;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Arrays;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.cloud.openfeign.FeignClientProperties;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.mdtlabs.coreplatform.spiceservice.common.dto.TeleSupportDashboardRequestDTO;

/**
 * The client must match cfr-service {@code TeleSupportDashboardController}: path, the headers the authentication
 * filter reads, and a body with no user id. Its own short timeouts in application.yml must be keyed by the client's
 * name, or Feign would fall back to the global 300 s and a slow report DB would hold the dashboard.
 */
class CfrServiceApiInterfaceTest {

    @Test
    void pointsAtTheConfiguredCfrServiceUrl() {
        FeignClient client = CfrServiceApiInterface.class.getAnnotation(FeignClient.class);

        Assertions.assertEquals("${app.cfr-service}", client.url());
    }

    @Test
    void postsTheTeleSupportDashboardCountWithTheCallersHeaders() throws Exception {
        Method method = CfrServiceApiInterface.class.getMethod("getTeleSupportDashboardCount", String.class,
                String.class, Long.class, TeleSupportDashboardRequestDTO.class);

        Assertions.assertArrayEquals(new String[] {"/tele-support/dashboard-count"},
                method.getAnnotation(PostMapping.class).value());
        Parameter[] parameters = method.getParameters();
        Assertions.assertEquals(java.util.List.of("Authorization", "client", "TenantId"),
                Arrays.stream(parameters).limit(3).map(p -> p.getAnnotation(RequestHeader.class).value()).toList());
        Assertions.assertNotNull(parameters[3].getAnnotation(RequestBody.class));
    }

    @Test
    void hasItsOwnShortTimeoutsInsteadOfTheGlobalOnes() throws IOException {
        StandardEnvironment environment = new StandardEnvironment();
        new YamlPropertySourceLoader().load("application.yml", new ClassPathResource("application.yml"))
                .forEach(environment.getPropertySources()::addLast);
        FeignClientProperties properties = Binder.get(environment)
                .bind("spring.cloud.openfeign.client", FeignClientProperties.class).get();

        FeignClientProperties.FeignClientConfiguration config =
                properties.getConfig().get(CfrServiceApiInterface.class.getAnnotation(FeignClient.class).name());

        Assertions.assertNotNull(config, "no spring.cloud.openfeign.client.config entry for the cfr-service client");
        Assertions.assertEquals(2000, config.getConnectTimeout());
        Assertions.assertEquals(5000, config.getReadTimeout());
        Assertions.assertTrue(properties.isDefaultToProperties(), "properties must override the global Request.Options");
    }
}
