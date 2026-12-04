package com.ctu.datvephim.dto.request;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

/**
 * Request DTO cho thao tác thêm phim mới của quản lý (POST /api/admin/movies).
 *
 * Không nhận các trường hệ thống hoặc thống kê như {@code xepHang},
 * {@code soLuongDanhGia} và {@code dangKinhDoanh}.
 * Trường {@code hinhAnh} là tùy chọn (Base64 trong JSON, Jackson chuyển đổi sang {@code byte[]}).
 */
public record CreateMovieRequest(
        String maPhim,
        String tenPhim,
        LocalDate ngayPhatHanh,
        Integer thoiLuong,
        String tenDaoDien,
        String quocGia,
        String moTa,
        List<MovieGenreRequest> theLoai,
        List<String> dienVien,
        byte[] hinhAnh) {

    public CreateMovieRequest {
        hinhAnh = hinhAnh == null ? null : Arrays.copyOf(hinhAnh, hinhAnh.length);
    }

    public CreateMovieRequest(
            String maPhim,
            String tenPhim,
            LocalDate ngayPhatHanh,
            Integer thoiLuong,
            String tenDaoDien,
            String quocGia,
            String moTa,
            List<MovieGenreRequest> theLoai,
            List<String> dienVien) {
        this(maPhim, tenPhim, ngayPhatHanh, thoiLuong, tenDaoDien, quocGia, moTa, theLoai, dienVien, null);
    }

    @Override
    public byte[] hinhAnh() {
        return hinhAnh == null ? null : Arrays.copyOf(hinhAnh, hinhAnh.length);
    }
}
