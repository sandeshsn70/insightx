package com.insightx.service;

import com.insightx.model.SalesRecord;
import com.insightx.repository.SalesRecordRepository;
import com.opencsv.CSVReader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.ss.usermodel.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStreamReader;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

// this service turns raw uploaded files into rows we can query / analyze
@Service
public class FileParserService {

    @Autowired
    private SalesRecordRepository salesRecordRepository;

    // we try to match these column names (case-insensitive) so the user doesn't
    // have to upload a file in one exact format
    private static final String[] DATE_HEADERS = {"date", "order_date", "orderdate", "sale_date"};
    private static final String[] PRODUCT_HEADERS = {"product", "product_name", "item"};
    private static final String[] REGION_HEADERS = {"region", "location", "city", "state"};
    private static final String[] REVENUE_HEADERS = {"revenue", "sales", "amount", "total"};
    private static final String[] COST_HEADERS = {"cost", "expense"};
    private static final String[] QTY_HEADERS = {"quantity", "qty", "units"};

    public int parseCsv(MultipartFile file, Long fileId) throws IOException {
        List<SalesRecord> records = new ArrayList<>();

        try (CSVReader reader = new CSVReader(new InputStreamReader(file.getInputStream()))) {
            List<String[]> rows = reader.readAll();
            if (rows.isEmpty()) return 0;

            String[] header = rows.get(0);
            int dateIdx = findColumn(header, DATE_HEADERS);
            int productIdx = findColumn(header, PRODUCT_HEADERS);
            int regionIdx = findColumn(header, REGION_HEADERS);
            int revenueIdx = findColumn(header, REVENUE_HEADERS);
            int costIdx = findColumn(header, COST_HEADERS);
            int qtyIdx = findColumn(header, QTY_HEADERS);

            for (int i = 1; i < rows.size(); i++) {
                SalesRecord record = buildRecord(rows.get(i), fileId, dateIdx, productIdx, regionIdx, revenueIdx, costIdx, qtyIdx);
                if (record != null) records.add(record);
            }
        } catch (Exception e) {
            throw new IOException("Failed to parse CSV: " + e.getMessage(), e);
        }

        salesRecordRepository.saveAll(records);
        return records.size();
    }

    public int parseExcel(MultipartFile file, Long fileId) throws IOException {
        List<SalesRecord> records = new ArrayList<>();

        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            Row headerRow = sheet.getRow(0);
            if (headerRow == null) return 0;

            int colCount = headerRow.getLastCellNum();
            String[] header = new String[colCount];
            for (int c = 0; c < colCount; c++) {
                Cell cell = headerRow.getCell(c);
                header[c] = cell == null ? "" : cell.toString();
            }

            int dateIdx = findColumn(header, DATE_HEADERS);
            int productIdx = findColumn(header, PRODUCT_HEADERS);
            int regionIdx = findColumn(header, REGION_HEADERS);
            int revenueIdx = findColumn(header, REVENUE_HEADERS);
            int costIdx = findColumn(header, COST_HEADERS);
            int qtyIdx = findColumn(header, QTY_HEADERS);

            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;

                String[] values = new String[colCount];
                for (int c = 0; c < colCount; c++) {
                    Cell cell = row.getCell(c);
                    values[c] = cell == null ? "" : getCellValueAsString(cell);
                }

                SalesRecord record = buildRecord(values, fileId, dateIdx, productIdx, regionIdx, revenueIdx, costIdx, qtyIdx);
                if (record != null) records.add(record);
            }
        } catch (Exception e) {
            throw new IOException("Failed to parse Excel: " + e.getMessage(), e);
        }

        salesRecordRepository.saveAll(records);
        return records.size();
    }

    // extracts text from a PDF report and splits it into small chunks for the RAG vector store
    public List<String> extractPdfChunks(MultipartFile file) throws IOException {
        List<String> chunks = new ArrayList<>();
        int chunkSize = 800;

        try (PDDocument document = PDDocument.load(file.getInputStream())) {
            PDFTextStripper stripper = new PDFTextStripper();
            String text = stripper.getText(document);

            for (int i = 0; i < text.length(); i += chunkSize) {
                String chunk = text.substring(i, Math.min(text.length(), i + chunkSize)).trim();
                if (!chunk.isEmpty()) chunks.add(chunk);
            }
        }
        return chunks;
    }

    private String getCellValueAsString(Cell cell) {
        switch (cell.getCellType()) {
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getLocalDateTimeCellValue().toLocalDate().toString();
                }
                return String.valueOf(cell.getNumericCellValue());
            case STRING:
                return cell.getStringCellValue();
            case FORMULA:
                return cell.getCellFormula();
            default:
                return "";
        }
    }

    private SalesRecord buildRecord(String[] row, Long fileId, int dateIdx, int productIdx,
                                     int regionIdx, int revenueIdx, int costIdx, int qtyIdx) {
        try {
            SalesRecord record = new SalesRecord();
            record.setFileId(fileId);
            record.setRecordDate(dateIdx >= 0 && dateIdx < row.length ? parseDate(row[dateIdx]) : LocalDate.now());
            record.setProduct(productIdx >= 0 && productIdx < row.length ? row[productIdx] : "Unknown");
            record.setRegion(regionIdx >= 0 && regionIdx < row.length ? row[regionIdx] : "Unknown");
            record.setRevenue(revenueIdx >= 0 && revenueIdx < row.length ? parseDouble(row[revenueIdx]) : 0.0);
            record.setCost(costIdx >= 0 && costIdx < row.length ? parseDouble(row[costIdx]) : 0.0);
            record.setQuantity(qtyIdx >= 0 && qtyIdx < row.length ? (int) parseDouble(row[qtyIdx]) : 0);
            return record;
        } catch (Exception e) {
            return null; // skip rows we can't parse instead of failing the whole upload
        }
    }

    private int findColumn(String[] header, String[] candidates) {
        for (int i = 0; i < header.length; i++) {
            String h = header[i] == null ? "" : header[i].trim().toLowerCase();
            for (String c : candidates) {
                if (h.equals(c)) return i;
            }
        }
        return -1;
    }

    private LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) return LocalDate.now();
        String[] patterns = {"yyyy-MM-dd", "dd-MM-yyyy", "MM/dd/yyyy", "dd/MM/yyyy", "yyyy/MM/dd"};
        for (String p : patterns) {
            try {
                return LocalDate.parse(value.trim(), DateTimeFormatter.ofPattern(p));
            } catch (Exception ignored) {
                // try the next pattern
            }
        }
        return LocalDate.now();
    }

    private double parseDouble(String value) {
        if (value == null || value.isBlank()) return 0.0;
        try {
            return Double.parseDouble(value.trim().replace(",", ""));
        } catch (Exception e) {
            return 0.0;
        }
    }
}
