const lay = (ma) => document.getElementById(ma);
const co = (ma) => !!lay(ma);
const tien = (gia) => Number(gia).toLocaleString('vi-VN') + ' đ';
const nhanTrangThai = {
  PENDING: 'Chờ giữ hàng',
  CONFIRMED: 'Đã xác nhận',
  SHIPPING: 'Đang giao hàng',
  DELIVERED: 'Đã giao hàng',
  REJECTED: 'Bị từ chối',
  CANCEL_PENDING: 'Đang hủy',
  CANCELLED: 'Đã hủy'
};
const chuyenTiep = {
  CONFIRMED: ['SHIPPING'],
  SHIPPING: ['DELIVERED']
};
const laTrangDon = co('danh-sach-don');
const laTrangKho = co('danh-sach-kho');
const laTrangUser = co('danh-sach-user');
const laTrangChu = co('bang-doanh-thu');
let nguoiDungHienTai = null;
let cacSanPham = [], cacDon = [], cacUser = [], trang = 0, dangTai = false, noiDungCu = '', khoa = '';
let maDangSua = '', donDangSua = null, spDangSua = null, userDangSua = null;

function thongBao(noiDung, loi = false) {
  if (!co('thongbao')) return;
  lay('thongbao').textContent = noiDung || '';
  lay('thongbao').className = loi ? 'loi' : '';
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
  return vaiTro === 'ADMIN' ? 'Admin' : 'Nhân viên';
}

