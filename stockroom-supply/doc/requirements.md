# ĐÁNH GIÁ CHẤT LƯỢNG KỸ NĂNG — AI-DRIVEN SOFTWARE DEVELOPMENT

**HACKATHON 01 — Đề bài số 09 — Thời gian: 150 phút**

## Yêu cầu chung

- Làm bài cá nhân trên Windows hoặc macOS.
- Công cụ: Java 17, MySQL 8, Node.js 18+, Antigravity IDE, Git, trình duyệt web, tài khoản GitHub. Không cần cài Gradle: dùng `gradlew` có sẵn trong `backend/` (lần chạy đầu cần Internet để tải Gradle và thư viện).
- Mức AI: **AI-2**. Được dùng Antigravity IDE để làm bài. Bạn tự chọn cách viết quy ước, đặc tả, kế hoạch và cách giao việc cho agent, miễn đạt đủ yêu cầu và tiêu chí chấm bên dưới. Được dùng Phụ lục 1 và Phụ lục 2. Không sao chép bài của người khác.
- Tạo repository trên GitHub cá nhân theo cú pháp `[Tên Lớp]_AIDD_Hackathon01` (VD: `HN-KS26-CNTT1_AIDD_Hackathon01`).
- Nộp bài: đẩy toàn bộ mã nguồn và `submission.md` lên repository, sau đó nộp link repository GitHub vào bài thi trên hệ thống thi.
- Tệp `.env` chứa mật khẩu MySQL của bạn: sửa dòng `DB_PASSWORD` trong `.env` cho đúng máy của bạn. **Không đưa tệp `.env` lên GitHub.**

## 1. Bối cảnh

Kho vật tư StockRoom của một công ty cấp văn phòng phẩm, đồ vệ sinh và thiết bị tin học cho các phòng ban. Kho dùng ứng dụng nội bộ `stockroom-supply` để quản lý yêu cầu xuất kho. Ứng dụng gồm Backend Java 17 + Spring Boot 3 + MySQL (cổng 8080) và Frontend React + Vite (cổng 5173).

Ứng dụng mới làm xong phần xem vật tư, xem và lọc yêu cầu theo trạng thái, tạo yêu cầu. Nhân viên kho đã báo một lỗi. Bạn tiếp nhận dự án và dùng agent trong Antigravity IDE để sửa lỗi và làm tiếp các chức năng còn thiếu.

## 2. Mục tiêu

- Viết quy ước dự án, đặc tả và kế hoạch trước khi giao việc cho agent.
- Giao việc cho agent theo từng bước nhỏ, tự kiểm chứng kết quả bằng cách chạy thật.
- Sửa lỗi có sẵn và hoàn thành 3 nhóm chức năng nghiệp vụ trên cả Backend, MySQL và giao diện React.
- Tự quyết định một quy tắc nghiệp vụ mà đề chưa quy định, ghi vào đặc tả và làm đúng như đã ghi.
- Đọc một đoạn mã do agent sinh ra và chỉ ra lỗi trước khi đưa vào dự án.
- Giữ kho mã sạch: commit theo tiến độ, không đưa bí mật hay thư mục build lên GitHub.

## 3. Tài liệu phát kèm

Tải tài nguyên của đề (tệp `starter-kit.zip`) tại link sau, bấm vào là tải về:

https://drive.google.com/uc?export=download&id=1FO3s8tspoXZQSOAapXDHBbtsZiK1TGqP

Giải nén `starter-kit.zip`, bạn có:

```
starter-kit/
├── submission.md          phiếu nộp bài, ghi bằng chứng
├── sample-agent.diff      mã agent sinh ra (mục 4.4, không sửa)
└── stockroom-supply/
    ├── .env               kết nối MySQL của bạn (không commit)
    ├── .env.example
    ├── .gitignore
    ├── database/init.sql  tạo lại CSDL, nạp 8 vật tư, 22 yêu cầu mẫu
    ├── backend/           Spring Boot, chạy bằng gradlew
    └── frontend/          React + Vite
```

### Đã có sẵn

