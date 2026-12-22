package com.example.moneymate.data.local.database;

import android.content.Context;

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
import com.example.moneymate.data.local.database.dao.GoalDao;
import com.example.moneymate.data.local.database.dao.RecurringTransactionDao;
import com.example.moneymate.data.local.database.dao.TransactionDao;
import com.example.moneymate.data.local.database.entity.AccountEntity;
import com.example.moneymate.data.local.database.entity.BudgetEntity;
import com.example.moneymate.data.local.database.entity.CategoryEntity;
import com.example.moneymate.data.local.database.entity.GoalEntity;
import com.example.moneymate.data.local.database.entity.RecurringTransactionEntity;
import com.example.moneymate.data.local.database.entity.TransactionEntity;

@Database(
    entities = {
        AccountEntity.class,
        CategoryEntity.class,
        TransactionEntity.class,
        BudgetEntity.class,
        RecurringTransactionEntity.class,
        GoalEntity.class
    },
    version = AppDatabase.VERSION
)
@TypeConverters(Converters.class)
public abstract class AppDatabase extends RoomDatabase {
    public static final String DATABASE_NAME = "moneymate.db";
    public static final int VERSION = 2;

    // v2: ví đích cho chuyển khoản, bảng mục tiêu tiết kiệm.
    private static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE transactions ADD COLUMN toAccountId INTEGER "
                    + "REFERENCES accounts(id) ON UPDATE NO ACTION ON DELETE SET NULL");
            db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_toAccountId ON transactions (toAccountId)");
            db.execSQL("CREATE TABLE IF NOT EXISTS goals (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "name TEXT, targetAmount REAL NOT NULL, savedAmount REAL NOT NULL, "
                    + "deadline INTEGER, createdAt INTEGER NOT NULL)");
        }
    };

    public abstract AccountDao accountDao();
    public abstract CategoryDao categoryDao();
    public abstract TransactionDao transactionDao();
    public abstract BudgetDao budgetDao();
    public abstract RecurringTransactionDao recurringTransactionDao();
    public abstract GoalDao goalDao();

    public static AppDatabase create(Context context) {
        return Room.databaseBuilder(context, AppDatabase.class, DATABASE_NAME)
                .addMigrations(MIGRATION_1_2)
                .build();
    }
}
