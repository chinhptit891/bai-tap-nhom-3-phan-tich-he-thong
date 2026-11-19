package com.nhom3.quanlydonhang.nguoidung;

import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;

import static com.nhom3.quanlydonhang.nguoidung.MoHinhNguoiDung.*;

@RestController
@RequestMapping("/api/auth")
public class ApiAuth {
    private final DichVuNguoiDung dichVu;

    public ApiAuth(DichVuNguoiDung dichVu) {
        this.dichVu = dichVu;
    }

    @PostMapping("/dang-nhap")
    public PhienDangNhap dangNhap(@RequestBody YeuCauDangNhap yeuCau, HttpSession phien) {
        return dichVu.dangNhap(yeuCau, phien);
    }

    @PostMapping("/dang-xuat")
    public void dangXuat(HttpSession phien) {
        dichVu.dangXuat(phien);
    }

    @GetMapping("/toi")
    public PhienDangNhap toi(HttpSession phien) {
        return dichVu.toi(phien);
    }
}
