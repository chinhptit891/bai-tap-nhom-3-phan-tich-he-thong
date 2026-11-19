# Quản lý đơn hàng

Ứng dụng chạy bằng **Java 21, Spring Boot và Gradle Wrapper**. SQLite được nhúng qua driver JDBC. Đơn hàng và kho nằm trong **một tiến trình**, dùng hai file SQLite riêng.

```text
Trình duyệt / curl ──► Ứng dụng (:8080)
                         │
                         ├── orders.db      (đơn hàng)
                         └── inventory.db   (kho)
```

- Gói `donhang` quản lý tạo đơn, tra cứu, lọc và hủy đơn.
- Gói `kho` quản lý sản phẩm, giá, nhập kho, giữ hàng và hoàn hàng.
- Mã Java dùng tên tiếng Việt không dấu, ví dụ `DichVuDonHang`, `KhoLuuDonHang`, `DichVuKho`. Đường dẫn HTTP và các trường JSON theo hợp đồng API đã thiết kế.

## Chạy trên máy

Tại thư mục có file `gradlew`, cần JDK 21:

```bash
./gradlew bootRun
```

Mặc định lắng nghe tại `127.0.0.1:8080`. Giao diện web: [http://127.0.0.1:8080/](http://127.0.0.1:8080/). Hai file SQLite được tạo trong thư mục chạy; khởi động lại sẽ đọc được dữ liệu cũ.

| Cấu hình | Ý nghĩa |
|---|---|
| `TEP_DU_LIEU_DON` | File SQLite đơn hàng, mặc định `orders.db`. |
| `TEP_DU_LIEU_KHO` | File SQLite kho, mặc định `inventory.db`. |
| `SERVER_PORT` | Đổi cổng khi cổng mặc định đang được dùng. |

## Thử tạo, xem và hủy đơn

**1. Tạo bàn phím giá 450.000 đồng, tồn 5 cái.**

```bash
curl -sS http://127.0.0.1:8080/products \
  -H 'Content-Type: application/json' \
  -d '{"sku":"BAN-PHIM-01","name":"Bàn phím","price":450000,"availableQuantity":5}'
```

Lấy `id` sản phẩm trong phản hồi. Các lệnh bên dưới dùng `1` cho ví dụ với cơ sở dữ liệu mới.

**2. Đặt 2 cái và xem tổng tiền.**

```bash
curl -sS -i http://127.0.0.1:8080/orders \
  -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: demo-001' \
  -d '{"customerName":"Nguyễn Văn An","items":[{"productId":1,"quantity":2}]}'
```

Đơn mới trả `201` cùng mã đơn, với `totalAmount: 900000`. Khi kho đã giữ hàng, trạng thái là `CONFIRMED` và tồn khả dụng còn 3. Gửi lại cùng khóa và nội dung trả `200` cùng mã đơn. Muốn tạo giao dịch mới, dùng một khóa mới.

**3. Xem và hủy đơn.** Thay `MA_DON` bằng `id` trong phản hồi vừa nhận.

```bash
curl -sS http://127.0.0.1:8080/orders/MA_DON
curl -sS -X POST http://127.0.0.1:8080/orders/MA_DON/cancel
curl -sS http://127.0.0.1:8080/products/1
```

Khi kho xác nhận đã hoàn hàng, đơn là `CANCELLED` và tồn khả dụng trở lại 5.

## API

| API | Hành vi |
|---|---|
| `POST /orders` | Tạo đơn. Bắt buộc có header `Idempotency-Key`. Dùng lại khóa với nội dung khác trả `409`. |
| `GET /orders/{id}` | Xem trạng thái, các dòng hàng và tổng tiền. |
| `GET /orders?status=CONFIRMED&page=0&size=20` | Lọc theo trạng thái và phân trang, mỗi trang tối đa 100 đơn. |
| `POST /orders/{id}/cancel` | Hủy đơn đã xác nhận. Gửi lại khi đang hủy hoặc đã hủy trả trạng thái hiện tại. |
| `POST /products` | Tạo sản phẩm từ `sku`, `name`, `price` và `availableQuantity`. |
| `GET /products` | Liệt kê sản phẩm. |
| `GET /products/{id}` | Xem thông tin sản phẩm và số lượng khả dụng. |
| `POST /products/{id}/stock-receipts` | Nhập thêm hàng theo `quantity`. |
| `PUT /products/{id}/price` | Cập nhật `price`. Giá ghi trên đơn đã tạo được giữ theo thời điểm đặt. |
| `PUT /internal/reservations/{id}` | Giữ toàn bộ các dòng hàng theo mã đơn. |
| `PUT /internal/reservations/{id}/release` | Hoàn lại lượng hàng đã giữ của đơn. |
| `GET/POST /san-pham` | Proxy giao diện web tới kho (cùng tiến trình). |

## Trạng thái và dữ liệu

```text
PENDING ──► CONFIRMED ──► CANCEL_PENDING ──► CANCELLED
   │
   └──────► REJECTED
```

Đơn được lưu trước khi giữ hàng trong kho. Kho giữ tất cả sản phẩm trong một giao dịch SQLite, rồi trả kết quả đã giữ hoặc thiếu hàng. Tiền tính bằng đồng, lưu dưới dạng số nguyên.

## Chạy kiểm thử

```bash
./gradlew test
```

Kiểm thử HTTP (cần Python 3):

```bash
./gradlew bootJar
python3 kiemthu/kiem_thu_he_thong.py
```
