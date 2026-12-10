package com.nhom3.quanlydonhang.dulieu;

import java.util.List;

final class DanhMucSanPhamMau {
    record Mau(String sku, String ten, long gia, int ton, String nhom) {}

    private DanhMucSanPhamMau() {}

    static List<Mau> tatCa() {
        return List.of(
                // Điện thoại
                new Mau("IP16-128", "iPhone 16 128GB", 19_990_000, 25, "phone"),
                new Mau("IP16-256", "iPhone 16 256GB", 22_990_000, 18, "phone"),
                new Mau("IP16P-128", "iPhone 16 Plus 128GB", 24_990_000, 12, "phone"),
                new Mau("IP16PM-256", "iPhone 16 Pro Max 256GB", 34_990_000, 10, "phone"),
                new Mau("IP17-256", "iPhone 17 256GB", 27_990_000, 14, "phone"),
                new Mau("IP17P-256", "iPhone 17 Pro 256GB", 34_990_000, 8, "phone"),
                new Mau("IP17PM-256", "iPhone 17 Pro Max 256GB", 37_990_000, 6, "phone"),
                new Mau("IP18-256", "iPhone 18 256GB", 32_990_000, 9, "phone"),
                new Mau("IP18P-256", "iPhone 18 Pro 256GB", 38_990_000, 5, "phone"),
                new Mau("IP18PM-256", "iPhone 18 Pro Max 256GB", 41_990_000, 4, "phone"),
                new Mau("SS-S25-256", "Samsung Galaxy S25 256GB", 20_990_000, 16, "phone"),
                new Mau("SS-S25U-512", "Samsung Galaxy S25 Ultra 512GB", 31_990_000, 7, "phone"),
                new Mau("SS-S24FE", "Samsung Galaxy S24 FE 8GB/128GB", 12_990_000, 20, "phone"),
                new Mau("SS-A56", "Samsung Galaxy A56 5G 8GB/128GB", 9_490_000, 28, "phone"),
                new Mau("SS-A36", "Samsung Galaxy A36 5G 8GB/128GB", 7_990_000, 3, "phone"),
                new Mau("SS-ZFLIP6", "Samsung Galaxy Z Flip6 256GB", 24_990_000, 5, "phone"),
                new Mau("SS-ZFOLD6", "Samsung Galaxy Z Fold6 256GB", 41_990_000, 3, "phone"),
                new Mau("XM-15U", "Xiaomi 15 Ultra 16GB/512GB", 27_990_000, 8, "phone"),
                new Mau("XM-14T", "Xiaomi 14T 12GB/256GB", 11_990_000, 15, "phone"),
                new Mau("XM-REDNOTE14", "Xiaomi Redmi Note 14 Pro 5G", 8_490_000, 22, "phone"),
                new Mau("OPPO-FX8", "OPPO Find X8 5G 12GB/256GB", 19_990_000, 9, "phone"),
                new Mau("OPPO-R13", "OPPO Reno13 5G 12GB/256GB", 11_490_000, 14, "phone"),
                new Mau("OPPO-A80", "OPPO A80 5G 8GB/256GB", 6_990_000, 2, "phone"),
                new Mau("VIVO-X200", "vivo X200 5G 12GB/256GB", 18_990_000, 7, "phone"),
                new Mau("VIVO-V40", "vivo V40 5G 12GB/256GB", 10_990_000, 11, "phone"),
                new Mau("VIVO-Y36", "vivo Y36 8GB/128GB", 5_490_000, 4, "phone"),
                new Mau("REALME-13P", "realme 13 Pro+ 5G 12GB/512GB", 12_490_000, 10, "phone"),
                new Mau("REALME-C67", "realme C67 8GB/128GB", 4_490_000, 1, "phone"),
                new Mau("HONOR-200", "HONOR 200 5G 12GB/256GB", 9_990_000, 13, "phone"),
                new Mau("TECNO-CAM30", "TECNO Camon 30 8GB/256GB", 5_990_000, 17, "phone"),

                // Laptop
                new Mau("MBA-M5-13", "MacBook Air 13 inch M5 16GB/512GB", 33_690_000, 8, "laptop"),
                new Mau("MBA-M5-15", "MacBook Air 15 inch M5 16GB/512GB", 34_990_000, 6, "laptop"),
                new Mau("MBP-M4-14", "MacBook Pro 14 inch M4 16GB/512GB", 39_990_000, 5, "laptop"),
                new Mau("MBP-M4P-16", "MacBook Pro 16 inch M4 Pro 24GB/512GB", 62_990_000, 3, "laptop"),
                new Mau("DELL-DC15255", "Dell 15 DC15255 R5 7530U 16GB/512GB", 23_990_000, 12, "laptop"),
                new Mau("DELL-DC15250", "Dell 15 DC15250 i5 1334U 16GB/512GB", 22_990_000, 10, "laptop"),
                new Mau("DELL-XPS14", "Dell XPS 14 Ultra 7 16GB/1TB", 48_990_000, 4, "laptop"),
                new Mau("HP-240R", "HP 240R G10 Core 5 120U 16GB/512GB", 21_290_000, 11, "laptop"),
                new Mau("HP-15FC", "HP 15 fc0023AU R5 7520U 16GB/512GB", 16_990_000, 15, "laptop"),
                new Mau("HP-PAVILION", "HP Pavilion 15 Core Ultra 5 16GB/512GB", 24_490_000, 9, "laptop"),
                new Mau("ASUS-VB14", "Asus Vivobook 14 X1404VA Core 3 8GB/256GB", 15_590_000, 18, "laptop"),
                new Mau("ASUS-VBS16", "Asus Vivobook S 16 Core 5 16GB/512GB", 25_490_000, 7, "laptop"),
                new Mau("ASUS-ZB14", "Asus Zenbook 14 OLED R7 AI 16GB/512GB", 28_990_000, 6, "laptop"),
                new Mau("ASUS-TUF15", "Asus TUF Gaming A15 RTX 4050 16GB/512GB", 27_990_000, 8, "laptop"),
                new Mau("ASUS-ROG16", "Asus ROG Strix G16 RTX 4060 16GB/1TB", 39_990_000, 4, "laptop"),
                new Mau("ACER-AL14", "Acer Aspire Lite 14 R7 7730U 16GB/512GB", 18_990_000, 13, "laptop"),
                new Mau("ACER-AL15", "Acer Aspire Lite 15 Core 5 16GB/512GB", 19_490_000, 12, "laptop"),
                new Mau("ACER-NITRO", "Acer Nitro V 15 RTX 4050 16GB/512GB", 26_490_000, 7, "laptop"),
                new Mau("MSI-MOD15", "MSI Modern 15 F1MG Core 5 16GB/512GB", 18_490_000, 10, "laptop"),
                new Mau("MSI-KATANA", "MSI Katana 15 RTX 4060 16GB/512GB", 29_990_000, 5, "laptop"),
                new Mau("LG-GRAM14", "LG Gram 14 Ultra 5 16GB/512GB", 31_990_000, 4, "laptop"),
                new Mau("LENOVO-SLIM3", "Lenovo Ideapad Slim 3 Ryzen 5 16GB/512GB", 16_490_000, 14, "laptop"),
                new Mau("LENOVO-LOQ", "Lenovo LOQ 15 RTX 4050 16GB/512GB", 25_990_000, 6, "laptop"),
                new Mau("GIGABYTE-G5", "Gigabyte G5 MF RTX 4050 16GB/512GB", 24_990_000, 5, "laptop"),
                new Mau("SURFACE-L7", "Microsoft Surface Laptop 7 Snapdragon X 16GB/512GB", 36_990_000, 3, "laptop"),

                // Card màn hình
                new Mau("RTX-4060", "Card màn hình ASUS Dual RTX 4060 8GB", 8_990_000, 12, "gpu"),
                new Mau("RTX-4060TI", "Card màn hình MSI RTX 4060 Ti 8GB", 11_490_000, 8, "gpu"),
                new Mau("RTX-4070", "Card màn hình Gigabyte RTX 4070 12GB", 15_990_000, 6, "gpu"),
                new Mau("RTX-4070S", "Card màn hình ASUS RTX 4070 SUPER 12GB", 18_490_000, 5, "gpu"),
                new Mau("RTX-4070TI", "Card màn hình MSI RTX 4070 Ti SUPER 16GB", 22_990_000, 4, "gpu"),
                new Mau("RTX-4080S", "Card màn hình Gigabyte RTX 4080 SUPER 16GB", 32_990_000, 3, "gpu"),
                new Mau("RTX-4090", "Card màn hình ASUS ROG RTX 4090 24GB", 54_990_000, 2, "gpu"),
                new Mau("RTX-5060", "Card màn hình MSI RTX 5060 8GB", 10_990_000, 9, "gpu"),
                new Mau("RTX-5070", "Card màn hình Gigabyte RTX 5070 12GB", 16_990_000, 5, "gpu"),
                new Mau("RTX-5080", "Card màn hình ASUS RTX 5080 16GB", 34_990_000, 3, "gpu"),
                new Mau("RTX-5090", "Card màn hình MSI Suprim RTX 5090 32GB", 69_990_000, 1, "gpu"),
                new Mau("RX-7600", "Card màn hình Sapphire RX 7600 8GB", 7_490_000, 10, "gpu"),
                new Mau("RX-7800XT", "Card màn hình PowerColor RX 7800 XT 16GB", 14_990_000, 6, "gpu"),
                new Mau("RX-7900XT", "Card màn hình ASRock RX 7900 XT 20GB", 21_990_000, 3, "gpu"),
                new Mau("ARC-B580", "Card màn hình Intel Arc B580 12GB", 6_990_000, 7, "gpu"),

                // Tablet
                new Mau("IPAD-A16", "iPad A16 11 inch WiFi 128GB", 11_990_000, 14, "tablet"),
                new Mau("IPAD-AIR", "iPad Air M3 11 inch WiFi 128GB", 16_990_000, 8, "tablet"),
                new Mau("IPAD-PRO", "iPad Pro M4 11 inch WiFi 256GB", 27_990_000, 5, "tablet"),
                new Mau("IPAD-MINI", "iPad mini A17 Pro WiFi 128GB", 13_990_000, 7, "tablet"),
                new Mau("SS-TAB-S10", "Samsung Galaxy Tab S10 FE WiFi 128GB", 10_990_000, 9, "tablet"),
                new Mau("SS-TAB-S9", "Samsung Galaxy Tab S9 FE+ 5G 128GB", 12_490_000, 6, "tablet"),
                new Mau("XM-PAD7", "Xiaomi Pad 7 8GB/128GB", 7_490_000, 11, "tablet"),
                new Mau("XM-PAD6S", "Xiaomi Pad 6S Pro 12.4 8GB/256GB", 11_490_000, 4, "tablet"),
                new Mau("LENOVO-P12", "Lenovo Tab P12 8GB/128GB", 8_990_000, 8, "tablet"),
                new Mau("HONOR-PAD9", "HONOR Pad 9 8GB/256GB", 6_990_000, 2, "tablet"),

                // Phụ kiện
                new Mau("AQ-PRO2", "AirPods Pro 2 USB-C", 5_990_000, 20, "audio"),
                new Mau("AQ-MAX2", "AirPods Max 2", 12_990_000, 5, "audio"),
                new Mau("AQ-4", "AirPods 4", 3_490_000, 18, "audio"),
                new Mau("SS-BUDS3P", "Samsung Galaxy Buds3 Pro", 4_490_000, 12, "audio"),
                new Mau("XM-BUDS5", "Xiaomi Buds 5", 1_990_000, 22, "audio"),
                new Mau("SONY-XM5", "Sony WH-1000XM5", 7_990_000, 8, "audio"),
                new Mau("SONY-WF1000", "Sony WF-1000XM5", 5_490_000, 9, "audio"),
                new Mau("JBL-TUNE", "JBL Tune 770NC", 2_490_000, 15, "audio"),
                new Mau("ANKER-R50", "Anker Soundcore R50i", 390_000, 30, "audio"),
                new Mau("APPLE-WATCH10", "Apple Watch Series 10 GPS 42mm", 10_990_000, 7, "watch"),
                new Mau("APPLE-ULTRA2", "Apple Watch Ultra 2 GPS + Cellular", 21_990_000, 3, "watch"),
                new Mau("SS-WATCH7", "Samsung Galaxy Watch7 40mm", 6_990_000, 10, "watch"),
                new Mau("XM-WATCH2", "Xiaomi Watch 2 Pro", 4_490_000, 11, "watch"),
                new Mau("MAGSAFE-CHARGE", "Sạc MagSafe Apple 25W", 1_190_000, 25, "acc"),
                new Mau("USBC-67W", "Củ sạc nhanh Baseus 67W GaN", 590_000, 35, "acc"),
                new Mau("USBC-CABLE", "Cáp USB-C to USB-C Anker 240W 1.8m", 390_000, 40, "acc"),
                new Mau("SS-25W", "Củ sạc Samsung 25W Type-C", 390_000, 28, "acc"),
                new Mau("LOGI-MX3", "Chuột Logitech MX Master 3S", 2_490_000, 14, "acc"),
                new Mau("KEY-MXKEYS", "Bàn phím Logitech MX Keys S", 2_990_000, 10, "acc"),
                new Mau("KEYCHRON-K2", "Bàn phím Keychron K2 Pro", 2_190_000, 12, "acc")
        );
    }
}
