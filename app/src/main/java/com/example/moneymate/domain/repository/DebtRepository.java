package com.example.moneymate.domain.repository;

import androidx.annotation.Nullable;

import com.example.moneymate.domain.model.Debt;

import java.util.List;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;

public interface DebtRepository {
    Flowable<List<Debt>> getAll();

    /** accountId null: khoản nợ có từ trước, chỉ ghi sổ chứ không đổi số dư ví. */
    Completable insert(Debt debt, @Nullable Long accountId);

    /** Sửa cả giao dịch vay ban đầu nếu có, để số dư ví khớp với số tiền mới. */
    Completable update(Debt debt);

    Completable repay(Debt debt, double amount, long accountId, long date);

    /** withTransactions: xóa luôn các giao dịch của khoản nợ và hoàn lại số dư ví. */
    Completable delete(Debt debt, boolean withTransactions);
}
