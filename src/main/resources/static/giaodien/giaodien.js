const lay = (ma) => document.getElementById(ma);
const co = (ma) => !!lay(ma);
const tien = (gia) => Number(gia).toLocaleString('vi-VN') + ' đ';
const nhanTrangThai = {
  PENDING: 'Chờ xác nhận',
  CONFIRMED: 'Đã xác nhận',
  SHIPPING: 'Đang giao hàng',
  DELIVERED: 'Đã giao hàng',
  CANCEL_PENDING: 'Đang xử lý hủy',
  CANCELLED: 'Đã hủy'
};
const chuyenTiep = {
  CONFIRMED: ['SHIPPING'],
  SHIPPING: ['DELIVERED']
};
const HUY_DON = '__CANCEL__';
const laTrangDon = co('danh-sach-don');
const laTrangKho = co('danh-sach-kho');
const laTrangUser = co('danh-sach-user');
const laTrangChu = co('bang-doanh-thu');
let nguoiDungHienTai = null;
let cacSanPham = [], cacDon = [], cacUser = [], trang = 0, tongDon = 0, dangTai = false, noiDungCu = '', khoa = '';
let maDangSua = '', donDangSua = null, spDangSua = null, userDangSua = null;
let anhThemUrl = '', anhSuaUrl = '';
const SO_DONG_TRANG = 10;
let trangSp = 0, trangTon = 0, dsTonThap = [];

function thongBao(noiDung, loi = false) {
  if (!co('thongbao')) return;
  lay('thongbao').textContent = noiDung || '';
  lay('thongbao').className = loi ? 'loi' : '';
}

function hienThongBaoDlg(tieuDe, noiDung, loi = false) {
  let dlg = lay('dlg-thong-bao');
  if (!dlg) {
    dlg = document.createElement('dialog');
    dlg.id = 'dlg-thong-bao';
    dlg.className = 'hop-thoai';
    const h2 = document.createElement('h2');
    const p = document.createElement('p');
    const hang = document.createElement('p');
    hang.className = 'hang-nut-dlg';
    const nut = document.createElement('button');
    nut.type = 'button';
    nut.textContent = 'Đóng';
    nut.onclick = () => dlg.close();
    hang.append(nut);
    dlg.append(h2, p, hang);
    document.body.append(dlg);
  }
  const [h2, p] = dlg.children;
  h2.textContent = tieuDe;
  h2.className = loi ? 'loi' : 'ok';
  p.textContent = noiDung || '';
  if (dlg.open) dlg.close();
  dlg.showModal();
}

function hoiXacNhan(tieuDe, noiDung, nhanNut = 'Xóa') {
  let dlg = lay('dlg-xac-nhan');
  if (!dlg) {
    dlg = document.createElement('dialog');
    dlg.id = 'dlg-xac-nhan';
    dlg.className = 'hop-thoai';
    const h2 = document.createElement('h2');
    const p = document.createElement('p');
    const hang = document.createElement('p');
    hang.className = 'hang-nut-dlg';
    const dongY = document.createElement('button');
    dongY.type = 'button';
    dongY.className = 'nguy-hiem';
    dongY.onclick = () => dlg.close('dong-y');
    const huy = document.createElement('button');
    huy.type = 'button';
    huy.className = 'phu';
    huy.textContent = 'Hủy';
    huy.onclick = () => dlg.close('huy');
    hang.append(dongY, huy);
    dlg.append(h2, p, hang);
    document.body.append(dlg);
  }
  const [h2, p, hang] = dlg.children;
  h2.textContent = tieuDe;
  p.textContent = noiDung;
  hang.firstChild.textContent = nhanNut;
  dlg.returnValue = '';
  dlg.showModal();
  return new Promise(xong => dlg.addEventListener('close', () => xong(dlg.returnValue === 'dong-y'), { once: true }));
}

function veNutTrang(khung, t, tongTrang, onDoi) {
  if (!khung) return;
  khung.replaceChildren();
  if (tongTrang <= 1) return;
  const truoc = taoNut('<< Trước', 'phu', () => onDoi(t - 1));
  truoc.disabled = t === 0;
  khung.append(truoc);
  const cacSo = new Set([0, tongTrang - 1]);
  for (let i = t - 2; i <= t + 2; i++) if (i >= 0 && i < tongTrang) cacSo.add(i);
  let truocDo = -1;
  for (const i of [...cacSo].sort((a, b) => a - b)) {
    if (i - truocDo > 1) {
      const cham = document.createElement('span');
      cham.textContent = '…';
      khung.append(cham);
    }
    const nut = taoNut(String(i + 1), i === t ? 'trang-hien-tai' : 'phu', () => onDoi(i));
    nut.disabled = i === t;
    khung.append(nut);
    truocDo = i;
  }
  const sau = taoNut('Sau >>', 'phu', () => onDoi(t + 1));
  sau.disabled = t >= tongTrang - 1;
  khung.append(sau);
}

