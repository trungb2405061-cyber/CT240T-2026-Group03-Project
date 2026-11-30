package com.ctu.datvephim.dto.request;

import java.math.BigDecimal;
/**
 * Dữ liệu client gửi lên khi thêm ghế vào phòng.
 *
 * Không nhận đối tượng PhongChieu từ client.
 * Mã phòng được xác định từ URL.
 */
public record CreateSeatRequest(
        String maGhe,
        String soGhe,
        String loaiGhe,
        BigDecimal phuPhi
) {
}