package com.ctu.datvephim.dto.response;

import java.math.BigDecimal;

/**
 * Dữ liệu ghế trả về cho giao diện quản lý.
 *
 * Không trả trực tiếp đối tượng Model Ghe hoặc PhongChieu.
 */
public record AdminSeatResponse(
        String maGhe,
        String soGhe,
        String maPhongChieu,
        String loaiGhe,
        BigDecimal phuPhi
) {
}