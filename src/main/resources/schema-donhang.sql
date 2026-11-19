CREATE TABLE IF NOT EXISTS nguoi_dung (
    ma INTEGER PRIMARY KEY,
    ten_dang_nhap TEXT NOT NULL UNIQUE,
    mat_khau TEXT NOT NULL,
    ho_ten TEXT NOT NULL,
    vai_tro TEXT NOT NULL CHECK (vai_tro IN ('ADMIN', 'NHAN_VIEN')),
    dang_hoat_dong INTEGER NOT NULL DEFAULT 1 CHECK (dang_hoat_dong IN (0, 1))
);

CREATE TABLE IF NOT EXISTS don_hang (
    ma TEXT PRIMARY KEY,
    khoa TEXT NOT NULL UNIQUE,
    dau_van_tay TEXT NOT NULL,
    ten_khach TEXT NOT NULL,
    tong_tien INTEGER NOT NULL CHECK (tong_tien >= 0),
    trang_thai TEXT NOT NULL,
    ly_do TEXT,
    ngay_tao TEXT NOT NULL,
    lan_thu_tiep INTEGER NOT NULL DEFAULT 0,
    ma_nguoi_tao INTEGER,
    ten_nguoi_tao TEXT
);
CREATE TABLE IF NOT EXISTS dong_don (
    ma_don TEXT NOT NULL REFERENCES don_hang(ma),
    ma_san_pham INTEGER NOT NULL,
    ten_san_pham TEXT NOT NULL,
    gia INTEGER NOT NULL CHECK (gia >= 0),
    so_luong INTEGER NOT NULL CHECK (so_luong > 0),
    PRIMARY KEY (ma_don, ma_san_pham)
);
CREATE INDEX IF NOT EXISTS chi_muc_don_cho ON don_hang(trang_thai, lan_thu_tiep);
