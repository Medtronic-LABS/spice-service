package com.mdtlabs.coreplatform.adminservice.integration;

import org.springframework.test.context.TestPropertySource;

/** S2: open-in-view off and {@code hibernate.enable_lazy_load_no_trans} off, any lazy read outside a session fails. */
@TestPropertySource(properties = "spring.jpa.properties.hibernate.enable_lazy_load_no_trans=false")
class OpenInViewLazyLoadNoTransOffIT extends OpenInViewApiCases {
}
