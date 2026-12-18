# Đặc tả StockRoom Supply

> Trạng thái: BẢN NHÁP — chưa chốt. Chỉ ghi file sau giai đoạn 1, chưa lập plan hay code.

## 1. Phạm vi làm

Thực hiện trên Backend Spring Boot 3/Java 17, MySQL 8 và Frontend React/Vite:

- Sửa tạo yêu cầu để bắt buộc số lượng là bội số của `packSize`.
- Thêm lọc yêu cầu theo tháng, có thể kết hợp với trạng thái.
- Thêm duyệt yêu cầu `PENDING` → `APPROVED`.
- Thêm tăng số lượng với tính phí, giới hạn lần tăng và lưu lịch sử MySQL.
- Thêm xem lịch sử tăng số lượng.
- Thêm xuất kho cho yêu cầu `APPROVED`, tính tiền và cập nhật tồn kho.
- Thêm báo cáo xuất kho theo tháng, đủ ba loại vật tư `OFFICE`, `CLEANING`, `IT`.
- Cập nhật giao diện cho ô tháng, nút thao tác theo trạng thái, chọn cách giao, lịch sử và báo cáo.
- Giữ các chức năng xem vật tư, tạo yêu cầu, lọc trạng thái và chặn vượt tồn kho.

## 2. Phạm vi không làm

- Không sửa `database/init.sql`.
- Không sửa `sample-agent.diff`.
- Không thay đổi `.env`, `.env.example` hoặc `STOCKROOM_TODAY`.
- Không đổi fallback ngày trong cấu hình.
- Không ghi cứng id, ngày hoặc số tiền dữ liệu mẫu trong mã nguồn.
- Không sửa chức năng có sẵn ngoài các điểm bắt buộc nêu trên.
- Không refactor lại toàn bộ `App.jsx`; chỉ tách component khi cần cho lịch sử/báo cáo.
- Không đổi cấu trúc hệ thống ngoài các file cần thiết cho tính năng.
- Không dùng native SQL.
- Không dùng `LocalDate.now()`, `LocalDateTime.now()`, `Instant.now()`, `CURDATE()`, `NOW()` hoặc `new Date()` cho nghiệp vụ.

## 3. Quy tắc chung

- Ngày hệ thống được đọc từ `stockroom.today`, lấy từ `STOCKROOM_TODAY` trong `.env`.
- Ngày API có dạng nghiêm ngặt `YYYY-MM-DD`.
- Tháng API có dạng nghiêm ngặt `YYYY-MM`; năm và tháng đều phải hợp lệ.
- Tiền là số nguyên VND, không dùng số thập phân trong JSON.
- Mọi lỗi trả `{ "error": "..." }`.
- Mã lỗi:
  - `400`: dữ liệu, tham số hoặc payload sai.
  - `404`: yêu cầu không tồn tại.
  - `409`: trạng thái hoặc quy tắc nghiệp vụ bị vi phạm.
- Hằng số nghiệp vụ dùng tên hằng có nghĩa, không hard-code số liệu mẫu.

## 4. API

### 4.1. Tạo yêu cầu

`POST /api/requests`

Request:

```json
{
  "materialId": 1,
  "departmentName": "Phong IT",
  "neededDate": "YYYY-MM-DD",
  "quantity": 30
}
```

Phản hồi thành công: `201`.

Kiểm tra theo thứ tự:

1. `departmentName` không rỗng → `400`.
2. `materialId` tồn tại? Không có thì `404`; thiếu thì `400`.
3. `neededDate` đúng định dạng `YYYY-MM-DD` và không trước TODAY → `400`.
4. `quantity` là số nguyên và ≥ 1 → `400`.
5. `quantity` không là bội số `packSize` → `400`.
6. `quantity` > tồn kho hiện tại → `409`.

Lưu `unitPrice` của vật tư lúc tạo và `baseAmount = quantity × unitPrice`.

### 4.2. Danh sách và lọc yêu cầu

