package com.mdtlabs.coreplatform.adminservice.integration;

import org.springframework.test.context.TestPropertySource;

/** S1: open-in-view off with the production {@code hibernate.enable_lazy_load_no_trans=true} kept. */
@TestPropertySource(properties = "spring.jpa.properties.hibernate.enable_lazy_load_no_trans=true")
class OpenInViewLazyLoadNoTransOnIT extends OpenInViewApiCases {
}
