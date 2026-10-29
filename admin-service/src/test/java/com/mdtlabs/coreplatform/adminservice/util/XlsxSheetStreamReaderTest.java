package com.mdtlabs.coreplatform.adminservice.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.ref.WeakReference;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.apache.poi.openxml4j.exceptions.NotOfficeXmlFileException;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.adminservice.AdminConstants;
import com.mdtlabs.coreplatform.adminservice.util.XlsxSheetStreamReader.Limits;
import com.mdtlabs.coreplatform.adminservice.util.XlsxSheetStreamReader.ScanResult;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;

/**
 * Unit tests for {@link XlsxSheetStreamReader}: sparse/blank/numeric cell mapping, header and sheet detection,
 * the configurable limits, resource handling and a 66,000-row streaming read.
 */
class XlsxSheetStreamReaderTest {

    private static final Limits DEFAULT_LIMITS = new Limits(AdminConstants.DEFAULT_UPLOAD_MAX_ROWS,
            AdminConstants.DEFAULT_UPLOAD_MAX_COLUMNS, AdminConstants.DEFAULT_UPLOAD_MAX_UNCOMPRESSED_BYTES,
            AdminConstants.DEFAULT_UPLOAD_MAX_SHARED_STRINGS_BYTES);
    private static final int LARGE_ROW_COUNT = 66_000;
    private static final int LARGE_COLUMN_COUNT = 13;

    private Path file;

    @BeforeEach
    void createTempFile() throws IOException {
        file = Files.createTempFile("xlsx-reader-test-", ".xlsx");
    }

    @AfterEach
    void deleteTempFile() throws IOException {
        Files.deleteIfExists(file);
    }

    private static List<Object[]> rows(Object[]... rows) {
        return List.of(rows);
    }

    private List<List<String>> readAll(Limits limits) throws Exception {
        List<List<String>> out = new ArrayList<>();
        try (XlsxSheetStreamReader reader = XlsxSheetStreamReader.open(file, limits)) {
            reader.forEachRow((rowNum, cells) -> {
                List<String> copy = new ArrayList<>(cells);
                copy.add(0, String.valueOf(rowNum));
                out.add(copy);
            });
        }
        return out;
    }

    @Test
    void forEachRow_returnsHeaderAndRowsWithZeroBasedRowNumbers() throws Exception {
        XlsxTestFiles.write(file, rows(new Object[]{"country", "district"}, new Object[]{"Sierra Leone", "North"}));

        List<List<String>> out = readAll(DEFAULT_LIMITS);

        assertEquals(List.of(List.of("0", "country", "district"), List.of("1", "Sierra Leone", "North")), out);
    }

    @Test
    void forEachRow_mapsSparseRowsByColumnIndexWithoutShiftingValues() throws Exception {
        // row 2: A is missing, B is a styled blank cell, C is missing and only D carries a value
        XlsxTestFiles.write(file, rows(new Object[]{"a", "b", "c", "d", "e"},
                new Object[]{null, XlsxTestFiles.BLANK, null, "only-d"}));

        List<List<String>> out = readAll(DEFAULT_LIMITS);

        assertEquals(List.of("1", "", "", "", "only-d"), out.get(1));
    }

    @Test
    void forEachRow_formatsNumericCellsLikeDataFormatterAndKeepsStringsVerbatim() throws Exception {
        XlsxTestFiles.write(file, rows(new Object[]{"h1", "h2", "h3", "h4"},
                new Object[]{5201, 3.5, "04", "  padded  "}));

        List<List<String>> out = readAll(DEFAULT_LIMITS);

        assertEquals(List.of("1", "5201", "3.5", "04", "  padded  "), out.get(1));
    }

    @Test
    void forEachRow_readsInlineStringsWhenWorkbookHasNoSharedStringsPart() throws Exception {
        XlsxTestFiles.writeInline(file, rows(new Object[]{"x", "y"}, new Object[]{"a & b", 7}));

        List<List<String>> out = readAll(DEFAULT_LIMITS);

        assertEquals(List.of("1", "a & b", "7"), out.get(1));
    }

    @Test
    void forEachRow_readsWorkbookWrittenByPoiIncludingFormulaCachedResult() throws Exception {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Worksheet");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("n");
            header.createCell(1).setCellValue("f");
            Row data = sheet.createRow(1);
            data.createCell(0).setCellValue(10);
            data.createCell(1).setCellFormula("A2*2");
            workbook.getCreationHelper().createFormulaEvaluator().evaluateAll();
            try (java.io.OutputStream out = Files.newOutputStream(file)) {
                workbook.write(out);
            }
        }

        List<List<String>> out = readAll(DEFAULT_LIMITS);

