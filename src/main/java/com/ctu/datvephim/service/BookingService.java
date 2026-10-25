package com.ctu.datvephim.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import com.ctu.datvephim.exception.BookingNotAllowedException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.SeatUnavailableException;
import com.ctu.datvephim.model.Ghe;
import com.ctu.datvephim.model.HoaDon;
import com.ctu.datvephim.model.KhachHang;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TrangThaiHoaDon;
import com.ctu.datvephim.model.VeXemPhim;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.util.ValidationUtils;

public class BookingService {
    private final IGenericRepository<HoaDon, String> hoaDonRepository;
    private final IGenericRepository<VeXemPhim, String> veRepository;
    private final IGenericRepository<SuatChieu, String> suatChieuRepository;
    private final BigDecimal giaVeCoBan;

    public BookingService(IGenericRepository<HoaDon, String> hoaDonRepository,
                          IGenericRepository<VeXemPhim, String> veRepository,
                          IGenericRepository<SuatChieu, String> suatChieuRepository,
                          BigDecimal giaVeCoBan) {
        this.hoaDonRepository = Objects.requireNonNull(hoaDonRepository, "Repository hóa đơn không được null!");
        this.veRepository = Objects.requireNonNull(veRepository, "Repository vé không được null!");
        this.suatChieuRepository = Objects.requireNonNull(suatChieuRepository, "Repository suất chiếu không được null!");
        this.giaVeCoBan = Objects.requireNonNull(giaVeCoBan, "Giá vé cơ bản không được null!");
        if (giaVeCoBan.compareTo(BigDecimal.ZERO) <= 0)
            throw new IllegalArgumentException("Giá vé cơ bản phải lớn hơn 0!");
    }

    // 1. Tạo đơn đặt vé cho các ghế của một suất chiếu
    public synchronized HoaDon taoDonDatVe(KhachHang khachHang, String maSuatChieu,
                                           List<String> danhSachMaGhe)
            throws EntityNotFoundException, BookingNotAllowedException, SeatUnavailableException {
        Objects.requireNonNull(khachHang, "Khách hàng không được null!");
        if (!khachHang.isTaiKhoanHoatDong())
            throw new BookingNotAllowedException("Tài khoản khách hàng không hoạt động!");
        if (danhSachMaGhe == null || danhSachMaGhe.isEmpty())
            throw new IllegalArgumentException("Danh sách ghế không được rỗng!");

        String maSuatHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maSuatChieu, "Mã suất chiếu");
        SuatChieu suatChieu = suatChieuRepository.findById(maSuatHopLe)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy suất chiếu: " + maSuatHopLe));
        if (suatChieu.getThoiGianBatDau() == null ||
                !suatChieu.getThoiGianBatDau().isAfter(LocalDateTime.now()))
            throw new BookingNotAllowedException("Không thể đặt vé cho suất chiếu đã bắt đầu hoặc không có thời gian hợp lệ!");
        if (suatChieu.getPhongChieu() == null)
            throw new BookingNotAllowedException("Suất chiếu chưa có phòng chiếu!");

