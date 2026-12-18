# Plan — StockRoom Supply

> Trạng thái: BẢN NHÁP — chưa chốt. Kế hoạch được lập từ `docs/spec.md` đã chốt.

## Quy ước thực thi curl

- Mọi lệnh `curl.exe` có body phải ghi JSON vào file `body.json` trong thư mục chạy và gọi `curl.exe -i ... -d "@body.json"`.
- Nếu công cụ/phiên làm việc không thể dùng file, được escape trực tiếp chuỗi JSON bằng `\` thay thế; không coi đây là mặc định.
- Mỗi bước API phải chạy ít nhất một ca thành công và một ca lỗi.
- Ghi input, lệnh, HTTP status và response thực tế vào `submission.md` ngay trong cùng commit của bước.

## Nguyên tắc thực thi

- Mỗi bước thực hiện đúng một phạm vi.
- Không sửa `database/init.sql`, `sample-agent.diff`, `.env` hoặc `.env.example`.
- Không thay đổi `STOCKROOM_TODAY`/fallback TODAY.
- Sau mỗi bước: build/backend/curl/UI thực tế theo bước, ghi kết quả vào message, chạy `git diff --stat`, dừng và chờ `OK bước tiếp`.
- Chỉ commit sau lệnh `OK bước tiếp` cho bước vừa hoàn thành.
- Khi nạp lại `init.sql`, yêu cầu người dùng dừng Backend trước; không tự nạp nếu Backend đang chạy.

## Bước 0 — Baseline Git và commit tài liệu

**Tệp dự kiến:**

- Toàn bộ starter-kit nguyên bản
- `AGENT.md`
- `docs/requirements.md`
- `docs/spec.md`
- `docs/plan.md`

**Công việc:**

- Chạy `git init` nếu repository chưa được khởi tạo.
- Chạy `git check-ignore -v .env` và xác nhận `.env` bị ignore.
- Commit starter-kit nguyên bản trước mọi file agent/spec/plan.
- Commit riêng `AGENT.md`, tài liệu đặc tả và kế hoạch sau baseline.

**Kiểm tra:**

- `git status --short`
- `git log --oneline`
- `git diff --stat`
- `git check-ignore -v .env`

**Tiêu chí hoàn thành:**

- Commit đầu là starter-kit chưa sửa.
- Commit tài liệu thứ hai có `AGENT.md`, `docs/spec.md`, `docs/plan.md` và tài liệu requirements nếu được thêm/chốt.
- Không commit `.env`, build, `.gradle`, `node_modules`.

**Commit:** `chore: initialize baseline starter-kit` sau đó `docs: add agent conventions specification and plan`

## Bước 1 — Sửa quy cách tạo yêu cầu

**Tệp dự kiến:**

- `stockroom-supply/backend/src/main/java/com/stockroom/service/IssueRequestService.java`

**Công việc:**

- Chèn kiểm tra `quantity % packSize == 0` sau kiểm tra quantity hợp lệ trong `POST /api/requests`.
- Giữ nguyên thứ tự và hành vi tạo yêu cầu đang có; chỉ thêm quy tắc quy cách.

**Kiểm tra:**

- Khởi động: `cd stockroom-supply/backend && .\gradlew.bat bootRun`
- Không bội: ghi `body.json` = `{"materialId":2,"departmentName":"Test","neededDate":"2026-12-24","quantity":25}`, rồi `curl.exe -i -X POST http://localhost:8080/api/requests -H "Content-Type: application/json" -d "@body.json"`.
- Mong đợi: `400`, `{ "error": "..." }`.
- Bội pack size: ghi `body.json` với `quantity=30` cho vật tư packSize 10, gọi cùng endpoint.
- Mong đợi: `201`.
- Vượt tồn kho: ghi `body.json` cho vật tư 5 với `quantity=410` (tồn kho 400), gọi cùng endpoint; mong đợi `409`.
- Chạy lại lọc trạng thái và chức năng tạo hiện có.
- Ghi cả ca `400`, `201`, `409` vào `submission.md` trong commit bước 1.

**Tiêu chí hoàn thành:**

- Chỉ thêm kiểm tra quy cách, không đổi thứ tự/response hiện có.
- Dữ liệu số không hard-code vào source; curl dùng dữ liệu kiểm thử có thể thay đổi.

**Commit:** `fix: enforce material pack size on request creation`

**Phản biện sample-agent.diff sau Bước 1:**

