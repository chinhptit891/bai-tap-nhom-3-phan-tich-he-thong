package com.nhom3.quanlydonhang.nguoidung;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;

import static com.nhom3.quanlydonhang.nguoidung.MoHinhNguoiDung.NguoiDung;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Repository
public class KhoLuuNguoiDung {
    private final JdbcTemplate coSoDuLieu;

    public KhoLuuNguoiDung(@Qualifier("donHangJdbc") JdbcTemplate coSoDuLieu) {
        this.coSoDuLieu = coSoDuLieu;
    }

    public Optional<BanGhi> timTheoTenDangNhap(String tenDangNhap) {
        return coSoDuLieu.query("""
                SELECT ma, ten_dang_nhap, mat_khau, ho_ten, vai_tro, dang_hoat_dong
                FROM nguoi_dung WHERE ten_dang_nhap = ?
                """, (dong, i) -> new BanGhi(
                dong.getLong("ma"),
                dong.getString("ten_dang_nhap"),
                dong.getString("mat_khau"),
                dong.getString("ho_ten"),
                dong.getString("vai_tro"),
                dong.getInt("dang_hoat_dong") == 1
        ), tenDangNhap).stream().findFirst();
    }

    public List<NguoiDung> lietKe() {
        return coSoDuLieu.query("""
                SELECT ma, ten_dang_nhap, ho_ten, vai_tro, dang_hoat_dong
                FROM nguoi_dung ORDER BY ma
                """, (dong, i) -> new NguoiDung(
                dong.getLong("ma"),
                dong.getString("ten_dang_nhap"),
                dong.getString("ho_ten"),
                dong.getString("vai_tro"),
                dong.getInt("dang_hoat_dong") == 1
        ));
    }

    public NguoiDung doc(long ma) {
        return coSoDuLieu.query("""
                SELECT ma, ten_dang_nhap, ho_ten, vai_tro, dang_hoat_dong
                FROM nguoi_dung WHERE ma = ?
                """, (dong, i) -> new NguoiDung(
                dong.getLong("ma"),
                dong.getString("ten_dang_nhap"),
                dong.getString("ho_ten"),
                dong.getString("vai_tro"),
                dong.getInt("dang_hoat_dong") == 1
        ), ma).stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Khong tim thay nguoi dung"));
    }

    public NguoiDung tao(String tenDangNhap, String matKhauBam, String hoTen, String vaiTro) {
        coSoDuLieu.update("""
                INSERT INTO nguoi_dung(ten_dang_nhap, mat_khau, ho_ten, vai_tro, dang_hoat_dong)
                VALUES (?, ?, ?, ?, 1)
                """, tenDangNhap, matKhauBam, hoTen, vaiTro);
        long ma = coSoDuLieu.queryForObject("SELECT last_insert_rowid()", Long.class);
        return doc(ma);
    }

    public void capNhat(long ma, String hoTen, String vaiTro, String matKhauBam, Boolean dangHoatDong) {
        doc(ma);
        if (matKhauBam != null) {
            coSoDuLieu.update("""
                    UPDATE nguoi_dung SET ho_ten = ?, vai_tro = ?, mat_khau = ?, dang_hoat_dong = ?
                    WHERE ma = ?
                    """, hoTen, vaiTro, matKhauBam, dangHoatDong ? 1 : 0, ma);
        } else {
            coSoDuLieu.update("""
                    UPDATE nguoi_dung SET ho_ten = ?, vai_tro = ?, dang_hoat_dong = ?
                    WHERE ma = ?
                    """, hoTen, vaiTro, dangHoatDong ? 1 : 0, ma);
        }
    }

    public void xoa(long ma) {
        int soDong = coSoDuLieu.update("DELETE FROM nguoi_dung WHERE ma = ?", ma);
        if (soDong == 0) {
            throw new ResponseStatusException(NOT_FOUND, "Khong tim thay nguoi dung");
        }
    }

    public long dem() {
        return coSoDuLieu.queryForObject("SELECT count(*) FROM nguoi_dung", Long.class);
    }

    public record BanGhi(long ma, String tenDangNhap, String matKhau, String hoTen, String vaiTro, boolean dangHoatDong) {}
}
