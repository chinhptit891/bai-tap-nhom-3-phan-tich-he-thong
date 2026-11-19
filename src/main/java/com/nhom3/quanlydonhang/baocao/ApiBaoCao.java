package com.nhom3.quanlydonhang.baocao;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static com.nhom3.quanlydonhang.baocao.MoHinhBaoCao.BaoCao;

@RestController
@RequestMapping("/api/bao-cao")
public class ApiBaoCao {
    private final DichVuBaoCao dichVu;

    public ApiBaoCao(DichVuBaoCao dichVu) {
        this.dichVu = dichVu;
    }

    @GetMapping
    public BaoCao lay(@RequestParam(name = "period", defaultValue = "7d") String ky,
                      @RequestParam(name = "from", required = false) String tuNgay,
                      @RequestParam(name = "to", required = false) String denNgay,
                      @RequestParam(name = "lowStock", defaultValue = "5") int nguongTon) {
        return dichVu.lay(ky, tuNgay, denNgay, nguongTon);
    }
}