- `GET /api/materials`: danh sách vật tư (đơn giá, quy cách, tồn kho).
- `GET /api/requests`: danh sách yêu cầu xuất kho sắp xếp tăng dần theo id, lọc theo `status`.
- `POST /api/requests`: tạo yêu cầu (kiểm tra tên phòng ban, vật tư, ngày cần không trước hôm nay, số lượng từ 1 trở lên; số lượng lớn hơn tồn kho → 409; lưu `unitPrice`, tính `baseAmount`).
- Giao diện React: bảng vật tư, bảng yêu cầu, ô chọn trạng thái, biểu mẫu tạo yêu cầu.
- Bảng `issue_requests` đã có đủ cột: `modify_count`, `added_amount`, `delivery_type`, `handling_fee`, `delivery_fee`, `total_amount`, `issued_date`. Bảng lưu lịch sử tăng số lượng do bạn tự thiết kế.

### Quy ước nền của hệ thống

- Ngày hiện tại của hệ thống là **TODAY = 2026-12-18** (đọc từ `STOCKROOM_TODAY` trong `.env`). Không sửa giá trị này.
- Trạng thái yêu cầu: `PENDING` (chờ duyệt), `APPROVED` (đã duyệt), `ISSUED` (đã xuất kho), `REJECTED` (bị từ chối).
- Quy cách `packSize`: vật tư chỉ xuất theo nguyên gói. Số lượng của yêu cầu phải là bội số của quy cách. VD quy cách 5: được 5, 10, 15; không được 12.
- Tồn kho `stockQuantity` là số đang có trong kho. Chỉ khi xuất kho mới trừ tồn kho. Yêu cầu PENDING, APPROVED chưa trừ tồn kho. Tồn kho không bao giờ âm.
- Khi tạo và khi tăng số lượng, số lượng của yêu cầu không được lớn hơn tồn kho hiện tại của vật tư. Bằng đúng tồn kho thì được.
- `unitPrice` của yêu cầu là đơn giá của vật tư lúc tạo. Tiền hàng `baseAmount` = số lượng lúc tạo × `unitPrice`.
- Tiền là số nguyên VND.
- Lỗi trả về dạng `{ "error": "..." }` với mã 400 (dữ liệu sai), 404 (không tìm thấy), 409 (vi phạm trạng thái hoặc quy tắc).
- Mọi tên tệp, lớp, biến, hàm, bảng, cột mới đặt bằng tiếng Anh có nghĩa.

### Vật tư trong init.sql (tiền tính bằng VND)

| ID | Vật tư | Loại | Đơn vị | Quy cách | Đơn giá | Tồn kho |
|---|---|---|---|---|---|---|
| 1 | Giay A4 Double A | OFFICE | ram | 5 | 72.000 | 150 |
| 2 | But bi Thien Long | OFFICE | cay | 10 | 4.000 | 300 |
| 3 | Bang keo trong | OFFICE | cuon | 6 | 9.000 | 96 |
| 4 | Nuoc lau san | CLEANING | chai | 4 | 52.000 | 60 |
| 5 | Giay ve sinh | CLEANING | cuon | 10 | 6.000 | 400 |
| 6 | Gang tay cao su | CLEANING | doi | 2 | 18.000 | 30 |
| 7 | Chuot khong day | IT | cai | 1 | 250.000 | 25 |
| 8 | Muc in HP 05A | IT | hop | 1 | 1.150.000 | 12 |

### Yêu cầu xuất kho trong init.sql

Mỗi lần chạy `init.sql` sẽ xoá toàn bộ CSDL `stockroom_db` (kể cả bảng bạn tự tạo) rồi nạp lại dữ liệu này. Dừng Backend trước khi chạy, chạy xong thì bật lại Backend.

