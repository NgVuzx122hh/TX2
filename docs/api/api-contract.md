# API Contract - Hệ thống cho thuê xe tự lái

## 1. Phạm vi và dịch vụ

- **Vehicle Service - Provider:** quản lý thông tin, giá thuê và trạng thái xe; mặc định chạy ở `http://localhost:8081`.
- **Rental Service - Consumer:** nhận yêu cầu thuê, gọi Vehicle Service qua REST trước khi xác nhận và lưu đơn; mặc định chạy ở `http://localhost:8082`.
- **Consumer HTTP client:** Spring `RestClient`, dùng Java `HttpClient` request factory để hỗ trợ cả `GET` và `PATCH`; connect timeout mặc định 3 giây, read timeout 5 giây.
- **Database ownership:** Vehicle Service chỉ truy cập `db_vehicle`; Rental Service chỉ truy cập `db_rental`. Không có truy cập DB xuyên service.
- Eureka, API Gateway và Docker không nằm trong phạm vi triển khai Câu 2.2.

Các database mặc định dùng MySQL. Có thể chạy profile `local` để xác minh luồng bằng hai database H2 riêng trong bộ nhớ; profile này không thay đổi cấu hình MySQL mặc định.

## 2. Provider API - Vehicle Service

### 2.1 Lấy danh sách xe

`GET /api/v1/vehicles`

**Thành công:** `200 OK`

```json
[
  {
    "id": 1,
    "licensePlate": "51A-123.45",
    "brand": "Toyota",
    "model": "Vios",
    "pricePerDay": 700000.00,
    "status": "AVAILABLE"
  }
]
```

### 2.2 Lấy thông tin xe

`GET /api/v1/vehicles/{id}`

**Thành công:** `200 OK`

```json
{
  "id": 1,
  "licensePlate": "51A-123.45",
  "brand": "Toyota",
  "model": "Vios",
  "pricePerDay": 700000.00,
  "status": "AVAILABLE"
}
```

Nếu xe không tồn tại, Provider trả `404 Not Found` với JSON lỗi chuẩn.

### 2.3 Cập nhật trạng thái xe

`PATCH /api/v1/vehicles/{id}/status`

**Request:**

```json
{
  "status": "RENTED"
}
```

Trạng thái hợp lệ: `AVAILABLE`, `RENTED`, `MAINTENANCE`.

- `200 OK`: trạng thái đã cập nhật; trả đối tượng xe.
- `400 Bad Request`: JSON hoặc enum trạng thái không hợp lệ.
- `404 Not Found`: không tìm thấy xe.
- `409 Conflict`: yêu cầu chuyển sang `RENTED` nhưng xe không còn `AVAILABLE`, gồm xung đột cập nhật đồng thời.

## 3. Consumer API - Rental Service

### 3.1 Tạo đơn thuê xe

`POST /api/v1/rentals`

**Request:**

```json
{
  "customerName": "Nguyen Van A",
  "customerPhone": "0901234567",
  "vehicleId": 1,
  "rentalDays": 3
}
```

Kiểm tra đầu vào:

- `customerName`: bắt buộc, tối đa 100 ký tự.
- `customerPhone`: bắt buộc, định dạng ký tự số điện thoại hợp lệ.
- `vehicleId`: bắt buộc, số nguyên dương.
- `rentalDays`: từ 1 đến 365.

Consumer gọi Provider tuần tự:

1. `GET /api/v1/vehicles/{vehicleId}` để lấy và xác thực xe.
2. Từ chối nếu xe không ở trạng thái `AVAILABLE`.
3. Tính `totalPrice = pricePerDay × rentalDays` bằng `BigDecimal`.
4. `PATCH /api/v1/vehicles/{vehicleId}/status` với `{"status":"RENTED"}`.
5. Chỉ khi Provider xác nhận `RENTED`, Consumer lưu đơn vào `db_rental`.

**Thành công:** `201 Created`

```json
{
  "id": 10,
  "customerName": "Nguyen Van A",
  "customerPhone": "0901234567",
  "vehicleId": 1,
  "rentalDays": 3,
  "totalPrice": 2100000.00,
  "status": "CONFIRMED"
}
```

## 4. Định dạng lỗi

Rental Service trả lỗi theo cấu trúc:

```json
{
  "timestamp": "2026-11-30T12:00:00Z",
  "status": 404,
  "error": "Not Found",
  "message": "Không tìm thấy xe với mã ID tương ứng bên Vehicle Service",
  "path": "/api/v1/rentals"
}
```

| Tình huống | HTTP status Consumer | Ghi chú |
|---|---:|---|
| Request/body không hợp lệ | 400 Bad Request | Lỗi validation hoặc JSON không đọc được |
| Provider trả 404 | 404 Not Found | Không tạo đơn |
| Xe không `AVAILABLE` | 409 Conflict | Không cập nhật hoặc tạo đơn |
| Provider trả 409 khi cập nhật trạng thái | 409 Conflict | Trạng thái xe đã thay đổi |
| Provider không kết nối được hoặc timeout | 503 Service Unavailable | `ResourceAccessException`; timeout mặc định 3s/5s |
| Provider trả HTTP lỗi khác hoặc payload sai hợp đồng | 502 Bad Gateway | Không trả response lỗi của upstream như thể là kết quả thành công |
| Rental DB không khả dụng | 503 Service Unavailable | Không trả đơn thành công; Consumer cố gắng bù trạng thái xe về `AVAILABLE` nếu đã cập nhật Provider |

## 5. Cấu hình địa chỉ Provider

`VEHICLE_SERVICE_BASE_URL` điều khiển URL gốc của Provider và mặc định là `http://localhost:8081`. Các timeout được cấu hình bằng:

- `VEHICLE_SERVICE_CONNECT_TIMEOUT` (mặc định `3s`)
- `VEHICLE_SERVICE_READ_TIMEOUT` (mặc định `5s`)

Cấu hình này cho phép thay địa chỉ Provider mà không sửa mã nguồn. Chưa dùng Eureka/Service ID trong Câu 2.2.
