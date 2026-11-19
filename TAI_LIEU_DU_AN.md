# Tài liệu dự án — Quản lý đơn hàng

Ứng dụng web quản lý đơn hàng, tồn kho, người dùng và báo cáo doanh thu.  
Kiến trúc **modular monolith** (một Spring Boot app, chia package theo nghiệp vụ) — **không phải microservice**.

---

## 1. Tổng quan

| Hạng mục | Chi tiết |
|----------|----------|
| Ngôn ngữ | Java 21 |
| Framework | Spring Boot 4.1.2 (Web MVC + JDBC) |
| CSDL | SQLite — `orders.db` (đơn + user), `inventory.db` (kho) |
| Giao diện | HTML / CSS / JS tĩnh + dialog native |
| Xác thực | Session HTTP + `BoLocDangNhap` |
| Cổng | `http://127.0.0.1:8080` |

### Chạy ứng dụng

```bash
./gradlew bootRun
```

Mở `http://127.0.0.1:8080` → chưa đăng nhập thì về `/dangnhap.html`.

Tài khoản seed (chỉ khi DB trống):

| Tài khoản | Mật khẩu | Vai trò |
|-----------|----------|---------|
| `admin` | `Admin@123` | Admin |
| `nhanvien` | `Nhanvien@123` | Nhân viên |

---

## 2. Kiến trúc hệ thống

```mermaid
flowchart TB
  subgraph Client["Trình duyệt"]
    UI["static: dangnhap, index, donhang, sanpham, nguoidung"]
  end

  subgraph App["Spring Boot — quanlydonhang :8080"]
    Auth["BoLocDangNhap + Session"]
    API_A["ApiAuth / ApiNguoiDung"]
    API_D["ApiDonHang"]
    API_K["ApiKho / ApiSanPham"]
    API_B["ApiBaoCao"]
    DV_ND["DichVuNguoiDung"]
    DV_DH["DichVuDonHang"]
    DV_K["DichVuKho"]
    DV_B["DichVuBaoCao"]
    KN["KetNoiKho — gọi bean nội bộ"]
  end

  subgraph DB["SQLite"]
    ODB[("orders.db")]
    IDB[("inventory.db")]
  end

  UI -->|HTTP + Cookie| Auth
  Auth --> API_A & API_D & API_K & API_B
  API_A --> DV_ND
  API_D --> DV_DH
  API_K --> DV_K
  API_B --> DV_B
  DV_DH --> KN --> DV_K
  DV_ND --> ODB
  DV_DH --> ODB
  DV_B --> ODB
  DV_B --> IDB
  DV_K --> IDB
```

`KetNoiKho` gọi trực tiếp `DichVuKho` (cùng JVM), không gọi HTTP giữa các “service”.

---

## 3. Cấu trúc thư mục

```
quanlydonhang/
├── src/main/java/com/nhom3/quanlydonhang/
│   ├── UngDungQuanLyDonHang.java
│   ├── cauhinh/          # Web interceptor + dual DataSource + migrate cột
│   ├── nguoidung/        # Đăng nhập + CRUD tài khoản
│   ├── donhang/          # Đơn hàng + KetNoiKho
│   ├── kho/              # Sản phẩm, giữ hàng, hoàn hàng
│   └── baocao/           # Thống kê / doanh thu / tồn thấp
├── src/main/resources/
│   ├── application.properties
│   ├── schema-donhang.sql
│   ├── schema-kho.sql
│   └── static/           # UI
│       ├── dangnhap.html
│       ├── index.html          # Báo cáo
│       ├── donhang.html        # Dialog thêm/sửa đơn
│       ├── sanpham.html        # Dialog thêm/sửa/xóa SP
│       ├── nguoidung.html
│       └── giaodien/
└── TAI_LIEU_DU_AN.md
```

---

## 4. Vai trò (Actor)

| Vai trò | Quyền |
|---------|--------|
| Khách (chưa đăng nhập) | Chỉ `/dangnhap.html`, `POST /api/auth/dang-nhap` |
| Nhân viên (`NHAN_VIEN`) | Báo cáo, đơn hàng, sản phẩm |
| Admin (`ADMIN`) | Toàn bộ + quản lý người dùng |

