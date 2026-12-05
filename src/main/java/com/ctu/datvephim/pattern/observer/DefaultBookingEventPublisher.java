package com.ctu.datvephim.pattern.observer;

import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Cài đặt mặc định của BookingEventPublisher.
 *
 * Quản lý danh sách Listener và gọi lần lượt từng Listener khi có sự kiện.
 *
 * Tính an toàn:
 * - Danh sách dùng CopyOnWriteArrayList nên nhiều luồng có thể đăng ký, hủy đăng ký
 *   và phát sự kiện cùng lúc mà không bị lỗi duyệt danh sách.
 * - Lỗi (RuntimeException) của một Listener được ghi log và không làm các Listener
 *   phía sau bị bỏ qua, cũng không làm lỗi lan ngược về nơi phát sự kiện.
 *   
 * Việc gọi Listener được thực hiện đồng bộ trên luồng phát sự kiện. 
 * Bản thân Publisher không tạo Thread Pool riêng để thực thi Listener.
 *
 * Danh sách Listener sử dụng CopyOnWriteArrayList, cho phép duyệt và thay đổi đăng ký đồng thời.
 * Một lượt phát đang diễn ra có thể tiếp tục sử dụng danh sách Listener đã được chụp tại thời điểm bắt đầu duyệt.
 */
public class DefaultBookingEventPublisher implements BookingEventPublisher {

    private static final Logger LOGGER = Logger.getLogger(DefaultBookingEventPublisher.class.getName());

    private final CopyOnWriteArrayList<BookingEventListener> danhSachListener = new CopyOnWriteArrayList<>();

    /**
     * Đăng ký một Listener. Đăng ký cùng một Listener nhiều lần chỉ tính một lần.
     *
     * Tiền điều kiện:
     * - Listener không được null.
     *
     * Hậu điều kiện:
     * - Listener nằm trong danh sách và sẽ nhận các sự kiện được phát sau đó.
     *
     * @param listener Listener cần đăng ký
     * @throws NullPointerException nếu listener là null
     */
    @Override
    public void dangKyListener(BookingEventListener listener) {
        Objects.requireNonNull(listener, "Listener không được null!");
        danhSachListener.addIfAbsent(listener);
    }

    /**
     * Hủy đăng ký một Listener. Hủy một Listener chưa đăng ký không gây lỗi.
     *
     * Tiền điều kiện:
     * - Listener không được null.
     *
     * Hậu điều kiện:
     * - Listener không còn nằm trong danh sách, không nhận sự kiện từ nay về sau.
     *
     * @param listener Listener cần hủy đăng ký
     * @throws NullPointerException nếu listener là null
     */
    @Override
    public void huyDangKyListener(BookingEventListener listener) {
        Objects.requireNonNull(listener, "Listener không được null!");
        danhSachListener.remove(listener);
    }

    /**
     * Phát sự kiện lần lượt đến từng Listener theo thứ tự đăng ký.
     *
     * Tiền điều kiện:
     * - Sự kiện không được null.
     *
     * Hậu điều kiện:
     * - Mọi Listener đang đăng ký đều được gọi đúng một lần.
     * - Lỗi của từng Listener được ghi log và không ngăn Listener khác nhận sự kiện.
     *
     * @param event sự kiện cần phát
     * @throws NullPointerException nếu event là null
     */
    @Override
    public void phatSuKien(BookingEvent event) {
        Objects.requireNonNull(event, "Sự kiện không được null!");
        for (BookingEventListener listener : danhSachListener) {
            try {
                listener.onBookingEvent(event);
            } catch (RuntimeException e) {
                LOGGER.log(Level.WARNING,
                        "Listener " + listener.getClass().getName() + " gặp lỗi khi xử lý sự kiện " + event, e);
            }
        }
    }
}
