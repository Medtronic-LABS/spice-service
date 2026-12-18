package com.mdtlabs.coreplatform.adminservice.util;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Writes synthetic {@code .xlsx} files as raw OOXML so tests can build workbooks with tens of thousands of rows
 * without Apache POI's in-memory user model. A row is an {@code Object[]}: a {@link String} becomes a shared (or
 * inline) string cell, a {@link Number} a numeric cell, {@link #BLANK} a styled cell without a value, and
 * {@code null} leaves the cell out of the row entirely (sparse row).
 */
public final class XlsxTestFiles {

    /** A styled cell that carries no value. */
    public static final Object BLANK = new Object();

    private static final String XML_HEADER = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>";
    private static final String MAIN_NS = "http://schemas.openxmlformats.org/spreadsheetml/2006/main";
    private static final String REL_NS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
    private static final String PKG_REL_NS = "http://schemas.openxmlformats.org/package/2006/relationships";
    private static final int LETTERS = 26;
    /**
     * A fixed last-modified time for every zip entry. {@link ZipEntry} otherwise stamps the time of writing, which
     * a zip stores with two-second resolution, so two workbooks written from the same rows were byte-identical only
     * when both writes fell inside the same two-second slot. Tests that fingerprint an upload by its bytes then
     * failed intermittently, more often on a slow CI agent.
     */
    private static final long FIXED_ENTRY_TIME =
            LocalDateTime.of(2020, 1, 1, 0, 0).toInstant(ZoneOffset.UTC).toEpochMilli();

    private XlsxTestFiles() {
    }

    /** Writes a workbook whose strings live in a shared-strings part, as Excel does. */
    public static void write(Path out, Iterator<Object[]> rows) throws IOException {
        write(out, rows, false);
    }

    public static void write(Path out, List<Object[]> rows) throws IOException {
        write(out, rows.iterator(), false);
    }

    /** Writes a workbook with inline strings and no shared-strings part. */
    public static void writeInline(Path out, List<Object[]> rows) throws IOException {
        write(out, rows.iterator(), true);
    }

    public static byte[] toBytes(List<Object[]> rows) throws IOException {
        Path file = Files.createTempFile("xlsx-test-", ".xlsx");
        try {
            write(file, rows);
            return Files.readAllBytes(file);
        } finally {
            Files.deleteIfExists(file);
        }
    }

    /** A valid OOXML workbook with zero worksheets. */
    public static byte[] workbookWithoutSheets() throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            writeCommonParts(zip, false, 0);
        }
        return bytes.toByteArray();
    }

    private static void write(Path out, Iterator<Object[]> rows, boolean inline) throws IOException {
        Map<String, Integer> strings = new LinkedHashMap<>();
        try (OutputStream file = Files.newOutputStream(out); ZipOutputStream zip = new ZipOutputStream(file)) {
            writeCommonParts(zip, !inline, 1);
            zip.putNextEntry(entry("xl/worksheets/sheet1.xml"));
            writeText(zip, XML_HEADER + "<worksheet xmlns=\"" + MAIN_NS + "\"><sheetData>");
            int rowNumber = 0;
            while (rows.hasNext()) {
                rowNumber++;
                writeRow(zip, rowNumber, rows.next(), strings, inline);
            }
            writeText(zip, "</sheetData></worksheet>");
            zip.closeEntry();
            if (!inline) {
                zip.putNextEntry(entry("xl/sharedStrings.xml"));
                writeText(zip, XML_HEADER + "<sst xmlns=\"" + MAIN_NS + "\" count=\"" + strings.size()
                        + "\" uniqueCount=\"" + strings.size() + "\">");
                for (String value : strings.keySet()) {
                    writeText(zip, "<si><t xml:space=\"preserve\">" + escape(value) + "</t></si>");
                }
                writeText(zip, "</sst>");
                zip.closeEntry();
            }
        }
    }

    private static void writeRow(OutputStream zip, int rowNumber, Object[] cells, Map<String, Integer> strings,
            boolean inline) throws IOException {
        if (cells.length == 0) {
            return;
        }
        StringBuilder row = new StringBuilder("<row r=\"").append(rowNumber).append("\">");
        for (int column = 0; column < cells.length; column++) {
            Object value = cells[column];
            String ref = columnName(column) + rowNumber;
            if (value == null) {
                continue;
            }
            if (value == BLANK) {
                row.append("<c r=\"").append(ref).append("\" s=\"0\"/>");
            } else if (value instanceof Number) {
                row.append("<c r=\"").append(ref).append("\"><v>").append(value).append("</v></c>");
            } else if (inline) {
                row.append("<c r=\"").append(ref).append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                        .append(escape(value.toString())).append("</t></is></c>");
            } else {
                int index = strings.computeIfAbsent(value.toString(), key -> strings.size());
                row.append("<c r=\"").append(ref).append("\" t=\"s\"><v>").append(index).append("</v></c>");
            }
        }
        writeText(zip, row.append("</row>").toString());
    }

    private static void writeCommonParts(ZipOutputStream zip, boolean sharedStrings, int sheets) throws IOException {
        StringBuilder types = new StringBuilder(XML_HEADER)
                .append("<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">")
                .append("<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>")
                .append("<Default Extension=\"xml\" ContentType=\"application/xml\"/>")
                .append("<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>")
                .append("<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>");
        if (sheets > 0) {
            types.append("<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>");
        }
        if (sharedStrings) {
            types.append("<Override PartName=\"/xl/sharedStrings.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sharedStrings+xml\"/>");
        }
        putEntry(zip, "[Content_Types].xml", types.append("</Types>").toString());
        putEntry(zip, "_rels/.rels", XML_HEADER + "<Relationships xmlns=\"" + PKG_REL_NS
                + "\"><Relationship Id=\"rId1\" Type=\"" + REL_NS + "/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>");
        putEntry(zip, "xl/workbook.xml", XML_HEADER + "<workbook xmlns=\"" + MAIN_NS + "\" xmlns:r=\"" + REL_NS + "\"><sheets>"
                + (sheets > 0 ? "<sheet name=\"Worksheet\" sheetId=\"1\" r:id=\"rId1\"/>" : "") + "</sheets></workbook>");
        StringBuilder rels = new StringBuilder(XML_HEADER).append("<Relationships xmlns=\"").append(PKG_REL_NS).append("\">")
                .append("<Relationship Id=\"rId2\" Type=\"").append(REL_NS).append("/styles\" Target=\"styles.xml\"/>");
        if (sheets > 0) {
            rels.append("<Relationship Id=\"rId1\" Type=\"").append(REL_NS).append("/worksheet\" Target=\"worksheets/sheet1.xml\"/>");
        }
        if (sharedStrings) {
            rels.append("<Relationship Id=\"rId3\" Type=\"").append(REL_NS).append("/sharedStrings\" Target=\"sharedStrings.xml\"/>");
        }
        putEntry(zip, "xl/_rels/workbook.xml.rels", rels.append("</Relationships>").toString());
        putEntry(zip, "xl/styles.xml", XML_HEADER + "<styleSheet xmlns=\"" + MAIN_NS + "\">"
                + "<fonts count=\"1\"><font><sz val=\"11\"/><name val=\"Calibri\"/></font></fonts>"
                + "<fills count=\"2\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill></fills>"
                + "<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>"
                + "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>"
                + "<cellXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/></cellXfs>"
                + "</styleSheet>");
    }

    /** A zip entry with a fixed timestamp, so the same rows always produce the same bytes. */
    private static ZipEntry entry(String name) {
        ZipEntry entry = new ZipEntry(name);
        entry.setTime(FIXED_ENTRY_TIME);
        return entry;
    }

    private static void putEntry(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(entry(name));
        writeText(zip, content);
        zip.closeEntry();
    }

    private static void writeText(OutputStream out, String text) throws IOException {
        out.write(text.getBytes(StandardCharsets.UTF_8));
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** Spreadsheet column letters for a zero-based index (0 = A, 26 = AA). */
    static String columnName(int index) {
        StringBuilder name = new StringBuilder();
        int remaining = index;
        do {
            name.insert(0, (char) ('A' + remaining % LETTERS));
            remaining = remaining / LETTERS - 1;
        } while (remaining >= 0);
        return name.toString();
    }
}
