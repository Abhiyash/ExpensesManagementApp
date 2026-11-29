package com.apm.expenses.service;

import com.apm.expenses.model.BankStatementDetails;
import com.apm.expenses.model.BankStatementFormat;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class StatementParserTest {

    private final StatementParser parser = new StatementParser();

    private BankStatementFormat hdfc() throws Exception {
        return new BankFormatRegistry().get("hdfc");
    }

    @Test
    void parsesHdfcStatementWithPaddedColumns() throws Exception {
        String csv = "  Date     ,Narration     ,Value Dat,Debit Amount       ,Credit Amount      ,Chq/Ref Number   ,Closing Balance\n"
                + " 01/05/24  ,UPI-PAYMENT ON CRED   ,01/05/24 ,       6615.00     ,          0.00     ,0000412276499103       ,    102787.89  \n"
                + "\n"
                + " 02/05/24  ,SALARY   ,02/05/24 ,0.00,\"1,50,000.00\",0000000000000002,252787.89\n";

        List<BankStatementDetails> rows = parser.parse(new StringReader(csv), hdfc());

        assertEquals(2, rows.size());
        BankStatementDetails first = rows.get(0);
        assertEquals(LocalDate.of(2024, 5, 1), first.getTransactionDate());
        assertEquals("UPI-PAYMENT ON CRED", first.getDescription());
        assertEquals(6615.00, first.getDebitAmount());
        assertEquals("0000412276499103", first.getRefNumber());
        assertEquals(102787.89, first.getClosingBalance());
        assertEquals(150000.00, rows.get(1).getCreditAmount());
    }

    @Test
    void newBankOnlyNeedsAFormatEntry() throws Exception {
        BankStatementFormat other = new BankStatementFormat();
        other.setBankName("OtherBank");
        other.setDelimiter(";");
        other.setDateFormat("yyyy-MM-dd");
        other.setColumns(Map.of("date", "Txn Date", "description", "Details", "debit", "Withdrawal", "credit", "Deposit"));
        String csv = "Deposit;Txn Date;Details;Withdrawal\n;2024-06-03;Coffee;120.50\n";

        List<BankStatementDetails> rows = parser.parse(new StringReader(csv), other);

        assertEquals(1, rows.size());
        assertEquals(LocalDate.of(2024, 6, 3), rows.get(0).getTransactionDate());
        assertEquals(120.50, rows.get(0).getDebitAmount());
        assertEquals(0.0, rows.get(0).getCreditAmount());
        assertFalse(rows.get(0).getRefNumber().isEmpty());
    }

    @Test
    void missingRequiredColumnGivesClearError() throws Exception {
        String csv = "Date,Something\n01/05/24,x\n";
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> parser.parse(new StringReader(csv), hdfc()));
        assertTrue(e.getMessage().contains("Narration"));
    }

    @Test
    void unknownBankIsRejected() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> new BankFormatRegistry().get("nobank"));
    }
}
