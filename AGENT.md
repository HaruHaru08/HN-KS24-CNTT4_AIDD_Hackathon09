# AGENT.md — StockRoom Supply

## 1. Mục tiêu và phạm vi

- Dự án gồm Spring Boot 3, Java 17, MySQL 8 và React/Vite.
- Cung cấp yêu cầu từ `stockroom-supply/doc/requirements.md`; cập nhật mã Backend, MySQL và Frontend mà không làm hỏng chức năng cũ.
- Đọc tài liệu và mã nguồn liên quan trước khi chỉnh sửa.
- Không ghi file hay thay đổi mã trước khi được đặc tả/plan chốt.

## 2. Cấu trúc Backend

- Controller chỉ tiếp nhận HTTP, ánh xạ DTO và gọi Service.
- Đặt nghiệp vụ trong `IssueRequestService` hoặc service theo miền phù hợp.
- Repository chịu truy vấn dữ liệu; Service xử lý lọc tháng bằng khoảng ngày.
- Không dùng native SQL.
- Tạo DTO riêng cho payload tăng số lượng, xuất kho, báo cáo và response lịch sử.
- Sử dụng `@Transactional` cho duyệt, tăng số lượng, xuất kho và các thay đổi kho liên quan.
- Lỗi nghiệp vụ là unchecked exception để transaction rollback.
- Xử lý lỗi API bằng `@RestControllerAdvice`.

Cách kiểm:

- Grep:
  - `backend/src/main/java/com/stockroom/controller`
  - `backend/src/main/java/com/stockroom/service`
  - `backend/src/main/java/com/stockroom/repository`
- Chạy `\.\gradlew.bat bootRun` và kiểm tra endpoint bằng `curl.exe -i`.

## 3. Quy tắc đặt tên

- Tệp, class, biến, hàm, bảng và cột mới dùng tiếng Anh có nghĩa.
- Java class dùng PascalCase; Java method/field dùng camelCase.
- React component/function/field dùng camelCase, trừ tên component React theo PascalCase.
- Entity và bảng dùng snake_case cho tên cột.
- Bảng lịch sử: `issue_quantity_history`.
- Cột lịch sử:
  - `issue_request_id`
  - `old_quantity`
  - `new_quantity`
  - `added_quantity`
  - `fee`
  - `performed_date`
- `performed_date` có kiểu `DATE` và lấy từ TODAY.
- DTO Java quy định:
  - `IncreaseQuantityRequest`
  - `IssueDeliveryRequest`
  - `IssueQuantityHistory`
  - `MonthlyIssueReportResponse`
- API endpoint:
  - `POST /api/requests/{id}/approve`
  - `POST /api/requests/{id}/increase`
  - `POST /api/requests/{id}/issue`
  - `GET /api/requests/{id}/history`
  - Endpoint báo cáo tháng được thiết kế có tên tiếng Anh rõ nghĩa và có thể chốt thêm trong đặc tả.

Cách kiểm:

- Grep và IDE review tên file/class/field.
- Kiểm `git diff --stat` và `git diff --name-only`.
- Gọi các endpoint bằng `curl.exe -i`.

## 4. Quy tắc API

- Mọi lỗi HTTP trả `{ "error": "..." }`.
- Status:
  - `400`: dữ liệu, tham số hoặc payload sai.
  - `404`: yêu cầu không tồn tại.
  - `409`: trạng thái hoặc quy tắc nghiệp vụ bị vi phạm.
- Thứ tự kiểm tra duyệt/tăng/xuất:
  1. Yêu cầu không tồn tại → 404.
  2. Payload sai → 400.
  3. Trạng thái không hợp lệ → 409.
  4. Ngày cần đã qua → 409.
  5. Tăng số lượng: hết lượt tăng → 409.
  6. Tăng số lượng: vượt tồn kho → 409.
