package com.ctu.datvephim.dto.request;

import java.time.LocalDateTime;

/**
 * Dữ liệu cập nhật thời gian suất chiếu.
 */
public record UpdateShowtimeTimeRequest(
        LocalDateTime thoiGianBatDau,
        LocalDateTime thoiGianKetThuc
) {
}