| ID | Vật tư | Ngày cần | Số lượng | Tiền hàng | Trạng thái | Ghi chú |
|---|---|---|---|---|---|---|
| 1 | 1 | 2026-12-18 | 20 | 1.440.000 | PENDING | |
| 2 | 2 | 2026-12-22 | 50 | 200.000 | PENDING | |
| 3 | 4 | 2026-12-17 | 8 | 416.000 | PENDING | |
| 4 | 7 | 2026-12-21 | 10 | 2.500.000 | APPROVED | |
| 5 | 5 | 2026-12-23 | 100 | 600.000 | APPROVED | |
| 6 | 8 | 2026-12-28 | 6 | 6.900.000 | PENDING | |
| 7 | 5 | 2026-12-29 | 60 | 120.000 | PENDING | (1) |
| 8 | 6 | 2026-12-24 | 40 | 720.000 | APPROVED | |
| 9 | 1 | 2027-01-05 | 30 | 2.160.000 | APPROVED | |
| 10 | 2 | 2027-01-06 | 40 | 160.000 | PENDING | |
| 11 | 4 | 2026-12-20 | 12 | 624.000 | REJECTED | |
| 12 | 7 | 2026-12-19 | 3 | 500.000 | PENDING | (2) |
| 13 | 1 | 2026-12-02 | 40 | 2.880.000 | ISSUED | (3) |
| 14 | 5 | 2026-12-05 | 200 | 900.000 | ISSUED | (4) |
| 15 | 6 | 2026-12-15 | 20 | 360.000 | ISSUED | (5) |
| 16 | 8 | 2026-12-10 | 2 | 1.150.000 | ISSUED | (6) |
| 17 | 2 | 2026-12-11 | 60 | 240.000 | ISSUED | (7) |
| 18 | 7 | 2026-12-16 | 4 | 1.000.000 | ISSUED | (8) |
| 19 | 3 | 2026-11-27 | 24 | 216.000 | ISSUED | (9) |
| 20 | 1 | 2025-12-10 | 50 | 3.600.000 | ISSUED | (10) |
| 21 | 4 | 2025-12-19 | 16 | 832.000 | ISSUED | (11) |
| 22 | 3 | 2026-12-21 | 18 | 162.000 | PENDING | |

**Ghi chú:** Cột "Số lượng" là số lượng hiện tại, cột "Tiền hàng" là `baseAmount` (số lượng lúc tạo × đơn giá). PICKUP là tự nhận tại kho, DOOR là giao tận phòng ban.

1. Tạo 20, đã tăng 3 lần (lên 30, 50 rồi 60), tổng tiền tăng 240.000.
2. Tạo 2, đã tăng 1 lần lên 3, tiền tăng 250.000.
3. Xuất ngày 2026-12-02, PICKUP, phí quản lý 57.000, tổng 2.937.000.
4. Tạo 150, đã tăng 1 lần lên 200, tiền tăng 276.000; xuất ngày 2026-12-04, DOOR, phí quản lý 23.000, phí giao 30.000, tổng 1.229.000.
5. Xuất ngày 2026-12-15, PICKUP, phí quản lý 10.000, tổng 370.000.
6. Tạo 1, đã tăng 1 lần lên 2, tiền tăng 1.150.000; xuất ngày 2026-12-10, DOOR, phí quản lý 46.000, phí giao 0, tổng 2.346.000.
7. Xuất ngày 2026-12-12, PICKUP, phí quản lý 10.000, tổng 250.000.
8. Xuất ngày 2026-12-16, DOOR, phí quản lý 20.000, phí giao 30.000, tổng 1.050.000.
9. Xuất ngày 2026-11-27, PICKUP, phí quản lý 10.000, tổng 226.000.
10. Xuất ngày 2025-12-10, PICKUP, phí quản lý 72.000, tổng 3.672.000.
11. Xuất ngày 2025-12-19, DOOR, phí quản lý 16.000, phí giao 30.000, tổng 878.000.

## 4. Yêu cầu nghiệp vụ

Bạn tự thiết kế đường dẫn API, bảng lịch sử và giao diện. Làm cả Backend, MySQL và React cho từng mục. Không làm hỏng các chức năng đã có sẵn.

**Cách chấm phần sản phẩm:** giảng viên chạy mã của bạn trên một bộ dữ liệu khác `init.sql` (cùng cấu trúc bảng, khác vật tư, phòng ban, ngày, số lượng và số tiền). Mã chỉ đúng với dữ liệu mẫu (viết cứng id, ngày, số tiền) sẽ không được điểm ở ý đó.

### 4.1. Sửa lỗi tạo yêu cầu, lọc theo tháng và duyệt yêu cầu

