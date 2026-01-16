package org.example;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.example.data.*;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ExcelExporter {

    public static void exportItemsToExcel(List<Item> items) {
        // Create the workbook and sheet
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Items");

        // Create the header row
        Row headerRow = sheet.createRow(0);
        String[] headers = {"Item ID", "Item Name", "Number on Market", "Number of Sellers",
                "Average Daily Sales", "Highest Ever Sale Price",
                "Lowest Current Listing", "Lowest Current HQ Listing"};
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
        }

        // Populate the sheet with data
        int rowIndex = 1;
        for (int i = 0; i < items.size(); i++) {
            var item = items.get(i);
            Row row = sheet.createRow(rowIndex++);
            row.createCell(0).setCellValue(item.getItemId());
            row.createCell(1).setCellValue(item.getItemName());
            row.createCell(2).setCellValue(item.getNumberOnTheMarket());
            row.createCell(3).setCellValue(item.getNumberOfSellers());
            row.createCell(4).setCellValue(item.getAverageDailySales());
            row.createCell(5).setCellValue(item.getHighestEverSalePrice());
            row.createCell(6).setCellValue(item.getLowestCurrentListing());
            row.createCell(7).setCellValue(item.getLowestCurrentHQListing());
        }

        // Auto-size columns
        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }

        // Generate file name with the current date and time
        String fileName = generateFileName();

        // Write the workbook to a file
        try (FileOutputStream fileOut = new FileOutputStream(fileName)) {
            workbook.write(fileOut);
            System.out.println("Data exported to Excel file: " + fileName);
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            try {
                workbook.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private static String generateFileName() {
        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy_HH-mm-ss");
        return "C:\\Users\\Stijn\\Desktop\\ff14 market analysis\\Export_" + now.format(formatter) + ".xlsx";
    }
}
