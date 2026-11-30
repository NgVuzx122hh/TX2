# Kiểm thử tích hợp - Câu 2.2

## Môi trường và phạm vi

- Java 17, Spring Boot 3.3.13, Maven.
- Vehicle Service: port 8081; Rental Service: port 8082.
- MySQL mặc định: `db_vehicle` và `db_rental` riêng biệt.
- Profile `local` dùng hai H2 in-memory database tách biệt để chạy hai ứng dụng độc lập khi không có MySQL. Đây vẫn là REST qua HTTP giữa hai ứng dụng thật; dữ liệu mẫu do Vehicle Service seed vào database cục bộ của chính Provider.
- Không sử dụng Eureka hoặc Docker.

## Ca kiểm thử

| ID | Trường hợp | Dữ liệu/thao tác | Kết quả mong đợi | Kết quả thực tế |
|---|---|---|---|---|
| IT-01 | Provider liệt kê xe | `GET /api/v1/vehicles` | `200`, có xe mẫu ở trạng thái `AVAILABLE` | Đã chạy: `200`, 4 xe mẫu |
| IT-02 | Tạo đơn qua hai ứng dụng | POST rental với `vehicleId=1`, `rentalDays=3` | Consumer gọi GET và PATCH Provider; trả `201`; xe thành `RENTED` và đơn được lưu | Đã chạy sau khi chuyển sang JDK HTTP request factory: `201`; GET Provider xác nhận xe `RENTED` |
| IT-03 | Xe không tồn tại | POST rental với ID không có trong Provider | `404`, JSON lỗi chuẩn; không lưu đơn | Đã chạy: `404` |
| IT-04 | Xe không sẵn sàng | POST thuê lại ID đã `RENTED` | `409`; không tạo đơn thứ hai | Đã chạy: `409` |
| IT-05 | Provider dừng | Dừng Vehicle Service, POST rental hợp lệ với `vehicleId=2` | `503`, JSON lỗi chuẩn, Consumer vẫn hoạt động | Đã chạy thực tế sau khi dừng Provider: `503`; Consumer trả JSON lỗi chuẩn |
| IT-06 | Provider timeout | JUnit HTTP fixture trì hoãn response 300ms, read timeout 50ms | RestClient ném `ResourceAccessException`; Consumer mapping thành `503` | Đã kiểm chứng tại HTTP client: test `readTimeoutBecomesResourceAccessException` PASS; ánh xạ HTTP Consumer được kiểm tra riêng |
| IT-07 | Đầu vào không hợp lệ | Tên trống, điện thoại sai, ID/ngày thuê không hợp lệ | `400`, JSON lỗi chuẩn; không gọi nghiệp vụ | Đã chạy thực tế qua Consumer: `400`, JSON lỗi chuẩn |
| IT-08 | Provider trả lỗi HTTP khác | HTTP `500` từ upstream | Consumer trả `502 Bad Gateway`, không trả 500 mặc định | Đã kiểm tra client nhận HTTP 500 và advice mapping `502` qua MockMvc |
| IT-09 | PATCH trạng thái qua HTTP | Gọi Provider `PATCH /api/v1/vehicles/{id}/status` | `200`, response xác nhận trạng thái mới | Đã kiểm tra HTTP client và end-to-end qua IT-02 |

## Kết quả lệnh kiểm thử

Các lệnh được chạy từ thư mục từng service:

```powershell
cd source-code\vehicle-service
mvn test
```

Kết quả: **BUILD SUCCESS**, 3 tests, 0 failures, 0 errors.

```powershell
cd source-code\rental-service
mvn test
```

Kết quả gần nhất: **BUILD SUCCESS**, 15 tests, 0 failures, 0 errors. Bao gồm gọi HTTP cục bộ tới fixture để xác nhận deserialization, PATCH, HTTP 404/500 và read timeout; kiểm tra nghiệp vụ và HTTP error mapping/validation.

## Chạy hai ứng dụng để tái hiện luồng thành công

Chạy độc lập ở hai terminal:

```powershell
cd source-code\vehicle-service
mvn spring-boot:run "-Dspring-boot.run.profiles=local"
```

```powershell
cd source-code\rental-service
mvn spring-boot:run "-Dspring-boot.run.profiles=local"
```

Đã xác nhận các ứng dụng khởi động lần lượt ở cổng 8081 và 8082. Kiểm tra runtime đã gọi POST tạo đơn (201; xe chuyển sang `RENTED`), ID xe không tồn tại (404), xe đã thuê (409), request không hợp lệ (400), và dừng Provider rồi gọi Consumer (503). Gửi POST thành công tới Consumer:

```json
{
  "customerName": "Nguyen Van A",
  "customerPhone": "0901234567",
  "vehicleId": 1,
  "rentalDays": 3
}
```

Kết quả thực tế sau khi sửa lỗi HTTP PATCH: `201 Created`; Vehicle Service trả trạng thái xe `RENTED`. Lần thử đầu tiên trước khi sửa request factory trả `503`; nguyên nhân là factory ban đầu không hỗ trợ method PATCH. Đã đổi sang JDK HTTP client request factory và thêm test hồi quy cho PATCH.

MySQL chưa chạy trên máy kiểm thử (cổng 3306 đóng), do đó kiểm thử chạy ứng dụng dùng profile `local`/H2; cấu hình mặc định cho MySQL đã biên dịch nhưng chưa được xác minh kết nối thực tế.
