package com.example.moneymate.data.export;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;

import com.example.moneymate.data.local.database.AppDatabase;
import com.example.moneymate.data.local.preferences.UserPreferences;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

import javax.inject.Inject;

import dagger.hilt.android.qualifiers.ApplicationContext;
import io.reactivex.rxjava3.core.Completable;

/** Sao lưu và khôi phục toàn bộ database dưới dạng một tệp SQLite. */
public class BackupManager {
    private final Context context;
    private final AppDatabase database;
    private final UserPreferences preferences;

    @Inject
    public BackupManager(@ApplicationContext Context context, AppDatabase database,
                         UserPreferences preferences) {
        this.context = context;
        this.database = database;
        this.preferences = preferences;
    }

    public Completable backup(Uri uri) {
        return Completable.fromAction(() -> {
            // Dồn WAL vào tệp chính, nếu không bản sao sẽ thiếu các thay đổi mới nhất.
            try (Cursor c = database.getOpenHelper().getWritableDatabase().query("PRAGMA wal_checkpoint(TRUNCATE)")) {
                if (c.moveToFirst() && c.getInt(0) != 0) throw new IOException("Dữ liệu đang bận, hãy thử lại");
            }
            try (InputStream in = new FileInputStream(databaseFile());
                 OutputStream out = context.getContentResolver().openOutputStream(uri, "wt")) {
                if (out == null) throw new IOException("Không mở được tệp");
                copy(in, out);
            }
        });
    }

    /** Sau khi hoàn tất phải khởi động lại tiến trình vì database hiện tại đã bị đóng. */
    public Completable restore(Uri uri) {
        return Completable.fromAction(() -> {
            File incoming = new File(context.getDatabasePath("x").getParentFile(), "restore.tmp");
            try {
                try (InputStream in = context.getContentResolver().openInputStream(uri);
                     OutputStream out = new FileOutputStream(incoming)) {
                    if (in == null) throw new IOException("Không mở được tệp");
                    copy(in, out);
                }
                validate(incoming);
                database.close();
                File current = databaseFile();
                // Đóng database đã dồn WAL; xóa tệp phụ để không trộn với dữ liệu mới.
                new File(current.getPath() + "-wal").delete();
                new File(current.getPath() + "-shm").delete();
                Files.move(incoming.toPath(), current.toPath(),
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                preferences.setBudgetRolledMonth(0); // bản sao lưu có thể chưa có ngân sách tháng này
            } finally {
                SQLiteDatabase.deleteDatabase(incoming); // xóa cả tệp -wal, -shm, -journal
            }
        });
    }

    private void validate(File file) throws IOException {
        // Trình xử lý lỗi rỗng: mặc định Android sẽ xóa tệp hỏng và ghi log.
        try (SQLiteDatabase db = SQLiteDatabase.openDatabase(file.getPath(), null,
                SQLiteDatabase.OPEN_READWRITE, broken -> { })) {
            int version = db.getVersion();
            if (version < 1 || version > AppDatabase.VERSION) {
                throw new IOException("Bản sao lưu thuộc phiên bản ứng dụng khác");
            }
            try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name IN "
                    + "('transactions', 'accounts', 'categories', 'budgets', 'recurring_transactions', "
                    + "'room_master_table')", null)) {
                c.moveToFirst();
                if (c.getInt(0) != 6) throw new IOException("Tệp không phải bản sao lưu MoneyMate");
            }
            try (Cursor c = db.rawQuery("PRAGMA integrity_check", null)) {
                if (!c.moveToFirst() || !"ok".equals(c.getString(0))) throw new IOException("Tệp sao lưu bị hỏng");
            }
        } catch (android.database.SQLException e) {
            throw new IOException("Tệp không phải bản sao lưu MoneyMate", e);
        }
    }

    private File databaseFile() {
        return context.getDatabasePath(AppDatabase.DATABASE_NAME);
    }

    private static void copy(InputStream in, OutputStream out) throws IOException {
        byte[] buffer = new byte[16 * 1024];
        for (int n; (n = in.read(buffer)) > 0; ) out.write(buffer, 0, n);
    }
}
