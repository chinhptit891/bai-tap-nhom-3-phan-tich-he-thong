package com.nhom3.quanlydonhang.donhang;

import java.net.URI;
import java.util.List;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import static com.nhom3.quanlydonhang.donhang.MoHinhDonHang.DonHang;
import static com.nhom3.quanlydonhang.donhang.MoHinhDonHang.KetQuaTao;
import static com.nhom3.quanlydonhang.donhang.MoHinhDonHang.YeuCauDat;
import static com.nhom3.quanlydonhang.donhang.MoHinhDonHang.YeuCauSua;
import static com.nhom3.quanlydonhang.nguoidung.MoHinhNguoiDung.KHOA_PHIEN;
import static com.nhom3.quanlydonhang.nguoidung.MoHinhNguoiDung.PhienDangNhap;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

@RestController
@RequestMapping("/orders")
public class ApiDonHang {
    private final DichVuDonHang dichVu;

    public ApiDonHang(DichVuDonHang dichVu) {
        this.dichVu = dichVu;
    }

    @PostMapping
    public ResponseEntity<DonHang> tao(@RequestHeader("Idempotency-Key") String khoa,
                                       @RequestBody YeuCauDat yeuCau,
                                       HttpSession phien) {
        KetQuaTao ketQua = dichVu.tao(khoa, yeuCau, layPhien(phien));
        if (ketQua.moi()) {
            return ResponseEntity.created(URI.create("/orders/" + ketQua.don().ma())).body(ketQua.don());
        }
        return ResponseEntity.ok(ketQua.don());
    }

    @GetMapping("/count")
    public long dem(@RequestParam(name = "status", required = false) String trangThai,
                    @RequestParam(name = "q", required = false) String tuKhoa) {
        return dichVu.dem(trangThai, tuKhoa);
    }

    @GetMapping("/{ma}")
    public DonHang xem(@PathVariable String ma) {
        return dichVu.xem(ma);
    }

    @GetMapping
    public List<DonHang> lietKe(@RequestParam(name = "status", required = false) String trangThai,
                               @RequestParam(name = "q", required = false) String tuKhoa,
                               @RequestParam(name = "page", defaultValue = "0") int trang,
                               @RequestParam(name = "size", defaultValue = "20") int kichThuoc) {
        return dichVu.lietKe(trangThai, tuKhoa, trang, kichThuoc);
    }

    @PutMapping("/{ma}")
    public DonHang sua(@PathVariable String ma, @RequestBody YeuCauSua yeuCau) {
        return dichVu.sua(ma, yeuCau);
    }

    @DeleteMapping("/{ma}")
    public ResponseEntity<Void> xoa(@PathVariable String ma) {
        dichVu.xoa(ma);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{ma}/cancel")
    public DonHang huy(@PathVariable String ma) {
        return dichVu.huy(ma);
    }

    private static PhienDangNhap layPhien(HttpSession phien) {
        Object giaTri = phien.getAttribute(KHOA_PHIEN);
        if (!(giaTri instanceof PhienDangNhap dangNhap)) {
            throw new ResponseStatusException(UNAUTHORIZED, "Chưa đăng nhập");
        }
        return dangNhap;
    }
}
