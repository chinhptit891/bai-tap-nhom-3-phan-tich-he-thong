package com.nhom3.quanlydonhang.kho;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import static org.springframework.http.HttpStatus.CREATED;

@RestController
public class ApiKho {
    private final DichVuKho kho;
    private final DichVuAnhSanPham anhSanPham;

    public ApiKho(DichVuKho kho, DichVuAnhSanPham anhSanPham) {
        this.kho = kho;
        this.anhSanPham = anhSanPham;
    }

    public record NhapKho(@JsonProperty("quantity") int soLuong) {}
    public record DoiGia(@JsonProperty("price") Long gia) {}

    @PostMapping("/products")
    @ResponseStatus(CREATED)
    public DichVuKho.SanPham tao(@RequestBody DichVuKho.TaoSanPham yeuCau) {
        return kho.tao(yeuCau);
    }

    @PostMapping("/products/anh")
    public Map<String, String> taiAnh(@RequestParam("file") MultipartFile tep) {
        return Map.of("imageUrl", anhSanPham.luu(tep));
    }

    @GetMapping("/products")
    public List<DichVuKho.SanPham> lietKe() {
        return kho.lietKe();
    }

    @GetMapping("/products/{ma}")
    public DichVuKho.SanPham xem(@PathVariable long ma) {
        return kho.tim(ma);
    }

    @PostMapping("/products/{ma}/stock-receipts")
    public DichVuKho.SanPham nhap(@PathVariable long ma, @RequestBody NhapKho yeuCau) {
        return kho.nhap(ma, yeuCau.soLuong());
    }

    @PutMapping("/products/{ma}/price")
    public DichVuKho.SanPham doiGia(@PathVariable long ma, @RequestBody DoiGia yeuCau) {
        return kho.doiGia(ma, yeuCau.gia());
    }

    @PutMapping("/products/{ma}")
    public DichVuKho.SanPham sua(@PathVariable long ma, @RequestBody DichVuKho.SuaSanPham yeuCau) {
        return kho.sua(ma, yeuCau);
    }

    @DeleteMapping("/products/{ma}")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void xoa(@PathVariable long ma) {
        kho.xoa(ma);
    }

    @PutMapping("/internal/reservations/{maDon}")
    public DichVuKho.KetQua giu(@PathVariable String maDon, @RequestBody List<DichVuKho.DongGiu> cacDong) {
        return kho.giu(maDon, cacDong);
    }

    @PutMapping("/internal/reservations/{maDon}/release")
    public DichVuKho.KetQua hoan(@PathVariable String maDon) {
        return kho.hoan(maDon);
    }
}
