CREATE TABLE IF NOT EXISTS san_pham (
    ma INTEGER PRIMARY KEY,
    sku TEXT NOT NULL UNIQUE,
    ten TEXT NOT NULL,
    gia INTEGER NOT NULL CHECK (gia >= 0),
    ton INTEGER NOT NULL CHECK (ton BETWEEN 0 AND 2147483647),
    dang_giu INTEGER NOT NULL DEFAULT 0 CHECK (dang_giu >= 0 AND dang_giu + ton <= 2147483647),
    anh_url TEXT
);
CREATE TABLE IF NOT EXISTS phieu_giu (
    ma_don TEXT PRIMARY KEY,
    trang_thai TEXT NOT NULL CHECK (trang_thai IN ('DA_GIU','TU_CHOI','DA_HOAN')),
    ly_do TEXT
);
CREATE TABLE IF NOT EXISTS dong_giu (
    ma_don TEXT NOT NULL REFERENCES phieu_giu(ma_don),
    ma_san_pham INTEGER NOT NULL REFERENCES san_pham(ma),
    so_luong INTEGER NOT NULL CHECK (so_luong > 0),
    PRIMARY KEY (ma_don, ma_san_pham)
);
