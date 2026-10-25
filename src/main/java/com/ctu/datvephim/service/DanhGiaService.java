package com.ctu.datvephim.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.ctu.datvephim.exception.BookingNotAllowedException;
import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.model.DanhGiaPhim;
import com.ctu.datvephim.model.KhachHang;
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.util.ValidationUtils;

public class DanhGiaService {
    private final IGenericRepository<DanhGiaPhim, String> danhGiaRepository;
    private final IGenericRepository<Phim, String> phimRepository;

    public DanhGiaService(IGenericRepository<DanhGiaPhim, String> danhGiaRepository,
                          IGenericRepository<Phim, String> phimRepository) {
        this.danhGiaRepository = Objects.requireNonNull(danhGiaRepository, "Repository đánh giá không được null!");
        this.phimRepository = Objects.requireNonNull(phimRepository, "Repository phim không được null!");
    }

    // 1. Gửi đánh giá mới cho một phim
    // Quy tắc tạm dùng: một khách hàng chỉ đánh giá một lần cho mỗi phim.
    public synchronized DanhGiaPhim guiDanhGia(KhachHang khachHang, String maPhim,
                                                 int diem, String noiDung)
            throws EntityNotFoundException, DuplicateKeyException, BookingNotAllowedException {
        Objects.requireNonNull(khachHang, "Khách hàng không được null!");
        if (!khachHang.isTaiKhoanHoatDong())
            throw new BookingNotAllowedException("Tài khoản khách hàng không hoạt động!");

        String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maPhim, "Mã phim");
        Phim phim = phimRepository.findById(maHopLe)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy phim: " + maHopLe));

        for (DanhGiaPhim danhGia : danhGiaRepository.findAll()) {
            if (danhGia.getPhim().getMaPhim().equals(maHopLe)
                    && danhGia.getKhachHang().getId().equals(khachHang.getId()))
                throw new DuplicateKeyException("Khách hàng đã đánh giá phim này!");
        }

        // Constructor của Model tự kiểm tra điểm từ 1 đến 5 và chuẩn hóa nội dung.
        DanhGiaPhim danhGiaMoi = new DanhGiaPhim(UUID.randomUUID().toString(),
                khachHang, phim, diem, noiDung, LocalDateTime.now());
        danhGiaRepository.save(danhGiaMoi.getMaDanhGia(), danhGiaMoi);
        capNhatThongKePhim(phim);
        return danhGiaMoi;
    }

    // 2. Cập nhật đánh giá do chính khách hàng đã gửi
    public synchronized void capNhatDanhGia(String maDanhGia, KhachHang khachHang,
                                              int diem, String noiDung)
            throws EntityNotFoundException, BookingNotAllowedException {
        Objects.requireNonNull(khachHang, "Khách hàng không được null!");
        if (!khachHang.isTaiKhoanHoatDong())
            throw new BookingNotAllowedException("Tài khoản khách hàng không hoạt động!");

        String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maDanhGia, "Mã đánh giá");
        DanhGiaPhim danhGia = danhGiaRepository.findById(maHopLe)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy đánh giá: " + maHopLe));

        if (!danhGia.getKhachHang().getId().equals(khachHang.getId()))
            throw new BookingNotAllowedException("Khách hàng không có quyền sửa đánh giá này!");

        // Tái sử dụng phương thức nghiệp vụ của Model, không sửa Model.
        danhGia.capNhatDanhGia(diem, noiDung);
        danhGiaRepository.update(maHopLe, danhGia);
        capNhatThongKePhim(danhGia.getPhim());
    }

    // 3. Lấy danh sách đánh giá của một phim, mới nhất trước
    public List<DanhGiaPhim> layDanhGiaTheoPhim(String maPhim)
            throws EntityNotFoundException {
        String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maPhim, "Mã phim");
        if (!phimRepository.existsById(maHopLe))
            throw new EntityNotFoundException("Không tìm thấy phim: " + maHopLe);

        List<DanhGiaPhim> ketQua = new ArrayList<>();
        for (DanhGiaPhim danhGia : danhGiaRepository.findAll()) {
            if (maHopLe.equals(danhGia.getPhim().getMaPhim()))
                ketQua.add(danhGia);
        }
        ketQua.sort((a, b) -> b.getNgayDanhGia().compareTo(a.getNgayDanhGia()));
        return Collections.unmodifiableList(ketQua);
    }

    // 4. Tính điểm trung bình; phim chưa có đánh giá trả về 0.0
    public double tinhDiemTrungBinh(String maPhim) throws EntityNotFoundException {
        List<DanhGiaPhim> danhSach = layDanhGiaTheoPhim(maPhim);
        if (danhSach.isEmpty())
            return 0.0;

        long tongDiem = 0;
        for (DanhGiaPhim danhGia : danhSach)
            tongDiem += danhGia.getDiem();
        return (double) tongDiem / danhSach.size();
    }

    // Đồng bộ số lượng đánh giá và điểm xếp hạng lưu trong Model Phim
    private void capNhatThongKePhim(Phim phim) throws EntityNotFoundException {
        List<DanhGiaPhim> danhSach = layDanhGiaTheoPhim(phim.getMaPhim());
        double diemTrungBinh = tinhDiemTrungBinh(phim.getMaPhim());
        phim.capNhatThongKeDanhGia(diemTrungBinh, danhSach.size());
        phimRepository.update(phim.getMaPhim(), phim);
    }
}
