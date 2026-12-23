package com.nhom3.quanlydonhang.dulieu;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import com.nhom3.quanlydonhang.kho.DichVuAnhSanPham;
import com.nhom3.quanlydonhang.kho.DichVuKho;
import com.nhom3.quanlydonhang.nguoidung.KhoLuuNguoiDung;
import com.nhom3.quanlydonhang.nguoidung.MoHinhNguoiDung.NguoiDung;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
@Order(100)
public class DichVuDuLieuMau implements ApplicationRunner {
    private static final Logger NHAT_KY = LoggerFactory.getLogger(DichVuDuLieuMau.class);
    private static final ZoneId MUI_GIO = ZoneId.of("Asia/Ho_Chi_Minh");
    private final boolean bat;
    private final DichVuKho kho;
    private final DichVuAnhSanPham anhSanPham;
    private final KhoLuuNguoiDung nguoiDung;
    private final JdbcTemplate donHangJdbc;
    private final JdbcTemplate khoJdbc;

    public DichVuDuLieuMau(
            @Value("${du-lieu-mau.enabled:true}") boolean bat,
            DichVuKho kho,
            DichVuAnhSanPham anhSanPham,
            KhoLuuNguoiDung nguoiDung,
            @Qualifier("donHangJdbc") JdbcTemplate donHangJdbc,
            @Qualifier("khoJdbc") JdbcTemplate khoJdbc) {
        this.bat = bat;
        this.kho = kho;
        this.anhSanPham = anhSanPham;
        this.nguoiDung = nguoiDung;
        this.donHangJdbc = donHangJdbc;
        this.khoJdbc = khoJdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        xoaDonTuChoiCu();
        if (!bat) {
            return;
        }
        try {
            napSanPhamNeuTrong();
            napDonHangNeuTrong();
        } catch (Exception loi) {
            NHAT_KY.warn("Khong nap duoc du lieu mau: {}", loi.getMessage());
        }
    }

    private void xoaDonTuChoiCu() {
        donHangJdbc.update("DELETE FROM dong_don WHERE ma_don IN (SELECT ma FROM don_hang WHERE trang_thai = 'REJECTED')");
        int soDon = donHangJdbc.update("DELETE FROM don_hang WHERE trang_thai = 'REJECTED'");
        khoJdbc.update("DELETE FROM phieu_giu WHERE trang_thai = 'TU_CHOI'");
        if (soDon > 0) {
            NHAT_KY.info("Da xoa {} don bi tu choi cu", soDon);
        }
    }

    private void napSanPhamNeuTrong() {
        Integer dem = khoJdbc.queryForObject("SELECT COUNT(*) FROM san_pham", Integer.class);
        if (dem != null && dem > 0) {
            return;
        }
        Path thuMuc = anhSanPham.thuMucAnh();
        for (DanhMucSanPhamMau.Mau mau : DanhMucSanPhamMau.tatCa()) {
            String tenFile = mau.sku().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-") + ".jpg";
            String anhUrl = damBaoAnh(thuMuc, tenFile, mau.nhom(), mau.sku());
            kho.tao(new DichVuKho.TaoSanPham(mau.sku(), mau.ten(), mau.gia(), mau.ton(), anhUrl));
        }
        NHAT_KY.info("Da nap {} san pham mau", DanhMucSanPhamMau.tatCa().size());
    }

    private String damBaoAnh(Path thuMuc, String tenFile, String nhom, String sku) {
        Path dich = thuMuc.resolve(tenFile);
        if (Files.exists(dich) && fileLonHon(dich, 1000)) {
            return "/anh-san-pham/" + tenFile;
        }
        // Anh mau da duoc tai san vao static/anh-san-pham; khong dung anh random.
        return Files.exists(dich) ? "/anh-san-pham/" + tenFile : null;
    }


    private static boolean fileLonHon(Path tep, long toiThieu) {
        try {
            return Files.size(tep) >= toiThieu;
        } catch (Exception e) {
            return false;
        }
    }

