package com.example.moneymate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.moneymate.data.BudgetRollover;
import com.example.moneymate.data.local.database.AppDatabase;
import com.example.moneymate.data.local.database.entity.AccountEntity;
import com.example.moneymate.data.local.database.entity.CategoryEntity;
import com.example.moneymate.data.local.preferences.UserPreferences;
import com.example.moneymate.data.repository.BudgetRepositoryImpl;
import com.example.moneymate.data.repository.CategoryRepositoryImpl;
import com.example.moneymate.data.repository.RecurringTransactionRepositoryImpl;
import com.example.moneymate.data.repository.TransactionRepositoryImpl;
import com.example.moneymate.domain.model.Budget;
import com.example.moneymate.domain.model.RecurringTransaction;
import com.example.moneymate.domain.model.Transaction;
import com.example.moneymate.domain.model.enums.AccountType;
import com.example.moneymate.domain.model.enums.Frequency;
import com.example.moneymate.domain.model.enums.TransactionType;
import com.example.moneymate.util.DateUtils;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.time.LocalDate;

@RunWith(AndroidJUnit4.class)
public class DatabaseTest {
    private AppDatabase db;
    private TransactionRepositoryImpl transactions;
    private long cash;
    private long bank;
    private long food;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class).build();
        transactions = new TransactionRepositoryImpl(db.transactionDao());
        cash = account("Tiền mặt");
        bank = account("Ngân hàng");
        CategoryEntity c = new CategoryEntity();
        c.setName("Ăn uống");
        c.setType(TransactionType.EXPENSE);
        food = db.categoryDao().insert(c).blockingGet();
    }

    @After
    public void tearDown() {
        db.close();
    }

    private long account(String name) {
        AccountEntity a = new AccountEntity();
        a.setName(name);
        a.setType(AccountType.CASH);
        a.setBalance(1000);
        return db.accountDao().insert(a).blockingGet();
    }

    private double balance(long id) {
        return db.accountDao().getAllAccounts().blockingFirst().stream()
                .filter(a -> a.getId() == id).findFirst().get().getBalance();
    }

    private Transaction tx(TransactionType type, double amount, LocalDate date) {
        Transaction t = new Transaction();
        t.setType(type);
        t.setAmount(amount);
        t.setAccountId(cash);
        t.setDate(DateUtils.startOfDay(date));
        if (type == TransactionType.EXPENSE) t.setCategoryId(food);
        if (type == TransactionType.TRANSFER) t.setToAccountId(bank);
        return t;
    }

    @Test
    public void balanceFollowsInsertUpdateDelete() {
        Transaction t = tx(TransactionType.EXPENSE, 300, LocalDate.now());
        t.setId(transactions.insert(t).blockingGet());
        assertEquals(700, balance(cash), 0);

        t.setType(TransactionType.INCOME);
        t.setAmount(50);
        t.setAccountId(bank);
        transactions.update(t).blockingAwait();
        assertEquals(1000, balance(cash), 0);
        assertEquals(1050, balance(bank), 0);

        transactions.delete(t).blockingAwait();
        transactions.delete(t).blockingAwait(); // xóa lại lần hai không hoàn tiền hai lần
        assertEquals(1000, balance(bank), 0);
    }

    @Test
    public void transferMovesMoneyBetweenAccounts() {
        Transaction t = tx(TransactionType.TRANSFER, 400, LocalDate.now());
        t.setId(transactions.insert(t).blockingGet());
        assertEquals(600, balance(cash), 0);
        assertEquals(1400, balance(bank), 0);
        transactions.delete(t).blockingAwait();
        assertEquals(1000, balance(cash), 0);
        assertEquals(1000, balance(bank), 0);
    }

    @Test
    public void failedInsertLeavesBalanceUntouched() {
        Transaction t = tx(TransactionType.EXPENSE, 300, LocalDate.now());
        t.setCategoryId(9999); // vi phạm khóa ngoại
        assertTrue(transactions.insert(t).ignoreElement().materialize().blockingGet().isOnError());
        assertEquals(1000, balance(cash), 0);
    }

    @Test
    public void budgetSpentUsesTransactionMonth() {
        BudgetRepositoryImpl budgets = new BudgetRepositoryImpl(db.budgetDao());
        transactions.insert(tx(TransactionType.EXPENSE, 100, LocalDate.of(2026, 11, 30))).blockingGet();
        transactions.insert(tx(TransactionType.EXPENSE, 200, LocalDate.of(2026, 12, 1))).blockingGet();
        Budget b = new Budget();
        b.setCategoryId(food);
        b.setAmount(500);
        b.setMonth(11);
        b.setYear(2026);
        budgets.insert(b).blockingGet(); // tạo sau khi đã chi vẫn phải tính đủ
        assertEquals(100, budgets.getBudgetsByMonthYear(11, 2026).blockingFirst().get(0).getSpent(), 0);
    }

    private Budget budget(int month, double amount) {
        Budget b = new Budget();
        b.setCategoryId(food);
        b.setAmount(amount);
        b.setMonth(month);
        b.setYear(2026);
        return b;
    }

    @Test
    public void budgetsRollOverOncePerMonth() {
        BudgetRepositoryImpl budgets = new BudgetRepositoryImpl(db.budgetDao());
        Context context = ApplicationProvider.getApplicationContext();
        UserPreferences preferences = new UserPreferences(context);
        preferences.setBudgetRolledMonth(0);
        BudgetRollover rollover = new BudgetRollover(budgets, preferences);
        budgets.insert(budget(9, 300)).blockingGet();
        budgets.insert(budget(10, 500)).blockingGet();
        transactions.insert(tx(TransactionType.EXPENSE, 100, LocalDate.of(2026, 10, 5))).blockingGet();

        rollover.run(LocalDate.of(2026, 11, 1)).blockingAwait();
        Budget november = budgets.getBudgetsByMonthYear(11, 2026).blockingFirst().get(0);
        assertEquals(500, november.getAmount(), 0); // lấy tháng gần nhất
        assertEquals(0, november.getSpent(), 0);

        // Đã xóa thì không tự chép lại, kể cả sang tháng sau.
        budgets.delete(november).blockingAwait();
        rollover.run(LocalDate.of(2026, 11, 20)).blockingAwait();
        assertTrue(budgets.getBudgetsByMonthYear(11, 2026).blockingFirst().isEmpty());
        rollover.run(LocalDate.of(2026, 12, 1)).blockingAwait();
        assertTrue(budgets.getBudgetsByMonthYear(12, 2026).blockingFirst().isEmpty());
        preferences.setBudgetRolledMonth(0);
    }

    @Test
    public void rolloverKeepsBudgetsAlreadySet() {
        BudgetRepositoryImpl budgets = new BudgetRepositoryImpl(db.budgetDao());
        budgets.insert(budget(11, 500)).blockingGet();
        budgets.insert(budget(12, 900)).blockingGet();
        budgets.copyLatestTo(12, 2026, 0).blockingAwait();
        assertEquals(1, budgets.getBudgetsByMonthYear(12, 2026).blockingFirst().size());
        assertEquals(900, budgets.getBudgetsByMonthYear(12, 2026).blockingFirst().get(0).getAmount(), 0);
    }

    @Test
    public void namesSortInVietnameseOrder() {
        for (String name : new String[]{"Đầu tư", "Zoo", "Di chuyển"}) {
            CategoryEntity c = new CategoryEntity();
            c.setName(name);
            c.setType(TransactionType.EXPENSE);
            db.categoryDao().insert(c).blockingGet();
        }
        StringBuilder names = new StringBuilder();
        new CategoryRepositoryImpl(db.categoryDao()).getAllCategories().blockingFirst()
                .forEach(c -> names.append(c.getName()).append(','));
        assertEquals("Ăn uống,Di chuyển,Đầu tư,Zoo,", names.toString());
    }

    @Test
    public void recurringCatchesUpMissedPeriodsOnce() {
        RecurringTransactionRepositoryImpl recurring = new RecurringTransactionRepositoryImpl(
                db, db.recurringTransactionDao(), db.transactionDao());
        LocalDate start = LocalDate.of(2026, 9, 30);
        Transaction t = tx(TransactionType.EXPENSE, 10, start);
        long id = transactions.insert(t).blockingGet();
        long next = DateUtils.nextOccurrence(t.getDate(), Frequency.MONTHLY, t.getDate());
        recurring.insert(new RecurringTransaction(0, id, Frequency.MONTHLY, t.getDate(), null, next, true)).blockingGet();

        long until = DateUtils.endOfDay(LocalDate.of(2026, 12, 22));
        assertEquals(2, recurring.processDue(until).blockingGet().size()); // 30/10 và 30/11
        assertEquals(0, recurring.processDue(until).blockingGet().size());
        assertEquals(970, balance(cash), 0);
        assertEquals(LocalDate.of(2026, 12, 30),
                DateUtils.toLocalDate(recurring.getActive().blockingFirst().get(0).nextOccurrence));
    }

    @Test
    public void reportQueries() {
        LocalDate day = LocalDate.of(2026, 12, 5);
        transactions.insert(tx(TransactionType.EXPENSE, 30, day)).blockingGet();
        transactions.insert(tx(TransactionType.EXPENSE, 70, day)).blockingGet();
        transactions.insert(tx(TransactionType.INCOME, 500, day)).blockingGet();
        transactions.insert(tx(TransactionType.TRANSFER, 999, day)).blockingGet();
        long start = DateUtils.getStartOfMonth(12, 2026), end = DateUtils.getEndOfMonth(12, 2026);
        assertEquals("2026-12-05", transactions.getDailyTotals(start, end).blockingFirst().get(0).day);
        assertEquals(100, transactions.getDailyTotals(start, end).blockingFirst().get(0).expense, 0);
        assertEquals(500, transactions.getDailyTotals(start, end).blockingFirst().get(0).income, 0);
        assertEquals(70, transactions.getTopExpenses(start, end, 1).blockingFirst().get(0).getAmount(), 0);
        assertEquals(100, transactions.getExpenseByAccount(start, end).blockingFirst().get(0).total, 0);
        assertEquals(3, transactions.getCategoryTotals(start, end).blockingFirst().size());
        assertNull(db.transactionDao().findById(12345));
    }
}
