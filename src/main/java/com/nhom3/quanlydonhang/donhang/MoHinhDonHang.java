package com.nhom3.quanlydonhang.donhang;

import java.util.List;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonProperty;

public final class MoHinhDonHang {
    private MoHinhDonHang() {}

    public static final String CHO_GIU = "PENDING";
    public static final String DA_XAC_NHAN = "CONFIRMED";
    public static final String DANG_GIAO = "SHIPPING";
    public static final String DA_GIAO = "DELIVERED";
    public static final String BI_TU_CHOI = "REJECTED";
    public static final String CHO_HUY = "CANCEL_PENDING";
    public static final String DA_HUY = "CANCELLED";

    public static final Set<String> TAT_CA_TRANG_THAI = Set.of(
            CHO_GIU, DA_XAC_NHAN, DANG_GIAO, DA_GIAO, BI_TU_CHOI, CHO_HUY, DA_HUY);

    public record DongDat(@JsonProperty("productId") long maSanPham, @JsonProperty("quantity") int soLuong) {}
    public record YeuCauDat(@JsonProperty("customerName") String tenKhach, @JsonProperty("items") List<DongDat> cacDong) {}
    public record YeuCauSua(@JsonProperty("customerName") String tenKhach, @JsonProperty("status") String trangThai) {}
    public record DongDon(@JsonProperty("productId") long maSanPham,
                          @JsonProperty("productName") String tenSanPham,
                          @JsonProperty("quantity") int soLuong,
                          @JsonProperty("unitPrice") long gia) {}
    public record DonHang(@JsonProperty("id") String ma, @JsonProperty("customerName") String tenKhach,
                          @JsonProperty("status") String trangThai, @JsonProperty("totalAmount") long tongTien,
                          @JsonProperty("rejectionReason") String lyDo, @JsonProperty("createdAt") String ngayTao,
                          @JsonProperty("createdById") Long maNguoiTao,
                          @JsonProperty("createdByName") String tenNguoiTao,
                          @JsonProperty("items") List<DongDon> cacDong) {}
    public record KetQuaTao(DonHang don, boolean moi) {}
}