function veTrang(ds, trangHienTai, kichThuoc, idPhanTrang, onDoi) {
  const tongTrang = Math.max(1, Math.ceil(ds.length / kichThuoc));
  const t = Math.min(Math.max(0, trangHienTai), tongTrang - 1);
  veNutTrang(lay(idPhanTrang), t, tongTrang, onDoi);
  return { trang: t, ds: ds.slice(t * kichThuoc, (t + 1) * kichThuoc) };
}

function moDlg(id) {
  const dlg = lay(id);
  if (dlg && typeof dlg.showModal === 'function') dlg.showModal();
}

function dongDlg(id) {
  const dlg = lay(id);
  if (dlg && dlg.open) dlg.close();
}

async function goi(duongDan, tuyChon = {}) {
  const phanHoi = await fetch(duongDan, {
    credentials: 'same-origin',
    ...tuyChon
  });
  if (phanHoi.status === 401) {
    location.href = '/dangnhap.html';
    throw new Error('Chưa đăng nhập');
  }
  if (phanHoi.status === 204) return null;
  const vanBan = await phanHoi.text();
  let duLieu = null;
  if (vanBan) {
    try { duLieu = JSON.parse(vanBan); } catch {
      if (!phanHoi.ok) throw new Error('Lỗi xử lý yêu cầu');
      return vanBan;
    }
  }
  if (!phanHoi.ok) throw new Error((duLieu && duLieu.detail) || 'Lỗi xử lý yêu cầu');
  return duLieu;
}

function nhanVaiTro(vaiTro) {
  return vaiTro === 'ADMIN' ? 'Quản trị viên' : 'Nhân viên';
}

function oAnh(url) {
  if (url) {
    const img = document.createElement('img');
    img.src = url;
    img.alt = '';
    img.className = 'anh-sp';
    return img;
  }
  const span = document.createElement('span');
  span.className = 'anh-sp trong';
  span.textContent = 'Trống';
  return span;
}

function hienXemTruoc(idHop, url) {
  if (!co(idHop)) return;
  const hop = lay(idHop);
  const img = hop.querySelector('img');
  if (!url) {
    hop.hidden = true;
    if (img) img.removeAttribute('src');
    return;
  }
  hop.hidden = false;
  if (img) img.src = url;
}

async function taiAnhLen(tep) {
  if (!tep) return null;
  const form = new FormData();
  form.append('file', tep);
  const ketQua = await goi('/products/anh', { method: 'POST', body: form });
  return ketQua.imageUrl;
}

function veMenu() {
  if (!co('menu-chinh')) return;
  const path = location.pathname;
  const menu = [
    { href: '/', ten: 'Trang chủ', chon: path === '/' || path.endsWith('/index.html') },
    { href: '/donhang.html', ten: 'Đơn hàng', chon: path.endsWith('/donhang.html') },
    { href: '/sanpham.html', ten: 'Sản phẩm', chon: path.endsWith('/sanpham.html') }
  ];
  if (nguoiDungHienTai && nguoiDungHienTai.role === 'ADMIN') {
    menu.push({ href: '/nguoidung.html', ten: 'Người dùng', chon: path.endsWith('/nguoidung.html') });
  }
  lay('menu-chinh').innerHTML = menu.map(m =>
    `<a class="tab${m.chon ? ' dang-chon' : ''}" href="${m.href}">${m.ten}</a>`
  ).join('');

  if (co('thong-tin-user') && nguoiDungHienTai) {
    lay('thong-tin-user').innerHTML =
      `<span>${nguoiDungHienTai.fullName} (${nhanVaiTro(nguoiDungHienTai.role)})</span>` +
      `<button type="button" class="phu" id="nut-dang-xuat">Đăng xuất</button>`;
    lay('nut-dang-xuat').onclick = async () => {
      await fetch('/api/auth/dang-xuat', { method: 'POST', credentials: 'same-origin' });
      location.href = '/dangnhap.html';
    };
  }
}

async function kiemTraDangNhap() {
  nguoiDungHienTai = await goi('/api/auth/toi');
  veMenu();
  if (laTrangUser && nguoiDungHienTai.role !== 'ADMIN') {
    location.href = '/';
    throw new Error('Bạn không có quyền');
  }
}

function taoNut(nhan, lop, xuLy) {
  const nut = document.createElement('button');
  nut.type = 'button';
  nut.textContent = nhan;
  if (lop) nut.className = lop;
  nut.onclick = (e) => {
    e.stopPropagation();
    xuLy();
  };
  return nut;
}

function capNhatLuaChon(chon) {
  const maCu = chon.value;
  chon.replaceChildren();
  if (!cacSanPham.length) {
    chon.add(new Option('-- Chưa có sản phẩm --', ''));
    return;
  }
  for (const sp of cacSanPham) {
    chon.add(new Option(sp.id + ' - ' + sp.name + ' (còn ' + sp.availableQuantity + ')', sp.id));
  }
  if (cacSanPham.some(sp => String(sp.id) === maCu)) chon.value = maCu;
}

