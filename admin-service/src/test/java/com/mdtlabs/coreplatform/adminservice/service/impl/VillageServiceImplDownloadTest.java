package com.mdtlabs.coreplatform.adminservice.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.mdtlabs.coreplatform.adminservice.service.geoscope.GeoScopeService;
import com.mdtlabs.coreplatform.adminservice.AdminConstants;
import com.mdtlabs.coreplatform.adminservice.repository.CountryRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.adminservice.util.XlsxSheetStreamReader;
import com.mdtlabs.coreplatform.adminservice.util.XlsxSheetStreamReader.Limits;

/**
 * Tests of {@link VillageServiceImpl#downloadRegionFile(Long, List)}: the export is a valid workbook with the same
 * layout as before, is written through a streaming workbook with inline strings, contains every record of a large
 * hierarchy and leaves no temp files behind, on success or failure.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class VillageServiceImplDownloadTest {

    private static final Long COUNTRY_ID = 1L;
    private static final List<String> COMMUNITY = List.of("COMMUNITY");
    private static final List<String> NON_COMMUNITY = List.of("NON_COMMUNITY");
    private static final int LARGE_ROW_COUNT = 72_000;
    private static final String TEMP_FILE_PREFIX = "poi-sxssf";
    private static final String SHARED_STRINGS_PART = "xl/sharedStrings.xml";
    private static final String SHEET_PART = "xl/worksheets/sheet1.xml";

    @InjectMocks
    private VillageServiceImpl villageService;

    @Mock
    private GeoScopeService geoScopeService;

    @Mock
    private VillageRepository villageRepository;

    @Mock
    private CountryRepository countryRepository;

    private static Map<String, Object> region(int i) {
        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Bangladesh");
        map.put(AdminConstants.KEY_COUNTRY_CODE, "BD");
        map.put(AdminConstants.KEY_DIVISION_NAME, "DIVISION " + (i % 8));
        map.put(AdminConstants.KEY_DIVISION_CODE, 10 + (i % 8));
        map.put(AdminConstants.KEY_DISTRICT_NAME, "DISTRICT " + (i % 64));
        map.put(AdminConstants.KEY_DISTRICT_CODE, 1 + (i % 64));
        map.put(AdminConstants.KEY_CHIEFDOM_NAME, "UPAZILA " + (i % 500));
        map.put(AdminConstants.KEY_CHIEFDOM_CODE, "U" + (i % 500));
        map.put(AdminConstants.KEY_VILLAGE_NAME, "UNION " + (i % 5000));
        map.put(AdminConstants.KEY_VILLAGE_CODE, "V" + (i % 5000));
        map.put(AdminConstants.KEY_SUB_VILLAGE_NAME, "VILLAGE " + i);
        map.put(AdminConstants.KEY_SUB_VILLAGE_CODE, String.format("%05d", i));
        return map;
    }

    private static long exportTempFileCount() throws IOException {
        Path dir = Path.of(System.getProperty("java.io.tmpdir"), "poifiles");
        if (!Files.isDirectory(dir)) {
            return 0;
        }
        try (Stream<Path> files = Files.list(dir)) {
            return files.filter(p -> p.getFileName().toString().startsWith(TEMP_FILE_PREFIX)).count();
        }
    }

    private static List<String> cells(Row row) {
        List<String> values = new ArrayList<>();
        for (int i = 0; i < row.getLastCellNum(); i++) {
            values.add(row.getCell(i).getStringCellValue());
        }
        return values;
    }

    private static String zipEntry(byte[] workbook, String name) throws IOException {
        Path file = Files.createTempFile("region-export-zip-", ".xlsx");
        try {
            Files.write(file, workbook);
            try (ZipFile zip = new ZipFile(file.toFile())) {
                ZipEntry entry = zip.getEntry(name);
                assertNotNull(entry, name);
                return new String(zip.getInputStream(entry).readAllBytes(), StandardCharsets.UTF_8);
            }
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test
    void download_community_isValidWorkbookWithSameLayoutAsBefore() throws IOException {
        when(villageRepository.getRegionDetails(COUNTRY_ID)).thenReturn(List.of(region(1), region(2)));

        byte[] file = villageService.downloadRegionFile(COUNTRY_ID, COMMUNITY);

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(file))) {
            assertEquals(1, workbook.getNumberOfSheets());
            Sheet sheet = workbook.getSheet(AdminConstants.WORKSHEET);
            assertEquals(2, sheet.getLastRowNum());
            assertEquals(List.of("country", "country code", "division", "division code", "district", "district code",
                    "chiefdom", "chiefdom code", "village", "village code", "sub village", "sub village code"),
                    cells(sheet.getRow(0)));
            assertEquals(List.of("Bangladesh", "BD", "DIVISION 1", "11", "DISTRICT 1", "2", "UPAZILA 1", "U1",
                    "UNION 1", "V1", "VILLAGE 1", "00001"), cells(sheet.getRow(1)));
            assertEquals("VILLAGE 2", sheet.getRow(2).getCell(10).getStringCellValue());
        }
    }

    @Test
    void download_missingValues_areExportedAsEmptyStringsInTheSameColumns() throws IOException {
        Map<String, Object> sparse = new HashMap<>();
        sparse.put(AdminConstants.KEY_COUNTRY_NAME, "Bangladesh");
        sparse.put(AdminConstants.KEY_SUB_VILLAGE_CODE, "S1");
        when(villageRepository.getRegionDetails(COUNTRY_ID)).thenReturn(List.of(sparse));

        byte[] file = villageService.downloadRegionFile(COUNTRY_ID, COMMUNITY);

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(file))) {
            assertEquals(List.of("Bangladesh", "", "", "", "", "", "", "", "", "", "", "S1"),
                    cells(workbook.getSheet(AdminConstants.WORKSHEET).getRow(1)));
        }
    }

    @Test
    void download_nonCommunity_hasFourColumns() throws IOException {
        Map<String, Object> row = region(7);
        when(villageRepository.getRegionDetails(COUNTRY_ID)).thenReturn(List.of(row));

        byte[] file = villageService.downloadRegionFile(COUNTRY_ID, NON_COMMUNITY);

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(file))) {
            Sheet sheet = workbook.getSheet(AdminConstants.WORKSHEET);
            assertEquals(List.of("Country", "County", "Sub County", "Village"), cells(sheet.getRow(0)));
            assertEquals(List.of("Bangladesh", "DISTRICT 7", "UPAZILA 7", "UNION 7"), cells(sheet.getRow(1)));
        }
    }

    @Test
    void download_noRecords_hasOnlyTheHeaderRow() throws IOException {
        when(villageRepository.getRegionDetails(COUNTRY_ID)).thenReturn(List.of());

        byte[] file = villageService.downloadRegionFile(COUNTRY_ID, COMMUNITY);

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(file))) {
            assertEquals(0, workbook.getSheet(AdminConstants.WORKSHEET).getLastRowNum());
        }
    }

    @Test
    void download_writesInlineStringsThroughAStreamingWorkbook() throws IOException {
        when(villageRepository.getRegionDetails(COUNTRY_ID)).thenReturn(List.of(region(1)));

        byte[] file = villageService.downloadRegionFile(COUNTRY_ID, COMMUNITY);

        assertTrue(zipEntry(file, "xl/workbook.xml").contains(AdminConstants.WORKSHEET));
        // strings are inline cells, so no shared-strings table has to be held in memory while exporting
        String sheetXml = zipEntry(file, SHEET_PART);
        assertTrue(sheetXml.contains("t=\"inlineStr\""));
        assertTrue(sheetXml.contains("VILLAGE 1"));
        assertFalse(zipEntry(file, SHARED_STRINGS_PART).contains("VILLAGE 1"), "shared-strings part must stay empty");
    }

    @Test
    void download_largeHierarchy_containsEveryRecordAndLeavesNoTempFiles() throws Exception {
        long tempFilesBefore = exportTempFileCount();
        List<Map<String, Object>> regions = new ArrayList<>(LARGE_ROW_COUNT);
        for (int i = 1; i <= LARGE_ROW_COUNT; i++) {
            regions.add(region(i));
        }
        when(villageRepository.getRegionDetails(COUNTRY_ID)).thenReturn(regions);

        byte[] file = villageService.downloadRegionFile(COUNTRY_ID, COMMUNITY);

        assertEquals(tempFilesBefore, exportTempFileCount());
        Path onDisk = Files.createTempFile("region-export-test-", ".xlsx");
        try {
            Files.write(onDisk, file);
            AtomicInteger dataRows = new AtomicInteger();
            AtomicInteger firstMismatch = new AtomicInteger();
            Limits limits = new Limits(LARGE_ROW_COUNT, 12, 1L << 30, 1L << 20);
            try (XlsxSheetStreamReader reader = XlsxSheetStreamReader.open(onDisk, limits)) {
                reader.forEachRow((rowNum, row) -> {
                    if (rowNum == 0) {
                        assertEquals("country", row.get(0));
                        return;
                    }
                    dataRows.incrementAndGet();
                    // rows keep the order of the query result: sub village code and name carry the sequence number
                    if (!String.format("%05d", rowNum).equals(row.get(11)) || !("VILLAGE " + rowNum).equals(row.get(10))) {
                        firstMismatch.compareAndSet(0, rowNum);
                    }
                });
            }
            assertEquals(LARGE_ROW_COUNT, dataRows.get());
            assertEquals(0, firstMismatch.get(), "first row out of order or altered");
        } finally {
            Files.deleteIfExists(onDisk);
        }
    }

    @Test
    void download_failureWhileBuildingRows_propagatesAndLeavesNoTempFiles() throws IOException {
        long tempFilesBefore = exportTempFileCount();
        List<Map<String, Object>> regions = new ArrayList<>();
        for (int i = 1; i <= 500; i++) {
            regions.add(region(i));
        }
        Map<String, Object> broken = region(501);
        broken.put(AdminConstants.KEY_VILLAGE_NAME, new Object() {
            @Override
            public String toString() {
                throw new IllegalStateException("cannot render value");
            }
        });
        regions.add(broken);
        when(villageRepository.getRegionDetails(COUNTRY_ID)).thenReturn(regions);

        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> villageService.downloadRegionFile(COUNTRY_ID, COMMUNITY));

        assertEquals("cannot render value", e.getMessage());
        assertEquals(tempFilesBefore, exportTempFileCount());
    }

    @Test
    void download_repeatedExports_doNotAccumulateTempFiles() throws IOException {
        long tempFilesBefore = exportTempFileCount();
        when(villageRepository.getRegionDetails(COUNTRY_ID)).thenReturn(List.of(region(1), region(2), region(3)));

        for (int i = 0; i < 5; i++) {
            villageService.downloadRegionFile(COUNTRY_ID, COMMUNITY);
        }

        assertEquals(tempFilesBefore, exportTempFileCount());
    }
}
