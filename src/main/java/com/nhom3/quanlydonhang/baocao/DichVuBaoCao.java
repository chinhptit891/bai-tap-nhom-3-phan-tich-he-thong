package com.nhom3.quanlydonhang.baocao;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import static com.nhom3.quanlydonhang.baocao.MoHinhBaoCao.*;
import static com.nhom3.quanlydonhang.donhang.MoHinhDonHang.*;
import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
public class DichVuBaoCao {
    private static final ZoneId MUI_GIO = ZoneId.of("Asia/Ho_Chi_Minh");

    private final JdbcTemplate donHangJdbc;
    private final JdbcTemplate khoJdbc;

    public DichVuBaoCao(@Qualifier("donHangJdbc") JdbcTemplate donHangJdbc,
                        @Qualifier("khoJdbc") JdbcTemplate khoJdbc) {
        this.donHangJdbc = donHangJdbc;
        this.khoJdbc = khoJdbc;
    }

    public BaoCao lay(String ky, String tu, String den, int nguongTon) {
        if (nguongTon < 0 || nguongTon > 1_000_000) {
            throw new ResponseStatusException(BAD_REQUEST, "Nguong ton khong hop le");
        }
        LocalDate[] khoang = tinhKhoang(ky, tu, den);
        LocalDate tuNgay = khoang[0];
        LocalDate denNgay = khoang[1];
        if (denNgay.isBefore(tuNgay) || tuNgay.plusDays(92).isBefore(denNgay)) {
            throw new ResponseStatusException(BAD_REQUEST, "Khoang ngay khong hop le (toi da 93 ngay)");
        }

        String mocTu = tuNgay.atStartOfDay(MUI_GIO).toInstant().toString();
        String mocDen = denNgay.plusDays(1).atStartOfDay(MUI_GIO).toInstant().toString();

        record DongDonDb(String ma, String tenKhach, String tenNguoiTao, long tongTien, String ngayTao) {}
        List<DongDonDb> donGiao = donHangJdbc.query("""
                SELECT ma, ten_khach, ten_nguoi_tao, tong_tien, ngay_tao
                FROM don_hang
                WHERE trang_thai = ? AND ngay_tao >= ? AND ngay_tao < ?
                ORDER BY ngay_tao DESC, ma
                """, (dong, so) -> new DongDonDb(
                dong.getString("ma"),
                dong.getString("ten_khach"),
                dong.getString("ten_nguoi_tao"),
                dong.getLong("tong_tien"),
                dong.getString("ngay_tao")
        ), DA_GIAO, mocTu, mocDen);

        Map<String, DoanhThuNgay> theoNgay = new LinkedHashMap<>();
        for (LocalDate d = tuNgay; !d.isAfter(denNgay); d = d.plusDays(1)) {
            theoNgay.put(d.toString(), new DoanhThuNgay(d.toString(), 0, 0));
        }
        for (DongDonDb don : donGiao) {
            LocalDate ngay = Instant.parse(don.ngayTao()).atZone(MUI_GIO).toLocalDate();
            DoanhThuNgay cu = theoNgay.get(ngay.toString());
            if (cu != null) {
                theoNgay.put(ngay.toString(), new DoanhThuNgay(cu.ngay(), cu.soDon() + 1, cu.doanhThu() + don.tongTien()));
            }
        }
        List<DoanhThuNgay> doanhThuTheoNgay = new ArrayList<>(theoNgay.values());
        long doanhThuKy = donGiao.stream().mapToLong(DongDonDb::tongTien).sum();

        List<DonDoanhThu> donDaGiao = donGiao.stream().map(don -> {
            String tomTat = donHangJdbc.query("""
                    SELECT ten_san_pham, so_luong, gia FROM dong_don WHERE ma_don = ? ORDER BY ma_san_pham
                    """, (dong, so) -> dong.getString("ten_san_pham") + " x" + dong.getInt("so_luong")
                    + " (" + dong.getLong("gia") + "đ)", don.ma())
                    .stream().reduce((a, b) -> a + "; " + b).orElse("");
            return new DonDoanhThu(don.ma(), don.tenKhach(),
                    don.tenNguoiTao() == null || don.tenNguoiTao().isBlank() ? "—" : don.tenNguoiTao(),
                    don.tongTien(), don.ngayTao(), tomTat);
        }).toList();

        List<String> thuTuTrangThai = List.of(
                CHO_GIU, DA_XAC_NHAN, DANG_GIAO, DA_GIAO, BI_TU_CHOI, CHO_HUY, DA_HUY);
        Map<String, Integer> demTrangThai = new LinkedHashMap<>();
        for (String trangThai : thuTuTrangThai) {
            demTrangThai.put(trangThai, 0);
        }
        donHangJdbc.query("SELECT trang_thai, COUNT(*) AS so_luong FROM don_hang GROUP BY trang_thai",
                (dong, soThuTu) -> {
                    demTrangThai.put(dong.getString("trang_thai"), dong.getInt("so_luong"));
                    return null;
                });
        List<SoDonTrangThai> donTheoTrangThai = demTrangThai.entrySet().stream()
                .map(e -> new SoDonTrangThai(e.getKey(), e.getValue()))
                .toList();

        Integer tongDon = donHangJdbc.queryForObject("SELECT COUNT(*) FROM don_hang", Integer.class);
        Integer tongSanPham = khoJdbc.queryForObject("SELECT COUNT(*) FROM san_pham", Integer.class);
        List<TonThap> tonThap = khoJdbc.query("""
                SELECT ma, sku, ten, ton, anh_url FROM san_pham
                WHERE ton <= ? ORDER BY ton ASC, ma ASC LIMIT 50
                """, (dong, soThuTu) -> new TonThap(
                dong.getLong("ma"), dong.getString("sku"), dong.getString("ten"), dong.getInt("ton"),
                dong.getString("anh_url")
        ), nguongTon);

        TongQuan tongQuan = new TongQuan(
                tongDon == null ? 0 : tongDon,
                tongSanPham == null ? 0 : tongSanPham,
                donGiao.size(),
                doanhThuKy,
                tonThap.size()
        );

        return new BaoCao(tongQuan, ky == null || ky.isBlank() ? "7d" : ky.strip().toLowerCase(),
                tuNgay.toString(), denNgay.toString(),
                doanhThuTheoNgay, donTheoTrangThai, donDaGiao, tonThap, nguongTon);
    }

    private static LocalDate[] tinhKhoang(String ky, String tu, String den) {
        LocalDate homNay = LocalDate.now(MUI_GIO);
        String loai = ky == null || ky.isBlank() ? "7d" : ky.strip().toLowerCase();
        return switch (loai) {
            case "today", "homnay" -> new LocalDate[]{homNay, homNay};
            case "7d", "7" -> new LocalDate[]{homNay.minusDays(6), homNay};
            case "month", "thang" -> new LocalDate[]{homNay.withDayOfMonth(1), homNay};
            case "custom" -> {
                if (tu == null || den == null || tu.isBlank() || den.isBlank()) {
                    throw new ResponseStatusException(BAD_REQUEST, "Can from va to cho ky custom");
                }
                try {
                    yield new LocalDate[]{LocalDate.parse(tu.strip()), LocalDate.parse(den.strip())};
                } catch (Exception loi) {
                    throw new ResponseStatusException(BAD_REQUEST, "Ngay custom khong hop le", loi);
                }
            }
            default -> throw new ResponseStatusException(BAD_REQUEST, "Ky bao cao khong hop le");
        };
    }
}
