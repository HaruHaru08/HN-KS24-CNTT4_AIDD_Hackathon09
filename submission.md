# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 09
- **Họ và tên:**Đỗ Đức Cương
- **Lớp:**CNTT4
- **Link repository GitHub:**https://github.com/HaruHaru08/HN-KS24-CNTT4_AIDD_Hackathon09
- **Hệ điều hành:** Windows
- **Phiên bản Java, Node.js:** Java 17.0.12, Node.js v22.18.0

---

## 1. Tài liệu chuẩn bị trước khi giao việc cho agent (mục 4.5)

Ghi đường dẫn các tệp quy ước dự án, đặc tả và kế hoạch trong repository (giảng viên chấm trực tiếp trên các tệp này). Ghi rõ tệp và mục chứa quyết định của bạn về trường hợp xuất kho khi không đủ tồn kho (mục 4.3):

```text
- Quy ước dự án: AGENT.md
- Đặc tả: docs/spec.md (quyết định xuất kho khi thiếu tồn kho tại mục "8. Quy tắc tự quyết — xuất kho khi thiếu tồn kho")
- Kế hoạch thực thi: docs/plan.md
```

---

## 2. Bằng chứng chạy thật – mục 4.1 (Tạo yêu cầu, lọc theo tháng, duyệt)

### Bước 1 – quy cách tạo yêu cầu

Lệnh backend đã chạy:

```shell
cd stockroom-supply/backend
.\gradlew.bat compileJava
.\gradlew.bat bootRun
```

Compile: `BUILD SUCCESSFUL`.

#### Ca lỗi – quantity không là bội pack size

Body `body.json`:

```json
{
  "materialId": 2,
  "departmentName": "Test Pack Size",
  "neededDate": "2026-12-24",
  "quantity": 25
}
```

Lệnh:

```shell
curl.exe -i -X POST http://localhost:8080/api/requests -H "Content-Type: application/json" -d "@body.json"
```

Kết quả:

```text
HTTP/1.1 400
{"error":"quantity must be a multiple of the pack size (10)"}
```

#### Ca thành công – quantity là bội pack size

Body `body.json`:

```json
{
  "materialId": 2,
  "departmentName": "Test Pack Size",
  "neededDate": "2026-12-24",
  "quantity": 30
}
```

Lệnh:

```shell
curl.exe -i -X POST http://localhost:8080/api/requests -H "Content-Type: application/json" -d "@body.json"
```

Kết quả:

```text
HTTP/1.1 201
{
  "request": {
    "id": 23,
    "materialId": 2,
    "quantity": 30,
    "unitPrice": 4000,
    "baseAmount": 120000,
    "status": "PENDING"
  }
}
```

#### Ca lỗi – quantity vượt tồn kho

Body `body.json`:

```json
{
  "materialId": 5,
  "departmentName": "Test Stock Limit",
  "neededDate": "2026-12-24",
  "quantity": 410
}
```

Lệnh:

```shell
curl.exe -i -X POST http://localhost:8080/api/requests -H "Content-Type: application/json" -d "@body.json"
```

Kết quả:

```text
HTTP/1.1 409
{"error":"Not enough stock for this material"}
```

#### Regression chức năng hiện có

Lệnh và kết quả:

```shell
curl.exe -i "http://localhost:8080/api/requests?status=PENDING"
curl.exe -i http://localhost:8080/api/materials
```

Cả hai endpoint đều trả `HTTP/1.1 200` và dữ liệu hợp lệ.

---

## 3. Bằng chứng chạy thật – mục 4.2 (Tăng số lượng và lịch sử)

Xem chi tiết lệnh và kết quả chạy thật tại **Mục 7 – Bước 4 – tăng số lượng và lịch sử** bên dưới (bao gồm tăng `#5` 3 lần với +20/+40/+50 cho fee lần 3 `276000`, lần 4 `409`; `#6` lên `12` `200`, lên `13` `409`; `#7` `409`; `#3` `409`; payload sai `400`; `GET /api/requests/6/history` `200`).

---

## 4. Bằng chứng chạy thật – mục 4.3 (Xuất kho và báo cáo)

Xem chi tiết lệnh và kết quả chạy thật tại **Mục 7 – Bước 5 – xuất kho và tính phí** và **Bước 6 – báo cáo xuất kho theo tháng** bên dưới (bao gồm làm tròn xuống `24000`, tối thiểu `10000`, giao tận nơi có phí `30000` và miễn phí `0` từ `1.500.000`, tồn kho giảm sau khi xuất, `deliveryType` sai `400`, xuất yêu cầu chưa duyệt `409`, xuất thiếu tồn kho `#8` `409` giữ nguyên `APPROVED` và tồn kho `30`, báo cáo tháng `2026-12`/`2026-11`/`2025-12`/`2026-01` `200` và tham số sai `400`).

