package com.nhom3.quanlydonhang.donhang;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.nhom3.quanlydonhang.nguoidung.MoHinhNguoiDung.PhienDangNhap;

import static com.nhom3.quanlydonhang.donhang.MoHinhDonHang.*;
import static org.springframework.http.HttpStatus.*;

@Service
public class DichVuDonHang {
    private static final Logger nhatKy = LoggerFactory.getLogger(DichVuDonHang.class);
    private static final Map<String, Set<String>> CHUYEN_TRANG_THAI = Map.of(
            DA_XAC_NHAN, Set.of(DANG_GIAO),
            DANG_GIAO, Set.of(DA_GIAO)
    );
    private static final Set<String> CO_THE_HUY = Set.of(DA_XAC_NHAN, DANG_GIAO);
    private static final Set<String> CO_THE_SUA_TEN = Set.of(CHO_GIU, DA_XAC_NHAN, DANG_GIAO);
    private static final Set<String> CO_THE_XOA = Set.of(DA_HUY, DA_GIAO);

    private final KhoLuuDonHang noiLuu;
    private final KetNoiKho kho;

    public DichVuDonHang(KhoLuuDonHang noiLuu, KetNoiKho kho) {
        this.noiLuu = noiLuu;
        this.kho = kho;
    }

    public KetQuaTao tao(String khoa, YeuCauDat yeuCau, PhienDangNhap nguoiTao) {
        kiemTra(khoa, yeuCau);
        if (nguoiTao == null) {
            throw new ResponseStatusException(UNAUTHORIZED, "Chưa đăng nhập");
        }
        String tenKhach = yeuCau.tenKhach().strip();
        List<DongDat> cacDongDat = yeuCau.cacDong().stream().sorted(Comparator.comparingLong(DongDat::maSanPham)).toList();
        String dauVanTay = layDauVanTay(tenKhach, cacDongDat);
        var donCu = noiLuu.timTheoKhoa(khoa, dauVanTay);
        if (donCu.isPresent()) {
            return new KetQuaTao(donCu.get(), false);
        }

        List<DongDon> cacDong = new ArrayList<>();
        long tongTien = 0;
        try {
            for (DongDat dong : cacDongDat) {
                var sanPham = kho.tim(dong.maSanPham());
                if (sanPham.ton() < dong.soLuong()) {
                    throw loiThieuHang(sanPham, dong.soLuong());
                }
                tongTien = Math.addExact(tongTien, Math.multiplyExact(sanPham.gia(), dong.soLuong()));
                cacDong.add(new DongDon(dong.maSanPham(), sanPham.ten(), dong.soLuong(), sanPham.gia()));
            }
        } catch (ResponseStatusException loi) {
            if (loi.getStatusCode() == NOT_FOUND) {
                throw new ResponseStatusException(BAD_REQUEST, "Sản phẩm không tồn tại", loi);
            }
            throw loi;
        } catch (ArithmeticException loi) {
            throw new ResponseStatusException(BAD_REQUEST, "Tổng tiền vượt giới hạn", loi);
        }

        DonHang don = new DonHang(UUID.randomUUID().toString(), tenKhach, CHO_GIU, tongTien, null,
                Instant.now().toString(), nguoiTao.ma(), nguoiTao.hoTen(), List.copyOf(cacDong));
        KetQuaTao ketQua = noiLuu.luu(don, khoa, dauVanTay);
        if (!ketQua.moi()) {
            return ketQua;
        }
        xuLyDonCho(don);
        if (!noiLuu.tonTai(don.ma())) {
            for (DongDat dong : cacDongDat) {
                var sanPham = kho.tim(dong.maSanPham());
                if (sanPham.ton() < dong.soLuong()) {
                    throw loiThieuHang(sanPham, dong.soLuong());
                }
            }
            throw new ResponseStatusException(CONFLICT, "Không đủ hàng, vui lòng thử lại");
        }
        return new KetQuaTao(noiLuu.doc(don.ma()), true);
    }

    private static ResponseStatusException loiThieuHang(KetNoiKho.SanPham sanPham, int canMua) {
        return new ResponseStatusException(CONFLICT, "Không đủ hàng: " + sanPham.ten()
                + " (cần " + canMua + ", còn " + sanPham.ton() + ")");
    }

    public DonHang xem(String ma) {
        return noiLuu.doc(ma);
    }

    public List<DonHang> lietKe(String trangThai, String tuKhoa, int trang, int kichThuoc) {
        if (trang < 0 || kichThuoc < 1 || kichThuoc > 100
                || (trangThai != null && !TAT_CA_TRANG_THAI.contains(trangThai))) {
            throw new ResponseStatusException(BAD_REQUEST, "Bộ lọc hoặc phân trang không hợp lệ");
        }
        String tim = tuKhoa == null ? null : tuKhoa.strip();
        if (tim != null && tim.isEmpty()) {
            tim = null;
        }
        return noiLuu.lietKe(trangThai, tim, trang, kichThuoc);
    }

    public long dem(String trangThai, String tuKhoa) {
        if (trangThai != null && !TAT_CA_TRANG_THAI.contains(trangThai)) {
            throw new ResponseStatusException(BAD_REQUEST, "Bộ lọc không hợp lệ");
        }
        String tim = tuKhoa == null || tuKhoa.isBlank() ? null : tuKhoa.strip();
        return noiLuu.dem(trangThai, tim);
    }

