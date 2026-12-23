package com.nhom3.quanlydonhang.kho;

import java.util.HashSet;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.*;

@Service
public class DichVuKho {
    private final JdbcTemplate coSoDuLieu;

    public DichVuKho(@Qualifier("khoJdbc") JdbcTemplate coSoDuLieu) {
        this.coSoDuLieu = coSoDuLieu;
    }

    public record SanPham(@JsonProperty("id") long ma, String sku, @JsonProperty("name") String ten,
                          @JsonProperty("price") long gia, @JsonProperty("availableQuantity") int ton,
                          @JsonProperty("imageUrl") String anhUrl) {}
    public record TaoSanPham(String sku, @JsonProperty("name") String ten, @JsonProperty("price") Long gia,
                             @JsonProperty("availableQuantity") Integer ton,
                             @JsonProperty("imageUrl") String anhUrl) {}
    public record SuaSanPham(@JsonProperty("name") String ten, @JsonProperty("price") Long gia,
                             @JsonProperty("addStock") Integer nhapThem,
                             @JsonProperty("imageUrl") String anhUrl) {}
    public record DongGiu(@JsonProperty("productId") long maSanPham, @JsonProperty("quantity") int soLuong) {}
    public record KetQua(@JsonProperty("status") String trangThai, @JsonProperty("reason") String lyDo) {}

    @Transactional("khoTx")
    public SanPham tao(TaoSanPham yeuCau) {
        if (yeuCau.sku() == null || yeuCau.sku().isBlank() || yeuCau.ten() == null || yeuCau.ten().isBlank()
                || yeuCau.gia() == null || yeuCau.gia() < 0 || yeuCau.ton() == null || yeuCau.ton() < 0) {
            throw new ResponseStatusException(BAD_REQUEST, "SKU, tên, giá hoặc tồn không hợp lệ");
        }
        String anh = chuanHoaAnh(yeuCau.anhUrl());
        int daTao = coSoDuLieu.update("""
                INSERT INTO san_pham(sku, ten, gia, ton, anh_url) VALUES (?, ?, ?, ?, ?) ON CONFLICT(sku) DO NOTHING
                """, yeuCau.sku().strip(), yeuCau.ten().strip(), yeuCau.gia(), yeuCau.ton(), anh);
        if (daTao == 0) {
            throw new ResponseStatusException(CONFLICT, "SKU đã tồn tại");
        }
        long ma = coSoDuLieu.queryForObject("SELECT last_insert_rowid()", Long.class);
        return tim(ma);
    }

    public List<SanPham> lietKe() {
        return coSoDuLieu.query("SELECT * FROM san_pham ORDER BY ma DESC", this::mapSanPham);
    }

    public SanPham tim(long ma) {
        return coSoDuLieu.query("SELECT * FROM san_pham WHERE ma = ?", this::mapSanPham, ma)
                .stream().findFirst().orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Không tìm thấy sản phẩm"));
    }

    @Transactional("khoTx")
    public SanPham nhap(long ma, int soLuong) {
        if (soLuong <= 0) {
            throw new ResponseStatusException(BAD_REQUEST, "Số lượng nhập phải lớn hơn 0");
        }
        int daNhap = coSoDuLieu.update("UPDATE san_pham SET ton = ton + ? WHERE ma = ? AND ton + dang_giu <= ?",
                soLuong, ma, Integer.MAX_VALUE - soLuong);
        SanPham sanPham = tim(ma);
        if (daNhap == 0) {
            throw new ResponseStatusException(CONFLICT, "Vượt giới hạn tồn kho");
        }
        return sanPham;
    }

    @Transactional("khoTx")
    public SanPham doiGia(long ma, Long gia) {
        if (gia == null || gia < 0) {
            throw new ResponseStatusException(BAD_REQUEST, "Giá không hợp lệ");
        }
        tim(ma);
        coSoDuLieu.update("UPDATE san_pham SET gia = ? WHERE ma = ?", gia, ma);
        return tim(ma);
    }

    @Transactional("khoTx")
    public SanPham sua(long ma, SuaSanPham yeuCau) {
        if (yeuCau == null) {
            throw new ResponseStatusException(BAD_REQUEST, "Thiếu nội dung cập nhật");
        }
        SanPham hienTai = tim(ma);
        boolean daDoi = false;
        if (yeuCau.ten() != null) {
            String ten = yeuCau.ten().strip();
            if (ten.isBlank()) {
                throw new ResponseStatusException(BAD_REQUEST, "Tên sản phẩm không hợp lệ");
            }
            if (!ten.equals(hienTai.ten())) {
                coSoDuLieu.update("UPDATE san_pham SET ten = ? WHERE ma = ?", ten, ma);
                daDoi = true;
            }
        }
        if (yeuCau.gia() != null) {
            if (yeuCau.gia() < 0) {
                throw new ResponseStatusException(BAD_REQUEST, "Giá không hợp lệ");
            }
            if (yeuCau.gia() != hienTai.gia()) {
                coSoDuLieu.update("UPDATE san_pham SET gia = ? WHERE ma = ?", yeuCau.gia(), ma);
                daDoi = true;
            }
        }
        if (yeuCau.anhUrl() != null) {
            String anh = chuanHoaAnh(yeuCau.anhUrl());
            String cu = hienTai.anhUrl() == null ? "" : hienTai.anhUrl();
            String moi = anh == null ? "" : anh;
            if (!moi.equals(cu)) {
                coSoDuLieu.update("UPDATE san_pham SET anh_url = ? WHERE ma = ?", anh, ma);
                daDoi = true;
            }
        }
        if (yeuCau.nhapThem() != null) {
            if (yeuCau.nhapThem() <= 0) {
                throw new ResponseStatusException(BAD_REQUEST, "Số lượng nhập phải lớn hơn 0");
            }
            nhap(ma, yeuCau.nhapThem());
            daDoi = true;
        }
        if (!daDoi) {
            throw new ResponseStatusException(BAD_REQUEST, "Không có thay đổi nào để cập nhật");
        }
        return tim(ma);
    }

