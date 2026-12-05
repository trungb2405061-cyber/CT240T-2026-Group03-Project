package com.ctu.datvephim.model.snapshot;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Biểu diễn bản chụp bất biến của một hóa đơn và các vé thuộc hóa đơn tại thời điểm đọc.
 *
 * Danh sách vé được sao chép thành danh sách không thể chỉnh sửa và chứa các TicketSnapshot thay vì Model vé có trạng thái thay đổi.
 *
 * Tính nhất quán của dữ liệu phụ thuộc vào việc tạo snapshot trong vùng khóa phù hợp tại tầng Service.
 * Snapshot không tự thực hiện đồng bộ hóa nghiệp vụ.
 * 
 * @param maDon mã hóa đơn đặt vé
 * @param maSuatChieu mã suất chiếu
 * @param maKhachHang mã khách hàng
 * @param ngayTao thời điểm tạo hóa đơn
 * @param trangThai trạng thái hóa đơn
 * @param tongTien tổng tiền của hóa đơn
 * @param danhSachVe danh sách snapshot của các vé
 */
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