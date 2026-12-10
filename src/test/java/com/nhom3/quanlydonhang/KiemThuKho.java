package com.nhom3.quanlydonhang;

import java.util.List;

import com.nhom3.quanlydonhang.kho.DichVuKho;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static com.nhom3.quanlydonhang.kho.DichVuKho.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = {
        "don-hang.tep-du-lieu=build/tmp/donhang-kiemthu-kho.db",
        "kho.tep-du-lieu=build/tmp/kho-kiemthu.db",
        "du-lieu-mau.enabled=false"
})
class KiemThuKho {
    @Autowired
    DichVuKho kho;

    @Test
    void giuVaHoanNhieuLanChiThayDoiTonMotLan() {
        String sku = "BAN-PHIM-" + System.nanoTime();
        String maDon = "don-" + System.nanoTime();
        SanPham sanPham = kho.tao(new TaoSanPham(sku, "Ban phim", 450_000L, 5, null));
        var cacDong = List.of(new DongGiu(sanPham.ma(), 2));

        assertEquals("DA_GIU", kho.giu(maDon, cacDong).trangThai());
        assertEquals("DA_GIU", kho.giu(maDon, cacDong).trangThai());
        assertEquals(3, kho.tim(sanPham.ma()).ton());

        assertEquals("DA_HOAN", kho.hoan(maDon).trangThai());
        assertEquals("DA_HOAN", kho.hoan(maDon).trangThai());
        assertEquals("DA_HOAN", kho.giu(maDon, cacDong).trangThai());
        assertEquals(5, kho.tim(sanPham.ma()).ton());
    }
}
