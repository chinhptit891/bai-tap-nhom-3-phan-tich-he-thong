package com.nhom3.quanlydonhang.donhang;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static com.nhom3.quanlydonhang.donhang.MoHinhDonHang.*;
import static org.springframework.http.HttpStatus.*;

@Repository
public class KhoLuuDonHang {
    private final JdbcTemplate coSoDuLieu;

    public KhoLuuDonHang(@Qualifier("donHangJdbc") JdbcTemplate coSoDuLieu) {
        this.coSoDuLieu = coSoDuLieu;
    }

    @Transactional
    public KetQuaTao luu(DonHang don, String khoa, String dauVanTay) {
        int daTao = coSoDuLieu.update("""
                INSERT INTO don_hang(ma, khoa, dau_van_tay, ten_khach, tong_tien, trang_thai, ngay_tao,
                                     ma_nguoi_tao, ten_nguoi_tao)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT(khoa) DO NOTHING
                """, don.ma(), khoa, dauVanTay, don.tenKhach(), don.tongTien(), don.trangThai(), don.ngayTao(),
                don.maNguoiTao(), don.tenNguoiTao());
        if (daTao == 0) {
            return new KetQuaTao(timTheoKhoa(khoa, dauVanTay).orElseThrow(), false);
        }
        for (DongDon dong : don.cacDong()) {
            coSoDuLieu.update("INSERT INTO dong_don VALUES (?, ?, ?, ?, ?)",
                    don.ma(), dong.maSanPham(), dong.tenSanPham(), dong.gia(), dong.soLuong());
        }
        return new KetQuaTao(don, true);
    }

    public Optional<DonHang> timTheoKhoa(String khoa, String dauVanTay) {
        record KhoaDaLuu(String ma, String dauVanTay) {}
        return coSoDuLieu.query("SELECT ma, dau_van_tay FROM don_hang WHERE khoa = ?",
                        (dong, soThuTu) -> new KhoaDaLuu(dong.getString("ma"), dong.getString("dau_van_tay")), khoa)
                .stream().findFirst().map(daLuu -> {
                    if (!daLuu.dauVanTay().equals(dauVanTay)) {
                        throw new ResponseStatusException(CONFLICT, "Khóa đã dùng cho nội dung khác");
                    }
                    return doc(daLuu.ma());
                });
    }

    public DonHang doc(String ma) {
        return coSoDuLieu.query("SELECT * FROM don_hang WHERE ma = ?", this::docThongTin, ma)
                .stream().findFirst().map(this::kemCacDong)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Không tìm thấy đơn hàng"));
    }

    public long dem(String trangThai, String tuKhoa) {
        String mau = tuKhoa == null ? null : "%" + tuKhoa + "%";
        Long dem;
        if (trangThai == null && mau == null) {
            dem = coSoDuLieu.queryForObject("SELECT COUNT(*) FROM don_hang", Long.class);
        } else if (mau == null) {
            dem = coSoDuLieu.queryForObject("SELECT COUNT(*) FROM don_hang WHERE trang_thai = ?", Long.class, trangThai);
        } else if (trangThai == null) {
            dem = coSoDuLieu.queryForObject("SELECT COUNT(*) FROM don_hang WHERE ten_khach LIKE ? OR ma LIKE ?",
                    Long.class, mau, mau);
        } else {
            dem = coSoDuLieu.queryForObject("""
                    SELECT COUNT(*) FROM don_hang WHERE trang_thai = ? AND (ten_khach LIKE ? OR ma LIKE ?)
                    """, Long.class, trangThai, mau, mau);
        }
        return dem == null ? 0 : dem;
    }

