package com.mdtlabs.coreplatform.cqlservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

import com.mdtlabs.coreplatform.commonservice.common.Constants;

@EnableFeignClients
@SpringBootApplication
@ComponentScan(value =  Constants.PACKAGE_CORE_PLATFORM)
@EnableJpaRepositories(value = Constants.PACKAGE_CORE_PLATFORM)
public class CqlServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CqlServiceApplication.class, args);
    }

}