```mermaid
flowchart LR
  K[Khách] -->|Đăng nhập| NV[Nhân viên]
  K -->|Đăng nhập| AD[Admin]
  NV --> DH[Đơn + SP + Báo cáo]
  AD --> DH
  AD --> ND[Người dùng]
```

---

## 5. Use case tổng thể

```mermaid
flowchart TB
  subgraph Auth
    UC1[Đăng nhập]
    UC2[Đăng xuất]
  end

  subgraph BaoCao["Báo cáo — trang chủ"]
    UC3[Doanh thu theo kỳ]
    UC4[Đơn theo trạng thái]
    UC5[Tồn thấp]
  end

  subgraph Don["Đơn hàng"]
    UC6[Thêm đơn]
    UC7[Tìm / lọc]
    UC8[Cập nhật / giao / hủy / xóa]
  end

  subgraph SP["Sản phẩm"]
    UC9[Thêm]
    UC10[Sửa tên/giá/nhập tồn]
    UC11[Xóa]
  end

  subgraph User["Người dùng — Admin"]
    UC12[Thêm / Sửa / Xóa tài khoản]
  end

  UC1 --> UC3 & UC6 & UC9
  UC12 -.->|chỉ Admin| UC12
```

### Ma trận quyền

| Use case | Nhân viên | Admin |
|----------|:---------:|:-----:|
| Báo cáo / đơn / sản phẩm | ✓ | ✓ |
| Quản lý người dùng | ✗ (403) | ✓ |

---

## 6. Use case chi tiết

### 6.1 Đăng nhập

```mermaid
sequenceDiagram
  actor U as Người dùng
  participant UI as dangnhap.html
  participant API as ApiAuth
  participant DV as DichVuNguoiDung

  U->>UI: Tên + mật khẩu
  UI->>API: POST /api/auth/dang-nhap
  API->>DV: SHA-256 + kiểm tra active
  alt Sai / khóa
    DV-->>UI: 401
  else Đúng
    DV-->>UI: session + PhienDangNhap
    UI->>UI: về /
  end
```

### 6.2 Tạo đơn + giữ hàng + gắn người tạo

```mermaid
sequenceDiagram
  actor NV as Nhân viên / Admin
  participant UI as donhang.html
  participant AD as ApiDonHang
  participant DD as DichVuDonHang
  participant DK as DichVuKho

  NV->>UI: Dialog Thêm đơn
  UI->>AD: POST /orders + Idempotency-Key
  AD->>DD: tao(..., phien hiện tại)
  Note over DD: Chốt giá/tên SP vào dòng đơn<br/>Lưu ma_nguoi_tao, ten_nguoi_tao
  DD->>DK: giu(maDon)
  alt Đủ hàng
    DK-->>DD: DA_GIU → CONFIRMED
  else Thiếu hàng
    DK-->>DD: TU_CHOI → REJECTED
  end
```

### 6.3 Giá sản phẩm độc lập với doanh thu

Khi tạo đơn, hệ thống **chốt**:

- `dong_don.gia` = giá tại thời điểm bán  
- `don_hang.tong_tien` = tổng đã tính  

Đổi giá sản phẩm sau đó **không** đổi đơn cũ và **không** đổi doanh thu kỳ.

```mermaid
flowchart LR
  A[SP giá 15.000] --> B[Tạo đơn x2 = 30.000]
  B --> C[Giao xong — doanh thu +30.000]
  C --> D[Đổi SP thành 30.000]
  D --> E[Đơn cũ vẫn 30.000<br/>đơn giá dòng vẫn 15.000]
  D --> F[Đơn mới mới lấy 30.000]
```

### 6.4 Sản phẩm (dialog)

| Hành động | UI | API |
|-----------|----|-----|
| Thêm | Dialog Thêm | `POST /products` |
| Sửa tên / giá / nhập tồn | Dialog Sửa | `PUT /products/{id}` |
| Xóa | Nút Xóa | `DELETE /products/{id}` |

Không xóa được nếu:

- đang bị giữ cho đơn (`dang_giu > 0`), hoặc  
- đã nằm trong lịch sử phiếu giữ (`dong_giu`)

### 6.5 Báo cáo (trang chủ)

Kỳ lọc:

