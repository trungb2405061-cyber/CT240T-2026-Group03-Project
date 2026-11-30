package com.ctu.datvephim.dto.request;

import java.math.BigDecimal;

/**
 * Dữ liệu cập nhật giá vé cơ bản.
 */
public record UpdateShowtimePriceRequest(
        BigDecimal giaVeCoBan
) {
}