---

## 5. Phản biện mã agent – mục 4.4 (`sample-agent.diff`)

**Bản phản biện cuối chốt ở Bước 8.**

| STT | Đoạn mã lỗi                                                                                        | Hậu quả khi chạy thật (ví dụ bằng dữ liệu mẫu)                                                                         | Cách sửa đúng                                                                                                                                              |
| --- | -------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 1   | `r.getNeededDate().getMonthValue() == targetMonth.getMonthValue()` trong `listRequests`            | Tháng `2026-12` có thể khớp nhầm yêu cầu cùng tháng của năm khác, ví dụ yêu cầu 2025-12; lọc không đúng cả năm/tháng.  | So sánh khoảng ngày `neededDate >= startOfMonth` và `neededDate < nextMonth`, hoặc so sánh đầy đủ `YearMonth.from(r.getNeededDate()).equals(targetMonth)`. |
| 2   | `if (request.getModifyCount() > MAX_INCREASE_COUNT)` trong `increaseQuantity`                      | Với `modifyCount == 3`, điều kiện sai nên lần tăng thứ tư vẫn được phép; số lần tăng vượt giới hạn 3.                  | Dùng `if (request.getModifyCount() >= MAX_INCREASE_COUNT)`.                                                                                                |
| 3   | `IssueRequest request = issueRequestRepository.findById(requestId).get()` trong `increaseQuantity` | Khi tăng yêu cầu với id không tồn tại, `.get()` có thể ném `NoSuchElementException` thay vì trả `404 {"error":"..."}`. | Dùng `findById(requestId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Request not found"))`.                                                 |

---

## 6. Git, phạm vi sửa và build (mục 4.5)

Dán kết quả `git log --oneline`, `git diff --stat <commit đầu> HEAD`, `git status` và `npm run build` (trong `frontend/`). Ghi 1–2 câu nhận xét: có tệp nào bị sửa ngoài phạm vi không.

```text
$ git log --oneline
0480ad8 feat: connect stockroom actions in React UI
a15e9d3 feat: add monthly issued-stock report
1fa485a feat: issue approved requests and calculate fees
da8be49 feat: add quantity increases and history
2bb7a25 feat: approve pending issue requests
0bffd43 feat: filter requests by month and status
9b4f72f fix: enforce material pack size on request creation
35ea362 docs: add agent conventions specification and plan
13f1bbb first commit

$ git diff --stat 13f1bbb HEAD
 AGENT.md                                           | 261 ++++++++++++++
 docs/plan.md                                       | 340 ++++++++++++++++++
 docs/spec.md                                       | 390 +++++++++++++++++++++
 .../controller/IssueRequestController.java         |  30 +-
 .../com/stockroom/controller/ReportController.java |  24 ++
 .../com/stockroom/dto/IncreaseQuantityRequest.java |  21 ++
 .../com/stockroom/dto/IssueDeliveryRequest.java    |  17 +
 .../stockroom/dto/MonthlyIssueReportResponse.java  |  72 ++++
 .../com/stockroom/model/IssueQuantityHistory.java  |  89 +++++
 .../repository/IssueQuantityHistoryRepository.java |  10 +
 .../repository/IssueRequestRepository.java         |  14 +
 .../stockroom/repository/MaterialRepository.java   |   9 +
 .../com/stockroom/service/IssueRequestService.java | 237 ++++++++++++-
 stockroom-supply/doc/requirements.md               | 267 ++++++++++++++
 stockroom-supply/frontend/src/App.jsx              | 224 ++++++++----
 stockroom-supply/frontend/src/api/requestsApi.js   |  42 ++-
 stockroom-supply/frontend/src/styles.css           |   1 +
 submission.md                                      | 278 ++++++++++++++-
 18 files changed, 2254 insertions(+), 72 deletions(-)

$ git status -s
?? .vscode/
?? stockroom-supply/backend/bin/

$ npm run build
> stockroom-frontend@1.0.0 build
> vite build
✓ 32 modules transformed.
dist/index.html                   0.42 kB │ gzip:  0.29 kB
dist/assets/index-C10UJRGn.css    1.01 kB │ gzip:  0.49 kB
dist/assets/index-VuHa1t96.js   151.02 kB │ gzip: 48.43 kB
✓ built in 542ms
```

