package com.example.moneymate.data.export;

import android.content.Context;
import android.net.Uri;

import com.example.moneymate.domain.model.Account;
import com.example.moneymate.domain.model.Category;
import com.example.moneymate.domain.model.Transaction;
import com.example.moneymate.domain.model.enums.TransactionType;
import com.example.moneymate.domain.repository.AccountRepository;
import com.example.moneymate.domain.repository.CategoryRepository;
import com.example.moneymate.domain.repository.TransactionRepository;
import com.example.moneymate.util.DateUtils;

import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.inject.Inject;

import dagger.hilt.android.qualifiers.ApplicationContext;
import io.reactivex.rxjava3.core.Single;

public class CsvExporter {
    private final Context context;
    private final TransactionRepository transactions;
    private final AccountRepository accounts;
    private final CategoryRepository categories;

    @Inject
    public CsvExporter(@ApplicationContext Context context, TransactionRepository transactions,
                       AccountRepository accounts, CategoryRepository categories) {
        this.context = context;
        this.transactions = transactions;
        this.accounts = accounts;
        this.categories = categories;
    }

    /** Trả về số giao dịch đã ghi. */
    public Single<Integer> export(Uri uri, long start, long end) {
        return Single.zip(transactions.getTransactionsByDateRange(start, end),
                accounts.getAllAccounts().firstOrError(), categories.getAllCategories().firstOrError(),
                (list, accountList, categoryList) -> {
                    Map<Long, String> accountNames = new HashMap<>();
                    for (Account a : accountList) accountNames.put(a.getId(), a.getName());
                    Map<Long, String> categoryNames = new HashMap<>();
                    for (Category c : categoryList) categoryNames.put(c.getId(), c.getName());
                    try (OutputStream out = context.getContentResolver().openOutputStream(uri, "wt")) {
                        if (out == null) throw new IOException("Không mở được tệp");
                        write(new OutputStreamWriter(out, StandardCharsets.UTF_8), list, accountNames, categoryNames);
                    }
                    return list.size();
                });
    }

    static void write(Writer w, List<Transaction> list, Map<Long, String> accounts,
                      Map<Long, String> categories) throws IOException {
        w.write('\uFEFF'); // để Excel nhận đúng tiếng Việt
        w.write("Ngày,Loại,Danh mục,Tài khoản,Đến tài khoản,Số tiền,Ghi chú\r\n");
        for (Transaction t : list) {
            w.write(String.join(",",
                    DateUtils.formatDate(t.getDate()),
                    t.getType() == TransactionType.INCOME ? "Thu nhập"
                            : t.getType() == TransactionType.EXPENSE ? "Chi tiêu" : "Chuyển khoản",
                    escape(categories.get(t.getCategoryId())),
                    escape(accounts.get(t.getAccountId())),
                    escape(accounts.get(t.getToAccountId())),
                    BigDecimal.valueOf(t.getAmount()).stripTrailingZeros().toPlainString(),
                    escape(t.getNote())));
            w.write("\r\n");
        }
        w.flush();
    }

    static String escape(String s) {
        if (s == null || s.isEmpty()) return "";
        // Excel chạy ô bắt đầu bằng các ký tự này như công thức.
        if ("=+-@\t\r".indexOf(s.charAt(0)) >= 0) s = "'" + s;
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