function themDong() {
  if (!co('cac-dong')) return;
  const dong = document.createElement('div');
  dong.className = 'dong';
  const chon = document.createElement('select');
  chon.required = true;
  capNhatLuaChon(chon);
  const soLuong = document.createElement('input');
  soLuong.type = 'number';
  soLuong.min = 1;
  soLuong.step = 1;
  soLuong.value = 1;
  soLuong.required = true;
  const xoa = document.createElement('button');
  xoa.type = 'button';
  xoa.textContent = 'Xóa';
  xoa.className = 'phu';
  xoa.onclick = () => {
    if (lay('cac-dong').children.length > 1) dong.remove();
  };
  dong.append('Sản phẩm ', chon, ' Số lượng ', soLuong, ' ', xoa);
  lay('cac-dong').append(dong);
}

function locSanPhamTheoTim(danhSach) {
  const tuKhoa = (co('o-tim-sp') ? lay('o-tim-sp').value : '').trim().toLowerCase();
  if (!tuKhoa) return danhSach;
  return danhSach.filter(sp =>
    String(sp.sku).toLowerCase().includes(tuKhoa) ||
    String(sp.name).toLowerCase().includes(tuKhoa) ||
    String(sp.id).includes(tuKhoa)
  );
}

function veBangKho() {
  const bang = lay('danh-sach-kho');
  bang.replaceChildren();
  const loc = locSanPhamTheoTim(cacSanPham);
  const ketQua = veTrang(loc, trangSp, SO_DONG_TRANG, 'phan-trang-sp', (t) => { trangSp = t; veBangKho(); });
  trangSp = ketQua.trang;
  if (!loc.length) {
    const dong = bang.insertRow();
    const o = dong.insertCell();
    o.colSpan = 7;
    o.textContent = 'Chưa có dữ liệu';
    return;
  }
  for (const sp of ketQua.ds) {
    const dong = bang.insertRow();
    dong.insertCell().append(oAnh(sp.imageUrl));
    dong.insertCell().textContent = sp.id;
    dong.insertCell().textContent = sp.sku;
    dong.insertCell().textContent = sp.name;
    dong.insertCell().textContent = tien(sp.price);
    dong.insertCell().textContent = sp.availableQuantity;
    const thaoTac = dong.insertCell();
    thaoTac.className = 'cot-thao-tac';
    thaoTac.append(taoNut('Sửa', '', () => moSuaSanPham(sp)));
    thaoTac.append(taoNut('Xóa', 'nguy-hiem', () => xoaSanPham(sp)));
  }
}

function moSuaSanPham(sp) {
  spDangSua = sp;
  anhSuaUrl = sp.imageUrl || '';
  lay('sua-sp-ma').textContent = sp.id;
  lay('sua-sp-sku').textContent = sp.sku;
  lay('sua-sp-ten').value = sp.name;
  lay('sua-sp-gia').value = sp.price;
  lay('sua-sp-nhap').value = '';
  if (co('sua-sp-anh')) lay('sua-sp-anh').value = '';
  hienXemTruoc('xem-sua-anh', anhSuaUrl);
  moDlg('dlg-sua-sp');
}

async function xoaSanPham(sp) {
  if (!await hoiXacNhan('Xóa sản phẩm', 'Bạn có muốn xóa sản phẩm ' + sp.name + '?')) return;
  try {
    await goi('/products/' + sp.id, { method: 'DELETE' });
    thongBao('');
    if (spDangSua && spDangSua.id === sp.id) {
      spDangSua = null;
      dongDlg('dlg-sua-sp');
    }
    await taiDuLieu();
    hienThongBaoDlg('Xóa thành công', 'Đã xóa sản phẩm ' + sp.name);
  } catch (loi) {
    hienThongBaoDlg('Lỗi', loi.message, true);
  }
}

function veBangDon() {
  const bang = lay('danh-sach-don');
  bang.replaceChildren();
  if (!cacDon.length) {
    const dong = bang.insertRow();
    const o = dong.insertCell();
    o.colSpan = 8;
    o.textContent = 'Chưa có dữ liệu';
    return;
  }
  for (const don of cacDon) {
    const dong = bang.insertRow();
    if (maDangSua === don.id) dong.className = 'chon';
    dong.insertCell().textContent = don.id.slice(0, 8);
    dong.insertCell().textContent = don.customerName;
    dong.insertCell().textContent = don.createdByName || '—';
    dong.insertCell().textContent = don.items.map(h => h.productName + ' x' + h.quantity).join(', ');
    dong.insertCell().textContent = tien(don.totalAmount);
    dong.insertCell().textContent = nhanTrangThai[don.status] || don.status;
    dong.insertCell().textContent = new Date(don.createdAt).toLocaleString('vi-VN');

    const thaoTac = dong.insertCell();
    thaoTac.className = 'cot-thao-tac';
    thaoTac.append(taoNut('Cập nhật', '', () => moSuaDon(don)));

    if (don.status === 'CONFIRMED') {
      thaoTac.append(taoNut('Giao hàng', 'phu', () => doiTrangThaiNhanh(don.id, 'SHIPPING')));
    }
    if (don.status === 'SHIPPING') {
      thaoTac.append(taoNut('Đã giao', 'phu', () => doiTrangThaiNhanh(don.id, 'DELIVERED')));
    }
    if (don.status === 'CONFIRMED' || don.status === 'SHIPPING') {
      thaoTac.append(taoNut('Hủy', 'phu', async () => {
        if (!await hoiXacNhan('Hủy đơn', 'Bạn có muốn hủy đơn ' + don.id.slice(0, 8) + '?', 'Hủy đơn')) return;
        try {
          await goi('/orders/' + don.id + '/cancel', { method: 'POST' });
          thongBao('Đã hủy đơn');
          maDangSua = '';
          dongDlg('dlg-sua-don');
          await taiDuLieu();
        } catch (loi) { thongBao(loi.message, true); }
      }));
    }
    if (don.status === 'DELIVERED' || don.status === 'CANCELLED') {
      thaoTac.append(taoNut('Xóa', 'nguy-hiem', async () => {
        if (!await hoiXacNhan('Xóa đơn', 'Bạn có muốn xóa đơn ' + don.id.slice(0, 8) + '?')) return;
        try {
          await goi('/orders/' + don.id, { method: 'DELETE' });
          thongBao('');
          if (maDangSua === don.id) {
            maDangSua = '';
            dongDlg('dlg-sua-don');
          }
          await taiDuLieu();
          hienThongBaoDlg('Xóa thành công', 'Đã xóa đơn ' + don.id.slice(0, 8));
        } catch (loi) { hienThongBaoDlg('Lỗi', loi.message, true); }
      }));
    }
  }
  veNutTrang(lay('phan-trang-don'), trang, Math.max(1, Math.ceil(tongDon / SO_DONG_TRANG)), (t) => {
    trang = t;
    taiDuLieu();
  });
}

