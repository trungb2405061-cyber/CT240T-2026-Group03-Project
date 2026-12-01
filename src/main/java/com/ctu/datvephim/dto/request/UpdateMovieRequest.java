package com.ctu.datvephim.dto.request;

import java.time.LocalDate;
import java.util.List;

/**
 * Request DTO cho thao tác cập nhật thông tin phim của quản lý (PUT /api/admin/movies/{maPhim}).
 *
 * Không cho phép thay đổi mã phim, điểm xếp hạng, số lượng đánh giá
 * hoặc trạng thái kinh doanh thông qua Request Body.
 */
public record UpdateMovieRequest(
        String tenPhim,
        LocalDate ngayPhatHanh,
        Integer thoiLuong,
        String tenDaoDien,
        String quocGia,
        String moTa,
        List<MovieGenreRequest> theLoai,
        List<String> dienVien) {
}