- Tạo bản nháp trong `submission.md` ngay sau commit bước 1.
- Ghi đúng ba lỗi hiện có trong diff: đoạn lỗi, hậu quả/case mẫu, cách sửa.
- Không sửa `sample-agent.diff`.
- Đây là bản nháp để người dùng tự kiểm; hoàn thiện/đối chiếu lại ở Bước 8.

## Bước 2 — Lọc danh sách theo tháng

**Tệp dự kiến:**

- `stockroom-supply/backend/src/main/java/com/stockroom/controller/IssueRequestController.java`
- `stockroom-supply/backend/src/main/java/com/stockroom/service/IssueRequestService.java`
- `stockroom-supply/frontend/src/api/requestsApi.js`
- `stockroom-supply/frontend/src/App.jsx`

**Công việc:**

- Thêm `month` tùy chọn vào API danh sách.
- Parse nghiêm ngặt `YYYY-MM`.
- Lọc đúng cả năm và tháng bằng khoảng ngày `LocalDate` start/end; không dùng native SQL.
- Cho phép kết hợp `month` và `status`.
- Thêm `<input type="month">` và giữ bộ lọc khi tải lại.

**Kiểm tra:**

- `curl.exe -i "http://localhost:8080/api/requests?month=2026-12&status=APPROVED"`
- Ca init.sql gốc: kết quả phải có #4, #5, #8.
- Mong đợi yêu cầu APPROVED trong đúng tháng 12/2026.
- `month=2026-13` và `month=2026-1` mong đợi `400`.
- `month=2026-12 ` mong đợi `400`.
- Kiểm UI giữ status/month và reload không reset ngoài mục đích.
- Ghi ca thành công/lỗi vào `submission.md` trong commit bước 2.
- Chạy `npm run build` vì bước này đụng frontend.

**Tiêu chí hoàn thành:**

- Không lọc sai năm hoặc tháng.
- Trang build không lỗi.

**Commit:** `feat: filter requests by month and status`

## Bước 3 — Duyệt yêu cầu

**Tệp dự kiến:**

- `stockroom-supply/backend/src/main/java/com/stockroom/controller/IssueRequestController.java`
- `stockroom-supply/backend/src/main/java/com/stockroom/service/IssueRequestService.java`
- `stockroom-supply/frontend/src/api/requestsApi.js`
- `stockroom-supply/frontend/src/App.jsx`

**Công việc:**

- Thêm `POST /api/requests/{id}/approve`.
- Thứ tự: 404 → trạng thái 409 → ngày 409.
- Thành công đổi PENDING sang APPROVED và trả thẳng object IssueRequest.
- Nút Duyệt chỉ hiện PENDING.

**Kiểm tra:**

- PENDING có neededDate bằng hoặc sau TODAY: `curl.exe -i -X POST http://localhost:8080/api/requests/{id}/approve`
- Mong đợi `200` và trạng thái APPROVED.
- PENDING với neededDate trước TODAY: `409`.
- APPROVED/ISSUED/REJECTED: `409`.
- ID không tồn tại: `404`.
- UI: nút hiện đúng trạng thái và refresh request.

- Ca init.sql gốc: duyệt #1 thành công từ PENDING sang APPROVED.
- Duyệt #3 (neededDate trước TODAY): `409`.
- Duyệt #4: đã APPROVED → `409`.
- Body rỗng không cần vì approve không nhận body; nếu có path test dùng `curl.exe -i -X POST`.
- ID không tồn tại: `404`.
- Ghi ca thành công và các ca lỗi vào `submission.md` trong commit bước 3.
- Chạy `npm run build` vì bước này đụng frontend.

**Tiêu chí hoàn thành:**

- Không kiểm tra/trừ tồn kho khi duyệt.
- Ngày TODAY lấy từ cấu hình.

**Commit:** `feat: approve pending issue requests`

## Bước 4 — Tăng số lượng và lưu lịch sử

**Tệp dự kiến:**

- `stockroom-supply/backend/src/main/java/com/stockroom/dto/IncreaseQuantityRequest.java`
- `stockroom-supply/backend/src/main/java/com/stockroom/model/IssueQuantityHistory.java`
- `stockroom-supply/backend/src/main/java/com/stockroom/repository/IssueQuantityHistoryRepository.java`
- `stockroom-supply/backend/src/main/java/com/stockroom/controller/IssueRequestController.java`
- `stockroom-supply/backend/src/main/java/com/stockroom/service/IssueRequestService.java`
- `stockroom-supply/frontend/src/api/requestsApi.js`
- `stockroom-supply/frontend/src/App.jsx`

**Công việc:**