        Set<String> maGheDaChon = new HashSet<>();
        List<Ghe> gheDaChon = new ArrayList<>();
        for (String maGhe : danhSachMaGhe) {
            String maGheHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maGhe, "Mã ghế");
            if (!maGheDaChon.add(maGheHopLe))
                throw new IllegalArgumentException("Ghế bị chọn trùng: " + maGheHopLe);
            Ghe ghe = suatChieu.getPhongChieu().timGheTheoMa(maGheHopLe);
            if (ghe == null)
                throw new EntityNotFoundException("Không tìm thấy ghế trong phòng chiếu: " + maGheHopLe);
            if (ghe.getPhongChieu() == null ||
                    !ghe.getPhongChieu().equals(suatChieu.getPhongChieu()))
                throw new BookingNotAllowedException("Ghế không thuộc phòng của suất chiếu!");
            if (!kiemTraGheTrong(maSuatHopLe, maGheHopLe))
                throw new SeatUnavailableException("Ghế đã được đặt: " + maGheHopLe);
            gheDaChon.add(ghe);
        }

        LocalDateTime thoiDiemDat = LocalDateTime.now();
        HoaDon hoaDon = new HoaDon(UUID.randomUUID().toString(), thoiDiemDat,
                khachHang, TrangThaiHoaDon.CHUA_THANH_TOAN);
        List<VeXemPhim> veMoi = new ArrayList<>();
        for (Ghe ghe : gheDaChon) {
            BigDecimal phuPhi = ghe.getPhuPhi() == null
                    ? BigDecimal.ZERO : BigDecimal.valueOf(ghe.getPhuPhi());
            BigDecimal giaVe = giaVeCoBan.add(phuPhi);
            VeXemPhim ve = new VeXemPhim(UUID.randomUUID().toString(), suatChieu,
                    ghe, thoiDiemDat, khachHang, giaVe);
            hoaDon.themVe(ve);
            veMoi.add(ve);
        }

        // Lưu vé trước; nếu lưu hóa đơn thất bại thì xóa các vé vừa lưu.
        List<String> maVeDaLuu = new ArrayList<>();
        try {
            for (VeXemPhim ve : veMoi) {
                veRepository.save(ve.getMaVe(), ve);
                maVeDaLuu.add(ve.getMaVe());
            }
            hoaDonRepository.save(hoaDon.getMaHoaDon(), hoaDon);
        } catch (RuntimeException e) {
            for (String maVe : maVeDaLuu)
                veRepository.deleteById(maVe);
            throw e;
        }
        return hoaDon;
    }

    // 2. Kiểm tra ghế còn trống trong một suất chiếu hay không
    public boolean kiemTraGheTrong(String maSuatChieu, String maGhe)
            throws EntityNotFoundException {
        String maSuatHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maSuatChieu, "Mã suất chiếu");
        String maGheHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maGhe, "Mã ghế");
        SuatChieu suatChieu = suatChieuRepository.findById(maSuatHopLe)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy suất chiếu: " + maSuatHopLe));
        if (suatChieu.getPhongChieu() == null ||
                suatChieu.getPhongChieu().timGheTheoMa(maGheHopLe) == null)
            throw new EntityNotFoundException("Không tìm thấy ghế trong phòng chiếu: " + maGheHopLe);

        for (VeXemPhim ve : veRepository.findAll()) {
            if (ve.kiemTraVeDaDat() &&
                    maSuatHopLe.equals(ve.getSuatChieu().getMaSuatChieu()) &&
                    maGheHopLe.equals(ve.getGhe().getMaGhe()))
                return false;
        }
        return true;
    }

    // 3. Lấy lịch sử đặt vé của khách hàng
    public List<HoaDon> layLichSuDatVe(String maKhachHang) {
        String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maKhachHang, "Mã khách hàng");
        List<HoaDon> ketQua = new ArrayList<>();
        for (HoaDon hoaDon : hoaDonRepository.findAll()) {
            if (maHopLe.equals(hoaDon.getKhachHang().getId()))
                ketQua.add(hoaDon);
        }
        ketQua.sort((a, b) -> b.getNgayTao().compareTo(a.getNgayTao()));
        return Collections.unmodifiableList(ketQua);
    }

    // 4. Lấy chi tiết đơn đặt vé theo mã đơn
    public HoaDon layChiTietDon(String maDon) throws EntityNotFoundException {
        String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maDon, "Mã đơn đặt vé");
        return hoaDonRepository.findById(maHopLe)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy đơn đặt vé: " + maHopLe));
    }

    // 5. Hủy đơn chưa thanh toán của chính khách hàng đặt đơn
    public synchronized void huyDonDatVe(String maDon, KhachHang khachHang)
            throws EntityNotFoundException, BookingNotAllowedException {
        Objects.requireNonNull(khachHang, "Khách hàng không được null!");
        HoaDon hoaDon = layChiTietDon(maDon);
        if (!hoaDon.getKhachHang().equals(khachHang))
            throw new BookingNotAllowedException("Khách hàng không có quyền hủy đơn này!");
        if (hoaDon.getTrangThai() != TrangThaiHoaDon.CHUA_THANH_TOAN)
            throw new BookingNotAllowedException("Chỉ được hủy đơn chưa thanh toán!");

        for (VeXemPhim ve : hoaDon.getDanhSachVe()) {
            if (ve.kiemTraVeDaDat()) {
                ve.huyVe();
                veRepository.update(ve.getMaVe(), ve);
            }
        }
        hoaDon.capNhatTrangThai(TrangThaiHoaDon.DA_HUY);
        hoaDonRepository.update(hoaDon.getMaHoaDon(), hoaDon);
    }
}
