package com.nhom3.quanlydonhang.cauhinh;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;

import com.nhom3.quanlydonhang.nguoidung.KhoLuuNguoiDung;

import static com.nhom3.quanlydonhang.nguoidung.MoHinhNguoiDung.*;

@Component
public class BoLocDangNhap implements HandlerInterceptor {
    private final KhoLuuNguoiDung nguoiDung;

    public BoLocDangNhap(KhoLuuNguoiDung nguoiDung) {
        this.nguoiDung = nguoiDung;
    }

    @Override
    public boolean preHandle(HttpServletRequest yeuCau, HttpServletResponse phanHoi, Object xuLy) throws IOException {
        String duongDan = yeuCau.getRequestURI();
        if (congKhai(duongDan, yeuCau.getMethod())) {
            return true;
        }

        HttpSession phien = yeuCau.getSession(false);
        Object giaTri = phien == null ? null : phien.getAttribute(KHOA_PHIEN);
        if (!(giaTri instanceof PhienDangNhap dangNhap)) {
            traLoiChuaDangNhap(yeuCau, phanHoi);
            return false;
        }
        if (!conHoatDong(dangNhap.ma())) {
            phien.invalidate();
            traLoiChuaDangNhap(yeuCau, phanHoi);
            return false;
        }

        if (canAdmin(duongDan) && !ADMIN.equals(dangNhap.vaiTro())) {
            phanHoi.setStatus(HttpServletResponse.SC_FORBIDDEN);
            phanHoi.setContentType("application/json;charset=UTF-8");
            phanHoi.getWriter().write("{\"detail\":\"Bạn không có quyền\"}");
            return false;
        }
        return true;
    }

    private boolean conHoatDong(long ma) {
        try {
            return nguoiDung.doc(ma).dangHoatDong();
        } catch (ResponseStatusException loi) {
            return false;
        }
    }

    private static boolean congKhai(String duongDan, String phuongThuc) {
        if (duongDan.equals("/dangnhap.html")
                || duongDan.startsWith("/giaodien/")
                || duongDan.startsWith("/anh-san-pham/")
                || duongDan.equals("/error")) {
            return true;
        }
        return duongDan.equals("/api/auth/dang-nhap") && "POST".equalsIgnoreCase(phuongThuc);
    }

    private static boolean canAdmin(String duongDan) {
        return duongDan.startsWith("/api/nguoi-dung") || duongDan.equals("/nguoidung.html");
    }

    private static void traLoiChuaDangNhap(HttpServletRequest yeuCau, HttpServletResponse phanHoi) throws IOException {
        String duongDan = yeuCau.getRequestURI();
        if (duongDan.startsWith("/api/")) {
            phanHoi.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            phanHoi.setContentType("application/json;charset=UTF-8");
            phanHoi.getWriter().write("{\"detail\":\"Chưa đăng nhập\"}");
            return;
        }
        phanHoi.sendRedirect("/dangnhap.html");
    }
}