- Tạo entity/table `issue_quantity_history` qua JPA `ddl-auto=update`.
- Thêm `POST /api/requests/{id}/increase`.
- Thêm `GET /api/requests/{id}/history`.
- Kiểm tra theo thứ tự 404 → 400 toàn bộ payload/quy tắc tăng → 409 trạng thái/ngày/lần/tồn kho.
- Tính fee bằng n1/n2/n3 và HALF_UP một lần cuối bằng BigDecimal/long.
- Khóa request rồi material bằng pessimistic lock trong transaction.
- Response tăng: `{ "request": ..., "fee": int, "history": [...] }`.
- UI thêm nút Tăng và xem lịch sử.

**Kiểm tra:**

- Mọi request có body ghi ra `body.json`, gọi `curl.exe -i -X POST ... -d "@body.json"`; mọi response ghi vào submission.md.
- `#5`: unitPrice 6.000, bắt đầu quantity 100. Tăng lần 1 +20, lần 2 +40, lần 3 +50 phải cho fee lần 3 = 276.000; lần tăng thứ tư với payload hợp lệ phải `409`.
- `#6`: tăng từ quantity 6 lên 12 được `200`; tăng lên 13 `409`.
- `#7`: đã tăng 3 lần (`modifyCount=3`), tăng hợp lệ => `409`.
- `#3`: neededDate trước TODAY, tăng hợp lệ => `409`.
- Unit test hàm tính phí: thêm 20, 21, 40, 41, 50, 60 đơn vị; kiểm đúng công thức n1/n2/n3 và HALF_UP một lần ở cuối.
- Thiếu/sai kiểu `newQuantity`, chuỗi/số thập phân, thiếu field, `newQuantity <= quantity`, sai pack size, thêm >60 đều `400`.
- ISSUED/REJECTED `409`; ID không tồn tại `404`; vượt tồn kho `409` giữ quantity và history không đổi.
- Kiểm `spring.jpa.hibernate.ddl-auto=update`.
- Luồng lịch sử: dừng Backend, nạp `init.sql`, bật Backend, tăng `#6` lên 12, gọi `GET /api/requests/6/history`, verify history; reload frontend.
- Ghi toàn bộ ca thành công/lỗi vào `submission.md` trong commit bước 4.
- Chạy `npm run build` vì bước này đụng frontend.

**Tiêu chí hoàn thành:**

- Không trừ tồn kho khi tăng.
- Request giữ trạng thái sau khi tăng.
- Fee tính bằng công thức đã chốt.
- Transaction rollback khi lưu history thất bại.

**Commit:** `feat: add quantity increases and history`

## Bước 5 — Xuất kho

**Tệp dự kiến:**

- `stockroom-supply/backend/src/main/java/com/stockroom/dto/IssueDeliveryRequest.java`
- `stockroom-supply/backend/src/main/java/com/stockroom/controller/IssueRequestController.java`
- `stockroom-supply/backend/src/main/java/com/stockroom/service/IssueRequestService.java`
- `stockroom-supply/frontend/src/api/requestsApi.js`
- `stockroom-supply/frontend/src/App.jsx`

**Công việc:**

- Thêm `POST /api/requests/{id}/issue`.
- Delivery: thiếu/null/body trống → PICKUP; chuỗi rỗng/lowercase/khác → 400.
- Thứ tự: 404 → 400 deliveryType → 409 trạng thái → 409 tồn kho.
- Trả thẳng object IssueRequest đã cập nhật.
- Tính tạm tính, handling, delivery và total.
- Khóa request rồi material; trừ tồn kho và đổi ISSUED trong transaction.

**Kiểm tra:**

- Approved đủ tồn kho, PICKUP: `200`, tính đúng handling/total và trừ kho.
- DOOR dưới 1.500.000: thêm phí giao 30.000.
- DOOR đúng 1.500.000: deliveryFee=0.
- Handling tối thiểu 10.000 và round-down hàng nghìn.
- deliveryType `door`/chuỗi rỗng: `400`.
- Không tồn tại: `404`; sai trạng thái: `409`; thiếu tồn kho: `409`, không đổi APPROVED/kho.
- UI xuất chỉ hiện APPROVED và tải lại cả requests/materials.