Nhận xét phạm vi sửa: Không có tệp nào ngoài phạm vi bị sửa; `database/init.sql`, `sample-agent.diff`, `.env` và cấu hình `STOCKROOM_TODAY` đều được giữ nguyên.

---

## 7. Bằng chứng chạy thật – mục 4.3 (Xuất kho và báo cáo)

### Bước 3 – duyệt yêu cầu

Lệnh backend và build:

```shell
cd stockroom-supply/backend
.\gradlew.bat compileJava
npm run build
```

Compile backend: `BUILD SUCCESSFUL`. Frontend Vite build: `32 modules transformed`, build thành công.

#### Ca thành công – duyệt #1 từ PENDING sang APPROVED

Lệnh:

```shell
curl.exe -i -X POST http://localhost:8080/api/requests/1/approve
```

Kết quả: `HTTP/1.1 200`, response trả trực tiếp IssueRequest với `status: "APPROVED"`.

#### Ca lỗi – neededDate đã qua

Lệnh:

```shell
curl.exe -i -X POST http://localhost:8080/api/requests/3/approve
```

Kết quả: `HTTP/1.1 409`, `{"error":"The needed date has passed"}`.

#### Ca lỗi – yêu cầu không còn PENDING

Lệnh:

```shell
curl.exe -i -X POST http://localhost:8080/api/requests/4/approve
```

Kết quả: `HTTP/1.1 409`, `{"error":"Only PENDING requests can be approved"}`.

#### Ca lỗi – ID không tồn tại

Lệnh:

```shell
curl.exe -i -X POST http://localhost:8080/api/requests/999/approve
```

Kết quả: `HTTP/1.1 404`, `{"error":"Request not found"}`.

### Bước 4 – tăng số lượng và lịch sử

Lệnh backend và build:

```shell
cd stockroom-supply/backend
.\gradlew.bat clean compileJava
.\gradlew.bat bootRun

cd stockroom-supply/frontend
npm run build
```

Backend compile: `BUILD SUCCESSFUL`. Frontend Vite build: `32 modules transformed`, build thành công.

#### #5 – ba lần tăng và fee lần 3

Body lần 1 `{ "newQuantity": 120 }`: `HTTP/1.1 200`, fee `120000`, quantity `120`, modifyCount `1`.

Body lần 2 `{ "newQuantity": 160 }`: `HTTP/1.1 200`, fee `228000`, quantity `160`, modifyCount `2`.

Body lần 3 `{ "newQuantity": 210 }`: `HTTP/1.1 200`, fee `276000`, quantity `210`, modifyCount `3`. Lịch sử có ba dòng 20/40/50 đơn vị.

Body lần 4 `{ "newQuantity": 220 }`: `HTTP/1.1 409`, `{"error":"Maximum increase count reached"}`.

#### #6 – tăng đúng tồn kho và vượt tồn kho

Body `{ "newQuantity": 12 }`: `HTTP/1.1 200`, quantity `12`, fee `6900000`, lịch sử thành công.

Body `{ "newQuantity": 13 }`: `HTTP/1.1 409`, `{"error":"New quantity exceeds available stock"}`.

#### #7, #3 và ID không tồn tại

- #7 đã modifyCount `3`: `409 Maximum increase count reached`.
- #3 có neededDate trước TODAY và payload hợp lệ: `409 The needed date has passed`.
- ID `999`: `404 Request not found`.

#### Payload sai và lịch sử

- Chuỗi `"60"`: `400 newQuantity must be a whole number`.
- Số thập phân `60.5`: `400 newQuantity must be a whole number`.
- Thiếu body: `400 newQuantity must be a whole number`.
- `GET /api/requests/6/history`: `HTTP/1.1 200`, trả một dòng lịch sử 6 → 12 với fee `6900000`.

### Bước 5 – xuất kho và tính phí

Lệnh backend và build:

```shell
cd stockroom-supply/backend
.\gradlew.bat compileJava
.\gradlew.bat bootRun

cd stockroom-supply/frontend
npm run build
```

Backend compile: `BUILD SUCCESSFUL`. Frontend Vite build: `32 modules transformed`, build thành công (`dist/assets/index-ToXNvM9F.js 149.34 kB`).

#### Ca thành công – xuất kho PICKUP, DOOR và biên phí