`GET /api/requests?status={status}&month={YYYY-MM}`

- `status` tùy chọn.
- `month` tùy chọn.
- Khi có cả hai, áp dụng đồng thời cả trạng thái và tháng.
- Lọc theo `neededDate` đúng cả năm và tháng bằng khoảng ngày.
- Không dùng native SQL.
- Tháng sai định dạng hoặc không hợp lệ → `400`.
- `status` không thuộc enum → `400`.
- Kết quả sắp xếp tăng dần theo id.

### 4.3. Duyệt yêu cầu

`POST /api/requests/{id}/approve`

Thứ tự kiểm tra:

1. Không tìm thấy yêu cầu → `404`.
2. Trạng thái không phải `PENDING` → `409`.
3. `neededDate < TODAY` → `409`.

- `neededDate == TODAY` được duyệt.
- Duyệt không kiểm tra tồn kho và không trừ tồn kho.
- Thành công đổi `PENDING` → `APPROVED` và trả thẳng object yêu cầu đã cập nhật.

Phản hồi:

```json
{}
```

### 4.4. Tăng số lượng

`POST /api/requests/{id}/increase`

Request:

```json
{
  "newQuantity": 42
}
```

Thứ tự kiểm tra:

1. Không tìm thấy yêu cầu → `404`, kể cả khi payload thiếu hoặc sai.
2. Payload `newQuantity` thiếu hoặc sai kiểu/sai payload → `400`.
3. `newQuantity <= quantity` → `400`.
4. `newQuantity` không là bội số `packSize` → `400`.
5. Số đơn vị thêm `newQuantity - quantity` > 60 → `400`.
6. Trạng thái không phải `PENDING` hoặc `APPROVED` → `409`.
7. `neededDate < TODAY` → `409`.
8. `modifyCount >= 3` → `409`.
9. `newQuantity > stockQuantity` → `409`.

Sau thành công:

- Giữ nguyên trạng thái.
- Cập nhật `quantity = newQuantity`.
- Tăng `modifyCount` thêm 1.
- Cộng phí lần tăng vào `addedAmount`.
- Lưu dòng lịch sử.
- Cập nhật và lưu trong cùng transaction.

Phản hồi:

```json
{
  "request": {},
  "fee": 276000,
  "history": []
}
```

`history` là toàn bộ lịch sử của yêu cầu, sắp xếp tăng dần theo id.

### 4.5. Xem lịch sử tăng số lượng

`GET /api/requests/{id}/history`

- Không tìm thấy yêu cầu → `404`.
- Thành công trả danh sách lịch sử; response đề xuất:

```json
{
  "history": []
}
```

### 4.6. Xuất kho

`POST /api/requests/{id}/issue`

Request:

```json
{
  "deliveryType": "PICKUP"
}
```

- `deliveryType` không bắt buộc.
- Thiếu trường hoặc `null` → mặc định `PICKUP`.
- Body có thể vắng hẳn và vẫn ra `PICKUP`.
- Chuỗi rỗng hoặc giá trị khác `PICKUP`/`DOOR`, kể cả `"door"`, → `400`.

Thứ tự kiểm tra:

1. Không tìm thấy yêu cầu → `404`, kể cả khi payload delivery sai.
2. Payload deliveryType không hợp lệ → `400`.
3. Trạng thái không phải `APPROVED` → `409`.
4. `quantity > stockQuantity` → `409`.

Sau thành công:

- Tính tạm tính = `baseAmount + addedAmount`.
- Tính phí quản lý: 2% tạm tính, làm tròn xuống đến bội 1.000.
- Phí quản lý tối thiểu: 10.000.
- Nếu `deliveryType == DOOR`:
  - phí giao = 0 khi tạm tính ≥ 1.500.000;
  - phí giao = 30.000 với tạm tính < 1.500.000.