async function doiTrangThaiNhanh(ma, trangThai) {
  try {
    await goi('/orders/' + ma, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ status: trangThai })
    });
    thongBao('Đã cập nhật: ' + (nhanTrangThai[trangThai] || trangThai));
    await taiDuLieu();
  } catch (loi) {
    thongBao(loi.message, true);
  }
}

function moSuaDon(don) {
  donDangSua = don;
  maDangSua = don.id;
  lay('sua-ma').textContent = don.id;
  lay('sua-ten').value = don.customerName;
  lay('sua-chi-tiet').textContent = 'Sản phẩm: ' + don.items.map(h =>
    h.productName + ' ×' + h.quantity + ' · ' + tien(h.unitPrice)).join('; ')
    + ' | Tổng: ' + tien(don.totalAmount);
  lay('sua-nguoi-tao').textContent = 'Người tạo: ' + (don.createdByName || '—');

  const chon = lay('sua-trang-thai');
  chon.replaceChildren();
  chon.add(new Option(nhanTrangThai[don.status] + ' (hiện tại)', don.status));
  for (const tt of (chuyenTiep[don.status] || [])) {
    chon.add(new Option(nhanTrangThai[tt], tt));
  }
  const coTheHuy = ['CONFIRMED', 'SHIPPING'].includes(don.status);
  if (coTheHuy) {
    chon.add(new Option('Đã hủy', HUY_DON));
  }

  const coTheSuaTen = ['PENDING', 'CONFIRMED', 'SHIPPING'].includes(don.status);
  const coBuocTiep = (chuyenTiep[don.status] || []).length > 0 || coTheHuy;
  lay('sua-ten').disabled = !coTheSuaTen;
  lay('sua-trang-thai').disabled = !coBuocTiep;
  lay('luu-sua').disabled = !coTheSuaTen && !coBuocTiep;
  lay('huy-don').disabled = !coTheHuy;
  lay('xoa-don').disabled = !['DELIVERED', 'CANCELLED'].includes(don.status);

  moDlg('dlg-sua-don');
  veBangDon();
}

async function taiDuLieu() {
  if (dangTai) return;
  dangTai = true;
  try {
    if (laTrangKho) {
      cacSanPham = await goi('/products');
      veBangKho();
    }
    if (laTrangDon) {
      const loc = lay('bo-loc').value;
      const tuKhoa = (lay('o-tim').value || '').trim();
      let boLoc = '';
      if (loc) boLoc += '&status=' + encodeURIComponent(loc);
      if (tuKhoa) boLoc += '&q=' + encodeURIComponent(tuKhoa);
      const [sanPham, tong] = await Promise.all([goi('/products'), goi('/orders/count?' + boLoc.slice(1))]);
      tongDon = tong;
      const tongTrang = Math.max(1, Math.ceil(tongDon / SO_DONG_TRANG));
      if (trang > tongTrang - 1) trang = tongTrang - 1;
      cacSanPham = sanPham;
      cacDon = await goi('/orders?size=' + SO_DONG_TRANG + '&page=' + trang + boLoc);
      document.querySelectorAll('#cac-dong select').forEach(capNhatLuaChon);
      veBangDon();
    }
  } catch (loi) {
    thongBao(loi.message, true);
  } finally {
    dangTai = false;
  }
}

