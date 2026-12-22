# MoneyMate 💰

Ứng dụng quản lý tài chính cá nhân trên Android, giúp theo dõi thu chi, lập ngân sách và phân tích tài chính thông qua biểu đồ trực quan. Toàn bộ dữ liệu lưu cục bộ, không cần internet.

---

## Tính năng

- **Giao dịch**: thêm, sửa, xóa thu/chi/chuyển khoản; tìm kiếm không dấu, lọc theo loại
- **Tài khoản/Ví**: quản lý nhiều ví, số dư luôn khớp với lịch sử giao dịch
- **Danh mục**: 19 danh mục mặc định, tùy chỉnh tên, biểu tượng và màu
- **Ngân sách**: hạn mức theo tháng, cảnh báo khi chạm 80% và 100%, tự chép sang tháng mới
- **Báo cáo**: theo tuần/tháng/năm/tùy chọn, so với kỳ trước, nhận xét, dự báo, xuất CSV
- **Giao dịch định kỳ**: lặp theo ngày/tuần/tháng/năm, tự ghi bù kỳ bị lỡ; sửa số tiền, chu kỳ, kỳ tới và ngày kết thúc
- **Sổ nợ**: cho vay, đi vay, trả từng phần, hạn trả; không tính vào thu nhập và chi tiêu
- **Nhắc ghi chép**: thông báo mỗi ngày vào giờ tự chọn, bỏ qua nếu hôm nay đã ghi
- **Mục tiêu tiết kiệm**: theo dõi tiến độ và số tiền cần để dành mỗi tháng
- **Bảo mật**: khóa bằng PIN, vân tay hoặc khuôn mặt
- **Sao lưu**: sao lưu và khôi phục toàn bộ dữ liệu qua tệp
- **Giao diện**: Material Design 3, sáng và tối

---

## Công nghệ

| Thành phần | Công nghệ |
|------------|-----------|
| Ngôn ngữ | Java (JDK 17) |
| Build config | Kotlin DSL (`build.gradle.kts`) |
| UI | XML Layouts + View Binding + Material 3 |
| Kiến trúc | MVVM + Clean Architecture |
| Database | Room (SQLite) + RxJava 3 |
| DI | Hilt (Dagger) |
| Navigation | Navigation Component |
| Biểu đồ | MPAndroidChart |
| Background | WorkManager |
| Min SDK | API 26 (Android 8.0) |

---

## Kiến trúc

```
app/
└── java/com/example/moneymate/
    ├── data/               # Tầng dữ liệu
    │   ├── local/          # Room DB, DAOs, Entities, SharedPrefs
    │   ├── mapper/         # Entity ↔ Domain mapping
    │   └── repository/     # Repository implementations
    ├── di/                 # Hilt modules
    ├── domain/             # Tầng nghiệp vụ
    │   ├── model/          # POJO models + enums
    │   └── repository/     # Repository interfaces
    ├── presentation/       # Tầng giao diện
    │   ├── adapter/        # RecyclerView adapters
    │   └── screen/         # Fragments + ViewModels
    ├── util/               # Tiện ích
    └── worker/             # WorkManager workers
```

---

## Cài đặt & Chạy

### Yêu cầu
- Android Studio Hedgehog (2023.1.1) trở lên
- JDK 17
- Android SDK API 26+

### Các bước

```bash
# 1. Clone hoặc mở project trong Android Studio
# 2. Sync Gradle
File → Sync Project with Gradle Files

# 3. Build
./gradlew assembleDebug

# 4. Chạy trên thiết bị/emulator
./gradlew installDebug
```

---

## Cơ sở dữ liệu

| Bảng | Mô tả |
|------|-------|
| `accounts` | Tài khoản/ví của người dùng |
| `categories` | Danh mục thu/chi |
| `transactions` | Giao dịch thu/chi/chuyển khoản |
| `budgets` | Ngân sách theo tháng |
| `recurring_transactions` | Giao dịch định kỳ |
| `goals` | Mục tiêu tiết kiệm |
| `debts` | Khoản cho vay và đi vay |

---

## Màn hình chính

| Màn hình | Mô tả |
|----------|-------|
| Home | Tổng quan số dư, giao dịch gần đây |
| Giao dịch | Danh sách, tìm kiếm, lọc |
| Thêm giao dịch | Form nhập thu/chi/chuyển khoản |
| Ngân sách | Hạn mức chi tiêu theo danh mục |
| Báo cáo | Biểu đồ tròn, cột theo tháng |
| Tài khoản | Quản lý ví/tài khoản |
| Danh mục | Quản lý danh mục |
| Sổ nợ | Khoản phải thu, phải trả |
| Cài đặt | Theme, bảo mật, tiền tệ |

---

## Tài liệu

- [Báo cáo rà soát và nâng cấp 2.0](BAO_CAO_NANG_CAP.md)
- [Thiết kế hệ thống](THIET_KE_HE_THONG.md) — Kiến trúc, ERD, wireframes, tech stack đầy đủ

---

## Giấy phép

Dự án học tập — Bài tập lớn môn Lập trình Android.