- `PICKUP` luôn có phí giao 0.
- `totalAmount = provisionalAmount + handlingFee + deliveryFee`.
- Trừ tồn kho đúng bằng `quantity`.
- Lưu `deliveryType`, `handlingFee`, `deliveryFee`, `totalAmount`, `issuedDate = TODAY`.
- Đổi trạng thái từ `APPROVED` sang `ISSUED`.
- Thành công trả thẳng object yêu cầu đã cập nhật.

Phản hồi:

```json
{}
```

## 5. Thiết kế bảng lịch sử

Sử dụng JPA entity `IssueQuantityHistory`, repository `IssueQuantityHistoryRepository`.

Bảng: `issue_quantity_history`

| Cột                | Kiểu   | Ràng buộc                                      |
| ------------------ | ------ | ---------------------------------------------- |
| `id`               | BIGINT | PRIMARY KEY, AUTO_INCREMENT                    |
| `issue_request_id` | BIGINT | NOT NULL, FOREIGN KEY tới `issue_requests(id)` |
| `old_quantity`     | INT    | NOT NULL                                       |
| `new_quantity`     | INT    | NOT NULL                                       |
| `added_quantity`   | INT    | NOT NULL                                       |
| `fee`              | INT    | NOT NULL                                       |
| `performed_date`   | DATE   | NOT NULL, từ TODAY                             |

- Hibernate được cấu hình để entity tự tạo/cập nhật bảng sau khi Backend khởi động.
- Không sửa `init.sql`; nạp lại `init.sql` không được xem là cơ chế tạo bảng lịch sử.
- Khi nạp lại database: dừng Backend, nạp `init.sql`, khởi động lại Backend để JPA tạo bảng mới.
- Giả định đã kiểm: `backend/src/main/resources/application.properties` có `spring.jpa.hibernate.ddl-auto=update`.
- Với cấu hình này, Hibernate được phép tạo/cập nhật bảng `issue_quantity_history` khi Backend khởi động.
- Không cần đổi `application.properties`; nếu implementation sau này cần, phải ghi rõ thay đổi trước khi thực hiện.

## 6. Công thức tiền

### 6.1. Phí tăng số lượng

Tính riêng cho mỗi lần tăng theo `unitPrice` hiện lưu trong yêu cầu.

- Gọi số đơn vị thêm thuộc từng bậc là `n1`, `n2`, `n3`:
  - `n1`: đơn vị thêm thứ 1–20.
  - `n2`: đơn vị thêm thứ 21–40.
  - `n3`: từ đơn vị thêm thứ 41 trở đi.
- Công thức: `fee = unitPrice × (100×n1 + 90×n2 + 80×n3) / 100`.
- Thực hiện bằng `long`/`BigDecimal` để tránh tràn và sai số; làm tròn `HALF_UP` đúng một lần ở cuối thành số nguyên VND.
- Không làm tròn riêng từng bậc.

Ví dụ 50 đơn vị, đơn giá 6.000:

- 20 × 6.000 = 120.000
- 20 × 5.400 = 108.000
- 10 × 4.800 = 48.000
- Tổng = 276.000

### 6.2. Phí quản lý kho

- Tạm tính = `baseAmount + addedAmount`.
- Phí thô = floor(tạm tính × 2 / 100).
- Làm tròn xuống hàng nghìn: `phí thô - (phí thô % 1000)`.
- Tối thiểu 10.000.

Ví dụ:

- Tạm tính 1.234.000: 2% = 24.680 → 24.000.
- Tạm tính 420.000: 2% = 8.400; làm tròn 8.000 rồi tối thiểu 10.000.
- Tạm tính 1.500.000: 2% = 30.000.

### 6.3. Phí giao hàng

- `PICKUP`: 0.
- `DOOR`, tạm tính < 1.500.000: 30.000.
- `DOOR`, tạm tính ≥ 1.500.000: 0.

## 7. Báo cáo xuất kho theo tháng

`GET /api/reports/issued-monthly?month=YYYY-MM`