- Với yêu cầu duyệt/tăng/xuất, trả 404 trước khi kiểm trạng thái.
- Số tiền JSON là số nguyên VND, không dùng số thập phân hoặc chuỗi tiền tệ.
- Ngày API dùng `YYYY-MM-DD`.
- Tháng API dùng `YYYY-MM`.
- Parse ngày/tháng nghiêm ngặt; `2026-13`, định dạng sai hoặc ngày không tồn tại trả 400.
- Ô chọn tháng Frontend dùng `input type="month"`.

Cách kiểm:

- Chạy `curl.exe -i` cho ca 400, 404 và 409.
- Kiểm JSON bằng phản hồi chỉ chứa hoặc có trường `error`.
- Kiểm tháng `2026-13` và `2026-02-30` trả 400.

## 5. Ngày hệ thống

- Mọi ngày nghiệp vụ đọc từ `stockroom.today`, injected từ `.env` bằng `STOCKROOM_TODAY`.
- Không được dùng:
  - `LocalDate.now()`
  - `LocalDateTime.now()`
  - `Instant.now()`
  - `CURDATE()`
  - `NOW()`
- Frontend không dùng `new Date()` để quyết định ngày nghiệp vụ.
- Không thay `STOCKROOM_TODAY=2026-12-18`.
- Không thay fallback ngày trong `application.properties`.
- Không ghi cứng id, ngày hoặc số tiền dữ liệu mẫu trong source.
- Hằng số nghiệp vụ đặt bằng hằng số có tên:
  - giới hạn số lần tăng;
  - giới hạn đơn vị tăng;
  - ngưỡng phí tăng;
  - ngưỡng miễn phí giao hàng;
  - mức phí tối thiểu.

Cách kiểm:

- Grep toàn `backend/src/main` và `frontend/src`.
- Grep không tìm thấy các hàm/ngày thời gian cấm.
- Kiểm `/api/health` trả đúng giá trị TODAY từ `.env`.
- Test bằng dữ liệu `INSERT` riêng, không sửa TODAY.

## 6. Frontend

- Giữ `App.jsx` làm component tổng; không refactor code có sẵn.
- Chỉ tách component mới cho lịch sử và báo cáo nếu cần.
- Gọi API trong `frontend/src/api/requestsApi.js`; không gọi fetch trực tiếp trong component khác.
- Sau thao tác xuất kho, tải lại cả danh sách yêu cầu và danh sách vật tư.
- Giữ trạng thái bộ lọc hiện tại sau mỗi thao tác tải lại.
- Sau thao tác tăng hoặc duyệt, tải lại danh sách yêu cầu cần thiết.
- Bắt mọi lỗi API và hiển thị banner/thông báo; không để lỗi đỏ trên Console.
- Tái sử dụng hàm `money()` để hiển thị tiền:
  - ví dụ `1.440.000 VND`
- Số lượng có thể kèm đơn vị vật tư nếu giao diện hiện có thông tin đó.

Cách kiểm:

- Chạy `npm run build`.
- Tương tác trên UI; kiểm tra Console không có lỗi đỏ.
- Tải lại trang và kiểm tra dữ liệu/lịch sử còn.
- Kiểm sau xuất kho danh sách vật tư và yêu cầu đều được cập nhật.
- Kiểm bộ lọc không bị reset ngoài mục đích.

## 7. Quy tắc kiểm chứng

- Không tuyên bố hoàn thành trước khi chạy kiểm chứng thật.
- Mỗi bước phát triển phải kiểm:
  - Backend: `\.\gradlew.bat bootRun`
  - API: `curl.exe -i`
  - Frontend: `npm run build`
- Khi nạp lại SQL:
  1. Dừng Backend.
  2. Nạp `database/init.sql`.
  3. Khởi động lại Backend.
  4. Gọi API bằng `curl.exe -i`.