/* ===== Sản phẩm dialog ===== */
if (co('nut-them-sp')) {
  lay('nut-them-sp').onclick = () => {
    if (co('form-them-sp')) lay('form-them-sp').reset();
    anhThemUrl = '';
    hienXemTruoc('xem-them-anh', '');
    moDlg('dlg-them-sp');
  };
}
if (co('dong-them-sp')) lay('dong-them-sp').onclick = () => dongDlg('dlg-them-sp');
if (co('dong-sua-sp')) {
  lay('dong-sua-sp').onclick = () => {
    spDangSua = null;
    anhSuaUrl = '';
    dongDlg('dlg-sua-sp');
  };
}
if (co('them-sp-anh')) {
  lay('them-sp-anh').onchange = async () => {
    const tep = lay('them-sp-anh').files[0];
    if (!tep) {
      anhThemUrl = '';
      hienXemTruoc('xem-them-anh', '');
      return;
    }
    try {
      anhThemUrl = await taiAnhLen(tep);
      hienXemTruoc('xem-them-anh', anhThemUrl);
    } catch (loi) {
      thongBao(loi.message, true);
      lay('them-sp-anh').value = '';
    }
  };
}
if (co('sua-sp-anh')) {
  lay('sua-sp-anh').onchange = async () => {
    const tep = lay('sua-sp-anh').files[0];
    if (!tep) return;
    try {
      anhSuaUrl = await taiAnhLen(tep);
      hienXemTruoc('xem-sua-anh', anhSuaUrl);
    } catch (loi) {
      thongBao(loi.message, true);
      lay('sua-sp-anh').value = '';
    }
  };
}
if (co('form-them-sp')) {
  lay('form-them-sp').onsubmit = async (e) => {
    e.preventDefault();
    const f = new FormData(e.target);
    try {
      const body = {
        sku: f.get('sku'),
        name: f.get('ten'),
        price: Number(f.get('gia')),
        availableQuantity: Number(f.get('ton'))
      };
      if (anhThemUrl) body.imageUrl = anhThemUrl;
      await goi('/products', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body)
      });
      e.target.reset();
      anhThemUrl = '';
      hienXemTruoc('xem-them-anh', '');
      dongDlg('dlg-them-sp');
      thongBao('Đã thêm sản phẩm');
      await taiDuLieu();
    } catch (loi) {
      thongBao(loi.message, true);
    }
  };
}
if (co('form-sua-sp')) {
  lay('form-sua-sp').onsubmit = async (e) => {
    e.preventDefault();
    if (!spDangSua) return;
    const body = {
      name: lay('sua-sp-ten').value.trim(),
      price: Number(lay('sua-sp-gia').value)
    };
    const nhapThem = lay('sua-sp-nhap').value;
    if (nhapThem) body.addStock = Number(nhapThem);
    if (anhSuaUrl && anhSuaUrl !== (spDangSua.imageUrl || '')) body.imageUrl = anhSuaUrl;
    try {
      await goi('/products/' + spDangSua.id, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body)
      });
      dongDlg('dlg-sua-sp');
      spDangSua = null;
      anhSuaUrl = '';
      await taiDuLieu();
      hienThongBaoDlg('Cập nhật thành công', 'Đã cập nhật sản phẩm ' + body.name);
    } catch (loi) {
      hienThongBaoDlg('Lỗi', loi.message, true);
    }
  };
}
if (co('xoa-sp')) {
  lay('xoa-sp').onclick = async () => {
    if (!spDangSua) return;
    await xoaSanPham(spDangSua);
  };
}

/* ===== Đơn hàng dialog ===== */
if (co('nut-them-don')) {
  lay('nut-them-don').onclick = async () => {
    if (!cacSanPham.length) await taiDuLieu();
    lay('cac-dong').replaceChildren();
    themDong();
    if (co('tao-don')) lay('tao-don').reset();
    moDlg('dlg-them-don');
  };
}
if (co('dong-them-don')) lay('dong-them-don').onclick = () => dongDlg('dlg-them-don');

if (co('tao-don')) {
  lay('tao-don').onsubmit = async (e) => {
    e.preventDefault();
    if (!cacSanPham.length) {
      hienThongBaoDlg('Lỗi', 'Chưa có sản phẩm', true);
      return;
    }
    const cacDong = [...document.querySelectorAll('#cac-dong .dong')].map(dong => ({
      productId: Number(dong.querySelector('select').value),
      quantity: Number(dong.querySelector('input').value)
    }));
    if (cacDong.some(d => !d.productId)) {
      hienThongBaoDlg('Lỗi', 'Chưa chọn sản phẩm', true);
      return;
    }
    if (new Set(cacDong.map(d => d.productId)).size !== cacDong.length) {
      hienThongBaoDlg('Lỗi', 'Không được chọn trùng sản phẩm', true);
      return;
    }
    const noiDung = JSON.stringify({ customerName: e.target.elements.tenKhach.value, items: cacDong });
    if (noiDung !== noiDungCu) {
      noiDungCu = noiDung;
      khoa = crypto.randomUUID();
    }
    try {
      const don = await goi('/orders', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', 'Idempotency-Key': khoa },
        body: noiDung
      });
      noiDungCu = '';
      khoa = '';
      thongBao('Đã thêm đơn');
      e.target.reset();
      lay('cac-dong').replaceChildren();
      dongDlg('dlg-them-don');
      trang = 0;
      await taiDuLieu();
      moSuaDon(don);
    } catch (loi) {
      const thieuHang = loi.message.startsWith('Không đủ hàng');
      hienThongBaoDlg(thieuHang ? 'Không thêm được đơn' : 'Lỗi', loi.message, true);
    }
  };
}

