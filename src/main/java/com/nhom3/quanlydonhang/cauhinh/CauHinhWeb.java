package com.nhom3.quanlydonhang.cauhinh;

import java.nio.file.Path;

import com.nhom3.quanlydonhang.kho.DichVuAnhSanPham;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CauHinhWeb implements WebMvcConfigurer {
    private final BoLocDangNhap boLocDangNhap;
    private final DichVuAnhSanPham anhSanPham;

    public CauHinhWeb(BoLocDangNhap boLocDangNhap, DichVuAnhSanPham anhSanPham) {
        this.boLocDangNhap = boLocDangNhap;
        this.anhSanPham = anhSanPham;
    }

    @Override
    public void addInterceptors(InterceptorRegistry dangKy) {
        dangKy.addInterceptor(boLocDangNhap).addPathPatterns("/**");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry dangKy) {
        Path thuMuc = anhSanPham.thuMucAnh();
        dangKy.addResourceHandler("/anh-san-pham/**")
                .addResourceLocations(thuMuc.toUri().toString());
    }
}
