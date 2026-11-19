package com.nhom3.quanlydonhang.nguoidung;

import com.fasterxml.jackson.annotation.JsonProperty;

public final class MoHinhNguoiDung {
    private MoHinhNguoiDung() {}

    public static final String ADMIN = "ADMIN";
    public static final String NHAN_VIEN = "NHAN_VIEN";
    public static final String KHOA_PHIEN = "nguoiDung";

    public record NguoiDung(@JsonProperty("id") long ma,
                            @JsonProperty("username") String tenDangNhap,
                            @JsonProperty("fullName") String hoTen,
                            @JsonProperty("role") String vaiTro,
                            @JsonProperty("active") boolean dangHoatDong) {}

    public record PhienDangNhap(@JsonProperty("id") long ma,
                                @JsonProperty("username") String tenDangNhap,
                                @JsonProperty("fullName") String hoTen,
                                @JsonProperty("role") String vaiTro) {}

    public record YeuCauDangNhap(@JsonProperty("username") String tenDangNhap,
                                 @JsonProperty("password") String matKhau) {}

    public record YeuCauTao(@JsonProperty("username") String tenDangNhap,
                            @JsonProperty("password") String matKhau,
                            @JsonProperty("fullName") String hoTen,
                            @JsonProperty("role") String vaiTro) {}

    public record YeuCauSua(@JsonProperty("fullName") String hoTen,
                            @JsonProperty("role") String vaiTro,
                            @JsonProperty("password") String matKhau,
                            @JsonProperty("active") Boolean dangHoatDong) {}
}
