#!/usr/bin/env python3
"""Tai anh that theo ten san pham tu The Gioi Di Dong (og:image)."""
from __future__ import annotations

import re
import ssl
import time
import urllib.error
import urllib.request
from pathlib import Path

from ddgs import DDGS

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/com/nhom3/quanlydonhang/dulieu/DanhMucSanPhamMau.java"
OUT = ROOT / "src/main/resources/static/anh-san-pham"
UA = (
    "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) "
    "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
)
CTX = ssl.create_default_context()

# URL trang san pham TGDD da biet (uu tien, giam search)
TRANG_CO_DINH = {
    "IP16-128": "https://www.thegioididong.com/dtdd/iphone-16",
    "IP16-256": "https://www.thegioididong.com/dtdd/iphone-16-256gb",
    "IP16P-128": "https://www.thegioididong.com/dtdd/iphone-16-plus",
    "IP16PM-256": "https://www.thegioididong.com/dtdd/iphone-16-pro-max",
    "IP17-256": "https://www.thegioididong.com/dtdd/iphone-17",
    "IP17P-256": "https://www.thegioididong.com/dtdd/iphone-17-pro",
    "IP17PM-256": "https://www.thegioididong.com/dtdd/iphone-17-pro-max",
    "IP18-256": "https://www.thegioididong.com/dtdd/iphone-18",
    "IP18P-256": "https://www.thegioididong.com/dtdd/iphone-18-pro",
    "IP18PM-256": "https://www.thegioididong.com/dtdd/iphone-18-pro-max",
    "SS-S25-256": "https://www.thegioididong.com/dtdd/samsung-galaxy-s25",
    "SS-S25U-512": "https://www.thegioididong.com/dtdd/samsung-galaxy-s25-ultra",
    "SS-S24FE": "https://www.thegioididong.com/dtdd/samsung-galaxy-s24-fe",
    "SS-A56": "https://www.thegioididong.com/dtdd/samsung-galaxy-a56-5g",
    "SS-A36": "https://www.thegioididong.com/dtdd/samsung-galaxy-a36-5g",
    "SS-ZFLIP6": "https://www.thegioididong.com/dtdd/samsung-galaxy-z-flip6",
    "SS-ZFOLD6": "https://www.thegioididong.com/dtdd/samsung-galaxy-z-fold6",
    "XM-15U": "https://www.thegioididong.com/dtdd/xiaomi-15-ultra",
    "XM-14T": "https://www.thegioididong.com/dtdd/xiaomi-14t",
    "XM-REDNOTE14": "https://www.thegioididong.com/dtdd/xiaomi-redmi-note-14-pro-5g",
    "OPPO-FX8": "https://www.thegioididong.com/dtdd/oppo-find-x8",
    "OPPO-R13": "https://www.thegioididong.com/dtdd/oppo-reno13-5g",
    "OPPO-A80": "https://www.thegioididong.com/dtdd/oppo-a80-5g",
    "VIVO-X200": "https://www.thegioididong.com/dtdd/vivo-x200-5g",
    "VIVO-V40": "https://www.thegioididong.com/dtdd/vivo-v40-5g",
    "VIVO-Y36": "https://www.thegioididong.com/dtdd/vivo-y36",
    "REALME-13P": "https://www.thegioididong.com/dtdd/realme-13-pro-plus-5g",
    "REALME-C67": "https://www.thegioididong.com/dtdd/realme-c67",
    "HONOR-200": "https://www.thegioididong.com/dtdd/honor-200-5g",
    "TECNO-CAM30": "https://www.thegioididong.com/dtdd/tecno-camon-30",
    "MBA-M5-13": "https://www.thegioididong.com/laptop/macbook-air-13-inch-m5-16gb-512gb",
    "MBA-M5-15": "https://www.thegioididong.com/laptop/macbook-air-15-inch-m5-16gb-512gb",
    "MBP-M4-14": "https://www.thegioididong.com/laptop/macbook-pro-14-inch-m4-16gb-512gb",
    "MBP-M4P-16": "https://www.thegioididong.com/laptop/macbook-pro-16-inch-m4-pro",
    "ASUS-TUF15": "https://www.thegioididong.com/laptop/asus-tuf-gaming-a15-fa507nu-r5-lp105w",
    "ASUS-ROG16": "https://www.thegioididong.com/laptop/asus-rog-strix-g16",
    "IPAD-MINI": "https://www.thegioididong.com/may-tinh-bang/ipad-mini-7-wifi",
}