| `period` | Ý nghĩa |
|----------|---------|
| `today` | Hôm nay (Asia/Ho_Chi_Minh) |
| `7d` | 7 ngày gần nhất |
| `month` | Từ ngày 1 tháng hiện tại |
| `custom` | Cần `from`, `to` (`YYYY-MM-DD`) |

Doanh thu kỳ = tổng `tong_tien` các đơn **DELIVERED** trong khoảng.  
Có bảng chi tiết: mã đơn, khách, nhân viên tạo, hàng (kèm giá chốt), tiền, thời gian.

---

## 7. Máy trạng thái đơn hàng

```mermaid
stateDiagram-v2
  [*] --> PENDING: Tạo đơn

  PENDING --> CONFIRMED: Giữ hàng OK
  PENDING --> REJECTED: Không đủ hàng

  CONFIRMED --> SHIPPING: Cập nhật
  SHIPPING --> DELIVERED: Cập nhật

  CONFIRMED --> CANCEL_PENDING: Hủy
  SHIPPING --> CANCEL_PENDING: Hủy
  CANCEL_PENDING --> CANCELLED: Hoàn kho

  REJECTED --> [*]: Có thể xóa
  CANCELLED --> [*]: Có thể xóa
  DELIVERED --> [*]: Có thể xóa
```

| Hành động | Điều kiện |
|-----------|-----------|
| Sửa tên khách | `PENDING`, `CONFIRMED`, `SHIPPING` |
| Chuyển tay | `CONFIRMED` → `SHIPPING` → `DELIVERED` |
| Hủy | `CONFIRMED` hoặc `SHIPPING` |
| Xóa | `REJECTED`, `CANCELLED`, `DELIVERED` |
| Idempotency | Header `Idempotency-Key` + cùng nội dung → trả đơn cũ |

---

## 8. Mô hình dữ liệu

```mermaid
erDiagram
  NGUOI_DUNG {
    int ma PK
    text ten_dang_nhap UK
    text mat_khau
    text ho_ten
    text vai_tro
    int dang_hoat_dong
  }

  DON_HANG {
    text ma PK
    text khoa UK
    text dau_van_tay
    text ten_khach
    int tong_tien
    text trang_thai
    text ly_do
    text ngay_tao
    int lan_thu_tiep
    int ma_nguoi_tao
    text ten_nguoi_tao
  }

  DONG_DON {
    text ma_don PK
    int ma_san_pham PK
    text ten_san_pham
    int gia
    int so_luong
  }

  SAN_PHAM {
    int ma PK
    text sku UK
    text ten
    int gia
    int ton
    int dang_giu
  }

  PHIEU_GIU {
    text ma_don PK
    text trang_thai
    text ly_do
  }

  DONG_GIU {
    text ma_don PK
    int ma_san_pham PK
    int so_luong
  }

  DON_HANG ||--o{ DONG_DON : co
  PHIEU_GIU ||--o{ DONG_GIU : co
  SAN_PHAM ||--o{ DONG_GIU : bi_giu
```

- `orders.db`: `nguoi_dung`, `don_hang`, `dong_don`  
- `inventory.db`: `san_pham`, `phieu_giu`, `dong_giu`  
- `ten_nguoi_tao` lưu snapshot tên lúc tạo đơn  
- `dong_don.gia` lưu snapshot giá lúc bán  

DB cũ được nâng cấp cột `ma_nguoi_tao`, `ten_nguoi_tao` lúc khởi động (`CauHinhDuLieu`).

---

## 9. Phân quyền

```mermaid
flowchart TD
  R[Request] --> P{Công khai?}
  P -->|Có| OK[Cho qua]
  P -->|Không| S{Có session?}
  S -->|Không| U{API?}
  U -->|Có| R401[401]
  U -->|Không| RD[Redirect đăng nhập]
  S -->|Có| A{Cần Admin?}
  A -->|Không| OK
  A -->|Có & không phải Admin| R403[403]
  A -->|Admin| OK
```

Công khai: `/dangnhap.html`, `/giaodien/**`, `POST /api/auth/dang-nhap`, `/error`.  
Chỉ Admin: `/api/nguoi-dung/**`, `/nguoidung.html`.

---

## 10. Giao diện

