package com.ctu.datvephim.dto.request;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

/**
 * Request DTO cho thao tác cập nhật thông tin phim của quản lý (PUT /api/admin/movies/{maPhim}).
 *
 * Không cho phép thay đổi mã phim, điểm xếp hạng, số lượng đánh giá
 * hoặc trạng thái kinh doanh thông qua Request Body.
 * Trường {@code hinhAnh} là tùy chọn: nếu {@code null} thì giữ nguyên ảnh hiện có của phim.
 */
public record UpdateMovieRequest(
        String tenPhim,
        LocalDate ngayPhatHanh,
        Integer thoiLuong,
        String tenDaoDien,
        String quocGia,
        String moTa,
        List<MovieGenreRequest> theLoai,
        List<String> dienVien,
        byte[] hinhAnh) {

    public UpdateMovieRequest {
        hinhAnh = hinhAnh == null ? null : Arrays.copyOf(hinhAnh, hinhAnh.length);
    }

    public UpdateMovieRequest(
            String tenPhim,
            LocalDate ngayPhatHanh,
            Integer thoiLuong,
            String tenDaoDien,
            String quocGia,
            String moTa,
            List<MovieGenreRequest> theLoai,
            List<String> dienVien) {
        this(tenPhim, ngayPhatHanh, thoiLuong, tenDaoDien, quocGia, moTa, theLoai, dienVien, null);
    }

    @Override
    public byte[] hinhAnh() {
        return hinhAnh == null ? null : Arrays.copyOf(hinhAnh, hinhAnh.length);
    }
}
