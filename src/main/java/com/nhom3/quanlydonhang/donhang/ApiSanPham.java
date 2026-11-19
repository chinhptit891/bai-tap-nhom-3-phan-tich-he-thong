package com.nhom3.quanlydonhang.donhang;

import java.util.List;

import com.nhom3.quanlydonhang.kho.DichVuKho;
import org.springframework.web.bind.annotation.*;

import static org.springframework.http.HttpStatus.CREATED;

@RestController
@RequestMapping("/san-pham")
public class ApiSanPham {
    private final DichVuKho kho;

    public ApiSanPham(DichVuKho kho) {
        this.kho = kho;
    }

    @GetMapping
    public List<DichVuKho.SanPham> lietKe() {
        return kho.lietKe();
    }

    @PostMapping
    @ResponseStatus(CREATED)
    public DichVuKho.SanPham tao(@RequestBody DichVuKho.TaoSanPham yeuCau) {
        return kho.tao(yeuCau);
    }
}