def doc_san_pham():
    text = JAVA.read_text(encoding="utf-8")
    return re.findall(
        r'new Mau\("([^"]+)",\s*"([^"]+)",\s*[^,]+,\s*[^,]+,\s*"([^"]+)"\)', text
    )


def ten_file(sku: str) -> str:
    return re.sub(r"[^a-z0-9]+", "-", sku.lower()) + ".jpg"


def http_get(url: str) -> tuple[str, bytes]:
    req = urllib.request.Request(
        url,
        headers={
            "User-Agent": UA,
            "Accept-Language": "vi-VN,vi;q=0.9",
            "Accept": "text/html,image/*,*/*",
        },
    )
    with urllib.request.urlopen(req, context=CTX, timeout=30) as resp:
        return resp.geturl(), resp.read()


def la_anh(data: bytes) -> bool:
    if not data or len(data) < 2500:
        return False
    return (
        data[:3] == b"\xff\xd8\xff"
        or data[:8] == b"\x89PNG\r\n\x1a\n"
        or (data[:4] == b"RIFF" and data[8:12] == b"WEBP")
    )


def og_image(html: str) -> str | None:
    m = re.search(
        r'<meta[^>]+property=["\']og:image["\'][^>]+content=["\']([^"\']+)["\']',
        html,
        re.I,
    )
    if not m:
        m = re.search(
            r'<meta[^>]+content=["\']([^"\']+)["\'][^>]+property=["\']og:image["\']',
            html,
            re.I,
        )
    if m:
        return m.group(1).strip()
    imgs = re.findall(
        r"https://cdn\.tgdd\.vn/Products/Images/\d+/\d+/[A-Za-z0-9._-]+\.(?:jpg|jpeg|png|webp)",
        html,
    )
    return imgs[0] if imgs else None


def la_trang_sp(url: str) -> bool:
    if "thegioididong.com" not in url:
        return False
    bad = ("/tin-tuc/", "/hoi-dap/", "/game-app/", "/tu-van/", "/may-doi-tra/")
    if any(b in url for b in bad):
        return False
    return any(
        p in url
        for p in (
            "/dtdd/",
            "/laptop/",
            "/may-tinh-bang/",
            "/tai-nghe/",
            "/dong-ho-thong-minh/",
            "/sac-dtdd/",
            "/ban-phim/",
            "/chuot-may-tinh/",
            "/cap-dien-thoai/",
            "/phu-kien/",
            "/linh-kien/",
        )
    )


def tim_trang(ten: str) -> str | None:
    queries = [
        f"site:thegioididong.com {ten}",
        f"{ten} site:thegioididong.com",
        f"{ten} thegioididong",
    ]
    with DDGS() as ddg:
        for q in queries:
            try:
                rows = list(ddg.text(q, backend="google", max_results=6))
            except Exception:
                time.sleep(1.2)
                continue
            for row in rows:
                href = (row.get("href") or "").split("?")[0]
                if la_trang_sp(href):
                    return href
            time.sleep(0.8)
    return None


def anh_tu_trang(url: str) -> str | None:
    try:
        _, raw = http_get(url)
    except Exception:
        return None
    html = raw.decode("utf-8", "ignore")
    return og_image(html)


def tai_anh(url: str, dest: Path) -> bool:
    try:
        _, data = http_get(url)
    except Exception:
        return False
    if not la_anh(data):
        return False
    dest.write_bytes(data)
    return True


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    items = doc_san_pham()
    print(f"Tong: {len(items)}")
    ok = fail = 0
    for i, (sku, ten, _nhom) in enumerate(items, 1):
        dest = OUT / ten_file(sku)
        trang = TRANG_CO_DINH.get(sku)
        if not trang:
            trang = tim_trang(ten)
            time.sleep(0.6)
        if not trang:
            # thu ten rut gon
            rut = re.sub(r"\b\d+GB(?:/\d+GB)?\b", "", ten, flags=re.I).strip()
            rut = re.sub(r"\s+", " ", rut)
            trang = tim_trang(rut)
            time.sleep(0.6)
        if not trang:
            fail += 1
            print(f"[{i}/{len(items)}] FAIL {sku} — khong tim thay trang TGDD cho '{ten}'")
            continue
        anh = anh_tu_trang(trang)
        if not anh or not tai_anh(anh, dest):
            fail += 1
            print(f"[{i}/{len(items)}] FAIL {sku} — trang={trang} anh={anh}")
            continue
        ok += 1
        print(f"[{i}/{len(items)}] OK {sku} <- {anh}")
        time.sleep(0.2)
    print(f"Xong ok={ok} fail={fail}")


if __name__ == "__main__":
    main()
