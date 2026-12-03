package com.ctu.datvephim.model.snapshot;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/** Snapshot bất biến của hóa đơn và các vé tại một thời điểm đọc nhất quán. */
public record BookingSnapshot(String maDon, String maSuatChieu, String maKhachHang, LocalDateTime ngayTao, String trangThai, BigDecimal tongTien, List<TicketSnapshot> danhSachVe) {
    public BookingSnapshot {
        Objects.requireNonNull(maDon, "Mã đơn không được null!");
        Objects.requireNonNull(maSuatChieu, "Mã suất chiếu không được null!");
        Objects.requireNonNull(maKhachHang, "Mã khách hàng không được null!");
        Objects.requireNonNull(ngayTao, "Ngày tạo không được null!");
        Objects.requireNonNull(trangThai, "Trạng thái đơn không được null!");
        Objects.requireNonNull(tongTien, "Tổng tiền không được null!");
        danhSachVe = List.copyOf(Objects.requireNonNull(danhSachVe, "Danh sách vé không được null!"));
    }
}