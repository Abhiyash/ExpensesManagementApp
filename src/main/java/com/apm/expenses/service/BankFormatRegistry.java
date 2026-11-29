package com.apm.expenses.service;

import com.apm.expenses.model.BankStatementFormat;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;

/** Loads the supported bank statement formats from bank-formats.json on the classpath. */
@Component
public class BankFormatRegistry {

    public static final String DEFAULT_BANK = "HDFC";

    private final Map<String, BankStatementFormat> formats = new LinkedHashMap<>();

    public BankFormatRegistry() throws IOException {
        try (InputStream in = new ClassPathResource("bank-formats.json").getInputStream()) {
            BankStatementFormat[] loaded = new ObjectMapper().readValue(in, BankStatementFormat[].class);
            for (BankStatementFormat format : loaded) {
                formats.put(format.getBankName().toLowerCase(), format);
            }
        }
    }

    public BankStatementFormat get(String bankName) {
        String name = (bankName == null || bankName.isBlank()) ? DEFAULT_BANK : bankName;
        BankStatementFormat format = formats.get(name.trim().toLowerCase());
        if (format == null) {
            throw new IllegalArgumentException("Unsupported bank '" + name + "'. Supported banks: "
                    + supportedBanks());
        }
        return format;
    }

    public java.util.List<String> supportedBanks() {
        return formats.values().stream().map(BankStatementFormat::getBankName).toList();
    }
}