- `#4` (`APPROVED`, tạm tính `2.500.000`, `{"deliveryType":"DOOR"}`): `HTTP/1.1 200`, `handlingFee: 50000`, `deliveryFee: 0`, `totalAmount: 2550000`, `issuedDate: "2026-12-18"`, `status: "ISSUED"`, tồn kho vật tư 7 giảm từ `25` xuống `15`.
- `#5` (`APPROVED`, tạm tính `1.224.000`, `{"deliveryType":"DOOR"}`): `HTTP/1.1 200`, `handlingFee: 24000` (24.480 làm tròn xuống hàng nghìn), `deliveryFee: 30000`, `totalAmount: 1278000`, `issuedDate: "2026-12-18"`, `status: "ISSUED"`, tồn kho vật tư 5 giảm từ `400` xuống `190`.
- `#1` (`APPROVED`, tạm tính `1.440.000`, `{"deliveryType":null}`): `HTTP/1.1 200`, mặc định `deliveryType: "PICKUP"`, `handlingFee: 28000`, `deliveryFee: 0`, `totalAmount: 1468000`, `issuedDate: "2026-12-18"`, `status: "ISSUED"`, tồn kho vật tư 1 giảm từ `150` xuống `130`.
- Ca biên `#24` (tạm tính `420.000`, `{"deliveryType":"DOOR"}`): `HTTP/1.1 200`, `handlingFee: 10000` (mức tối thiểu), `deliveryFee: 30000`, `totalAmount: 460000`.
- Ca biên `#25` (tạm tính `1.500.000`, `{"deliveryType":"DOOR"}`): `HTTP/1.1 200`, `handlingFee: 30000`, `deliveryFee: 0` (đạt ngưỡng miễn phí giao hàng), `totalAmount: 1530000`.

#### Ca lỗi – sai deliveryType, không tồn tại, sai trạng thái, thiếu tồn kho

- ID `999` với `{"deliveryType":"door"}`: `HTTP/1.1 404`, `{"error":"Request not found"}`.
- `#4` với `{"deliveryType":"door"}`: `HTTP/1.1 400`, `{"error":"Invalid deliveryType"}`.
- `#4` với `{"deliveryType":""}`: `HTTP/1.1 400`, `{"error":"Invalid deliveryType"}`.
- `#2` (`PENDING`), `#13` (`ISSUED`), `#11` (`REJECTED`) với `{"deliveryType":"PICKUP"}`: `HTTP/1.1 409`, `{"error":"Only APPROVED requests can be issued"}`.
- `#8` (`APPROVED`, quantity `40` > tồn kho `30`) với `{"deliveryType":"DOOR"}`: `HTTP/1.1 409`, `{"error":"Not enough stock for this material"}`, giữ nguyên trạng thái `APPROVED` và tồn kho `30`.
- `#24` sau khi `ISSUED` gọi duyệt (`409 Only PENDING requests can be approved`) và tăng số lượng (`409 Only PENDING or APPROVED requests can be increased`).

### Bước 6 – báo cáo xuất kho theo tháng

Lệnh backend và build:

```shell
cd stockroom-supply/backend
.\gradlew.bat compileJava
.\gradlew.bat bootRun

cd stockroom-supply/frontend
npm run build
```

Backend compile: `BUILD SUCCESSFUL`. Frontend Vite build: `32 modules transformed`, build thành công (`dist/assets/index-D3BW8aHC.js 150.86 kB`).

#### Ca thành công – `GET /api/reports/issued-monthly`

- `month=2026-12`: `HTTP/1.1 200`, đủ 3 loại: `OFFICE` (`3` request, `120` đơn vị, `4655000`), `CLEANING` (`4`, `500`, `3337000`), `IT` (`4`, `22`, `7476000`); tổng tháng `11` request, `642` đơn vị, `15468000`.
- `month=2026-11`: `HTTP/1.1 200`, `OFFICE` (`1`, `24`, `226000`), `CLEANING` (`0`, `0`, `0`), `IT` (`0`, `0`, `0`); tổng tháng `1` request, `24` đơn vị, `226000`.
- `month=2025-12` (khác năm): `HTTP/1.1 200`, `OFFICE` (`1`, `50`, `3672000`), `CLEANING` (`1`, `16`, `878000`), `IT` (`0`, `0`, `0`); tổng tháng `2` request, `66` đơn vị, `4550000`.
- `month=2026-01` (không có dữ liệu): `HTTP/1.1 200`, cả 3 loại và tổng tháng đều `0`.

#### Ca lỗi – tham số `month`

- Thiếu `month`: `HTTP/1.1 400`, `{"error":"month must be a valid YYYY-MM month"}`.
- `month=2026-13`: `HTTP/1.1 400`, `{"error":"month is not a valid month"}`.
- `month=2026-1`: `HTTP/1.1 400`, `{"error":"month must be a valid YYYY-MM month"}`.
