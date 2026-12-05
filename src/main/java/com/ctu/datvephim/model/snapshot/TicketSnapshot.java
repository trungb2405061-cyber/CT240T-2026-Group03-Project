package com.ctu.datvephim.model.snapshot;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Biểu diễn bản chụp bất biến của một vé xem phim.
 *
 * Chứa các giá trị cần thiết để tạo dữ liệu phản hồi mà không giữ tham chiếu đến Model vé có thể thay đổi.
 *
 * Dữ liệu phản ánh trạng thái của vé tại thời điểm snapshot được tạo, không tự cập nhật khi vé thay đổi.
 */
public record TicketSnapshot(String maVe, String maGhe, BigDecimal giaVe, String trangThai) {
    public TicketSnapshot {
        Objects.requireNonNull(maVe, "Mã vé không được null!");
        Objects.requireNonNull(maGhe, "Mã ghế không được null!");
        Objects.requireNonNull(giaVe, "Giá vé không được null!");
        Objects.requireNonNull(trangThai, "Trạng thái vé không được null!");
    }
}