package com.mdtlabs.coreplatform.adminservice.util;

import java.io.ByteArrayInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

import javax.xml.parsers.ParserConfigurationException;

import org.apache.poi.openxml4j.exceptions.OpenXML4JException;
import org.apache.poi.openxml4j.opc.OPCPackage;
import org.apache.poi.openxml4j.opc.PackageAccess;
import org.apache.poi.openxml4j.opc.PackagePart;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.util.XMLHelper;
import org.apache.poi.xssf.eventusermodel.ReadOnlySharedStringsTable;
import org.apache.poi.xssf.eventusermodel.XSSFReader;
import org.apache.poi.xssf.eventusermodel.XSSFSheetXMLHandler;
import org.apache.poi.xssf.eventusermodel.XSSFSheetXMLHandler.SheetContentsHandler;
import org.apache.poi.xssf.model.SharedStrings;
import org.apache.poi.xssf.model.Styles;
import org.apache.poi.xssf.usermodel.XSSFComment;
import org.apache.poi.xssf.usermodel.XSSFRelation;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.XMLReader;

import com.mdtlabs.coreplatform.adminservice.AdminConstants;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;

/**
 * <p>
 * Forward-only reader for the first worksheet of an {@code .xlsx} file, built on Apache POI's event model
 * ({@code OPCPackage} + {@code XSSFReader} + {@code XSSFSheetXMLHandler}). Unlike {@code XSSFWorkbook} it never
 * materialises the sheet: heap use depends only on the shared-strings table (bounded by
 * {@link Limits#maxSharedStringsBytes()}) and on the single row being handled.
 * </p>
 * <p>
 * Cell text is produced by the same {@link DataFormatter} rules as {@code DataFormatter.formatCellValue(cell)} on a
 * user-model cell, and blank or missing cells are returned as empty strings at their real column index, so sparse
 * rows never shift values into a neighbouring column.
 * </p>
 * <p>
 * The package is opened from a file (random access), the sheet is parsed with POI's hardened XML reader and POI's
 * ZIP-bomb protections ({@code ZipSecureFile}) stay enabled. Row, column and uncompressed-size limits are enforced
 * while reading, so an oversized file is rejected after at most {@link Limits} worth of work.
 * </p>
 * <p>
 * Instances are not thread-safe. {@link #close()} releases the underlying package.
 * </p>
 */
public final class XlsxSheetStreamReader implements AutoCloseable {

    /** Empty shared-strings part used when the workbook has none (inline strings / numbers only). */
    private static final String EMPTY_SHARED_STRINGS_XML =
            "<sst xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" count=\"0\" uniqueCount=\"0\"/>";

    /**
     * Read limits.
     *
     * @param maxRows               maximum number of non-empty data rows (header row excluded)
     * @param maxColumns            maximum number of columns in any row
     * @param maxUncompressedBytes  maximum uncompressed size of the worksheet XML
     * @param maxSharedStringsBytes maximum uncompressed size of the shared-strings part (held in heap)
     */
    public record Limits(long maxRows, int maxColumns, long maxUncompressedBytes, long maxSharedStringsBytes) {
    }

    /**
     * Result of {@link #scan()}.
     *
     * @param sheetFound whether the workbook has a first worksheet
     * @param header     cells of row index 0 (blank/missing cells as empty strings), or {@code null} when the sheet
     *                   has no non-empty row 0
     * @param dataRows   number of non-empty data rows
     */
    public record ScanResult(boolean sheetFound, List<String> header, long dataRows) {
    }

    /** Receives each non-empty row of the sheet. */
    @FunctionalInterface
    public interface RowConsumer {

        /**
         * @param rowNum zero-based row index as stored in the sheet
         * @param cells  dense cell texts indexed by column; the list is only valid for the duration of the call
         */
        void accept(int rowNum, List<String> cells);
    }

    private final OPCPackage opcPackage;
    private final XSSFReader xssfReader;
    private final Styles styles;
    private final SharedStrings sharedStrings;
    private final Limits limits;

    private XlsxSheetStreamReader(OPCPackage opcPackage, XSSFReader xssfReader, Styles styles,
            SharedStrings sharedStrings, Limits limits) {
        this.opcPackage = opcPackage;
        this.xssfReader = xssfReader;
        this.styles = styles;
        this.sharedStrings = sharedStrings;
        this.limits = limits;
    }

    /**
     * Opens the workbook at {@code file} read-only and loads its styles and shared strings.
     *
     * @throws IOException        when the file is not a readable OOXML package (including encrypted workbooks)
     * @throws OpenXML4JException when the package structure is invalid
     * @throws SAXException       when the shared-strings part is malformed
     * @throws BadRequestException when the shared-strings part exceeds {@link Limits#maxSharedStringsBytes()}
     */
    public static XlsxSheetStreamReader open(Path file, Limits limits)
            throws IOException, OpenXML4JException, SAXException {
        OPCPackage pkg = OPCPackage.open(file.toFile(), PackageAccess.READ);
        try {
            XSSFReader reader = new XSSFReader(pkg);
            return new XlsxSheetStreamReader(pkg, reader, reader.getStylesTable(), loadSharedStrings(pkg, limits),
                    limits);
        } catch (IOException | OpenXML4JException | SAXException | RuntimeException e) {
            pkg.revert();
            throw e;
        }
    }

