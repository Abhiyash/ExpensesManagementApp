package com.apm.expenses.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Map;

/**
 * Describes how a bank's CSV statement is laid out. To support a new bank, add one entry
 * to bank-formats.json: no code changes are needed.
 */
@Getter
@Setter
@NoArgsConstructor
public class BankStatementFormat {
    public static final String DATE = "date";
    public static final String DESCRIPTION = "description";
    public static final String DEBIT = "debit";
    public static final String CREDIT = "credit";
    public static final String REF_NUMBER = "refNumber";
    public static final String BALANCE = "balance";

    private String bankName;
    private String delimiter = ",";
    private String dateFormat;
    /** Maps the fields we need to the header names used in the bank's CSV. */
    private Map<String, String> columns;
}
