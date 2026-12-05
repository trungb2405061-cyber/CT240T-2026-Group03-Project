package com.ctu.datvephim.dto.response;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.TheLoai;

/**
 * DTO chứa thông tin phim phục vụ API danh sách và tìm kiếm phim.
 *
 * Bao gồm thông tin mô tả, ảnh bìa, thể loại, diễn viên và thống kê đánh giá cần thiết cho giao diện.
 *
 * Không giữ trực tiếp đối tượng Model phim.
 * Các danh sách và dữ liệu ảnh được sao chép để bảo vệ dữ liệu của đối tượng phản hồi.
 */
public class MovieResponse {

    // Thông tin phim trả về cho client
    private final String maPhim;
    private final String tenPhim;
    private final LocalDate ngayPhatHanh;
    private final int thoiLuong;
    private final String tenDaoDien;
    private final String quocGia;
    private final String moTa;
    private final byte[] hinhAnh;
    private final double xepHang;
    private final int soLuongDanhGia;
    private final List<String> theLoai;
    private final List<String> dienVien;

    // Constructor chuyển đổi từ Phim sang MovieResponse
    private MovieResponse(Phim phim) {
        this.maPhim = phim.getMaPhim();
        this.tenPhim = phim.getTenPhim();
        this.ngayPhatHanh = phim.getNgayPhatHanh();
        this.thoiLuong = phim.getThoiLuong();
        this.tenDaoDien = phim.getTenDaoDien();
        this.quocGia = phim.getQuocGia();
        this.moTa = phim.getMoTa();
        this.hinhAnh = phim.getHinhAnh();
        this.xepHang = phim.getXepHang();
        this.soLuongDanhGia = phim.getSoLuongDanhGia();
        // Chuyển danh sách TheLoai thành danh sách tên thể loại
        List<String> danhSachTenTheLoai = new ArrayList<>();
        for (TheLoai theLoai : phim.getTheLoai()) {
            danhSachTenTheLoai.add(theLoai.getTenTheLoai());
        }
        this.theLoai = List.copyOf(danhSachTenTheLoai);
        // Sao chép danh sách diễn viên
        this.dienVien = List.copyOf(phim.getDienVien());
    }
    
    /**
     * Chuyển đổi thông tin phim thành Response DTO.
     *
     * @param phim đối tượng phim cần chuyển đổi
     * @return DTO chứa thông tin phim
     * @throws NullPointerException nếu phim là null
     */
    public static MovieResponse from(Phim phim) {
        return new MovieResponse(phim);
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

    /**
     * Lấy bản sao dữ liệu ảnh bìa.
     *
     * @return bản sao mảng byte ảnh hoặc null nếu chưa có ảnh
     */
    public byte[] getHinhAnh() {
        return hinhAnh == null ? null
                : Arrays.copyOf(hinhAnh, hinhAnh.length);
    }

    public double getXepHang() {
        return xepHang;
    }

    public int getSoLuongDanhGia() {
        return soLuongDanhGia;
    }

    public List<String> getTheLoai() {
        return theLoai;
    }

    public List<String> getDienVien() {
        return dienVien;
    }
}
