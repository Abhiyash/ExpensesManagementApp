package com.apm.expenses.service;

import com.apm.expenses.model.BankStatementDetails;
import com.apm.expenses.model.BankStatementFormat;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Parses a bank CSV statement using the column layout configured for that bank. */
@Service
public class StatementParser {

    @Autowired
    private BankFormatRegistry formatRegistry;

    public List<BankStatementDetails> parse(String fileName, String bankName) {
        try (Reader reader = Files.newBufferedReader(Paths.get(fileName), StandardCharsets.UTF_8)) {
            return parse(reader, formatRegistry.get(bankName));
        } catch (IOException e) {
            throw new RuntimeException("Could not read statement " + fileName, e);
        }
    }

    List<BankStatementDetails> parse(Reader reader, BankStatementFormat format) throws IOException {
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern(format.getDateFormat(), Locale.ENGLISH);
        CSVFormat csvFormat = CSVFormat.DEFAULT.builder()
                .setDelimiter(format.getDelimiter())
                .setIgnoreSurroundingSpaces(true)
                .setIgnoreEmptyLines(true)
                .build();
        List<BankStatementDetails> result = new ArrayList<>();
        try (CSVParser parser = csvFormat.parse(reader)) {
            Map<String, Integer> columnIndex = null;
            for (CSVRecord record : parser) {
                if (columnIndex == null) {
                    columnIndex = resolveColumns(record, format);
                    continue;
                }
                if (isBlank(record)) {
                    continue;
                }
                BankStatementDetails details = new BankStatementDetails();
                details.setTransactionDate(LocalDate.parse(value(record, columnIndex, BankStatementFormat.DATE), dateFormatter));
                details.setDescription(value(record, columnIndex, BankStatementFormat.DESCRIPTION));
                details.setDebitAmount(amount(record, columnIndex, BankStatementFormat.DEBIT));
                details.setCreditAmount(amount(record, columnIndex, BankStatementFormat.CREDIT));
                details.setClosingBalance(amount(record, columnIndex, BankStatementFormat.BALANCE));
                String ref = value(record, columnIndex, BankStatementFormat.REF_NUMBER);
                if (ref.isEmpty()) {
                    // Not every bank gives a reference number; build a stable one so re-uploads can be de-duplicated.
                    ref = Integer.toHexString((details.getTransactionDate() + "|" + details.getDescription() + "|"
                            + details.getDebitAmount() + "|" + details.getCreditAmount() + "|"
                            + details.getClosingBalance()).hashCode());
                }
                details.setRefNumber(ref);
                details.setCategory("");
                details.setSubCategory("");
                result.add(details);
            }
        }
        return result;
    }

    private Map<String, Integer> resolveColumns(CSVRecord header, BankStatementFormat format) {
        Map<String, Integer> byName = new HashMap<>();
        for (int i = 0; i < header.size(); i++) {
            byName.put(header.get(i).trim().toLowerCase(), i);
        }
        Map<String, Integer> index = new HashMap<>();
        for (Map.Entry<String, String> column : format.getColumns().entrySet()) {
            Integer position = byName.get(column.getValue().trim().toLowerCase());
            boolean optional = BankStatementFormat.REF_NUMBER.equals(column.getKey())
                    || BankStatementFormat.BALANCE.equals(column.getKey());
            if (position == null && !optional) {
                throw new IllegalArgumentException("Column '" + column.getValue() + "' not found in the "
                        + format.getBankName() + " statement. Found: " + byName.keySet());
            }
            if (position != null) {
                index.put(column.getKey(), position);
            }
        }
        return index;
    }

    private boolean isBlank(CSVRecord record) {
        for (String field : record) {
            if (!field.isBlank()) {
                return false;
            }
        }
        return true;
    }

    private String value(CSVRecord record, Map<String, Integer> index, String field) {
        Integer position = index.get(field);
        if (position == null || position >= record.size()) {
            return "";
        }
        return record.get(position).trim();
    }

    private double amount(CSVRecord record, Map<String, Integer> index, String field) {
        String raw = value(record, index, field).replace(",", "");
        return raw.isEmpty() ? 0.0 : Double.parseDouble(raw);
    }
}