function veMenu() {
  if (!co('menu-chinh')) return;
  const path = location.pathname;
  const menu = [
    { href: '/', ten: 'Trang chủ', chon: path === '/' || path.endsWith('/index.html') },
    { href: '/donhang.html', ten: 'Đơn hàng', chon: path.endsWith('/donhang.html') },
    { href: '/sanpham.html', ten: 'Sản phẩm / Tồn kho', chon: path.endsWith('/sanpham.html') }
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
    throw new Error('Không có quyền');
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
    chon.add(new Option('-- chưa có sản phẩm --', ''));
    return;
  }
  for (const sp of cacSanPham) {
    chon.add(new Option(sp.id + ' - ' + sp.name + ' (tồn ' + sp.availableQuantity + ')', sp.id));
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
  const ds = locSanPhamTheoTim(cacSanPham);
  if (!ds.length) {
    const dong = bang.insertRow();
    const o = dong.insertCell();
    o.colSpan = 6;
    o.textContent = 'Không có dữ liệu';
    return;
  }
  for (const sp of ds) {
    const dong = bang.insertRow();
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
  lay('sua-sp-ma').textContent = sp.id;
  lay('sua-sp-sku').textContent = sp.sku;
  lay('sua-sp-ten').value = sp.name;
  lay('sua-sp-gia').value = sp.price;
  lay('sua-sp-nhap').value = '';
  moDlg('dlg-sua-sp');
}

async function xoaSanPham(sp) {
  if (!confirm('Xóa sản phẩm ' + sp.name + '?')) return;
  try {
    await goi('/products/' + sp.id, { method: 'DELETE' });
    thongBao('Đã xóa sản phẩm');
    if (spDangSua && spDangSua.id === sp.id) {
      spDangSua = null;
      dongDlg('dlg-sua-sp');
    }
    await taiDuLieu();
  } catch (loi) {
    thongBao(loi.message, true);
  }
}

function veBangDon() {
  const bang = lay('danh-sach-don');
  bang.replaceChildren();
  if (!cacDon.length) {
    const dong = bang.insertRow();
    const o = dong.insertCell();
    o.colSpan = 8;
    o.textContent = 'Không có dữ liệu';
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
        if (!confirm('Hủy đơn này?')) return;
        try {
          await goi('/orders/' + don.id + '/cancel', { method: 'POST' });
          thongBao('Đã hủy đơn');
          maDangSua = '';
          dongDlg('dlg-sua-don');
          await taiDuLieu();
        } catch (loi) { thongBao(loi.message, true); }
      }));
    }
    if (don.status === 'DELIVERED' || don.status === 'CANCELLED' || don.status === 'REJECTED') {
      thaoTac.append(taoNut('Xóa', 'nguy-hiem', async () => {
        if (!confirm('Xóa đơn này?')) return;
        try {
          await goi('/orders/' + don.id, { method: 'DELETE' });
          thongBao('Đã xóa đơn');
          if (maDangSua === don.id) {
            maDangSua = '';
            dongDlg('dlg-sua-don');
          }
          await taiDuLieu();
        } catch (loi) { thongBao(loi.message, true); }
      }));
    }
  }
  if (co('so-trang')) lay('so-trang').textContent = 'Trang ' + (trang + 1);
  if (co('trang-truoc')) lay('trang-truoc').disabled = trang === 0;
  if (co('trang-sau')) lay('trang-sau').disabled = cacDon.length < 20;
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
  lay('sua-chi-tiet').textContent = 'Hàng: ' + don.items.map(h =>
    h.productName + ' x' + h.quantity + ' @ ' + tien(h.unitPrice)).join('; ')
    + ' | Tổng: ' + tien(don.totalAmount);
  lay('sua-nguoi-tao').textContent = 'Người tạo: ' + (don.createdByName || '—');

  const chon = lay('sua-trang-thai');
  chon.replaceChildren();
  chon.add(new Option(nhanTrangThai[don.status] + ' (hiện tại)', don.status));
  for (const tt of (chuyenTiep[don.status] || [])) {
    chon.add(new Option(nhanTrangThai[tt], tt));
  }

  const coTheSuaTen = ['PENDING', 'CONFIRMED', 'SHIPPING'].includes(don.status);
  lay('sua-ten').disabled = !coTheSuaTen;
  lay('sua-trang-thai').disabled = !(chuyenTiep[don.status] || []).length;
  lay('luu-sua').disabled = !coTheSuaTen && !(chuyenTiep[don.status] || []).length;
  lay('huy-don').disabled = !['CONFIRMED', 'SHIPPING'].includes(don.status);
  lay('xoa-don').disabled = !['DELIVERED', 'CANCELLED', 'REJECTED'].includes(don.status);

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
      let url = '/orders?size=20&page=' + trang;
      if (loc) url += '&status=' + encodeURIComponent(loc);
      if (tuKhoa) url += '&q=' + encodeURIComponent(tuKhoa);
      const [sanPham, donHang] = await Promise.all([goi('/products'), goi(url)]);
      cacSanPham = sanPham;
      cacDon = donHang;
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
    moDlg('dlg-them-sp');
  };
}
if (co('dong-them-sp')) lay('dong-them-sp').onclick = () => dongDlg('dlg-them-sp');
if (co('dong-sua-sp')) {
  lay('dong-sua-sp').onclick = () => {
    spDangSua = null;
    dongDlg('dlg-sua-sp');
  };
}
if (co('form-them-sp')) {
  lay('form-them-sp').onsubmit = async (e) => {
    e.preventDefault();
    const f = new FormData(e.target);
    try {
      await goi('/products', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          sku: f.get('sku'),
          name: f.get('ten'),
          price: Number(f.get('gia')),
          availableQuantity: Number(f.get('ton'))
        })
      });
      e.target.reset();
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
    try {
      await goi('/products/' + spDangSua.id, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body)
      });
      thongBao('Đã cập nhật sản phẩm');
      dongDlg('dlg-sua-sp');
      spDangSua = null;
      await taiDuLieu();
    } catch (loi) {
      thongBao(loi.message, true);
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
      thongBao('Chưa có sản phẩm', true);
      return;
    }
    const cacDong = [...document.querySelectorAll('#cac-dong .dong')].map(dong => ({
      productId: Number(dong.querySelector('select').value),
      quantity: Number(dong.querySelector('input').value)
    }));
    if (cacDong.some(d => !d.productId)) {
      thongBao('Chưa chọn sản phẩm', true);
      return;
    }
    if (new Set(cacDong.map(d => d.productId)).size !== cacDong.length) {
      thongBao('Trùng sản phẩm', true);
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
      thongBao(don.status === 'REJECTED' ? 'Đơn bị từ chối' : 'Đã thêm đơn', don.status === 'REJECTED');
      noiDungCu = '';
      khoa = '';
      e.target.reset();
      lay('cac-dong').replaceChildren();
      dongDlg('dlg-them-don');
      trang = 0;
      await taiDuLieu();
      moSuaDon(don);
    } catch (loi) {
      thongBao(loi.message, true);
    }
  };
}