    private static SharedStrings loadSharedStrings(OPCPackage pkg, Limits limits) throws IOException, SAXException {
        List<PackagePart> parts = pkg.getPartsByContentType(XSSFRelation.SHARED_STRINGS.getContentType());
        if (parts.isEmpty()) {
            return new ReadOnlySharedStringsTable(
                    new ByteArrayInputStream(EMPTY_SHARED_STRINGS_XML.getBytes(StandardCharsets.UTF_8)));
        }
        try (InputStream in = new LimitedInputStream(parts.get(0).getInputStream(), limits.maxSharedStringsBytes(),
                AdminConstants.MSG_UPLOAD_CONTENT_TOO_LARGE)) {
            return new ReadOnlySharedStringsTable(in);
        }
    }

    /**
     * One full pass over the first worksheet that keeps only the header row and counts data rows. Enforces all
     * limits and parses the whole sheet XML, so structural problems surface here, before any caller writes data.
     */
    public ScanResult scan() throws IOException, OpenXML4JException, SAXException {
        ScanCollector collector = new ScanCollector();
        boolean found = parseFirstSheet(collector);
        return new ScanResult(found, collector.header, collector.dataRows);
    }

    /**
     * Streams every non-empty row (header included) of the first worksheet to {@code consumer}. Does nothing when the
     * workbook has no worksheet.
     */
    public void forEachRow(RowConsumer consumer) throws IOException, OpenXML4JException, SAXException {
        parseFirstSheet(Objects.requireNonNull(consumer));
    }

    @Override
    public void close() {
        opcPackage.revert();
    }

    private boolean parseFirstSheet(RowConsumer consumer) throws IOException, OpenXML4JException, SAXException {
        Iterator<InputStream> sheets = xssfReader.getSheetsData();
        if (!sheets.hasNext()) {
            return false;
        }
        try (InputStream sheet = new LimitedInputStream(sheets.next(), limits.maxUncompressedBytes(),
                AdminConstants.MSG_UPLOAD_CONTENT_TOO_LARGE)) {
            XMLReader xmlReader = XMLHelper.newXMLReader();
            xmlReader.setContentHandler(new XSSFSheetXMLHandler(styles, sharedStrings,
                    new RowCollector(consumer, limits), new DataFormatter(), false));
            xmlReader.parse(new InputSource(sheet));
            return true;
        } catch (ParserConfigurationException e) {
            throw new SAXException(e);
        }
    }

    /** Assembles dense rows from POI's cell events and applies the row/column limits. */
    private static final class RowCollector implements SheetContentsHandler {

        private final RowConsumer consumer;
        private final Limits limits;
        private List<String> current = new ArrayList<>();
        private long dataRows;

        RowCollector(RowConsumer consumer, Limits limits) {
            this.consumer = consumer;
            this.limits = limits;
        }

        @Override
        public void startRow(int rowNum) {
            current = new ArrayList<>();
        }

        @Override
        public void cell(String cellReference, String formattedValue, XSSFComment comment) {
            int column = Objects.isNull(cellReference) ? current.size()
                    : new CellReference(cellReference).getCol();
            if (column >= limits.maxColumns()) {
                throw new BadRequestException(AdminConstants.UPLOAD_LIMIT_ERROR_CODE,
                        String.format(AdminConstants.MSG_UPLOAD_TOO_MANY_COLUMNS, limits.maxColumns()));
            }
            while (current.size() <= column) {
                current.add(Constants.EMPTY);
            }
            current.set(column, Objects.isNull(formattedValue) ? Constants.EMPTY : formattedValue);
        }

        @Override
        public void endRow(int rowNum) {
            if (current.isEmpty()) {
                return;
            }
            if (rowNum != AdminConstants.ZERO && ++dataRows > limits.maxRows()) {
                throw new BadRequestException(AdminConstants.UPLOAD_LIMIT_ERROR_CODE,
                        String.format(AdminConstants.MSG_UPLOAD_TOO_MANY_ROWS, limits.maxRows()));
            }
            consumer.accept(rowNum, current);
        }
    }

    /** Keeps the header row and counts the data rows; retains nothing else. */
    private static final class ScanCollector implements RowConsumer {

        private List<String> header;
        private long dataRows;

        @Override
        public void accept(int rowNum, List<String> cells) {
            if (rowNum == AdminConstants.ZERO) {
                header = new ArrayList<>(cells);
            } else {
                dataRows++;
            }
        }
    }

    /** Fails the read once more than {@code remaining} bytes have been returned. */
    private static final class LimitedInputStream extends FilterInputStream {

        private long remaining;
        private final String message;

        LimitedInputStream(InputStream in, long limit, String message) {
            super(in);
            this.remaining = limit;
            this.message = message;
        }

        @Override
        public int read() throws IOException {
            int value = super.read();
            if (value != -1) {
                consume(1);
            }
            return value;
        }

        @Override
        public int read(byte[] buffer, int offset, int length) throws IOException {
            int count = super.read(buffer, offset, length);
            if (count > 0) {
                consume(count);
            }
            return count;
        }

        private void consume(int count) {
            remaining -= count;
            if (remaining < 0) {
                throw new BadRequestException(AdminConstants.UPLOAD_LIMIT_ERROR_CODE, message);
            }
        }
    }
}
