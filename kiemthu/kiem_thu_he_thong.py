import concurrent.futures
import contextlib
import http.cookiejar
import json
import os
from pathlib import Path
import socket
import subprocess
import tempfile
import time
from urllib.error import HTTPError
from urllib.request import HTTPCookieProcessor, Request, build_opener


THU_MUC_GOC = Path(__file__).resolve().parents[1]


def cong_trong():
    with socket.socket() as ket_noi:
        ket_noi.bind(("127.0.0.1", 0))
        return ket_noi.getsockname()[1]


def tao_client():
    jar = http.cookiejar.CookieJar()
    return build_opener(HTTPCookieProcessor(jar))


def goi(client, cong, duong_dan, phuong_thuc="GET", noi_dung=None, khoa=None, ma_mong_doi=200):
    tieu_de = {"Content-Type": "application/json"}
    if khoa:
        tieu_de["Idempotency-Key"] = khoa
    du_lieu = json.dumps(noi_dung).encode() if noi_dung is not None else None
    yeu_cau = Request(f"http://127.0.0.1:{cong}{duong_dan}", du_lieu, tieu_de, method=phuong_thuc)
    try:
        phan_hoi = client.open(yeu_cau, timeout=8)
    except HTTPError as loi:
        phan_hoi = loi
    with phan_hoi:
        noi_dung = phan_hoi.read().decode()
        assert phan_hoi.code == ma_mong_doi, (duong_dan, phan_hoi.code, noi_dung)
        return json.loads(noi_dung) if noi_dung else None


def doi_cho(kiem_tra, timeout=25):
    het_gio = time.monotonic() + timeout
    while time.monotonic() < het_gio:
        try:
            if kiem_tra():
                return
        except OSError:
            pass
        time.sleep(0.2)
    raise AssertionError("Het thoi gian cho ung dung hoac trang thai don")


@contextlib.contextmanager
def chay_ung_dung(tep_jar, tep_don, tep_kho, cong):
    moi_truong = os.environ.copy()
    moi_truong["TEP_DU_LIEU_DON"] = str(tep_don)
    moi_truong["TEP_DU_LIEU_KHO"] = str(tep_kho)

    with tempfile.TemporaryFile() as nhat_ky:
        tien_trinh = subprocess.Popen(
            [
                "java", "-jar", str(tep_jar),
                f"--server.port={cong}",
                "--du-lieu-mau.enabled=false",
            ],
            env=moi_truong, stdout=nhat_ky, stderr=subprocess.STDOUT,
        )
        try:
            def da_chay():
                assert tien_trinh.poll() is None, "Ung dung dung khi khoi dong"
                with socket.create_connection(("127.0.0.1", cong), timeout=0.5):
                    return True

            doi_cho(da_chay)
            yield
        except BaseException:
            nhat_ky.seek(0)
            print(nhat_ky.read().decode(errors="replace"))
            raise
        finally:
            tien_trinh.terminate()
            try:
                tien_trinh.wait(timeout=5)
            except subprocess.TimeoutExpired:
                tien_trinh.kill()
                tien_trinh.wait(timeout=5)


def tim_jar(thu_muc):
    (tep_jar,) = thu_muc.glob("*-SNAPSHOT.jar")
    return tep_jar


def kiem_thu(thu_muc):
    jar_ung_dung = tim_jar(THU_MUC_GOC / "build/libs")
    cong = cong_trong()
    client = tao_client()

    def tao_san_pham(sku, ton):
        return goi(client, cong, "/products", "POST", {
            "sku": sku, "name": "Bàn phím", "price": 450000, "availableQuantity": ton,
        }, ma_mong_doi=201)["id"]

    def tao_don(khoa, *cac_dong, ma_mong_doi=201):
        return goi(client, cong, "/orders", "POST", {
            "customerName": "Nguyễn Văn An",
            "items": [{"productId": ma, "quantity": so_luong} for ma, so_luong in cac_dong],
        }, khoa, ma_mong_doi)

    def xem_don(ma):
        return goi(client, cong, f"/orders/{ma}")

    def ton_kho(ma):
        return goi(client, cong, f"/products/{ma}")["availableQuantity"]

    def huy_don(ma):
        return goi(client, cong, f"/orders/{ma}/cancel", "POST")

    tep_kho = thu_muc / "kho.db"
    tep_don = thu_muc / "don.db"
    with chay_ung_dung(jar_ung_dung, tep_don, tep_kho, cong):
        goi(client, cong, "/api/auth/dang-nhap", "POST", {
            "username": "admin",
            "password": "Admin@123",
        })

        ma = tao_san_pham("BAN-PHIM", 4)
        assert goi(client, cong, f"/products/{ma}/stock-receipts", "POST", {"quantity": 1})["availableQuantity"] == 5
        mon_cuoi = tao_san_pham("MON-CUOI", 1)
        don = tao_don("dat-2", (ma, 2))
        assert don["status"] == "CONFIRMED" and don["totalAmount"] == 900000
        assert ton_kho(ma) == 3
        assert tao_don("dat-2", (ma, 2), ma_mong_doi=200)["id"] == don["id"]
        tao_don("dat-2", (ma, 1), ma_mong_doi=409)
        tao_don("sai-so-luong", (ma, 0), ma_mong_doi=400)

        thieu = tao_don("thieu", (ma, 1), (mon_cuoi, 2))
        assert thieu["status"] == "REJECTED" and thieu["rejectionReason"]
        assert ton_kho(ma) == 3 and ton_kho(mon_cuoi) == 1
        with concurrent.futures.ThreadPoolExecutor(2) as nhom:
            cac_don = list(nhom.map(lambda so: tao_don(f"tranh-{so}", (mon_cuoi, 1)), range(2)))
        assert sorted(don["status"] for don in cac_don) == ["CONFIRMED", "REJECTED"]
        assert ton_kho(mon_cuoi) == 0
        assert len(goi(client, cong, "/orders?status=CONFIRMED&size=1")) == 1

        goi(client, cong, f"/products/{ma}/price", "PUT", {"price": 500000})
        assert xem_don(don["id"])["items"][0]["unitPrice"] == 450000
        assert huy_don(don["id"])["status"] == "CANCELLED"
        assert huy_don(don["id"])["status"] == "CANCELLED" and ton_kho(ma) == 5

    print("Kiem thu HTTP va SQLite thanh cong.")


if __name__ == "__main__":
    with tempfile.TemporaryDirectory(prefix="kiem-thu-don-hang-") as thu_muc_tam:
        kiem_thu(Path(thu_muc_tam))
