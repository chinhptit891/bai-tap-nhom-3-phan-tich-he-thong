package com.nhom3.quanlydonhang.cauhinh;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CauHinhWeb implements WebMvcConfigurer {
    private final BoLocDangNhap boLocDangNhap;

    public CauHinhWeb(BoLocDangNhap boLocDangNhap) {
        this.boLocDangNhap = boLocDangNhap;
    }

    @Override
    public void addInterceptors(InterceptorRegistry dangKy) {
        dangKy.addInterceptor(boLocDangNhap).addPathPatterns("/**");
    }
}