    @Transactional("khoTx")
    public void xoa(long ma) {
        tim(ma);
        Integer dangGiu = coSoDuLieu.queryForObject("SELECT dang_giu FROM san_pham WHERE ma = ?", Integer.class, ma);
        if (dangGiu != null && dangGiu > 0) {
            throw new ResponseStatusException(CONFLICT, "Sản phẩm đang được giữ cho đơn hàng");
        }
        Integer daDung = coSoDuLieu.queryForObject(
                "SELECT COUNT(*) FROM dong_giu WHERE ma_san_pham = ?", Integer.class, ma);
        if (daDung != null && daDung > 0) {
            throw new ResponseStatusException(CONFLICT, "Sản phẩm đã có trong lịch sử đơn hàng");
        }
        int daXoa = coSoDuLieu.update("DELETE FROM san_pham WHERE ma = ?", ma);
        if (daXoa == 0) {
            throw new ResponseStatusException(NOT_FOUND, "Không tìm thấy sản phẩm");
        }
    }

    @Transactional("khoTx")
    public KetQua giu(String maDon, List<DongGiu> cacDong) {
        var cacMa = new HashSet<Long>();
        if (cacDong.isEmpty() || cacDong.stream().anyMatch(dong ->
                dong == null || dong.maSanPham() <= 0 || dong.soLuong() <= 0 || !cacMa.add(dong.maSanPham()))) {
            throw new ResponseStatusException(BAD_REQUEST, "Dòng giữ hàng không hợp lệ");
        }

        int daTao = coSoDuLieu.update("""
                INSERT INTO phieu_giu(ma_don, trang_thai) VALUES (?, 'DA_GIU')
                ON CONFLICT(ma_don) DO NOTHING
                """, maDon);
        if (daTao == 0) {
            return docPhieu(maDon);
        }
        for (DongGiu dong : cacDong) {
            boolean duHang = !coSoDuLieu.queryForList("SELECT ma FROM san_pham WHERE ma = ? AND ton >= ?",
                    dong.maSanPham(), dong.soLuong()).isEmpty();
            if (!duHang) {
                String lyDo = "Khong du hang cho san pham " + dong.maSanPham();
                coSoDuLieu.update("UPDATE phieu_giu SET trang_thai = 'TU_CHOI', ly_do = ? WHERE ma_don = ?", lyDo, maDon);
                return new KetQua("TU_CHOI", lyDo);
            }
        }
        for (DongGiu dong : cacDong) {
            coSoDuLieu.update("UPDATE san_pham SET ton = ton - ?, dang_giu = dang_giu + ? WHERE ma = ?",
                    dong.soLuong(), dong.soLuong(), dong.maSanPham());
            coSoDuLieu.update("INSERT INTO dong_giu VALUES (?, ?, ?)", maDon, dong.maSanPham(), dong.soLuong());
        }
        return new KetQua("DA_GIU", null);
    }

    public void xoaPhieuTuChoi(String maDon) {
        coSoDuLieu.update("DELETE FROM phieu_giu WHERE ma_don = ? AND trang_thai = 'TU_CHOI'", maDon);
    }

    @Transactional("khoTx")
    public KetQua hoan(String maDon) {
        int daDoi = coSoDuLieu.update("""
                UPDATE phieu_giu SET trang_thai = 'DA_HOAN' WHERE ma_don = ? AND trang_thai = 'DA_GIU'
                """, maDon);
        if (daDoi == 1) {
            List<DongGiu> cacDong = coSoDuLieu.query("SELECT * FROM dong_giu WHERE ma_don = ?",
                    (dong, soThuTu) -> new DongGiu(dong.getLong("ma_san_pham"), dong.getInt("so_luong")), maDon);
            for (DongGiu dong : cacDong) {
                coSoDuLieu.update("UPDATE san_pham SET ton = ton + ?, dang_giu = dang_giu - ? WHERE ma = ?",
                        dong.soLuong(), dong.soLuong(), dong.maSanPham());
            }
        }
        KetQua ketQua = docPhieu(maDon);
        if (!ketQua.trangThai().equals("DA_HOAN")) {
            throw new ResponseStatusException(CONFLICT, "Phiếu không chứa hàng đã giữ");
        }
        return ketQua;
    }

    private SanPham mapSanPham(java.sql.ResultSet dong, int soThuTu) throws java.sql.SQLException {
        return new SanPham(dong.getLong("ma"), dong.getString("sku"), dong.getString("ten"),
                dong.getLong("gia"), dong.getInt("ton"), dong.getString("anh_url"));
    }

    private KetQua docPhieu(String maDon) {
        return coSoDuLieu.query("SELECT * FROM phieu_giu WHERE ma_don = ?", (dong, soThuTu) ->
                        new KetQua(dong.getString("trang_thai"), dong.getString("ly_do")), maDon)
                .stream().findFirst().orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Không tìm thấy phiếu giữ hàng"));
    }

    private static String chuanHoaAnh(String anhUrl) {
        if (anhUrl == null || anhUrl.isBlank()) {
            return null;
        }
        String anh = anhUrl.strip();
        if (!anh.startsWith("/anh-san-pham/")) {
            throw new ResponseStatusException(BAD_REQUEST, "Đường dẫn ảnh không hợp lệ");
        }
        return anh;
    }
}
