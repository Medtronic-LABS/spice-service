package com.mdtlabs.coreplatform.adminservice.Village;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import com.mdtlabs.coreplatform.adminservice.AdminConstants;

/**
 * Utility class to generate test Excel file with correct headers for Phase 3 (Sub Village support).
 * 
 * @author Created for UHIS-41
 * @since Feb 06, 2026
 */
public class TestExcelFileGenerator {

    /**
     * Creates a test Excel file with the new format (Sub Village columns instead of Village Type).
     * 
     * @param filePath The path where the Excel file should be created
     * @throws IOException If file creation fails
     */
    public static void createTestExcelFile(String filePath) throws IOException {
        try (Workbook workbook = new XSSFWorkbook();
             FileOutputStream fileOut = new FileOutputStream(filePath)) {
            
            Sheet sheet = workbook.createSheet("Worksheet");
            
            // Create header row with new format: Country, Country Code, District, District Code, 
            // Chiefdom, Chiefdom Code, Village, Village Code, Sub Village, Sub Village Code
            Row headerRow = sheet.createRow(0);
            headerRow.createCell(0).setCellValue(AdminConstants.COUNTRY);
            headerRow.createCell(1).setCellValue(AdminConstants.COUNTRY_CODE);
            headerRow.createCell(2).setCellValue(AdminConstants.DISTRICT);
            headerRow.createCell(3).setCellValue(AdminConstants.DISTRICT_CODE);
            headerRow.createCell(4).setCellValue(AdminConstants.CHIEFDOM);
            headerRow.createCell(5).setCellValue(AdminConstants.CHIEFDOM_CODE);
            headerRow.createCell(6).setCellValue(AdminConstants.VILLAGE);
            headerRow.createCell(7).setCellValue(AdminConstants.VILLAGE_CODE);
            headerRow.createCell(8).setCellValue(AdminConstants.SUB_VILLAGE);
            headerRow.createCell(9).setCellValue(AdminConstants.SUB_VILLAGE_CODE);
            
            // Create sample data row
            Row dataRow = sheet.createRow(1);
            dataRow.createCell(0).setCellValue("Sierra Leone");
            dataRow.createCell(1).setCellValue("SL");
            dataRow.createCell(2).setCellValue("Northern Region");
            dataRow.createCell(3).setCellValue("5201");
            dataRow.createCell(4).setCellValue("Bombali");
            dataRow.createCell(5).setCellValue("BOM");
            dataRow.createCell(6).setCellValue("Bolgatanga Regional Hospital");
            dataRow.createCell(7).setCellValue("V001");
            dataRow.createCell(8).setCellValue("Sub Village 1");
            dataRow.createCell(9).setCellValue("V001");
            
            workbook.write(fileOut);
        }
    }

    /**
     * Main method to generate the test Excel file.
     * Run this once to create/update the test file.
     */
    public static void main(String[] args) {
        try {
            String filePath = "src/test/resources/input.xlsx";
            createTestExcelFile(filePath);
            System.out.println("Test Excel file created successfully at: " + filePath);
        } catch (IOException e) {
            System.err.println("Failed to create test Excel file: " + e.getMessage());
            e.printStackTrace();
        }
    }
}

