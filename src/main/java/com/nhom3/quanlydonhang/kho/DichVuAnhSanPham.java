package com.nhom3.quanlydonhang.kho;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
public class DichVuAnhSanPham {
    private static final long GIOI_HAN = 2_000_000L;
    private static final Set<String> DUOC_PHEP = Set.of("image/jpeg", "image/png", "image/webp");

    public Path thuMucAnh() {
        Path uuTien = Path.of("src/main/resources/static/anh-san-pham").toAbsolutePath().normalize();
        if (Files.isDirectory(uuTien.getParent()) || Files.exists(uuTien.getParent())) {
            try {
                Files.createDirectories(uuTien);
                return uuTien;
            } catch (IOException ignored) {
                // fallback below
            }
        }
        Path duPhong = Path.of("anh-san-pham").toAbsolutePath().normalize();
        try {
            Files.createDirectories(duPhong);
        } catch (IOException loi) {
            throw new IllegalStateException("Khong tao duoc thu muc anh san pham", loi);
        }
        return duPhong;
    }

    public String luu(MultipartFile tep) {
        if (tep == null || tep.isEmpty()) {
            throw new ResponseStatusException(BAD_REQUEST, "Chua chon anh");
        }
        if (tep.getSize() > GIOI_HAN) {
            throw new ResponseStatusException(BAD_REQUEST, "Anh vuot qua 2MB");
        }
        String loai = tep.getContentType() == null ? "" : tep.getContentType().toLowerCase(Locale.ROOT);
        if (!DUOC_PHEP.contains(loai)) {
            throw new ResponseStatusException(BAD_REQUEST, "Chi nhan anh JPG, PNG hoac WEBP");
        }
        String duoi = switch (loai) {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> ".jpg";
        };
        String ten = UUID.randomUUID().toString().replace("-", "") + duoi;
        Path dich = thuMucAnh().resolve(ten);
        try {
            tep.transferTo(dich);
        } catch (IOException loi) {
            throw new ResponseStatusException(BAD_REQUEST, "Khong luu duoc anh");
        }
        return "/anh-san-pham/" + ten;
    }

    public String luuTuByte(byte[] duLieu, String tenFile) {
        try {
            Path dich = thuMucAnh().resolve(tenFile);
            if (!Files.exists(dich)) {
                Files.write(dich, duLieu);
            }
            return "/anh-san-pham/" + tenFile;
        } catch (IOException loi) {
            throw new IllegalStateException("Khong luu duoc anh mau", loi);
        }
    }
}
