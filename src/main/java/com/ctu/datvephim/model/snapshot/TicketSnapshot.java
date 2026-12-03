package com.ctu.datvephim.model.snapshot;

import java.math.BigDecimal;
import java.util.Objects;

/** Snapshot bất biến của một vé tại một thời điểm đọc nhất quán. */
public record TicketSnapshot(String maVe, String maGhe, BigDecimal giaVe, String trangThai) {
    public TicketSnapshot {
        Objects.requireNonNull(maVe, "Mã vé không được null!");
        Objects.requireNonNull(maGhe, "Mã ghế không được null!");
        Objects.requireNonNull(giaVe, "Giá vé không được null!");
        Objects.requireNonNull(trangThai, "Trạng thái vé không được null!");
    }
}