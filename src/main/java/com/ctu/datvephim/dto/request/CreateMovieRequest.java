package com.ctu.datvephim.dto.request;

import java.time.LocalDate;
import java.util.List;

/**
 * Request DTO cho thao tác thêm phim mới của quản lý (POST /api/admin/movies).
 *
 * Không nhận các trường hệ thống hoặc thống kê như {@code xepHang},
 * {@code soLuongDanhGia} và {@code dangKinhDoanh}.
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
        List<String> dienVien) {
}