- Các body xuất kho ghi ra `body.json`; thiếu/null/body trống kiểm bằng request không body hoặc `{}`; chuỗi `door` và chuỗi rỗng phải `400`.
- Ca init.sql #4: APPROVED, DOOR, kiểm xuất thành công hoặc theo tồn kho thực tế.
- Ca init.sql #5: APPROVED, PICKUP/DOOR; kiểm số tiền và trừ kho.
- Ca init.sql #8: quantity 40, tồn kho 30; gọi DOOR phải `409`, giữ APPROVED và kho không đổi.
- Tự tạo tạm tính 420.000: DOOR, handling 10.000, delivery 30.000, total 460.000.
- Tự tạo tạm tính 1.500.000: DOOR, handling 30.000, delivery 0, total 1.530.000.
- Ghi ca thành công/lỗi và response thực tế vào `submission.md` trong commit bước 5.
- Chạy `npm run build` vì bước này đụng frontend.

**Tiêu chí hoàn thành:**

- ISSUED không thể duyệt/tăng.
- Thiếu tồn kho không xuất một phần và không đổi dữ liệu.

**Commit:** `feat: issue approved requests and calculate fees`

## Bước 6 — Báo cáo xuất kho theo tháng

**Tệp dự kiến:**

- `stockroom-supply/backend/src/main/java/com/stockroom/dto/MonthlyIssueReportResponse.java`
- `stockroom-supply/backend/src/main/java/com/stockroom/controller/ReportController.java`
- `stockroom-supply/backend/src/main/java/com/stockroom/service/IssueRequestService.java`
- `stockroom-supply/frontend/src/api/requestsApi.js`
- `stockroom-supply/frontend/src/App.jsx`

**Công việc:**

- Thêm `GET /api/reports/issue-monthly?month=YYYY-MM`.
- Thiếu/sai/tháng ngoài lịch trả 400.
- Chọn ISSUED trong ranh giới cả năm/tháng.
- Nhóm OFFICE/CLEANING/IT; thiếu category trả số 0.
- Tính số request, quantity, totalAmount theo category và toàn tháng.
- Hiển thị báo cáo và ô tháng trên UI.

**Kiểm tra:**

- `month=2026-12`: response trên init.sql gốc đủ 3 dòng và tổng tháng thực tế.
- Ghi response success/error vào `submission.md` trong commit bước 6.
- Chạy `npm run build` vì bước này đụng frontend.

**Tiêu chí hoàn thành:**

- Luôn đủ ba category.
- Tổng theo category cộng ra tổng tháng.

**Commit:** `feat: add monthly issued-stock report`

## Bước 7 — Ghép nối Frontend và xử lý lỗi

**Tệp dự kiến:**

- `stockroom-supply/frontend/src/api/requestsApi.js`
- `stockroom-supply/frontend/src/App.jsx`
- `stockroom-supply/frontend/src/styles.css`

**Công việc:**

- Ghép đủ actions duyệt/tăng/xuất/lịch sử/báo cáo qua module API hiện có.
- Chuẩn hóa banner lỗi từ `{ "error": "..." }`.
- Giữ filters và refresh dữ liệu phù hợp sau action.
- Dùng `money()` cho tiền VND.
- Đảm bảo nút theo trạng thái và không có lỗi đỏ Console.

**Kiểm tra:**

- `cd stockroom-supply/frontend && npm run build`
- Dùng UI tạo, duyệt, tăng, xem history, xuất, xem report.
- Reload trang và kiểm dữ liệu/history còn.
- Kiểm Console không có lỗi đỏ.

**Tiêu chí hoàn thành:**

- Tất cả luồng 4.1–4.3 thao tác được trên UI.
- Chức năng xem vật tư/lọc trạng thái/tạo yêu cầu cũ vẫn hoạt động.

**Commit:** `feat: connect stockroom actions in React UI`

## Bước 8 — Ghép nối, phản biện và bằng chứng

**Tệp dự kiến:**

- `submission.md`
- `stockroom-supply/backend/src/main/java/**` nếu phát hiện lỗi ghép nối
- `stockroom-supply/frontend/src/**` nếu phát hiện lỗi ghép nối

**Công việc Bước 8:**

- Chỉ chạy lại ca chính trên `init.sql` gốc cho 4.1–4.3.
- Không phát triển tính năng mới trong bước này.
- Hoàn thiện bảng ba lỗi `sample-agent.diff` trong `submission.md`.
- Chạy `npm run build`; chạy `git diff --stat`; chạy `git status`; ghi nhận xét phạm vi sửa.
- Không ghi bằng chứng giả; chỉ ghi kết quả thực tế đã chạy ở các bước trước.

**Tiêu chí hoàn thành:**

- Có chứng ca thành công/lỗi 4.1–4.3.
- Ba lỗi sample agent đã ghi bằng đoạn code, hậu quả và cách sửa.
- Git status sạch sau commit cuối.

**Commit:** `docs: add runtime evidence and agent diff review`