    public DonHang sua(String ma, YeuCauSua yeuCau) {
        if (yeuCau == null) {
            throw new ResponseStatusException(BAD_REQUEST, "Thiếu nội dung cập nhật");
        }
        DonHang don = noiLuu.doc(ma);
        boolean daDoi = false;

        if (yeuCau.tenKhach() != null) {
            String tenMoi = yeuCau.tenKhach().strip();
            if (tenMoi.isBlank()) {
                throw new ResponseStatusException(BAD_REQUEST, "Tên khách không hợp lệ");
            }
            if (!CO_THE_SUA_TEN.contains(don.trangThai())) {
                throw new ResponseStatusException(CONFLICT, "Không sửa được tên khách ở trạng thái hiện tại");
            }
            if (!tenMoi.equals(don.tenKhach())) {
                noiLuu.capNhatTenKhach(ma, tenMoi);
                daDoi = true;
            }
        }

        if (yeuCau.trangThai() != null && !yeuCau.trangThai().isBlank()) {
            String trangThaiMoi = yeuCau.trangThai().strip();
            if (!trangThaiMoi.equals(don.trangThai())) {
                Set<String> choPhep = CHUYEN_TRANG_THAI.getOrDefault(don.trangThai(), Set.of());
                if (!choPhep.contains(trangThaiMoi)) {
                    throw new ResponseStatusException(CONFLICT,
                            "Không chuyển được từ " + don.trangThai() + " sang " + trangThaiMoi);
                }
                if (!noiLuu.doiTrangThai(ma, don.trangThai(), trangThaiMoi, null)) {
                    throw new ResponseStatusException(CONFLICT, "Trạng thái đơn đã thay đổi");
                }
                daDoi = true;
            }
        }

        if (!daDoi) {
            throw new ResponseStatusException(BAD_REQUEST, "Không có thay đổi nào để cập nhật");
        }
        return noiLuu.doc(ma);
    }

    public void xoa(String ma) {
        DonHang don = noiLuu.doc(ma);
        if (!CO_THE_XOA.contains(don.trangThai())) {
            throw new ResponseStatusException(CONFLICT,
                    "Chỉ xóa được đơn đã giao hoặc đã hủy");
        }
        noiLuu.xoa(ma);
    }

    public DonHang huy(String ma) {
        DonHang don = noiLuu.doc(ma);
        if (DA_HUY.equals(don.trangThai()) || CHO_HUY.equals(don.trangThai())) {
            if (CHO_HUY.equals(don.trangThai())) {
                xuLyDonCho(don);
            }
            return noiLuu.doc(ma);
        }
        if (!CO_THE_HUY.contains(don.trangThai())) {
            throw new ResponseStatusException(CONFLICT, "Chỉ hủy được đơn đã xác nhận hoặc đang giao");
        }
        if (!noiLuu.doiTrangThai(ma, don.trangThai(), CHO_HUY, null)) {
            throw new ResponseStatusException(CONFLICT, "Trạng thái đơn đã thay đổi");
        }
        xuLyDonCho(noiLuu.doc(ma));
        return noiLuu.doc(ma);
    }

    @Scheduled(fixedDelayString = "${don-hang.thu-lai-ms:2000}")
    public void thuLaiDonCho() {
        for (String ma : noiLuu.timDonCho(System.currentTimeMillis())) {
            xuLyDonCho(noiLuu.doc(ma));
        }
    }

    private void xuLyDonCho(DonHang don) {
        try {
            if (CHO_GIU.equals(don.trangThai())) {
                var ketQua = kho.giu(don.ma(), don.cacDong().stream()
                        .map(dong -> new DongDat(dong.maSanPham(), dong.soLuong())).toList());
                switch (ketQua.trangThai()) {
                    case "DA_GIU" -> noiLuu.doiTrangThai(don.ma(), CHO_GIU, DA_XAC_NHAN, null);
                    case "TU_CHOI" -> {
                        noiLuu.xoa(don.ma());
                        kho.xoaPhieuTuChoi(don.ma());
                    }
                    default -> henThuLai(don, ketQua.trangThai());
                }
            } else if (CHO_HUY.equals(don.trangThai())) {
                var ketQua = kho.hoan(don.ma());
                if ("DA_HOAN".equals(ketQua.trangThai())) {
                    noiLuu.doiTrangThai(don.ma(), CHO_HUY, DA_HUY, null);
                } else {
                    henThuLai(don, ketQua.trangThai());
                }
            }
        } catch (RuntimeException loi) {
            henThuLai(don, loi.getClass().getSimpleName());
        }
    }

    private void henThuLai(DonHang don, String lyDo) {
        nhatKy.warn("Hen thu lai don {} ({}): {}", don.ma(), don.trangThai(), lyDo);
        noiLuu.henThuLai(don.ma(), don.trangThai(), System.currentTimeMillis() + 5_000);
    }

    private void kiemTra(String khoa, YeuCauDat yeuCau) {
        var cacMa = new HashSet<Long>();
        if (khoa.isBlank() || khoa.length() > 128 || yeuCau.tenKhach() == null || yeuCau.tenKhach().isBlank()
                || yeuCau.cacDong() == null || yeuCau.cacDong().isEmpty()
                || yeuCau.cacDong().stream().anyMatch(dong ->
                        dong == null || dong.maSanPham() <= 0 || dong.soLuong() <= 0 || !cacMa.add(dong.maSanPham()))) {
            throw new ResponseStatusException(BAD_REQUEST, "Khóa, tên khách hoặc dòng đặt không hợp lệ");
        }
    }

    private String layDauVanTay(String tenKhach, List<DongDat> cacDong) {
        var noiDung = new StringBuilder().append(tenKhach.length()).append(':').append(tenKhach);
        for (DongDat dong : cacDong) {
            noiDung.append('|').append(dong.maSanPham()).append(':').append(dong.soLuong());
        }
        try {
            byte[] bam = MessageDigest.getInstance("SHA-256").digest(noiDung.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bam);
        } catch (NoSuchAlgorithmException loi) {
            throw new IllegalStateException(loi);
        }
    }
}