| Trang | URL | Ghi chú |
|-------|-----|---------|
| Đăng nhập | `/dangnhap.html` | |
| Báo cáo | `/` | Kỳ: hôm nay / 7 ngày / tháng / tùy chọn |
| Đơn hàng | `/donhang.html` | Dialog thêm + cập nhật; cột Nhân viên |
| Sản phẩm | `/sanpham.html` | Dialog thêm / sửa / xóa |
| Người dùng | `/nguoidung.html` | Chỉ Admin |

Layout chung: tab trên (`thanh-tab`), nút ngắn tiếng Việt (`Thêm`, `Sửa`, `Xóa`, `Cập nhật`, `Tìm kiếm`, `Đóng`).

---

## 11. API tóm tắt

### Auth — `/api/auth`

| Method | Path | Mô tả |
|--------|------|--------|
| POST | `/dang-nhap` | Đăng nhập |
| POST | `/dang-xuat` | Đăng xuất |
| GET | `/toi` | Phiên hiện tại |

### Đơn hàng — `/orders`

| Method | Path | Mô tả |
|--------|------|--------|
| POST | `/` | Tạo (cần `Idempotency-Key`) |
| GET | `/` | `?status=&q=&page=&size=` |
| GET | `/{ma}` | Chi tiết |
| PUT | `/{ma}` | Sửa tên / trạng thái |
| DELETE | `/{ma}` | Xóa (theo rule) |
| POST | `/{ma}/cancel` | Hủy |

Response đơn có thêm `createdById`, `createdByName`.

### Sản phẩm — `/products`

| Method | Path | Mô tả |
|--------|------|--------|
| GET | `/products` | Danh sách |
| POST | `/products` | Thêm |
| GET | `/products/{id}` | Chi tiết |
| PUT | `/products/{id}` | Sửa `name`, `price`, `addStock` |
| PUT | `/products/{id}/price` | Đổi giá (cũ) |
| POST | `/products/{id}/stock-receipts` | Nhập tồn |
| DELETE | `/products/{id}` | Xóa |

Alias: `GET/POST /san-pham`.  
Nội bộ giữ/hoàn: `/internal/reservations/...`.

### Báo cáo — `/api/bao-cao`

```
GET /api/bao-cao?period=today|7d|month|custom&from=&to=&lowStock=5
```

Trả về: `summary`, `revenueByDay`, `ordersByStatus`, `deliveredOrders`, `lowStock`.

### Người dùng — `/api/nguoi-dung` (Admin)

| Method | Path | Mô tả |
|--------|------|--------|
| GET | `/` | Danh sách |
| POST | `/` | Thêm |
| PUT | `/{ma}` | Sửa |
| DELETE | `/{ma}` | Xóa |

---

## 12. Luồng UI

```mermaid
flowchart TD
  Start([Mở app]) --> Login{Đã đăng nhập?}
  Login -->|Không| DN[dangnhap.html]
  DN --> Login
  Login -->|Có| Home[Báo cáo /]
  Home --> DH[Đơn hàng — dialog]
  Home --> SP[Sản phẩm — dialog]
  Home --> ND{Admin?}
  ND -->|Có| User[Người dùng]
  DH & SP & User --> Logout[Đăng xuất] --> DN
```

---

## 13. Cấu hình / kỹ thuật

- Dual DataSource thủ công (`CauHinhDuLieu`), tắt `DataSourceAutoConfiguration`
- Transaction: `donHangTx`, `khoTx`
- Job thử lại đơn chờ: `don-hang.thu-lai-ms` (mặc định 2000 ms)
- Mật khẩu: SHA-256 hex
- Múi giờ báo cáo: `Asia/Ho_Chi_Minh`
- Problem Details bật (`spring.mvc.problemdetails.enabled=true`)

---

## 14. Kết luận kiến trúc

| Tiêu chí microservice | Hiện tại |
|----------------------|----------|
| Deploy độc lập từng service | ✗ Một process |
| Giao tiếp mạng giữa service | ✗ Gọi bean |
| DB tách theo miền | ◐ Hai file SQLite, cùng app |
| API Gateway / Discovery | ✗ |

→ **Modular monolith**: package `donhang` / `kho` / `nguoidung` / `baocao`, phù hợp đồ án nhóm; có thể tách microservice sau nếu cần.
