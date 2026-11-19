package com.nhom3.quanlydonhang.nguoidung;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;

import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import static com.nhom3.quanlydonhang.nguoidung.MoHinhNguoiDung.*;
import static org.springframework.http.HttpStatus.*;

@Service
public class DichVuNguoiDung {
    private final KhoLuuNguoiDung noiLuu;

    public DichVuNguoiDung(KhoLuuNguoiDung noiLuu) {
        this.noiLuu = noiLuu;
    }

    @PostConstruct
    public void khoiTaoTaiKhoanMau() {
        if (noiLuu.dem() > 0) {
            return;
        }
        noiLuu.tao("admin", bam("Admin@123"), "Quản trị viên", ADMIN);
        noiLuu.tao("nhanvien", bam("Nhanvien@123"), "Nhân viên", NHAN_VIEN);
    }

    public PhienDangNhap dangNhap(YeuCauDangNhap yeuCau, HttpSession phien) {
        if (yeuCau == null || yeuCau.tenDangNhap() == null || yeuCau.matKhau() == null
                || yeuCau.tenDangNhap().isBlank() || yeuCau.matKhau().isBlank()) {
            throw new ResponseStatusException(BAD_REQUEST, "Thieu ten dang nhap hoac mat khau");
        }
        var banGhi = noiLuu.timTheoTenDangNhap(yeuCau.tenDangNhap().strip())
                .orElseThrow(() -> new ResponseStatusException(UNAUTHORIZED, "Sai ten dang nhap hoac mat khau"));
        if (!banGhi.dangHoatDong() || !banGhi.matKhau().equals(bam(yeuCau.matKhau()))) {
            throw new ResponseStatusException(UNAUTHORIZED, "Sai ten dang nhap hoac mat khau");
        }
        var phienDangNhap = new PhienDangNhap(banGhi.ma(), banGhi.tenDangNhap(), banGhi.hoTen(), banGhi.vaiTro());
        phien.setAttribute(KHOA_PHIEN, phienDangNhap);
        return phienDangNhap;
    }

    public void dangXuat(HttpSession phien) {
        phien.invalidate();
    }

    public PhienDangNhap toi(HttpSession phien) {
        Object giaTri = phien.getAttribute(KHOA_PHIEN);
        if (!(giaTri instanceof PhienDangNhap dangNhap)) {
            throw new ResponseStatusException(UNAUTHORIZED, "Chua dang nhap");
        }
        return dangNhap;
    }

    public List<NguoiDung> lietKe() {
        return noiLuu.lietKe();
    }

    public NguoiDung tao(YeuCauTao yeuCau) {
        kiemTraTao(yeuCau);
        if (noiLuu.timTheoTenDangNhap(yeuCau.tenDangNhap().strip()).isPresent()) {
            throw new ResponseStatusException(CONFLICT, "Ten dang nhap da ton tai");
        }
        return noiLuu.tao(yeuCau.tenDangNhap().strip(), bam(yeuCau.matKhau()),
                yeuCau.hoTen().strip(), yeuCau.vaiTro().strip());
    }

    public NguoiDung sua(long ma, YeuCauSua yeuCau) {
        if (yeuCau == null || yeuCau.hoTen() == null || yeuCau.hoTen().isBlank()
                || yeuCau.vaiTro() == null || !Set.of(ADMIN, NHAN_VIEN).contains(yeuCau.vaiTro())
                || yeuCau.dangHoatDong() == null) {
            throw new ResponseStatusException(BAD_REQUEST, "Thong tin cap nhat khong hop le");
        }
        String matKhauBam = null;
        if (yeuCau.matKhau() != null && !yeuCau.matKhau().isBlank()) {
            matKhauBam = bam(yeuCau.matKhau());
        }
        noiLuu.capNhat(ma, yeuCau.hoTen().strip(), yeuCau.vaiTro(), matKhauBam, yeuCau.dangHoatDong());
        return noiLuu.doc(ma);
    }

    public void xoa(long ma, PhienDangNhap dangNhap) {
        if (dangNhap.ma() == ma) {
            throw new ResponseStatusException(CONFLICT, "Khong the xoa tai khoan dang dang nhap");
        }
        noiLuu.xoa(ma);
    }

    private void kiemTraTao(YeuCauTao yeuCau) {
        if (yeuCau == null || yeuCau.tenDangNhap() == null || yeuCau.tenDangNhap().isBlank()
                || yeuCau.matKhau() == null || yeuCau.matKhau().isBlank()
                || yeuCau.hoTen() == null || yeuCau.hoTen().isBlank()
                || yeuCau.vaiTro() == null || !Set.of(ADMIN, NHAN_VIEN).contains(yeuCau.vaiTro())) {
            throw new ResponseStatusException(BAD_REQUEST, "Thong tin nguoi dung khong hop le");
        }
    }

    static String bam(String matKhau) {
        try {
            byte[] duLieu = MessageDigest.getInstance("SHA-256")
                    .digest(matKhau.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(duLieu);
        } catch (NoSuchAlgorithmException loi) {
            throw new IllegalStateException(loi);
        }
    }
}
