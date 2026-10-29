package com.mdtlabs.coreplatform.adminservice.util;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link OoxmlZipRepacker}: the package content is unchanged, the archive is readable by a strict zip
 * reader, and non-zip input is rejected.
 */
class OoxmlZipRepackerTest {

    private static final String SHEET_NAME = "Worksheet";

    private static byte[] streamedWorkbook(int rows) throws IOException {
        SXSSFWorkbook workbook = new SXSSFWorkbook(10);
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(SHEET_NAME);
            for (int r = 0; r < rows; r++) {
                Row row = sheet.createRow(r);
                for (int c = 0; c < 4; c++) {
                    row.createCell(c).setCellValue("value-" + r + "-" + c);
                }
            }
            workbook.write(out);
            return out.toByteArray();
        } finally {
            workbook.dispose();
            workbook.close();
        }
    }

    private static Map<String, byte[]> entries(byte[] archive) throws IOException {
        Path file = Files.createTempFile("repack-test-", ".zip");
        try {
            Files.write(file, archive);
            Map<String, byte[]> content = new LinkedHashMap<>();
            try (ZipFile zip = new ZipFile(file.toFile())) {
                for (ZipEntry entry : java.util.Collections.list(zip.entries())) {
                    content.put(entry.getName(), zip.getInputStream(entry).readAllBytes());
                }
            }
            return content;
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test
    void repack_keepsEveryEntryNameOrderAndContent() throws IOException {
        byte[] original = streamedWorkbook(50);

        byte[] repacked = OoxmlZipRepacker.repack(original);

        Map<String, byte[]> before = entries(original);
        Map<String, byte[]> after = entries(repacked);
        assertEquals(new ArrayList<>(before.keySet()), new ArrayList<>(after.keySet()));
        for (Map.Entry<String, byte[]> entry : before.entrySet()) {
            assertArrayEquals(entry.getValue(), after.get(entry.getKey()), entry.getKey());
        }
    }

    @Test
    void repack_producesAnArchiveAStrictZipReaderAccepts() throws IOException {
        byte[] repacked = OoxmlZipRepacker.repack(streamedWorkbook(50));

        List<String> names = new ArrayList<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(repacked))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                names.add(entry.getName());
                zip.readAllBytes();
            }
        }
        assertEquals(true, names.contains("xl/worksheets/sheet1.xml"));
        assertEquals(true, names.contains("[Content_Types].xml"));
    }

    @Test
    void repack_resultOpensInPoiWithTheSameCells() throws IOException {
        byte[] repacked = OoxmlZipRepacker.repack(streamedWorkbook(20));

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(repacked))) {
            Sheet sheet = workbook.getSheet(SHEET_NAME);
            assertEquals(19, sheet.getLastRowNum());
            assertEquals("value-0-0", sheet.getRow(0).getCell(0).getStringCellValue());
            assertEquals("value-19-3", sheet.getRow(19).getCell(3).getStringCellValue());
        }
    }

    @Test
    void repack_ofNonZipInput_failsWithIoException() {
        IOException e = assertThrows(IOException.class, () -> OoxmlZipRepacker.repack("not a zip".getBytes()));

        assertEquals("Input is not a zip archive", e.getMessage());
    }
}
