package com.mdtlabs.coreplatform.spiceservice.inappanalytics.storage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class AnalyticsFileNamesTest {

    @Test
    void sanitizeKeepsSimpleBasename() {
        Assertions.assertEquals("events.json", AnalyticsFileNames.sanitize("events.json"));
    }

    @Test
    void sanitizeStripsPathTraversal() {
        Assertions.assertEquals("evil.txt", AnalyticsFileNames.sanitize("../evil.txt"));
        Assertions.assertEquals("passwd", AnalyticsFileNames.sanitize("../../etc/passwd"));
        Assertions.assertEquals("foo.json", AnalyticsFileNames.sanitize("/tmp/foo.json"));
        Assertions.assertEquals("bar.json", AnalyticsFileNames.sanitize("nested/dir/bar.json"));
    }

    @Test
    void sanitizeReplacesUnsafeCharacters() {
        Assertions.assertEquals("file_name.json", AnalyticsFileNames.sanitize("file name.json"));
    }

    @Test
    void sanitizeFallsBackForBlankOrDotNames() {
        Assertions.assertTrue(AnalyticsFileNames.sanitize(null).matches("analytics-[0-9a-fA-F-]+\\.json"));
        Assertions.assertTrue(AnalyticsFileNames.sanitize("").matches("analytics-[0-9a-fA-F-]+\\.json"));
        Assertions.assertTrue(AnalyticsFileNames.sanitize("..").matches("analytics-[0-9a-fA-F-]+\\.json"));
        Assertions.assertTrue(AnalyticsFileNames.sanitize(".").matches("analytics-[0-9a-fA-F-]+\\.json"));
    }

    @Test
    void objectPathJoinsFolderAndName() {
        Assertions.assertEquals("in-app-analytics/events.json",
                AnalyticsFileNames.objectPath("in-app-analytics/", "events.json"));
        Assertions.assertEquals("in-app-analytics/events.json",
                AnalyticsFileNames.objectPath("in-app-analytics", "events.json"));
        Assertions.assertEquals("events.json", AnalyticsFileNames.objectPath("", "events.json"));
        Assertions.assertEquals("events.json", AnalyticsFileNames.objectPath(null, "events.json"));
    }
}
