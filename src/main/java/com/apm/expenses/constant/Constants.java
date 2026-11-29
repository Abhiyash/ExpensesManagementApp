package com.apm.expenses.constant;

import java.util.List;

public class Constants {
    /** Folder where uploads and reports are kept. Override with the EXPENSES_APP_FILES_PATH environment variable. */
    public static final String APP_FILES_PATH = System.getenv("EXPENSES_APP_FILES_PATH") != null
            ? System.getenv("EXPENSES_APP_FILES_PATH")
            : System.getProperty("user.home") + "/ExpenseManagementAppFiles";
    public static final String INPUT_FILE = "input_files";
    public static final String OUTPUT_FILE = "output_files";
    public static final List<String> categoryName = List.of("Wants","Investments","Needs");
    public static final List<String> nextMonthExpense = List.of("NextMonthExpenses");
    public static final List<String> salaryDescription = List.of("MODER SOLUTIONS INDIA PVT LTD-SALARY","ACCENTURE SOLUTIONS PVT LTD");
}