if (co('luu-sua')) {
  lay('luu-sua').onclick = async () => {
    if (!maDangSua) return;
    const ten = lay('sua-ten').value.trim();
    const trangThai = lay('sua-trang-thai').value;
    const doiTen = !lay('sua-ten').disabled && ten !== donDangSua.customerName;
    const doiTrangThai = !lay('sua-trang-thai').disabled && trangThai !== donDangSua.status;
    if (!doiTen && !doiTrangThai) {
      hienThongBaoDlg('Lỗi', 'Không có thay đổi', true);
      return;
    }
    try {
      let don = donDangSua;
      if (doiTrangThai && trangThai === HUY_DON) {
        if (doiTen) {
          await goi('/orders/' + maDangSua, {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ customerName: ten })
          });
        }
        don = await goi('/orders/' + maDangSua + '/cancel', { method: 'POST' });
      } else {
        const body = {};
        if (doiTen) body.customerName = ten;
        if (doiTrangThai) body.status = trangThai;
        don = await goi('/orders/' + maDangSua, {
          method: 'PUT',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify(body)
        });
      }
      await taiDuLieu();
      moSuaDon(don);
      if (don.status === 'CANCELLED' || don.status === 'CANCEL_PENDING') {
        hienThongBaoDlg('Cập nhật thành công', 'Đã hủy đơn');
      } else {
        hienThongBaoDlg('Cập nhật thành công', 'Đơn ' + don.id.slice(0, 8) + ': '
          + (nhanTrangThai[don.status] || don.status));
      }
    } catch (loi) {
      hienThongBaoDlg('Lỗi', loi.message, true);
    }
  };
}

if (co('huy-don')) {
  lay('huy-don').onclick = async () => {
    if (!maDangSua || !await hoiXacNhan('Hủy đơn', 'Bạn có muốn hủy đơn ' + maDangSua.slice(0, 8) + '?', 'Hủy đơn')) return;
    try {
      const don = await goi('/orders/' + maDangSua + '/cancel', { method: 'POST' });
      thongBao('Đã hủy đơn');
      await taiDuLieu();
      moSuaDon(don);
    } catch (loi) {
      thongBao(loi.message, true);
    }
  };
}

if (co('xoa-don')) {
  lay('xoa-don').onclick = async () => {
    if (!maDangSua || !await hoiXacNhan('Xóa đơn', 'Bạn có muốn xóa đơn ' + maDangSua.slice(0, 8) + '?')) return;
    try {
      const maXoa = maDangSua;
      await goi('/orders/' + maXoa, { method: 'DELETE' });
      thongBao('');
      maDangSua = '';
      donDangSua = null;
      dongDlg('dlg-sua-don');
      await taiDuLieu();
      hienThongBaoDlg('Xóa thành công', 'Đã xóa đơn ' + maXoa.slice(0, 8));
    } catch (loi) {
      hienThongBaoDlg('Lỗi', loi.message, true);
    }
  };
}

if (co('huy-sua')) {
  lay('huy-sua').onclick = () => {
    maDangSua = '';
    donDangSua = null;
    dongDlg('dlg-sua-don');
    veBangDon();
  };
}

/* ===== Người dùng ===== */
function veBangUser() {
  const bang = lay('danh-sach-user');
  bang.replaceChildren();
  if (!cacUser.length) {
    const dong = bang.insertRow();
    const o = dong.insertCell();
    o.colSpan = 6;
    o.textContent = 'Chưa có dữ liệu';
    return;
  }
  for (const u of cacUser) {
    const dong = bang.insertRow();
    if (userDangSua && userDangSua.id === u.id) dong.className = 'chon';
    dong.insertCell().textContent = u.id;
    dong.insertCell().textContent = u.username;
    dong.insertCell().textContent = u.fullName;
    dong.insertCell().textContent = nhanVaiTro(u.role);
    dong.insertCell().textContent = u.active ? 'Đang dùng' : 'Khóa';
    const thaoTac = dong.insertCell();
    thaoTac.className = 'cot-thao-tac';
    thaoTac.append(taoNut('Cập nhật', '', () => moSuaUser(u)));
    if (nguoiDungHienTai.id !== u.id) {
      thaoTac.append(taoNut('Xóa', 'nguy-hiem', async () => {
        if (!await hoiXacNhan('Xóa tài khoản', 'Bạn có muốn xóa tài khoản ' + u.username + '?')) return;
        try {
          await goi('/api/nguoi-dung/' + u.id, { method: 'DELETE' });
          thongBao('');
          userDangSua = null;
          if (co('hop-sua-user')) lay('hop-sua-user').style.display = 'none';
          await taiUser();
          hienThongBaoDlg('Xóa thành công', 'Đã xóa tài khoản ' + u.username);
        } catch (loi) { hienThongBaoDlg('Lỗi', loi.message, true); }
      }));
    }
  }
}

