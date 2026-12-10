package com.nhom3.quanlydonhang.baocao;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

public final class MoHinhBaoCao {
    private MoHinhBaoCao() {}

    public record DoanhThuNgay(@JsonProperty("date") String ngay,
                               @JsonProperty("orderCount") int soDon,
                               @JsonProperty("revenue") long doanhThu) {}

    public record SoDonTrangThai(@JsonProperty("status") String trangThai,
                                 @JsonProperty("count") int soLuong) {}

    public record TonThap(@JsonProperty("id") long ma,
                          @JsonProperty("sku") String sku,
                          @JsonProperty("name") String ten,
                          @JsonProperty("availableQuantity") int ton,
                          @JsonProperty("imageUrl") String anhUrl) {}

    public record DonDoanhThu(@JsonProperty("id") String ma,
                              @JsonProperty("customerName") String tenKhach,
                              @JsonProperty("createdByName") String tenNguoiTao,
                              @JsonProperty("totalAmount") long tongTien,
                              @JsonProperty("createdAt") String ngayTao,
                              @JsonProperty("itemsSummary") String tomTatHang) {}

    public record TongQuan(@JsonProperty("totalOrders") int tongDon,
                           @JsonProperty("totalProducts") int tongSanPham,
                           @JsonProperty("periodOrderCount") int soDonKy,
                           @JsonProperty("periodRevenue") long doanhThuKy,
                           @JsonProperty("lowStockCount") int soTonThap) {}

    public record BaoCao(@JsonProperty("summary") TongQuan tongQuan,
                         @JsonProperty("period") String ky,
                         @JsonProperty("from") String tuNgay,
                         @JsonProperty("to") String denNgay,
                         @JsonProperty("revenueByDay") List<DoanhThuNgay> doanhThuTheoNgay,
                         @JsonProperty("ordersByStatus") List<SoDonTrangThai> donTheoTrangThai,
                         @JsonProperty("deliveredOrders") List<DonDoanhThu> donDaGiao,
                         @JsonProperty("lowStock") List<TonThap> tonThap,
                         @JsonProperty("lowStockThreshold") int nguongTon) {}
}
