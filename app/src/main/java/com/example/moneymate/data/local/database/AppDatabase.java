package com.example.moneymate.data.local.database;

import android.content.Context;
import android.database.Cursor;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.example.moneymate.data.local.database.dao.AccountDao;
import com.example.moneymate.data.local.database.dao.BudgetDao;
import com.example.moneymate.data.local.database.dao.CategoryDao;
import com.example.moneymate.data.local.database.dao.DebtDao;
import com.example.moneymate.data.local.database.dao.GoalDao;
import com.example.moneymate.data.local.database.dao.RecurringTransactionDao;
import com.example.moneymate.data.local.database.dao.TransactionDao;
import com.example.moneymate.data.local.database.entity.AccountEntity;
import com.example.moneymate.data.local.database.entity.BudgetEntity;
import com.example.moneymate.data.local.database.entity.CategoryEntity;
import com.example.moneymate.data.local.database.entity.DebtEntity;
import com.example.moneymate.data.local.database.entity.GoalEntity;
import com.example.moneymate.data.local.database.entity.RecurringTransactionEntity;
import com.example.moneymate.data.local.database.entity.TransactionEntity;
import com.example.moneymate.data.local.preferences.UserPreferences;
import com.example.moneymate.util.Constants;

@Database(
    entities = {
        AccountEntity.class,
        CategoryEntity.class,
        TransactionEntity.class,
        BudgetEntity.class,
        RecurringTransactionEntity.class,
        GoalEntity.class,
        DebtEntity.class
    },
    version = AppDatabase.VERSION
)
@TypeConverters(Converters.class)
public abstract class AppDatabase extends RoomDatabase {
    public static final String DATABASE_NAME = "moneymate.db";
    public static final int VERSION = 3;

    // v2: ví đích cho chuyển khoản, bảng mục tiêu tiết kiệm.
    private static Migration migration1To2(Context context) {
        return new Migration(1, 2) {
            @Override
            public void migrate(@NonNull SupportSQLiteDatabase db) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN toAccountId INTEGER "
                        + "REFERENCES accounts(id) ON UPDATE NO ACTION ON DELETE SET NULL");
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_toAccountId ON transactions (toAccountId)");
                db.execSQL("CREATE TABLE IF NOT EXISTS goals (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                        + "name TEXT, targetAmount REAL NOT NULL, savedAmount REAL NOT NULL, "
                        + "deadline INTEGER, createdAt INTEGER NOT NULL)");
                // Bản 1.0 làm lệch số dư khi xóa hoặc chuyển khoản mà không để lại dấu vết để tính lại,
                // nên chỉ có thể nhắc người dùng đối chiếu.
                try (Cursor c = db.query("SELECT 1 FROM transactions LIMIT 1")) {
                    if (c.moveToFirst()) {
                        context.getSharedPreferences(UserPreferences.PREFS_NAME, Context.MODE_PRIVATE)
                                .edit().putBoolean(Constants.PREF_CHECK_BALANCES, true).commit();
                    }
                }
            }
        };
    }

    // v3: sổ nợ, số tiền riêng cho lịch định kỳ.
    public static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS debts (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "person TEXT, lent INTEGER NOT NULL, amount REAL NOT NULL, paid REAL NOT NULL, "
                    + "date INTEGER NOT NULL, dueDate INTEGER, note TEXT)");
            db.execSQL("ALTER TABLE transactions ADD COLUMN debtId INTEGER "
                    + "REFERENCES debts(id) ON UPDATE NO ACTION ON DELETE SET NULL");
            db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_debtId ON transactions (debtId)");
            db.execSQL("ALTER TABLE recurring_transactions ADD COLUMN amount REAL");
        }
    };

    public abstract AccountDao accountDao();
    public abstract CategoryDao categoryDao();
    public abstract TransactionDao transactionDao();
    public abstract BudgetDao budgetDao();
    public abstract RecurringTransactionDao recurringTransactionDao();
    public abstract GoalDao goalDao();
    public abstract DebtDao debtDao();

    public static AppDatabase create(Context context) {
        return Room.databaseBuilder(context, AppDatabase.class, DATABASE_NAME)
                .addMigrations(migration1To2(context), MIGRATION_2_3)
                .build();
    }
}
