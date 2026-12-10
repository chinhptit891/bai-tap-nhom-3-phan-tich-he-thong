package com.nhom3.quanlydonhang;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = {
        "don-hang.tep-du-lieu=build/tmp/donhang-kiemthu.db",
        "kho.tep-du-lieu=build/tmp/kho-kiemthu-don.db",
        "du-lieu-mau.enabled=false"
})
class KiemThuUngDung {
    @Autowired
    @Qualifier("donHangJdbc")
    JdbcTemplate coSoDuLieu;

    @Test
    void khoiTaoBangDonHang() {
        assertEquals(0, coSoDuLieu.queryForObject("SELECT count(*) FROM don_hang", Integer.class));
    }
}