        assertEquals(List.of("1", "10", "20"), out.get(1));
    }

    @Test
    void forEachRow_skipsRowsWithoutCells() throws Exception {
        XlsxTestFiles.write(file, rows(new Object[]{"h"}, new Object[0], new Object[]{"v"}));

        List<List<String>> out = readAll(DEFAULT_LIMITS);

        assertEquals(2, out.size());
        assertEquals("2", out.get(1).get(0));
    }

    @Test
    void scan_returnsHeaderAndDataRowCount() throws Exception {
        XlsxTestFiles.write(file, rows(new Object[]{"h1", "h2"}, new Object[]{"a", "b"}, new Object[]{"c", "d"}));

        try (XlsxSheetStreamReader reader = XlsxSheetStreamReader.open(file, DEFAULT_LIMITS)) {
            ScanResult scan = reader.scan();

            assertTrue(scan.sheetFound());
            assertEquals(List.of("h1", "h2"), scan.header());
            assertEquals(2, scan.dataRows());
        }
    }

    @Test
    void scan_reportsMissingSheet() throws Exception {
        Files.write(file, XlsxTestFiles.workbookWithoutSheets());

        try (XlsxSheetStreamReader reader = XlsxSheetStreamReader.open(file, DEFAULT_LIMITS)) {
            ScanResult scan = reader.scan();

            assertFalse(scan.sheetFound());
            assertNull(scan.header());
            List<String> seen = new ArrayList<>();
            reader.forEachRow((rowNum, cells) -> seen.add("row"));
            assertTrue(seen.isEmpty());
        }
    }

    @Test
    void scan_reportsNullHeaderForEmptySheet() throws Exception {
        XlsxTestFiles.write(file, List.of());

        try (XlsxSheetStreamReader reader = XlsxSheetStreamReader.open(file, DEFAULT_LIMITS)) {
            ScanResult scan = reader.scan();

            assertTrue(scan.sheetFound());
            assertNull(scan.header());
            assertEquals(0, scan.dataRows());
        }
    }

    @Test
    void scan_reportsNullHeaderWhenFirstSheetRowIsNotRowZero() throws Exception {
        XlsxTestFiles.write(file, rows(new Object[0], new Object[]{"data"}));

        try (XlsxSheetStreamReader reader = XlsxSheetStreamReader.open(file, DEFAULT_LIMITS)) {
            ScanResult scan = reader.scan();

            assertNull(scan.header());
            assertEquals(1, scan.dataRows());
        }
    }

    @Test
    void scan_rejectsMoreDataRowsThanTheLimit() throws Exception {
        XlsxTestFiles.write(file, rows(new Object[]{"h"}, new Object[]{"1"}, new Object[]{"2"}, new Object[]{"3"}));
        Limits limits = new Limits(2, 50, 1 << 20, 1 << 20);

        try (XlsxSheetStreamReader reader = XlsxSheetStreamReader.open(file, limits)) {
            BadRequestException e = assertThrows(BadRequestException.class, reader::scan);

            assertEquals(AdminConstants.UPLOAD_LIMIT_ERROR_CODE, e.getCode());
            assertEquals(String.format(AdminConstants.MSG_UPLOAD_TOO_MANY_ROWS, 2L), e.getMessage());
        }
    }

    @Test
    void scan_acceptsExactlyTheRowLimit() throws Exception {
        XlsxTestFiles.write(file, rows(new Object[]{"h"}, new Object[]{"1"}, new Object[]{"2"}));
        Limits limits = new Limits(2, 50, 1 << 20, 1 << 20);

        try (XlsxSheetStreamReader reader = XlsxSheetStreamReader.open(file, limits)) {
            assertEquals(2, reader.scan().dataRows());
        }
    }

    @Test
    void scan_rejectsMoreColumnsThanTheLimit() throws Exception {
        XlsxTestFiles.write(file, rows(new Object[]{"a", "b", "c", "d"}));
        Limits limits = new Limits(10, 3, 1 << 20, 1 << 20);

        try (XlsxSheetStreamReader reader = XlsxSheetStreamReader.open(file, limits)) {
            BadRequestException e = assertThrows(BadRequestException.class, reader::scan);

            assertEquals(String.format(AdminConstants.MSG_UPLOAD_TOO_MANY_COLUMNS, 3), e.getMessage());
        }
    }

    @Test
    void scan_rejectsWorksheetLargerThanUncompressedLimit() throws Exception {
        XlsxTestFiles.write(file, rows(new Object[]{"header-one", "header-two"}, new Object[]{"value-one", "value-two"}));
        Limits limits = new Limits(10, 50, 64, 1 << 20);

        try (XlsxSheetStreamReader reader = XlsxSheetStreamReader.open(file, limits)) {
            BadRequestException e = assertThrows(BadRequestException.class, reader::scan);

            assertEquals(AdminConstants.MSG_UPLOAD_CONTENT_TOO_LARGE, e.getMessage());
        }
    }

    @Test
    void open_rejectsSharedStringsLargerThanLimit() throws Exception {
        XlsxTestFiles.write(file, rows(new Object[]{"header-one", "header-two"}, new Object[]{"value-one", "value-two"}));
        Limits limits = new Limits(10, 50, 1 << 20, 32);

        BadRequestException e = assertThrows(BadRequestException.class, () -> XlsxSheetStreamReader.open(file, limits));

        assertEquals(AdminConstants.MSG_UPLOAD_CONTENT_TOO_LARGE, e.getMessage());
    }

    @Test
    void open_failsForNonWorkbookContent() throws Exception {
        Files.writeString(file, "this is not an xlsx file");

        assertThrows(NotOfficeXmlFileException.class, () -> XlsxSheetStreamReader.open(file, DEFAULT_LIMITS));
    }

    @Test
    void scan_failsForMalformedSheetXml() throws Exception {
        XlsxTestFiles.write(file, rows(new Object[]{"h"}, new Object[]{"v"}));
        byte[] original = Files.readAllBytes(file);
        // corrupt the sheet by truncating the archive's sheet entry content while keeping a valid zip: rewrite it
        Path broken = Files.createTempFile("xlsx-broken-", ".xlsx");
        try (java.util.zip.ZipOutputStream out = new java.util.zip.ZipOutputStream(Files.newOutputStream(broken));
                java.util.zip.ZipInputStream in = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(original))) {
            java.util.zip.ZipEntry entry;
            while ((entry = in.getNextEntry()) != null) {
                out.putNextEntry(new java.util.zip.ZipEntry(entry.getName()));
                byte[] content = in.readAllBytes();
                out.write("xl/worksheets/sheet1.xml".equals(entry.getName())
                        ? "<worksheet><sheetData><row r=\"1\"><c r=\"A1\"".getBytes() : content);
                out.closeEntry();
            }
        }
        try (XlsxSheetStreamReader reader = XlsxSheetStreamReader.open(broken, DEFAULT_LIMITS)) {
            assertThrows(org.xml.sax.SAXException.class, reader::scan);
        } finally {
            Files.deleteIfExists(broken);
        }
    }

    @Test
    void forEachRow_rejectsNullConsumer() throws Exception {
        XlsxTestFiles.write(file, rows(new Object[]{"h"}));

        try (XlsxSheetStreamReader reader = XlsxSheetStreamReader.open(file, DEFAULT_LIMITS)) {
            assertThrows(NullPointerException.class, () -> reader.forEachRow(null));
        }
    }

    @Test
    void close_releasesPackageSoFileCanBeReplacedAndReopened() throws Exception {
        XlsxTestFiles.write(file, rows(new Object[]{"h"}, new Object[]{"v"}));
        XlsxSheetStreamReader reader = XlsxSheetStreamReader.open(file, DEFAULT_LIMITS);
        reader.close();

        XlsxTestFiles.write(file, rows(new Object[]{"h"}, new Object[]{"w"}));
        List<List<String>> out = readAll(DEFAULT_LIMITS);

        assertEquals("w", out.get(1).get(1));
    }

    /** 66,000 rows x 13 columns (roughly the size of the production incident file) streamed without retaining rows. */
    @Test
    void forEachRow_streamsLargeWorkbookWithoutRetainingRows() throws Exception {
        Iterator<Object[]> generated = new Iterator<>() {
            private int next;

            @Override
            public boolean hasNext() {
                return next <= LARGE_ROW_COUNT;
            }

            @Override
            public Object[] next() {
                if (!hasNext()) {
                    throw new NoSuchElementException();
                }
                Object[] row = new Object[LARGE_COLUMN_COUNT];
                for (int column = 0; column < LARGE_COLUMN_COUNT; column++) {
                    row[column] = next == 0 ? "col" + column : (column % 2 == 0 ? "value-" + next + "-" + column : (Object) (next * column));
                }
                next++;
                return row;
            }
        };
        XlsxTestFiles.write(file, generated);

        AtomicInteger dataRows = new AtomicInteger();
        AtomicInteger lastRowNum = new AtomicInteger();
        AtomicReference<WeakReference<List<String>>> firstRow = new AtomicReference<>();
        try (XlsxSheetStreamReader reader = XlsxSheetStreamReader.open(file, DEFAULT_LIMITS)) {
            ScanResult scan = reader.scan();
            assertEquals(LARGE_ROW_COUNT, scan.dataRows());
            assertEquals(LARGE_COLUMN_COUNT, scan.header().size());

            reader.forEachRow((rowNum, cells) -> {
                if (rowNum == 1) {
                    firstRow.set(new WeakReference<>(cells));
                }
                assertEquals(LARGE_COLUMN_COUNT, cells.size());
                if (rowNum > 0) {
                    dataRows.incrementAndGet();
                    lastRowNum.set(rowNum);
                }
            });
        }

        assertEquals(LARGE_ROW_COUNT, dataRows.get());
        assertEquals(LARGE_ROW_COUNT, lastRowNum.get());
        // the first row's list must be collectable once the stream has moved on: the reader keeps no row history
        WeakReference<List<String>> reference = firstRow.get();
        assertNotNull(reference);
        for (int attempt = 0; attempt < 10 && reference.get() != null; attempt++) {
            System.gc();
        }
        assertNull(reference.get(), "rows must not be retained by the reader");
    }
}