- Thiếu `month` hoặc sai định dạng/lịch âm → `400`.
- Lọc `ISSUED` có `issuedDate` thuộc đúng năm và tháng.
- Luôn trả đủ ba dòng:
  - `OFFICE`
  - `CLEANING`
  - `IT`
- Mỗi dòng gồm:
  - `category`;
  - `issuedRequestCount`;
  - `issuedQuantity`;
  - `totalAmount`.
- Response thêm `month`, `totalRequestCount`, `totalQuantity`, `totalAmount`.
- Loại không có yêu cầu: số request, số lượng và tiền đều bằng 0.

## 8. Quy tắc tự quyết — xuất kho khi thiếu tồn kho

**Câu hỏi:** Khi yêu cầu đã `APPROVED` có `quantity` lớn hơn tồn kho hiện tại, hệ thống có được xuất một phần không?

**Đề xuất/đã chốt:** Không xuất một phần.

**Quyết định:** Trả `409`, giữ nguyên trạng thái `APPROVED`, không trừ tồn kho, không cập nhật delivery, phí hoặc ngày xuất.

**Lý do:** Dữ liệu request đầy đủ, tránh ghi trạng thái `ISSUED` khi chưa xuất đủ số lượng; tránh phát sinh logic bán xuất/bán tính phí không có trong đề; giao dịch không làm thay đổi dữ liệu khi thiếu hàng.

**Ca kiểm:** Yêu cầu #8 cần 40 đôi găng tay nhưng tồn kho hiện chỉ còn 30. Gọi xuất với `DOOR`:

- Kết quả mong đợi: `409`.
- Trạng thái yêu cầu vẫn `APPROVED`.
- Tồn kho vẫn 30.
- Không đổi `issuedDate`, `handlingFee`, `deliveryFee`, `totalAmount`.

## 9. Concurrency và transaction

- Tăng số lượng: `@Transactional`; khóa yêu cầu trước, sau đó khóa vật tư.
- Xuất kho: `@Transactional`; khóa yêu cầu trước, sau đó khóa vật tư.
- Dùng pessimistic lock cho hai entity theo thứ tự yêu cầu rồi vật tư để giảm nguy cơ cập nhật đồng thời.
- Nếu bất kỳ quy tắc nghiệp vụ hoặc lưu lịch sử thất bại, transaction rollback toàn bộ thay đổi.
- Tăng số lượng không làm giảm tồn kho.
- Xuất kho trừ tồn kho một lần duy nhất; sau khi thành `ISSUED`, không cho tăng hoặc duyệt.

## 10. Trường hợp biên

- Tạo quantity bằng đúng tồn kho: được, nếu là bội số pack size.
- Tạo quantity lớn hơn tồn kho: `409`.
- Tạo quantity không là bội số pack size: `400`.
- Duyệt ngày cần bằng TODAY: được.
- Duyệt ngày cần trước TODAY: `409`.
- Tăng ngày cần bằng TODAY: được.
- Tăng ngày cần trước TODAY: `409`.
- Mới quantity đúng bằng tồn kho: được nếu thỏa pack size và limit 60/3 lần.
- Mới quantity lớn hơn tồn kho: `409`, giữ nguyên quantity và không lưu history.
- Thêm 20 đơn vị: dùng đúng bậc 100% cho cả 20.
- Thêm 21 đơn vị: 20 đơn vị bậc 100%, 1 đơn vị bậc 90%.
- Thêm 40 đơn vị: 20 đơn vị bậc 100%, 20 đơn vị bậc 90%.
- Thêm 41 đơn vị: 20 × 100%, 20 × 90%, 1 × 80%.
- Thêm đúng 60 đơn vị: hợp lệ nếu không vượt tồn kho, pack size và lần tăng thứ ba.
- Thêm >60 đơn vị: `400`.
- `modifyCount` đang 2: lần tăng thứ ba được phép.
- `modifyCount` đang 3: lần tăng thứ tư `409`.
- Sau ISSUED: duyệt hoặc tăng đều `409`.
- Xuất thiếu tồn kho: `409`, giữ APPROVED.
- Tạm tính đúng 1.500.000 với DOOR: phí giao 0.
- Tạm tính dưới 1.500.000 DOOR: phí giao 30.000.
- Phí quản lý gần mức tối thiểu: floor 2% rồi làm tròn nghìn, cuối cùng max(10.000, kết quả).
- Tháng không có yêu cầu/lần xuất: trả đủ ba category và toàn bộ số bằng 0.
- `newQuantity` sai kiểu, là chuỗi số, số thập phân hoặc thiếu trường: `400`.
- Tháng `2026-1` hoặc `2026-12 `: `400` do không đúng định dạng nghiêm ngặt `YYYY-MM`.
- Lọc/thống kê theo ranh giới tháng: `2026-12-01` thuộc tháng 12/2026; `2027-01-01` thuộc tháng 1/2027, không thuộc tháng 12/2026.
- Yêu cầu chưa từng tăng: `GET /api/requests/{id}/history` trả `history: []` và không phải `404`.