    private void napDonHangNeuTrong() {
        Integer dem = donHangJdbc.queryForObject("SELECT COUNT(*) FROM don_hang", Integer.class);
        if (dem != null && dem > 0) {
            return;
        }
        List<DichVuKho.SanPham> sanPham = kho.lietKe();
        if (sanPham.isEmpty()) {
            return;
        }
        List<NguoiDung> users = nguoiDung.lietKe();
        NguoiDung admin = users.stream().filter(u -> "ADMIN".equals(u.vaiTro())).findFirst().orElse(null);
        NguoiDung nv = users.stream().filter(u -> "NHAN_VIEN".equals(u.vaiTro())).findFirst().orElse(admin);
        if (admin == null) {
            return;
        }

        String[] khach = {
                "Nguyễn Văn An", "Trần Thị Bình", "Lê Minh Cường", "Phạm Thu Dung", "Hoàng Đức Em",
                "Vũ Hải Phong", "Đặng Ngọc Hà", "Bùi Quốc Huy", "Đỗ Lan Anh", "Ngô Thanh Tùng",
                "Phan Mỹ Linh", "Lý Hữu Tài", "Trịnh Mai Phương", "Mai Văn Khoa", "Châu Bảo Ngọc"
        };
        String[] trangThai = {
                "DELIVERED", "DELIVERED", "DELIVERED", "DELIVERED", "DELIVERED",
                "DELIVERED", "SHIPPING", "CONFIRMED", "CANCELLED", "DELIVERED"
        };

        LocalDate batDau = LocalDate.of(2026, 11, 1);
        LocalDate ketThuc = LocalDate.of(2026, 12, 10);
        long tongNgay = ketThuc.toEpochDay() - batDau.toEpochDay();
        int soDon = 100;

        for (int i = 0; i < soDon; i++) {
            LocalDate ngay = batDau.plusDays((i * tongNgay) / Math.max(1, soDon - 1));
            int gio = 8 + (i * 3) % 12;
            int phut = (i * 7) % 60;
            Instant ngayTao = ZonedDateTime.of(ngay.getYear(), ngay.getMonthValue(), ngay.getDayOfMonth(),
                    gio, phut, (i * 11) % 60, 0, MUI_GIO).toInstant();

            DichVuKho.SanPham sp1 = sanPham.get(i % sanPham.size());
            DichVuKho.SanPham sp2 = sanPham.get((i * 3 + 7) % sanPham.size());
            int sl1 = 1 + (i % 2);
            boolean haiSp = i % 4 != 0 && sp1.ma() != sp2.ma();
            long tong = sp1.gia() * (long) sl1 + (haiSp ? sp2.gia() : 0);
            String tt = trangThai[i % trangThai.length];
            NguoiDung taoBoi = i % 3 == 0 ? nv : admin;
            String ma = UUID.randomUUID().toString();
            String khoa = "seed-" + i + "-" + ma.substring(0, 8);

            donHangJdbc.update("""
                    INSERT INTO don_hang(ma, khoa, dau_van_tay, ten_khach, tong_tien, trang_thai, ly_do, ngay_tao,
                                         ma_nguoi_tao, ten_nguoi_tao)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, ma, khoa, "seed-fp-" + i, khach[i % khach.length], tong, tt, null,
                    ngayTao.toString(), taoBoi.ma(), taoBoi.hoTen());

            donHangJdbc.update("INSERT INTO dong_don VALUES (?, ?, ?, ?, ?)",
                    ma, sp1.ma(), sp1.ten(), sp1.gia(), sl1);
            if (haiSp) {
                donHangJdbc.update("INSERT INTO dong_don VALUES (?, ?, ?, ?, ?)",
                        ma, sp2.ma(), sp2.ten(), sp2.gia(), 1);
            }

            if ("CONFIRMED".equals(tt) || "SHIPPING".equals(tt)) {
                khoJdbc.update("INSERT INTO phieu_giu(ma_don, trang_thai) VALUES (?, 'DA_GIU')", ma);
                khoJdbc.update("INSERT INTO dong_giu VALUES (?, ?, ?)", ma, sp1.ma(), sl1);
                khoJdbc.update("""
                        UPDATE san_pham SET ton = CASE WHEN ton >= ? THEN ton - ? ELSE 0 END,
                        dang_giu = dang_giu + ? WHERE ma = ?
                        """, sl1, sl1, sl1, sp1.ma());
                if (haiSp) {
                    khoJdbc.update("INSERT INTO dong_giu VALUES (?, ?, ?)", ma, sp2.ma(), 1);
                    khoJdbc.update("""
                            UPDATE san_pham SET ton = CASE WHEN ton >= 1 THEN ton - 1 ELSE 0 END,
                            dang_giu = dang_giu + 1 WHERE ma = ?
                            """, sp2.ma());
                }
            } else if ("CANCELLED".equals(tt) || "DELIVERED".equals(tt)) {
                khoJdbc.update("INSERT INTO phieu_giu(ma_don, trang_thai) VALUES (?, 'DA_HOAN')", ma);
                khoJdbc.update("INSERT INTO dong_giu VALUES (?, ?, ?)", ma, sp1.ma(), sl1);
                if (haiSp) {
                    khoJdbc.update("INSERT INTO dong_giu VALUES (?, ?, ?)", ma, sp2.ma(), 1);
                }
            }
        }
        NHAT_KY.info("Da nap {} don hang mau tu {} den {}", soDon, batDau, ketThuc);
    }
}
