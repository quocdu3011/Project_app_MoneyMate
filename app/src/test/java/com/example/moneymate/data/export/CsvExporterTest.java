package com.example.moneymate.data.export;

import static org.junit.Assert.assertEquals;

import com.example.moneymate.domain.model.Transaction;
import com.example.moneymate.domain.model.enums.TransactionType;
import com.example.moneymate.util.DateUtils;

import org.junit.Test;

import java.io.IOException;
import java.io.StringWriter;
import java.time.LocalDate;
import java.util.Collections;

public class CsvExporterTest {
    @Test
    public void escapesQuotesAndFormulas() {
        assertEquals("", CsvExporter.escape(null));
        assertEquals("\"a, \"\"b\"\"\"", CsvExporter.escape("a, \"b\""));
        assertEquals("\"'=1+1\"", CsvExporter.escape("=1+1"));
    }

    @Test
    public void writesLargeAmountWithoutExponent() throws IOException {
        Transaction t = new Transaction();
        t.setType(TransactionType.EXPENSE);
        t.setAmount(25_000_000);
        t.setAccountId(1);
        t.setCategoryId(2);
        t.setNote("Tiền nhà");
        t.setDate(DateUtils.startOfDay(LocalDate.of(2026, 12, 1)));
        StringWriter w = new StringWriter();
        CsvExporter.write(w, Collections.singletonList(t), new java.util.HashMap<>(Collections.singletonMap(1L, "Ví")),
                Collections.singletonMap(2L, "Nhà ở"));
        assertEquals("01/12/2026,Chi tiêu,\"Nhà ở\",\"Ví\",,25000000,\"Tiền nhà\"",
                w.toString().split("\r\n")[1]);
    }
}
