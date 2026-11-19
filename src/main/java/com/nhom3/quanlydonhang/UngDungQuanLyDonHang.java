package com.nhom3.quanlydonhang;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class UngDungQuanLyDonHang {
    public static void main(String[] doiSo) {
        SpringApplication.run(UngDungQuanLyDonHang.class, doiSo);
    }
}