- **Lỗi nhân viên báo:** tạo được yêu cầu có số lượng không đúng quy cách. VD vật tư 2 (bút bi, quy cách 10 cây) tạo yêu cầu 25 cây vẫn thành công. Sửa để: số lượng không phải bội số của quy cách → 400; đúng bội số (VD 30 cây) vẫn tạo được (201).
- **Lọc theo tháng** cần `month` (dạng `YYYY-MM`): trả các yêu cầu có ngày cần `neededDate` nằm trong tháng đó, đúng cả năm và tháng. Gửi kèm `status` thì lọc cả hai điều kiện. VD `month=2026-12&status=APPROVED` trả #4, #5, #8. Tháng sai (VD `2026-13`) → 400. Thêm ô chọn tháng trên giao diện.
- **Duyệt yêu cầu:** chuyển yêu cầu từ PENDING sang APPROVED.
  - Chỉ duyệt được yêu cầu PENDING. Trạng thái khác → 409. Yêu cầu không tồn tại → 404.
  - Ngày cần đã qua (`neededDate` < TODAY) → 409. Yêu cầu cần đúng hôm nay vẫn duyệt được.
  - Duyệt không kiểm tra và không trừ tồn kho.
  - Có nút Duyệt trên giao diện.

### 4.2. Tăng số lượng có tính phí và lưu lịch sử

- **Trạng thái:** chỉ tăng được yêu cầu PENDING hoặc APPROVED. Yêu cầu ISSUED hoặc REJECTED → 409. Yêu cầu không tồn tại → 404. Sau khi tăng, yêu cầu giữ nguyên trạng thái.
- **Số lượng mới `newQuantity`:** số nguyên, lớn hơn số lượng hiện tại, là bội số của quy cách, mỗi lần thêm tối đa 60 đơn vị (số thêm = `newQuantity` − `quantity`, VD đang 30, lên 42 là thêm 12). Thiếu hoặc sai → 400.
- **Ngày cần:** đã qua (`neededDate` < TODAY) → 409. Yêu cầu cần đúng hôm nay vẫn tăng được.
- **Số lần tăng:** mỗi yêu cầu tăng số lượng tối đa 3 lần. Tăng thêm → 409.
- **Tồn kho:** số lượng mới lớn hơn tồn kho hiện tại của vật tư → 409, yêu cầu giữ nguyên. Bằng đúng tồn kho vẫn được. Các yêu cầu khác chưa xuất kho không làm giảm tồn kho. VD #6 (vật tư 8, tồn kho 12): lên 12 được, lên 13 → 409.
- **Phí tăng số lượng** (tính riêng cho mỗi lần, theo `unitPrice` của yêu cầu, làm tròn đến đồng):
  - Đơn vị thêm thứ 1 đến thứ 20: 100% đơn giá.
  - Đơn vị thêm thứ 21 đến thứ 40: 90% đơn giá.
  - Từ đơn vị thêm thứ 41: 80% đơn giá.
  - VD thêm 50 đơn vị, đơn giá 6.000: phí = 20 × 6.000 + 20 × 5.400 + 10 × 4.800 = 276.000.
- **Khi tăng thành công:**
  - Cập nhật số lượng, tăng số lần tăng `modifyCount`, cộng phí vào `addedAmount`.
  - Lưu mỗi lần tăng vào MySQL: số lượng cũ, số lượng mới, số thêm, phí, ngày thực hiện.
  - Phản hồi gồm yêu cầu đã cập nhật, `fee` của lần này và danh sách lịch sử `history`.
- Có nút Tăng số lượng và chỗ xem lịch sử tăng số lượng của từng yêu cầu trên giao diện. Tải lại trang, lịch sử vẫn còn.

### 4.3. Xuất kho, tính phí quản lý, phí giao hàng và báo cáo

**Xuất kho:**

