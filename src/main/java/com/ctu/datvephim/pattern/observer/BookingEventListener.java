package com.ctu.datvephim.pattern.observer;

/**
 * Interface Observer trong Observer Pattern.
 *
 * Đại diện cho một đối tượng muốn nhận thông báo khi
 * nghiệp vụ đặt vé hoặc hủy vé xảy ra.
 *
 * Các lớp triển khai interface này tự quyết định cách
 * xử lý sự kiện, chẳng hạn như gửi thông báo hoặc ghi log.
 *
 * Publisher sẽ gọi phương thức onBookingEvent()
 * để chuyển sự kiện đến các Listener đã đăng ký.
 */
public interface BookingEventListener {

    /**
     * Tiếp nhận và xử lý một sự kiện đặt vé hoặc hủy vé.
     *
     * Phương thức này được Publisher gọi khi có sự kiện
     * mới được phát.
     *
     * Tiền điều kiện:
     * - event không được null.
     *
     * Hậu điều kiện:
     * - Listener tiếp nhận sự kiện và thực hiện xử lý
     *   theo chức năng được thiết kế.
     *
     * @param event sự kiện đặt vé hoặc hủy vé cần xử lý
     * @throws NullPointerException nếu event là null
     */
    void onBookingEvent(BookingEvent event);
}