if (co('luu-sua')) {
  lay('luu-sua').onclick = async () => {
    if (!maDangSua) return;
    const body = {};
    const ten = lay('sua-ten').value.trim();
    const trangThai = lay('sua-trang-thai').value;
    if (!lay('sua-ten').disabled) body.customerName = ten;
    if (!lay('sua-trang-thai').disabled && trangThai !== donDangSua.status) body.status = trangThai;
    if (!body.customerName && !body.status) {
      thongBao('Không có thay đổi', true);
      return;
    }
    try {
      const don = await goi('/orders/' + maDangSua, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body)
      });
      thongBao('Đã cập nhật đơn hàng');
      await taiDuLieu();
      moSuaDon(don);
    } catch (loi) {
      thongBao(loi.message, true);
    }
  };
}

if (co('huy-don')) {
  lay('huy-don').onclick = async () => {
    if (!maDangSua || !confirm('Hủy đơn này?')) return;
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
    if (!maDangSua || !confirm('Xóa đơn này?')) return;
    try {
      await goi('/orders/' + maDangSua, { method: 'DELETE' });
      thongBao('Đã xóa đơn');
      maDangSua = '';
      donDangSua = null;
      dongDlg('dlg-sua-don');
      await taiDuLieu();
    } catch (loi) {
      thongBao(loi.message, true);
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
    o.textContent = 'Không có dữ liệu';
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
        if (!confirm('Xóa tài khoản này?')) return;
        try {
          await goi('/api/nguoi-dung/' + u.id, { method: 'DELETE' });
          thongBao('Đã xóa tài khoản');
          userDangSua = null;
          if (co('hop-sua-user')) lay('hop-sua-user').style.display = 'none';
          await taiUser();
        } catch (loi) { thongBao(loi.message, true); }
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
      thongBao('Đã cập nhật tài khoản');
      await taiUser();
      moSuaUser(u);
    } catch (loi) {
      thongBao(loi.message, true);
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
    if (e.key === 'Enter') veBangKho();
  };
  lay('o-tim-sp').oninput = () => veBangKho();
}
if (co('trang-truoc')) lay('trang-truoc').onclick = () => { if (trang > 0) { trang--; taiDuLieu(); } };
if (co('trang-sau')) lay('trang-sau').onclick = () => { trang++; taiDuLieu(); };

async function taiBaoCao() {
  if (!laTrangChu) return;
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
    td.textContent = 'Không có đơn đã giao trong kỳ';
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

  const bangTon = lay('bang-ton-thap');
  bangTon.replaceChildren();
  if (!baoCao.lowStock.length) {
    const tr = document.createElement('tr');
    const td = document.createElement('td');
    td.colSpan = 4;
    td.textContent = 'Không có sản phẩm tồn thấp';
    tr.append(td);
    bangTon.append(tr);
  } else {
    for (const sp of baoCao.lowStock) {
      const tr = document.createElement('tr');
      tr.append(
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
    taiBaoCao().catch(loi => thongBao(loi.message, true));
  };
  lay('nguong-ton').onchange = () => taiBaoCao().catch(loi => thongBao(loi.message, true));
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
    if (loi.message !== 'Chưa đăng nhập' && loi.message !== 'Không có quyền') {
      thongBao(loi.message, true);
    }
  }
})();
