package com.mdtlabs.coreplatform.spiceservice.inappanalytics.storage;

import java.time.LocalDate;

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

    @Test
    void objectPathWithDateAddsZeroPaddedDateFolders() {
        Assertions.assertEquals("in-app-analytics/2026/09/30/events.json",
                AnalyticsFileNames.objectPath("in-app-analytics/", LocalDate.of(2026, 9, 30), "events.json"));
        Assertions.assertEquals("in-app-analytics/2026/10/01/events.json",
                AnalyticsFileNames.objectPath("in-app-analytics", LocalDate.of(2026, 10, 1), "events.json"));
        Assertions.assertEquals("in-app-analytics/2027/01/05/events.json",
                AnalyticsFileNames.objectPath("in-app-analytics/", LocalDate.of(2027, 1, 5), "events.json"));
    }

    @Test
    void objectPathWithDateAndBlankFolderHasNoPrefix() {
        Assertions.assertEquals("2026/02/09/events.json",
                AnalyticsFileNames.objectPath("", LocalDate.of(2026, 2, 9), "events.json"));
        Assertions.assertEquals("2026/02/09/events.json",
                AnalyticsFileNames.objectPath(null, LocalDate.of(2026, 2, 9), "events.json"));
    }

    @Test
    void stripGzipSuffix() {
        Assertions.assertEquals("events.json", AnalyticsFileNames.stripGzipSuffix("events.json.gz"));
        Assertions.assertEquals("events.json", AnalyticsFileNames.stripGzipSuffix("events.json.GZ"));
        Assertions.assertEquals("events.json", AnalyticsFileNames.stripGzipSuffix("events.json"));
        Assertions.assertEquals("abc_analytics.json", AnalyticsFileNames.stripGzipSuffix("abc_analytics.json.gz"));
        Assertions.assertEquals("events.json", AnalyticsFileNames.stripGzipSuffix("events.gz"));
        Assertions.assertEquals("events.txt", AnalyticsFileNames.stripGzipSuffix("events.txt.gz"));
        Assertions.assertTrue(AnalyticsFileNames.stripGzipSuffix(".gz").startsWith("analytics-"));
    }
}