- Chỉ xuất được yêu cầu APPROVED. Trạng thái khác → 409. Yêu cầu không tồn tại → 404.
- Cách giao `deliveryType` không bắt buộc: `PICKUP` (phòng ban tự nhận tại kho, mặc định khi không nhập) hoặc `DOOR` (kho giao tận phòng ban). Giá trị khác → 400.
- Tạm tính: cộng tiền hàng lúc tạo `baseAmount` với tiền đã tăng `addedAmount`.
- Phí quản lý kho = 2% tạm tính, làm tròn xuống đến hàng nghìn (bỏ phần lẻ dưới 1.000), tối thiểu 10.000.
- Phí giao hàng: DOOR là 30.000, nhưng tạm tính từ 1.500.000 trở lên thì miễn phí (0). PICKUP là 0.
- Tổng tiền `totalAmount` = tạm tính + phí quản lý kho + phí giao hàng.
- Ví dụ:
  - Tạm tính 1.234.000, PICKUP: 2% = 24.680 → phí quản lý 24.000; tổng 1.258.000.
  - Tạm tính 420.000, DOOR: 2% = 8.400 → 8.000, thấp hơn mức tối thiểu nên phí quản lý 10.000; phí giao 30.000; tổng 460.000.
  - Tạm tính đúng 1.500.000, DOOR: phí quản lý 30.000, phí giao 0.
- Khi số lượng không lớn hơn tồn kho: trừ tồn kho đúng bằng số lượng của yêu cầu.
- Lưu `deliveryType`, `handlingFee`, `deliveryFee`, `totalAmount`, đổi trạng thái thành ISSUED, ghi `issued_date` = TODAY.
- Phản hồi là yêu cầu đã cập nhật (gồm trạng thái và các số tiền trên).
- Sau khi ISSUED, tăng số lượng hoặc duyệt yêu cầu đó → 409.

**Quy tắc bạn tự quyết:** đề không quy định trường hợp xuất kho khi không đủ hàng (số lượng của yêu cầu lớn hơn tồn kho hiện tại, do kho đã xuất cho yêu cầu khác sau khi yêu cầu này được duyệt). VD #8 cần 40 đôi găng tay nhưng kho chỉ còn 30 đôi. Trong đặc tả, ghi **câu hỏi, quyết định của bạn** (có xuất một phần không; nếu có thì phần còn thiếu và các khoản phí xử lý thế nào), **lý do** và **một ca kiểm**. Mã phải chạy đúng như đặc tả đã ghi.

**Báo cáo xuất kho theo tháng** `month` (dạng `YYYY-MM`; thiếu tháng hoặc tháng sai → 400):

- Tính các yêu cầu ISSUED có ngày xuất `issued_date` trong tháng đó, đúng cả năm và tháng.
- Nhóm theo loại vật tư: luôn đủ 3 dòng OFFICE, CLEANING, IT (loại không có yêu cầu thì các số bằng 0).
- Mỗi dòng: số yêu cầu đã xuất, tổng số lượng đã xuất, tổng tiền (`totalAmount`).
- Thêm tổng số yêu cầu và tổng tiền của cả tháng.
- Xem được báo cáo trên giao diện.

### 4.4. Phản biện mã do agent sinh ra

Mở `sample-agent.diff` (không sửa tệp này). Đây là đoạn mã một coding agent viết cho mục 4.1 và 4.2. Đoạn mã có đúng **3 lỗi** làm sai quy tắc nghiệp vụ ở mục 3 và mục 4.

Ghi vào bảng ở mục 5 của `submission.md`, mỗi lỗi một dòng: đoạn mã lỗi, hậu quả khi chạy thật (nêu một ví dụ bằng dữ liệu mẫu), cách sửa đúng.

### 4.5. Quy trình làm việc với AI và bàn giao

- **Trước khi giao việc cho agent:** trong repository có tệp quy ước dự án cho agent (cụ thể, kiểm chứng được), tài liệu đặc tả nêu rõ trường hợp biên, phạm vi không làm và quy tắc bạn tự quyết ở mục 4.3, và kế hoạch chia việc thành từng bước có cách kiểm.
- **Bằng chứng chạy thật:** ghi đầu vào và kết quả chạy thật vào `submission.md`, gồm ca thành công và ca lỗi của mục 4.1, 4.2, 4.3. Không chép lời báo cáo của agent thay cho kết quả chạy.
- **Git:** commit đầu tiên là starter-kit chưa sửa. Sau đó có ít nhất 3 commit theo tiến độ. Ghi kết quả `git diff --stat` để cho thấy không sửa lan ra ngoài phạm vi. `npm run build` ở `frontend/` chạy không lỗi. `git status` sạch. Không commit `.env`, `backend/build/`, `backend/.gradle/`, `frontend/node_modules/`.

