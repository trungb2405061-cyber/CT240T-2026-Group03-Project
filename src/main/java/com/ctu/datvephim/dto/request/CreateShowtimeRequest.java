package com.ctu.datvephim.dto.request;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Dữ liệu tạo suất chiếu.
 *
 * Client chỉ gửi mã phim và mã phòng.
 * Backend tự tìm đối tượng Phim, PhongChieu thực tế trong Repository.
 */
public record CreateShowtimeRequest(
        String maSuatChieu,
        String maPhim,
        String maPhongChieu,
        LocalDateTime thoiGianBatDau,
        LocalDateTime thoiGianKetThuc,
        BigDecimal giaVeCoBan
) {
}