## 11. Giao diện

- Giữ `App.jsx` làm component tổng; tách component lịch sử/báo cáo nếu làm code dễ đọc hơn.
- Ô lọc trạng thái giữ nguyên, thêm ô `<input type="month">`.
- Ô tháng và trạng thái có thể kết hợp.
- Nút Duyệt chỉ hiện cho `PENDING`.
- Nút Tăng chỉ hiện cho `PENDING` hoặc `APPROVED`.
- Nút Xuất chỉ hiện cho `APPROVED`.
- Khi xuất, hiển thị dropdown `PICKUP`/`DOOR`, có thể mặc định `PICKUP`.
- Lịch sử mở bằng nút trong dòng yêu cầu hoặc panel riêng.
- Sau thao tác thành công tải lại danh sách cần thiết và giữ bộ lọc hiện tại.
- Sau xuất kho tải lại cả yêu cầu và vật tư.
- Báo cáo hiển thị đủ ba dòng Office/Cleaning/IT, kể cả dòng số 0, cùng tổng tháng.
- Tiền hiển thị bằng hàm `money()` và hậu tố `VND`.
- Bắt mọi lỗi API và hiển thị banner, không để lỗi đỏ trên Console.

## 12. Tiêu chí hoàn thành chức năng

- Tạo yêu cầu sai quy cách trả `400`; đúng bội số được `201`.
- Lọc tháng chính xác cả năm/tháng và kết hợp trạng thái.
- Duyệt đúng PENDING, chặn sai trạng thái/ngày qua/không tồn tại.
- Tăng đúng công thức phí, giới hạn tăng, tồn kho và lịch sử.
- Xuất kho đúng trạng thái, cách giao, tồn kho, phí và ngày xuất.
- Báo cáo đúng theo loại và tổng tháng.
- Reload trang không mất dữ liệu/lịch sử.
- `npm run build` không lỗi và Console không có lỗi đỏ.
- Chức năng tạo/lọc/tồn kho hiện có vẫn hoạt động.

## 13. Cách kiểm

- Windows backend: `cd backend && .\gradlew.bat bootRun`.
- Windows API: `curl.exe -i`.
- Frontend: `cd frontend && npm run build`.
- Khi nạp lại init.sql: dừng Backend trước, nạp `database/init.sql`, khởi động lại Backend để JPA tạo bảng lịch sử.

## Bổ sung

### 14. Ca biên

- `newQuantity` sai kiểu, là chuỗi số, số thập phân hoặc thiếu trường: `400`.
- Tháng `2026-1` hoặc `2026-12 `: `400` do không đúng định dạng nghiêm ngặt `YYYY-MM`.
- Lọc/thống kê theo ranh giới tháng: `2026-12-01` thuộc tháng 12/2026; `2027-01-01` thuộc tháng 1/2027, không thuộc tháng 12/2026.
- Yêu cầu chưa từng tăng: `GET /api/requests/{id}/history` trả `history: []` và không phải `404`.