## 5. Thang điểm (100 điểm)

| STT | Hạng mục | Mô tả chi tiết | Điểm |
|---|---|---|---|
| **A** | **SẢN PHẨM (Backend + MySQL + React)** | | **55** |
| 1 | 4.1. Tạo yêu cầu, lọc theo tháng và duyệt | Tạo yêu cầu sai quy cách → 400, đúng bội số vẫn tạo được (2đ); lọc tháng đúng cả năm, kết hợp được với lọc trạng thái, tháng sai → 400 (2đ); duyệt yêu cầu PENDING có ngày cần từ hôm nay trở đi (2đ); chặn sai trạng thái, ngày cần đã qua → 409, không tồn tại → 404 (2đ); ô chọn tháng và nút Duyệt trên giao diện (2đ) | 10 |
| 2 | 4.2. Tăng số lượng và lịch sử | Phí đúng khi thêm 1–20 đơn vị (3đ); phí đúng khi thêm từ 21 đơn vị (3đ); chặn số lượng mới vượt tồn kho, số lượng giữ nguyên, bằng đúng tồn kho vẫn được (3đ); chặn lần tăng thứ 4 → 409, yêu cầu khác chưa xuất không làm giảm tồn kho (3đ); chặn sai trạng thái, ngày cần đã qua → 409, không tồn tại → 404, số lượng mới thiếu, không lớn hơn số cũ, sai quy cách hoặc thêm quá 60 → 400 (3đ); lịch sử lưu trong MySQL (1,5đ) và xem được trên giao diện (1,5đ) | 18 |
| 3 | 4.3. Xuất kho và báo cáo | Phí quản lý làm tròn xuống, tồn kho giảm đúng sau khi xuất (2đ); phí quản lý tối thiểu 10.000 (2đ); phí giao DOOR 30.000, miễn phí từ 1.500.000 (2đ); cách giao sai → 400, sai trạng thái → 409, không tồn tại → 404 (2đ); không tăng số lượng, không duyệt được sau ISSUED (1đ); xuất kho khi không đủ hàng: đặc tả ghi rõ câu hỏi, quyết định, lý do và mã chạy đúng như vậy (2đ); báo cáo đúng số yêu cầu, tổng số lượng theo loại và số yêu cầu cả tháng (1,5đ), tổng tiền theo loại và cả tháng (1,5đ); tham số báo cáo sai → 400 (1đ); báo cáo hiển thị trên giao diện (2đ) | 17 |
| 4 | Ghép nối và chạy | Làm trọn các thao tác 4.1–4.3 trên giao diện, tải lại trang dữ liệu vẫn còn (4đ); `npm run build` không lỗi, không lỗi đỏ trên Console (2đ); chức năng có sẵn (tạo yêu cầu, chặn vượt tồn kho, lọc trạng thái) vẫn đúng (2đ); Backend chạy được bằng gradlew với `init.sql` gốc (2đ) | 10 |
| **B** | **PHẢN BIỆN MÃ AGENT** | | **15** |
| 5 | 4.4. Ba lỗi trong `sample-agent.diff` | Mỗi lỗi 5đ: chỉ đúng đoạn mã lỗi (2đ) + hậu quả đúng, có ví dụ (1,5đ) + cách sửa đúng (1,5đ) | 15 |
| **C** | **QUY TRÌNH AI-DRIVEN, BẰNG CHỨNG, GIT** | | **30** |
| 6 | Chuẩn bị trước khi giao việc | Quy ước dự án cụ thể, kiểm chứng được (3đ); đặc tả có trường hợp biên và phạm vi không làm (4đ); kế hoạch chia bước, mỗi bước có cách kiểm (3đ) | 10 |
| 7 | Bằng chứng chạy thật | Bằng chứng ca thành công và ca lỗi của 4.1 (3đ), 4.2 (3đ), 4.3 (3đ); kết quả `git diff --stat` và nhận xét phạm vi sửa (3đ) | 12 |
| 8 | Git và an toàn kho mã | Commit đầu là starter-kit chưa sửa, ≥ 3 commit theo tiến độ (4đ); `git status` sạch, không commit `.env`, thư mục build, `node_modules` (4đ) | 8 |
| | **Tổng cộng** | | **100** |