    public List<DonHang> lietKe(String trangThai, String tuKhoa, int trang, int kichThuoc) {
        long viTri = (long) trang * kichThuoc;
        String mau = tuKhoa == null ? null : "%" + tuKhoa + "%";
        List<DonHang> cacDon;
        if (trangThai == null && mau == null) {
            cacDon = coSoDuLieu.query("SELECT * FROM don_hang ORDER BY ngay_tao DESC, ma LIMIT ? OFFSET ?",
                    this::docThongTin, kichThuoc, viTri);
        } else if (trangThai != null && mau == null) {
            cacDon = coSoDuLieu.query("""
                    SELECT * FROM don_hang WHERE trang_thai = ?
                    ORDER BY ngay_tao DESC, ma LIMIT ? OFFSET ?
                    """, this::docThongTin, trangThai, kichThuoc, viTri);
        } else if (trangThai == null) {
            cacDon = coSoDuLieu.query("""
                    SELECT * FROM don_hang WHERE ten_khach LIKE ? OR ma LIKE ?
                    ORDER BY ngay_tao DESC, ma LIMIT ? OFFSET ?
                    """, this::docThongTin, mau, mau, kichThuoc, viTri);
        } else {
            cacDon = coSoDuLieu.query("""
                    SELECT * FROM don_hang
                    WHERE trang_thai = ? AND (ten_khach LIKE ? OR ma LIKE ?)
                    ORDER BY ngay_tao DESC, ma LIMIT ? OFFSET ?
                    """, this::docThongTin, trangThai, mau, mau, kichThuoc, viTri);
        }
        return cacDon.stream().map(this::kemCacDong).toList();
    }

    public List<String> timDonCho(long thoiDiem) {
        return coSoDuLieu.queryForList("""
                SELECT ma FROM don_hang WHERE trang_thai IN (?, ?) AND lan_thu_tiep <= ?
                ORDER BY lan_thu_tiep, ngay_tao LIMIT 20
                """, String.class, CHO_GIU, CHO_HUY, thoiDiem);
    }

    public boolean doiTrangThai(String ma, String trangThaiCu, String trangThaiMoi, String lyDo) {
        return coSoDuLieu.update("""
                UPDATE don_hang SET trang_thai = ?, ly_do = ?, lan_thu_tiep = 0 WHERE ma = ? AND trang_thai = ?
                """, trangThaiMoi, lyDo, ma, trangThaiCu) == 1;
    }

    public void henThuLai(String ma, String trangThai, long thoiDiem) {
        coSoDuLieu.update("UPDATE don_hang SET lan_thu_tiep = ? WHERE ma = ? AND trang_thai = ?", thoiDiem, ma, trangThai);
    }

    public void capNhatTenKhach(String ma, String tenKhach) {
        int soDong = coSoDuLieu.update("UPDATE don_hang SET ten_khach = ? WHERE ma = ?", tenKhach, ma);
        if (soDong == 0) {
            throw new ResponseStatusException(NOT_FOUND, "Không tìm thấy đơn hàng");
        }
    }

    @Transactional
    public boolean tonTai(String ma) {
        Integer dem = coSoDuLieu.queryForObject("SELECT COUNT(*) FROM don_hang WHERE ma = ?", Integer.class, ma);
        return dem != null && dem > 0;
    }

    public void xoa(String ma) {
        coSoDuLieu.update("DELETE FROM dong_don WHERE ma_don = ?", ma);
        int soDong = coSoDuLieu.update("DELETE FROM don_hang WHERE ma = ?", ma);
        if (soDong == 0) {
            throw new ResponseStatusException(NOT_FOUND, "Không tìm thấy đơn hàng");
        }
    }

    private DonHang docThongTin(ResultSet dong, int soThuTu) throws SQLException {
        long maNguoi = dong.getLong("ma_nguoi_tao");
        Long maNguoiTao = dong.wasNull() ? null : maNguoi;
        return new DonHang(dong.getString("ma"), dong.getString("ten_khach"), dong.getString("trang_thai"),
                dong.getLong("tong_tien"), dong.getString("ly_do"), dong.getString("ngay_tao"),
                maNguoiTao, dong.getString("ten_nguoi_tao"), List.of());
    }

    private DonHang kemCacDong(DonHang don) {
        List<DongDon> cacDong = coSoDuLieu.query("SELECT * FROM dong_don WHERE ma_don = ? ORDER BY ma_san_pham",
                (dong, soThuTu) -> new DongDon(dong.getLong("ma_san_pham"), dong.getString("ten_san_pham"),
                        dong.getInt("so_luong"), dong.getLong("gia")), don.ma());
        return new DonHang(don.ma(), don.tenKhach(), don.trangThai(), don.tongTien(), don.lyDo(), don.ngayTao(),
                don.maNguoiTao(), don.tenNguoiTao(), cacDong);
    }
}
