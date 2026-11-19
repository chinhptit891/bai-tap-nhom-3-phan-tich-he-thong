package com.nhom3.quanlydonhang.nguoidung;

import java.util.List;

import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;

import static com.nhom3.quanlydonhang.nguoidung.MoHinhNguoiDung.*;
import static org.springframework.http.HttpStatus.CREATED;

@RestController
@RequestMapping("/api/nguoi-dung")
public class ApiNguoiDung {
    private final DichVuNguoiDung dichVu;

    public ApiNguoiDung(DichVuNguoiDung dichVu) {
        this.dichVu = dichVu;
    }

    @GetMapping
    public List<NguoiDung> lietKe() {
        return dichVu.lietKe();
    }

    @PostMapping
    @ResponseStatus(CREATED)
    public NguoiDung tao(@RequestBody YeuCauTao yeuCau) {
        return dichVu.tao(yeuCau);
    }

    @PutMapping("/{ma}")
    public NguoiDung sua(@PathVariable long ma, @RequestBody YeuCauSua yeuCau) {
        return dichVu.sua(ma, yeuCau);
    }

    @DeleteMapping("/{ma}")
    public void xoa(@PathVariable long ma, HttpSession phien) {
        dichVu.xoa(ma, dichVu.toi(phien));
    }
}
