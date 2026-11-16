package com.ctu.datvephim.pattern.observer;

import java.util.Objects;

import com.ctu.datvephim.concurrent.NotificationType;
import com.ctu.datvephim.util.ValidationUtils;

/**
 * Đối tượng sự kiện bất biến, mô tả một sự việc vừa xảy ra trong nghiệp vụ đặt vé.
 *
 * Sự kiện chỉ chứa thông tin cần thiết để các Listener biết "chuyện gì đã xảy ra":
 * loại sự kiện (đặt vé thành công hoặc hủy vé), mã hóa đơn và email người nhận.
 *
 * Bất biến:
 * - Các thuộc tính được gán một lần khi khởi tạo và không thể thay đổi.
 * - Lớp là final nên không có lớp con nào làm thay đổi tính bất biến này.
 */
public final class BookingEvent {

    private final NotificationType loaiSuKien;
    private final String maHoaDon;
    private final String emailNguoiNhan;

    /**
     * Khởi tạo một sự kiện nghiệp vụ đặt vé hoặc hủy vé.
     *
     * Tiền điều kiện:
     * - Loại sự kiện không được null.
     * - Mã hóa đơn và email người nhận không được null,
     *   rỗng hoặc chỉ chứa khoảng trắng.
     *
     * Hậu điều kiện:
     * - Tạo một đối tượng sự kiện bất biến.
     * - Mã hóa đơn và email người nhận được loại bỏ
     *   khoảng trắng ở hai đầu.
     *
     * @param loaiSuKien loại sự kiện đặt vé hoặc hủy vé
     * @param maHoaDon mã hóa đơn liên quan đến sự kiện
     * @param emailNguoiNhan email của người nhận thông báo
     * @throws NullPointerException nếu loaiSuKien là null
     * @throws IllegalArgumentException nếu mã hóa đơn
     *         hoặc email không hợp lệ
     */
    public BookingEvent(NotificationType loaiSuKien, String maHoaDon, String emailNguoiNhan) {
        this.loaiSuKien = Objects.requireNonNull(loaiSuKien, "Loại sự kiện không được null!");
        this.maHoaDon = ValidationUtils.kiemTraChuoiBatBuoc(maHoaDon, "Mã hóa đơn");
        this.emailNguoiNhan = ValidationUtils.kiemTraChuoiBatBuoc(emailNguoiNhan, "Email người nhận");
    }

    /**
     * Lấy loại sự kiện.
     *
     * @return loại sự kiện
     */
    public NotificationType getLoaiSuKien() {
        return loaiSuKien;
    }

    /**
     * Lấy mã hóa đơn liên quan.
     *
     * @return mã hóa đơn
     */
    public String getMaHoaDon() {
        return maHoaDon;
    }

    /**
     * Lấy email người nhận thông báo.
     *
     * @return email người nhận
     */
    public String getEmailNguoiNhan() {
        return emailNguoiNhan;
    }

    /**
     * Trả về chuỗi mô tả sự kiện. Cố ý không in email để tránh lộ thông tin cá nhân vào nhật ký.
     *
     * @return chuỗi biểu diễn sự kiện
     */
    @Override
    public String toString() {
        return "BookingEvent{loaiSuKien=" + loaiSuKien + ", maHoaDon='" + maHoaDon + "'}";
    }
}
