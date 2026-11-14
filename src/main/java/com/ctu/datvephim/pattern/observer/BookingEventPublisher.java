package com.ctu.datvephim.pattern.observer;

/**
 * Interface Subject (Publisher) trong Observer Pattern.
 *
 * Quy định các thao tác đăng ký Listener, hủy đăng ký
 * Listener và phát sự kiện đặt vé hoặc hủy vé.
 *
 * BookingService chỉ phụ thuộc vào interface này,
 * không cần biết số lượng Listener hoặc cách từng
 * Listener xử lý sự kiện.
 */
public interface BookingEventPublisher {

    /**
     * Đăng ký một Listener để nhận các sự kiện được phát
     * sau thời điểm đăng ký thành công.
     *
     * Tiền điều kiện:
     * - Listener không được null.
     *
     * Hậu điều kiện:
     * - Listener được đăng ký để nhận các sự kiện tiếp theo.
     *
     * @param listener Listener cần đăng ký
     * @throws NullPointerException nếu listener là null
     */
    void dangKyListener(BookingEventListener listener);

    /**
     * Hủy đăng ký một Listener.
     *
     * Sau khi hủy đăng ký thành công, Listener không còn
     * được nhận các sự kiện được phát sau đó.
     *
     * Tiền điều kiện:
     * - Listener không được null.
     *
     * Hậu điều kiện:
     * - Listener bị loại khỏi danh sách đăng ký nếu
     *   đang tồn tại trong danh sách.
     *
     * @param listener Listener cần hủy đăng ký
     * @throws NullPointerException nếu listener là null
     */
    void huyDangKyListener(BookingEventListener listener);

    /**
     * Phát một sự kiện đến các Listener đã đăng ký.
     *
     * Publisher chịu trách nhiệm chuyển sự kiện đến
     * các Listener theo cơ chế triển khai cụ thể.
     *
     * Tiền điều kiện:
     * - event không được null.
     *
     * Hậu điều kiện:
     * - Các Listener thuộc danh sách nhận sự kiện
     *   tại thời điểm phát sẽ được gọi xử lý.
     *
     * @param event sự kiện đặt vé hoặc hủy vé cần phát
     * @throws NullPointerException nếu event là null
     */
    void phatSuKien(BookingEvent event);
}
