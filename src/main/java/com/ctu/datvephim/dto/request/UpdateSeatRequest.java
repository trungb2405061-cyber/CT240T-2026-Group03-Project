package com.ctu.datvephim.dto.request;

import java.math.BigDecimal;

/**
 * Dữ liệu client gửi lên khi cập nhật loại ghế và phụ phí.
 */
public record UpdateSeatRequest(
        String loaiGhe,
        BigDecimal phuPhi
) {
}