### Nguyên tắc chấm

- Ý từ 1 điểm trở lên chấm 3 mức: đạt đủ / 50% / không đạt. Ý 0,5 điểm: đạt hoặc không.
- Chấm theo cách làm của sinh viên: tên API, tên bảng, tên tệp tài liệu, bố cục giao diện khác lời giải mẫu vẫn được điểm tối đa nếu đúng quy tắc nghiệp vụ.
- Phần sản phẩm được chấm lại trên bộ dữ liệu khác `init.sql` (xem đầu mục 4).
- Một lỗi chỉ trừ một lần, không trừ lặp ở hạng mục khác.
- **Bằng chứng giả:** giảng viên chạy lại một số ca trên mã nộp với `init.sql` gốc. Kết quả ghi trong `submission.md` mà mã nộp không thể tạo ra → 0 điểm mục 7. Số id hoặc dữ liệu khác đi do bạn đã thử nhiều lần thì không tính là giả.
- Đưa `.env` lên GitHub → 0 điểm ý "không commit" (4đ) của mục 8.

**Lưu ý:** bài giống nhau bất thường giữa hai sinh viên (cùng mã, cùng bằng chứng) bị xử lý theo quy chế thi. Giảng viên có thể hỏi trực tiếp 2–3 câu về mã và đặc tả bạn đã nộp.

## PHỤ LỤC 1. Lệnh thường dùng

| Công dụng | Windows (PowerShell) | macOS (Terminal) |
|---|---|---|
| Nạp lại CSDL mẫu (chạy trong `stockroom-supply/`) | `Get-Content database/init.sql \| mysql -u root -p` | `mysql -u root -p < database/init.sql` |
| Chạy Backend (trong `backend/`) | `.\gradlew.bat bootRun` | `./gradlew bootRun` |
| Chạy Frontend (trong `frontend/`) | `npm install` rồi `npm run dev` | `npm install` rồi `npm run dev` |
| Build Frontend | `npm run build` | `npm run build` |
| Gọi thử API | `curl.exe -X POST http://localhost:8080/api/... -H "Content-Type: application/json" -d '{\"newQuantity\":30}'` | `curl -X POST http://localhost:8080/api/... -H "Content-Type: application/json" -d '{"newQuantity":30}'` |
| Xem lịch sử, tóm tắt thay đổi | `git log --oneline`, `git diff --stat` | `git log --oneline`, `git diff --stat` |

Các lệnh trên chỉ minh hoạ cú pháp. Đường dẫn API trong ví dụ là của bạn tự đặt.

## PHỤ LỤC 2. Xử lý lỗi môi trường

**1. Backend báo `Access denied for user 'root'` hoặc `Unknown database 'stockroom_db'`**

- Bước 1: Mở `stockroom-supply/.env`, sửa `DB_PASSWORD` thành mật khẩu MySQL trên máy bạn. Lưu tệp.
- Bước 2: Nạp CSDL mẫu bằng lệnh ở Phụ lục 1.
- Bước 3: Chạy lại Backend từ thư mục `backend/`.

**2. Báo cổng 8080 hoặc 5173 đang bị dùng**

- Bước 1: Tìm cửa sổ Terminal đang chạy Backend/Frontend cũ, bấm Ctrl + C để dừng.
- Bước 2: Nếu không tìm thấy, tìm tiến trình giữ cổng:
  - Windows: `netstat -ano | findstr :8080` rồi `taskkill /PID <số PID> /F`.
  - macOS: `lsof -i :8080` rồi `kill <PID>`.
- Bước 3: Chạy lại, mở `http://localhost:8080/api/health` phải thấy `"today":"2026-12-18"`.

**3. Cần làm lại dữ liệu mẫu**

- Bước 1: Dừng Backend.
- Bước 2: Chạy lại `init.sql` (lệnh ở Phụ lục 1).
- Bước 3: Chạy lại Backend. Không gõ chung các bước trên một dòng.

**4. gradlew trên macOS báo `Permission denied`**

- Bước 1: Trong `backend/`, chạy `chmod +x gradlew`.
- Bước 2: Chạy lại `./gradlew bootRun`.