- Không sửa `database/init.sql`.
- Lịch sử tăng số lượng phải tự tạo được sau khi Backend khởi động, đặc biệt sau init.sql.
- Ghi bằng chứng thật trong `submission.md`:
  - lệnh chạy;
  - input;
  - HTTP status;
  - response hoặc hành vi UI;
  - kết quả thực tế.
- Mỗi mục 4.1–4.3 có ca thành công và ca lỗi.
- Chạy lại các ca chính trên `database/init.sql` gốc trước nộp.
- Test biên bằng dữ liệu `INSERT` riêng, không ghi id/ngày/số tiền bìa trong source.

Cách kiểm:

- Thực hiện toàn bộ lệnh; lưu kết quả trong `submission.md`.
- Không ghi kết quả giả hoặc viết “thành công” khi chưa chạy.

## 8. Quy tắc Git

- Commit đầu là starter-kit nguyên bản trước `AGENT.md` và spec.
- Commit nhỏ theo tiến độ:
  - backend 4.1;
  - backend 4.2 và lịch sử;
  - backend 4.3;
  - frontend;
  - tài liệu/bằng chứng.
- Commit message:
  - `feat: ...`
  - `fix: ...`
  - `docs: ...`
  - `test: ...`
- Trước commit chạy:
  - `git status`
  - `git diff --stat`
  - `git check-ignore -v .env`
- Kiểm staged bằng `git diff --cached --name-only`.
- Không dùng `git add -f`.
- Không commit:
  - `.env`
  - `backend/build/`
  - `backend/.gradle/`
  - `frontend/node_modules/`
  - `frontend/dist/`
- Giữ phạm vi sửa hẹp.
- Sau mỗi bước liệt kê file đã sửa và xác nhận không đụng:
  - `database/init.sql`
  - `sample-agent.diff`
  - `.env`

Cách kiểm:

- `git status`
- `git diff --stat`
- `git diff --cached --name-only`
- `git check-ignore -v .env`

## 9. Phạm vi cấm

- Không sửa `database/init.sql`.
- Không sửa `sample-agent.diff`.
- Không thay đổi `.env`.
- Không đổi `STOCKROOM_TODAY`.
- Không đổi fallback TODAY.
- Không ghi cứng dữ liệu mẫu.
- Không phá chức năng:
  - xem vật tư;
  - tạo yêu cầu;
  - chặn vượt tồn kho;
  - lọc trạng thái.
- Sau mỗi thay đổi `POST /api/requests`, chạy lại:
  - tạo hợp lệ;
  - tạo sai quy cách;
  - tạo vượt tồn kho;
  - lọc trạng thái.

Cách kiểm:

- Chạy API/curl sau thay đổi.
- Kiểm lại UI xem vật tư/yêu cầu.
- `git diff --stat` xác nhận không lan ra file cấm.

## 10. Quy trình làm việc của Agent

- Luôn hỏi trước khi chốt.
- Trình tự:
  1. đọc tài liệu thực tế và mã nguồn;
  2. viết đặc tả/plan;
  3. hỏi và chốt từng phần;
  4. phân việc thành bước nhỏ;
  5. code từng bước;
  6. kiểm chứng bước đó;
  7. báo cáo file đã sửa và kết quả.
- Không code trước khi spec và plan được người dùng chốt.
- Sau mỗi lượt trả lời:
  - tóm tắt quy ước đã thống nhất;
  - hỏi điểm mơ hồ còn lại;
  - không tự đoán.
- Khi sửa bản nháp:
  - chỉ sửa trong khung chat;
  - không ghi file;
  - chờ câu chốt tiếp theo.
- Chỉ ghi `AGENT.md` khi người dùng gửi đúng:
  - `CHỐT AGENT.md`
- Sau mỗi bước dừng lại, báo:
  - file đã sửa;
  - kết quả kiểm;
  - file chưa đụng;
  - bước tiếp theo.

Cách kiểm:

- Đối chiếu trạng thái conversation trước khi ghi file.
- Xác nhận không có thay đổi workspace trước câu `CHỐT AGENT.md`.
