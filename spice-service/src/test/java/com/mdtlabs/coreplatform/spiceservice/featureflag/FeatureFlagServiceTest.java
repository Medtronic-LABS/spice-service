package com.mdtlabs.coreplatform.spiceservice.featureflag;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;

class FeatureFlagServiceTest {

    private static final String FLAG = FeatureFlag.FOLLOW_UP_LIST_V2.name();

    @Test
    void flagIsAbsentWhenNotEnabled() {
        assertEquals(List.of(), service(List.of()).getEnabledFeatures(new UserContextDTO()));
    }

    @Test
    void enabledFlagGoesToEveryUser() {
        FeatureFlagService service = service(List.of(FLAG));

        assertEquals(List.of(FLAG), service.getEnabledFeatures(new UserContextDTO()));
        assertEquals(List.of(FLAG), service.getEnabledFeatures(null));
    }

    @Test
    void appFeaturesListWithSupportUploadFlagSendsBothFlags() {
        FeatureFlagService service = service(
                List.of(FeatureFlag.FOLLOW_UP_LIST_V2.name(), FeatureFlag.SEND_APP_DATA_TO_SUPPORT.name()));

        assertEquals(List.of("FOLLOW_UP_LIST_V2", "SEND_APP_DATA_TO_SUPPORT"),
                service.getEnabledFeatures(new UserContextDTO()));
    }

    @Test
    void namesAreTrimmedUpperCasedAndDeduplicated() {
        FeatureFlagService service = service(List.of(" follow_up_list_v2 ", FLAG, "", "other_flag"));

        assertEquals(List.of(FLAG, "OTHER_FLAG"), service.getEnabledFeatures(new UserContextDTO()));
    }

    private static FeatureFlagService service(List<String> enabled) {
        FeatureFlagProperties properties = new FeatureFlagProperties();
        properties.setEnabled(new ArrayList<>(enabled));
        return new FeatureFlagService(properties);
    }
}
