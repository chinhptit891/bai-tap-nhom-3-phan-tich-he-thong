package com.nhom3.quanlydonhang.donhang;

import java.util.List;

import com.nhom3.quanlydonhang.kho.DichVuKho;
import org.springframework.stereotype.Component;

import static com.nhom3.quanlydonhang.donhang.MoHinhDonHang.DongDat;

@Component
public class KetNoiKho {
    private final DichVuKho kho;

    public record SanPham(String ten, long gia, int ton) {}
    public record KetQua(String trangThai, String lyDo) {}

    public KetNoiKho(DichVuKho kho) {
        this.kho = kho;
    }

    public SanPham tim(long ma) {
        var sanPham = kho.tim(ma);
        return new SanPham(sanPham.ten(), sanPham.gia(), sanPham.ton());
    }

    public void xoaPhieuTuChoi(String maDon) {
        kho.xoaPhieuTuChoi(maDon);
    }

    public KetQua giu(String maDon, List<DongDat> cacDong) {
        var ketQua = kho.giu(maDon, cacDong.stream()
                .map(dong -> new DichVuKho.DongGiu(dong.maSanPham(), dong.soLuong())).toList());
        return new KetQua(ketQua.trangThai(), ketQua.lyDo());
    }

    public KetQua hoan(String maDon) {
        var ketQua = kho.hoan(maDon);
        return new KetQua(ketQua.trangThai(), ketQua.lyDo());
    }
}
