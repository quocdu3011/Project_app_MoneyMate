# Báo cáo rà soát và nâng cấp MoneyMate 1.0 → 2.0

Ngày 22/12/2026, nhánh `nang-cap-app`.

## 1. Lỗi tìm thấy ở bản 1.0

### Sai số tiền

| Lỗi | Hậu quả | Đã xử lý |
|---|---|---|
| Xóa giao dịch không hoàn lại số dư | Tổng số dư lệch dần, không tự sửa được | Thêm, sửa, xóa đều cập nhật số dư trong cùng một transaction của database |
| Chuyển khoản chỉ trừ ví nguồn | Tiền biến mất khỏi tổng tài sản | Có ví nhận, cộng và trừ cùng lúc |
| Ngân sách tạo sau khi đã chi bắt đầu từ 0 | Báo còn tiền dù đã vượt | Số đã chi luôn tính từ giao dịch |
| Khoản chi của tháng trước cộng vào ngân sách tháng này | Sai cả hai tháng | Tính theo ngày của giao dịch |
| Lưu giao dịch và cập nhật số dư là hai bước rời | Đóng ứng dụng giữa chừng gây lệch | Một transaction, lỗi thì hoàn tác toàn bộ |

### Mất dữ liệu và bảo mật

| Lỗi | Hậu quả | Đã xử lý |
|---|---|---|
| `fallbackToDestructiveMigration` | Đổi cấu trúc database là xóa sạch dữ liệu người dùng | Migration 1 → 2, đã thử nâng cấp trên 620 giao dịch |
| Khóa PIN và vân tay chỉ lưu cài đặt, không có màn hình khóa | Bật khóa nhưng ai cũng mở được | Màn hình khóa, tự khóa lại sau 30 giây rời ứng dụng, chặn chụp màn hình |
| PIN băm SHA-256 không salt | Dò ra tức thì | PBKDF2 có salt, sai 5 lần thì chờ; PIN cũ vẫn dùng được |

### Chức năng không hoạt động

- Giao dịch định kỳ có worker nhưng không có chỗ nào để tạo lịch. Worker cũng bỏ các kỳ bị lỡ và ngày kết thúc.
- Không sửa được giao dịch, tài khoản, ngân sách, danh mục. Màn hình danh mục không có đường vào.
- Lần thứ hai mở hộp thoại thêm tài khoản hoặc ngân sách, nó tự đóng ngay.
- Giao diện Sáng/Tối mất sau khi khởi động lại. Chọn USD không có tác dụng.
- Đổi tháng nhanh ở Báo cáo và Ngân sách làm số liệu tháng cũ ghi đè tháng mới.
- `gradle.properties` trỏ cứng tới JDK trên Linux nên không build được trên máy khác.

## 2. So sánh với thị trường

| Tính năng | Money Lover | Sổ Thu Chi MISA | Cashew | MoneyMate 1.0 | MoneyMate 2.0 |
|---|---|---|---|---|---|
| Ngân sách theo danh mục, có cảnh báo | Có | Có | Có ngân sách | Số liệu sai | Có, mốc 80% và 100% |
| Giao dịch định kỳ | Nhắc nhở | Có | Có | Không dùng được | Có |
| Mục tiêu tiết kiệm | Có | Không thấy nêu | Có | Không | Có |
| So sánh với kỳ trước | Có | Không thấy nêu | Không thấy nêu | Không | Có |
| Khóa ứng dụng | Face ID/Touch ID | Không thấy nêu | Sinh trắc học | Không hoạt động | PIN và sinh trắc học |
| Xuất tệp | Premium | Excel, PDF | Không thấy nêu | Không | CSV |
| Sao lưu | Đồng bộ | Đồng bộ | Google Drive | Không | Ra tệp |
| Theo dõi nợ | Có | Có, tính lãi | Có | Không | Chưa |
| Nhập bằng ảnh hóa đơn, giọng nói | Có | Có | Không thấy nêu | Không | Chưa |
| Liên kết ngân hàng | Trả phí | Có | Không thấy nêu | Không | Không |
| Giá trọn đời | 599.000đ | 599.000đ | Có gói Pro | Miễn phí | Miễn phí |

"Không thấy nêu" nghĩa là trang giới thiệu không nhắc tới, không khẳng định ứng dụng không có.

**Định vị đề xuất:** không chạy đua liên kết ngân hàng. Điểm mạnh của MoneyMate là chạy hoàn toàn ngoại tuyến, không quảng cáo, không cần tài khoản, tìm kiếm tiếng Việt không dấu và báo cáo có nhận xét sẵn.

## 3. Màn hình Báo cáo mới

- Xem theo tuần, tháng, năm hoặc khoảng ngày tùy chọn.
- Thu, chi, chênh lệch, tỷ lệ tiết kiệm và phần trăm so với kỳ trước. Kỳ đang diễn ra chỉ so với cùng số ngày của kỳ trước, ví dụ 01–22/12 so với 01–22/11.
- Nhận xét tự động: chi tăng hay giảm, danh mục tăng nhiều nhất, danh mục chiếm trên 40%, cảnh báo chi vượt thu.
- Chi trung bình mỗi ngày, số giao dịch, ngày chi nhiều nhất, dự báo chi cuối kỳ.
- Biểu đồ cột thu và chi theo ngày hoặc theo tháng.
- Biểu đồ tròn và danh sách danh mục cho cả thu lẫn chi. Bấm vào danh mục để xem đúng các giao dịch của kỳ đó.
- 5 khoản chi lớn nhất, chi theo tài khoản, xuất CSV mở được bằng Excel.

