package com.ctu.datvephim.dto.response;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.TheLoai;

/**
 * DTO trả thông tin chi tiết của một phim cho client (trang chi tiết phim).
 *
 * Chỉ chứa dữ liệu thuần (chuỗi, số, danh sách chuỗi, ảnh bìa), không giữ tham chiếu
 * đến Model Phim, Repository hay Service.
 */
public class MovieDetailResponse {
    // Thông tin chi tiết phim trả về cho client
    private final String maPhim;
    private final String tenPhim;
    private final LocalDate ngayPhatHanh;
    private final int thoiLuong;
    private final String tenDaoDien;
    private final String quocGia;
    private final String moTa;
    private final byte[] hinhAnh;
    private final List<String> theLoai;
    private final List<String> dienVien;
    private final double xepHang;
    private final int soLuongDanhGia;
    // Constructor chuyển đổi từ Phim sang MovieDetailResponse
    private MovieDetailResponse(Phim phim) {
        this.maPhim = phim.getMaPhim();
        this.tenPhim = phim.getTenPhim();
        this.ngayPhatHanh = phim.getNgayPhatHanh();
        this.thoiLuong = phim.getThoiLuong();
        this.tenDaoDien = phim.getTenDaoDien();
        this.quocGia = phim.getQuocGia();
        this.moTa = phim.getMoTa();
        this.hinhAnh = phim.getHinhAnh();
        // Chuyển danh sách TheLoai thành danh sách tên thể loại (danh sách chỉ đọc)
        this.theLoai = phim.getTheLoai().stream().map(TheLoai::getTenTheLoai).toList();
        // Sao chép danh sách diễn viên để DTO không dùng chung danh sách với Model
        this.dienVien = List.copyOf(phim.getDienVien());
        // Điểm đánh giá thực tế mà hệ thống đã lưu trong Phim
        this.xepHang = phim.getXepHang();
        this.soLuongDanhGia = phim.getSoLuongDanhGia();
    }

    /**
     * Chuyển đổi một Phim thành MovieDetailResponse.
     *
     * Tiền điều kiện:
     * - Phim không được null.
     *
     * Hậu điều kiện:
     * - Trả về DTO mới chứa bản sao dữ liệu của phim.
     * - Không thay đổi đối tượng Phim.
     *
     * @param phim phim cần chuyển đổi
     * @return DTO chi tiết phim
     * @throws NullPointerException nếu phim là null
     */
    public static MovieDetailResponse from(Phim phim) {
        Objects.requireNonNull(phim, "Phim không được null!");
        return new MovieDetailResponse(phim);
    }

    // Getter
    public String getMaPhim() {
        return maPhim;
    }

    public String getTenPhim() {
        return tenPhim;
    }

    public LocalDate getNgayPhatHanh() {
        return ngayPhatHanh;
    }

    public int getThoiLuong() {
        return thoiLuong;
    }

    public String getTenDaoDien() {
        return tenDaoDien;
    }

    public String getQuocGia() {
        return quocGia;
    }

    public String getMoTa() {
        return moTa;
    }

    public byte[] getHinhAnh() {
        return hinhAnh == null ? null : Arrays.copyOf(hinhAnh, hinhAnh.length);
    }

    public List<String> getTheLoai() {
        return theLoai;
    }

    public List<String> getDienVien() {
        return dienVien;
    }

    public double getXepHang() {
        return xepHang;
    }

    public int getSoLuongDanhGia() {
        return soLuongDanhGia;
    }
}