function moSuaUser(u) {
  userDangSua = u;
  lay('sua-user-ma').textContent = u.id;
  lay('sua-user-ten-dn').textContent = u.username;
  lay('sua-user-hoten').value = u.fullName;
  lay('sua-user-role').value = u.role;
  lay('sua-user-mk').value = '';
  lay('sua-user-active').value = String(u.active);
  lay('hop-sua-user').style.display = 'block';
  veBangUser();
}

async function taiUser() {
  cacUser = await goi('/api/nguoi-dung');
  veBangUser();
}

if (co('tao-user')) {
  lay('tao-user').onsubmit = async (e) => {
    e.preventDefault();
    const f = new FormData(e.target);
    try {
      await goi('/api/nguoi-dung', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          username: f.get('username'),
          fullName: f.get('fullName'),
          password: f.get('password'),
          role: f.get('role')
        })
      });
      e.target.reset();
      thongBao('Đã thêm tài khoản');
      await taiUser();
    } catch (loi) {
      thongBao(loi.message, true);
    }
  };
}

if (co('luu-sua-user')) {
  lay('luu-sua-user').onclick = async () => {
    if (!userDangSua) return;
    const body = {
      fullName: lay('sua-user-hoten').value.trim(),
      role: lay('sua-user-role').value,
      active: lay('sua-user-active').value === 'true'
    };
    const mk = lay('sua-user-mk').value;
    if (mk) body.password = mk;
    try {
      const u = await goi('/api/nguoi-dung/' + userDangSua.id, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body)
      });
      await taiUser();
      moSuaUser(u);
      hienThongBaoDlg('Cập nhật thành công', 'Đã cập nhật tài khoản ' + u.username);
    } catch (loi) {
      hienThongBaoDlg('Lỗi', loi.message, true);
    }
  };
  lay('huy-sua-user').onclick = () => {
    userDangSua = null;
    lay('hop-sua-user').style.display = 'none';
    veBangUser();
  };
}

if (co('them-dong')) lay('them-dong').onclick = themDong;
if (co('lam-moi')) lay('lam-moi').onclick = () => { trang = 0; taiDuLieu(); };
if (co('bo-loc')) lay('bo-loc').onchange = () => { trang = 0; taiDuLieu(); };
if (co('o-tim')) {
  lay('o-tim').onkeydown = (e) => {
    if (e.key === 'Enter') { trang = 0; taiDuLieu(); }
  };
}
if (co('o-tim-sp')) {
  lay('o-tim-sp').onkeydown = (e) => {
    if (e.key === 'Enter') { trangSp = 0; veBangKho(); }
  };
  lay('o-tim-sp').oninput = () => { trangSp = 0; veBangKho(); };
}

function ngayVn(giaTri) {
  if (!giaTri) return '';
  const [nam, thang, ngay] = giaTri.split('-');
  return ngay + '/' + thang + '/' + nam;
}

function tenKhoangDangChon() {
  const ky = lay('ky-bao-cao').value;
  if (ky === 'today') return 'hôm nay';
  if (ky === 'month') return 'trong tháng này';
  if (ky === 'custom') {
    const tu = lay('tu-ngay').value;
    const den = lay('den-ngay').value;
    if (tu && den && tu === den) return 'ngày ' + ngayVn(tu);
    if (tu && den) return 'từ ' + ngayVn(tu) + ' đến ' + ngayVn(den);
    return 'theo khoảng ngày đã chọn';
  }
  return 'trong 7 ngày qua';
}

function capNhatNhanBaoCao() {
  if (!co('nhan-doanh-thu')) return;
  const khoang = tenKhoangDangChon();
  const ky = lay('ky-bao-cao').value;
  lay('nhan-doanh-thu').textContent = ky === 'today'
    ? 'Doanh thu hôm nay'
    : ky === '7d'
      ? 'Doanh thu 7 ngày qua'
      : ky === 'month'
        ? 'Doanh thu tháng này'
        : 'Doanh thu ' + khoang;
  lay('nhan-don-da-giao').textContent = 'Đơn đã giao ' + khoang;
  lay('tieu-de-don-da-giao').textContent = 'Đơn đã giao ' + khoang;
}