Dự báo trong tháng = đã chi + mức chi trung vị mỗi ngày × số ngày còn lại. Dùng trung vị để tiền nhà trả một lần không bị nhân lên cả tháng.

## 4. Hiệu suất

| Chỉ số (bản release) | 1.0 | 2.0 |
|---|---|---|
| Kích thước APK | 8,9 MB | 2,6 MB |
| Khởi động nguội, trung vị 16 lần trên máy ảo | ~1.270 ms | ~1.110 ms |

- Bật R8 và thu gọn tài nguyên. Bỏ 6 thư viện không dùng: Lottie, Glide, OpenCSV, Security Crypto, Splash Screen, CardView.
- Trang chủ chỉ đọc 10 giao dịch thay vì toàn bộ bảng. Tổng thu chi do SQLite cộng.
- Màn hình thêm và xem chi tiết không còn tải toàn bộ giao dịch.

## 5. Kiểm thử

- Unit test: kỳ báo cáo, dự báo, lịch lặp ngày 31, PIN, CSV, cảnh báo ngân sách, tìm kiếm không dấu.
- 6 test database chạy trên máy ảo Android: số dư, chuyển khoản, hoàn tác khi lỗi, ngân sách, lịch định kỳ, truy vấn báo cáo.
- Chạy tay trên máy ảo: nâng cấp từ 1.0, thêm/sửa/xóa, chuyển khoản, sao lưu, khôi phục (tệp hỏng bị từ chối), khóa PIN, giao diện tối, bản release đã qua R8.

**Chưa kiểm tra:** mở khóa bằng vân tay hoặc khuôn mặt, thông báo của worker chạy nền, máy thật, máy Android 8–14.

## 6. Hạn chế và việc nên làm tiếp

1. Tiền đang lưu bằng `double`. Với VND không sao; nếu hỗ trợ USD nghiêm túc nên chuyển sang số nguyên theo đơn vị nhỏ nhất.
2. Quên PIN thì chỉ còn cách xóa dữ liệu ứng dụng. Nên sao lưu trước khi bật khóa.
3. Tệp sao lưu và database chưa mã hóa.
4. Tính năng nên thêm, theo thứ tự: widget màn hình chính, xuất PDF, quét hóa đơn.
5. Khoảng 170 chuỗi còn viết thẳng trong layout, cần chuyển sang `strings.xml` trước khi làm bản tiếng Anh.
6. Android Gradle Plugin 8.7.0 chưa hỗ trợ chính thức `compileSdk 36`, nên nâng cấp.
7. Trước khi lên Google Play cần đổi `com.example.moneymate` sang mã ứng dụng riêng và tạo khóa ký.

## 7. Bản 2.1

**Tính năng:** đầu mỗi tháng, ngân sách tháng trước được chép sang nếu tháng mới chưa có ngân sách nào. Chỉ chép một lần mỗi tháng, nên ngân sách đã xóa không tự quay lại.

**Lỗi đã sửa**
- Số dư lệch từ 1.0: không thể tính lại tự động vì bản cũ không lưu dấu vết. Khi nâng cấp, ứng dụng nhắc người dùng đối chiếu.
- Hộp thoại sửa ví, ngân sách, danh mục không còn lưu nhầm thành mục mới khi tiến trình bị khởi tạo lại.
- Đổi hoặc tắt khóa phải nhập PIN hiện tại.
- Xoay màn hình khi nhập hoặc sửa giao dịch không mất dữ liệu.
- Danh mục và tài khoản xếp theo bảng chữ cái tiếng Việt.
- Thời gian chờ khi sai PIN không bỏ qua được bằng cách chỉnh giờ máy.
- Trang chủ tự chuyển sang tháng mới.
- Bấm ngân sách đang bị xóa không còn làm văng ứng dụng.

## 8. Bản 2.2

- **Sửa lịch định kỳ:** đổi số tiền, chu kỳ, kỳ tới, ngày kết thúc. Chỉ áp dụng cho các kỳ sắp tới, giao dịch đã ghi giữ nguyên.
- **Nhắc ghi chép:** chọn giờ trong Cài đặt. Không nhắc nếu hôm nay đã tự ghi giao dịch; giao dịch định kỳ tự sinh không được tính.
- **Sổ nợ:** ghi khoản cho vay và đi vay, thu hoặc trả từng phần, hạn trả. Tiền ra vào ví là loại giao dịch riêng nên số dư đúng mà báo cáo thu chi không bị sai. Nợ có từ trước có thể ghi mà không đổi số dư ví.
- **Database v3:** thêm bảng `debts`, cột `transactions.debtId` và `recurring_transactions.amount`.

**Giới hạn:** chưa nhắc khi khoản nợ đến hạn; tiền lãi ghi thành giao dịch riêng; muốn đổi ví hoặc danh mục của lịch định kỳ thì dừng rồi tạo lại.

Khi build, chạy `assembleRelease` và `lintDebug` thành hai lệnh riêng: chạy chung có thể làm lint báo lỗi thiếu tệp.

## Nguồn

- [Money Lover trên App Store](https://apps.apple.com/vn/app/id486312413?l=vi)
- [Sổ Thu Chi MISA trên App Store](https://apps.apple.com/vn/app/id865818973?l=vi)
- [Cashew trên GitHub](https://github.com/jameskokoska/Cashew)
