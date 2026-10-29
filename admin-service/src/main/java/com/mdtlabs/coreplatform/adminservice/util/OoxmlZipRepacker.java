package com.mdtlabs.coreplatform.adminservice.util;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipArchiveInputStream;

/**
 * <p>
 * Rewrites an {@code .xlsx} package as a plain zip archive.
 * </p>
 * <p>
 * Apache POI's {@code SXSSFWorkbook} (5.2.5, also 5.3.0) writes every entry with a Zip64-style 24-byte data
 * descriptor (8-byte sizes) although its local headers and central directory use 4-byte sizes. POI, {@code unzip} and
 * Python read such a file, but strict readers do not: LibreOffice 24.2 refuses to load it ("source file could not be
 * loaded") and {@code java.util.zip.ZipInputStream} rejects the entry sizes. The archives written by
 * {@code XSSFWorkbook} (JDK {@link ZipOutputStream}) do not have the problem, so the export is passed through this
 * class to keep producing the same kind of archive as before.
 * </p>
 * <p>
 * Entries are stream-copied (decompress, recompress) in their original order with a small buffer; the content is not
 * interpreted or changed.
 * </p>
 */
public final class OoxmlZipRepacker {

    private static final int BUFFER_SIZE = 8192;
    private static final String NOT_A_ZIP_MESSAGE = "Input is not a zip archive";

    private OoxmlZipRepacker() {
    }

    /**
     * Returns the same package, written by the JDK zip writer.
     *
     * @param workbook the {@code .xlsx} bytes as written by POI's streaming workbook
     * @return an equivalent archive with standard entry headers and data descriptors
     * @throws IOException when {@code workbook} is not a readable zip archive or contains no entries
     */
    public static byte[] repack(byte[] workbook) throws IOException {
        ByteArrayOutputStream repacked = new ByteArrayOutputStream(workbook.length);
        byte[] buffer = new byte[BUFFER_SIZE];
        try (ZipArchiveInputStream in = new ZipArchiveInputStream(new ByteArrayInputStream(workbook));
                ZipOutputStream out = new ZipOutputStream(repacked)) {
            int copied = 0;
            ZipArchiveEntry entry = in.getNextEntry();
            while (entry != null) {
                copied++;
                out.putNextEntry(new ZipEntry(entry.getName()));
                int read = in.read(buffer);
                while (read != -1) {
                    out.write(buffer, 0, read);
                    read = in.read(buffer);
                }
                out.closeEntry();
                entry = in.getNextEntry();
            }
            if (copied == 0) {
                throw new IOException(NOT_A_ZIP_MESSAGE);
            }
        }
        return repacked.toByteArray();
    }
}