async function taiBaoCao() {
  if (!laTrangChu) return;
  capNhatNhanBaoCao();
  const ky = lay('ky-bao-cao').value;
  const nguong = Number(lay('nguong-ton').value || 5);
  let url = '/api/bao-cao?period=' + encodeURIComponent(ky) + '&lowStock=' + nguong;
  if (ky === 'custom') {
    const tu = lay('tu-ngay').value;
    const den = lay('den-ngay').value;
    if (!tu || !den) {
      thongBao('Chọn từ ngày và đến ngày', true);
      return;
    }
    url += '&from=' + encodeURIComponent(tu) + '&to=' + encodeURIComponent(den);
  }
  const baoCao = await goi(url);
  const tong = baoCao.summary;
  lay('so-don').textContent = tong.totalOrders;
  lay('so-sp').textContent = tong.totalProducts;
  lay('so-don-ky').textContent = tong.periodOrderCount;
  lay('doanh-thu-ky').textContent = tien(tong.periodRevenue);
  lay('so-ton-thap').textContent = tong.lowStockCount ? '(' + tong.lowStockCount + ')' : '';

  const bangDt = lay('bang-doanh-thu');
  bangDt.replaceChildren();
  for (const dong of baoCao.revenueByDay) {
    const tr = document.createElement('tr');
    tr.append(
      Object.assign(document.createElement('td'), { textContent: dong.date }),
      Object.assign(document.createElement('td'), { textContent: String(dong.orderCount) }),
      Object.assign(document.createElement('td'), { textContent: tien(dong.revenue) })
    );
    bangDt.append(tr);
  }

  const bangDon = lay('bang-don-doanh-thu');
  bangDon.replaceChildren();
  if (!baoCao.deliveredOrders.length) {
    const tr = document.createElement('tr');
    const td = document.createElement('td');
    td.colSpan = 6;
    td.textContent = 'Chưa có đơn đã giao ' + tenKhoangDangChon();
    tr.append(td);
    bangDon.append(tr);
  } else {
    for (const don of baoCao.deliveredOrders) {
      const tr = document.createElement('tr');
      tr.append(
        Object.assign(document.createElement('td'), { textContent: don.id.slice(0, 8) }),
        Object.assign(document.createElement('td'), { textContent: don.customerName }),
        Object.assign(document.createElement('td'), { textContent: don.createdByName || '—' }),
        Object.assign(document.createElement('td'), { textContent: don.itemsSummary }),
        Object.assign(document.createElement('td'), { textContent: tien(don.totalAmount) }),
        Object.assign(document.createElement('td'), { textContent: new Date(don.createdAt).toLocaleString('vi-VN') })
      );
      bangDon.append(tr);
    }
  }

  const bangTt = lay('bang-trang-thai');
  bangTt.replaceChildren();
  for (const dong of baoCao.ordersByStatus) {
    const tr = document.createElement('tr');
    tr.append(
      Object.assign(document.createElement('td'), { textContent: nhanTrangThai[dong.status] || dong.status }),
      Object.assign(document.createElement('td'), { textContent: String(dong.count) })
    );
    bangTt.append(tr);
  }

  dsTonThap = baoCao.lowStock;
  veBangTonThap();
}

function veBangTonThap() {
  const bangTon = lay('bang-ton-thap');
  bangTon.replaceChildren();
  const ketQua = veTrang(dsTonThap, trangTon, SO_DONG_TRANG, 'phan-trang-ton', (t) => { trangTon = t; veBangTonThap(); });
  trangTon = ketQua.trang;
  if (!dsTonThap.length) {
    const tr = document.createElement('tr');
    const td = document.createElement('td');
    td.colSpan = 5;
    td.textContent = 'Không có sản phẩm sắp hết hàng';
    tr.append(td);
    bangTon.append(tr);
  } else {
    for (const sp of ketQua.ds) {
      const tr = document.createElement('tr');
      const oAnhTd = document.createElement('td');
      oAnhTd.append(oAnh(sp.imageUrl));
      tr.append(
        oAnhTd,
        Object.assign(document.createElement('td'), { textContent: String(sp.id) }),
        Object.assign(document.createElement('td'), { textContent: sp.sku }),
        Object.assign(document.createElement('td'), { textContent: sp.name }),
        Object.assign(document.createElement('td'), { textContent: String(sp.availableQuantity) })
      );
      bangTon.append(tr);
    }
  }
}

function capNhatKhoangCustom() {
  if (!co('khoang-custom')) return;
  const custom = lay('ky-bao-cao').value === 'custom';
  lay('khoang-custom').hidden = !custom;
  if (custom && !lay('tu-ngay').value) {
    const den = new Date();
    const tu = new Date();
    tu.setDate(den.getDate() - 6);
    lay('tu-ngay').value = tu.toISOString().slice(0, 10);
    lay('den-ngay').value = den.toISOString().slice(0, 10);
  }
}

if (laTrangChu) {
  lay('lam-moi-bao-cao').onclick = () => taiBaoCao().catch(loi => thongBao(loi.message, true));
  lay('ky-bao-cao').onchange = () => {
    capNhatKhoangCustom();
    trangTon = 0;
    taiBaoCao().catch(loi => thongBao(loi.message, true));
  };
  lay('nguong-ton').onchange = () => {
    trangTon = 0;
    taiBaoCao().catch(loi => thongBao(loi.message, true));
  };
  if (co('tu-ngay')) lay('tu-ngay').onchange = () => taiBaoCao().catch(loi => thongBao(loi.message, true));
  if (co('den-ngay')) lay('den-ngay').onchange = () => taiBaoCao().catch(loi => thongBao(loi.message, true));
}

(async () => {
  try {
    await kiemTraDangNhap();
    if (laTrangDon || laTrangKho) {
      await taiDuLieu();
      setInterval(taiDuLieu, 15000);
    }
    if (laTrangUser) await taiUser();
    if (laTrangChu) {
      capNhatKhoangCustom();
      await taiBaoCao();
    }
  } catch (loi) {
    if (loi.message !== 'Chưa đăng nhập' && loi.message !== 'Bạn không có quyền') {
      thongBao(loi.message, true);
    }
  }
})();
