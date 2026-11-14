package com.ctu.datvephim.pattern.observer;

import java.util.Objects;
import java.util.logging.Logger;

/**
 * Listener chịu trách nhiệm ghi nhật ký các sự kiện
 * đặt vé và hủy vé.
 *
 * Lớp này triển khai BookingEventListener và được
 * BookingEventPublisher gọi khi có sự kiện mới.
 *
 * Chỉ ghi nhận loại sự kiện và mã hóa đơn,
 * không ghi thông tin email của khách hàng.
 */
public class LoggingBookingListener
        implements BookingEventListener {

    /**
     * Logger sử dụng để ghi nhận thông tin sự kiện.
     */
    private static final Logger LOGGER =
            Logger.getLogger(
                    LoggingBookingListener.class.getName()
            );

    /**
     * Tiếp nhận sự kiện và ghi thông tin vào nhật ký.
     *
     * Thông tin được ghi bao gồm loại sự kiện và
     * mã hóa đơn liên quan.
     *
     * Tiền điều kiện:
     * - event không được null.
     *
     * Hậu điều kiện:
     * - Thông tin loại sự kiện và mã hóa đơn được
     *   chuyển đến Logger.
     * - Không ghi email người nhận vào nhật ký.
     *
     * @param event sự kiện đặt vé hoặc hủy vé cần ghi log
     * @throws NullPointerException nếu event là null
     */
    @Override
    public void onBookingEvent(BookingEvent event) {
        Objects.requireNonNull(
                event,
                "Sự kiện không được null!"
        );

        LOGGER.info(
                () -> "Nhận sự kiện "
                        + event.getLoaiSuKien()
                        + " cho hóa đơn "
                        + event.getMaHoaDon()
                        + "."
        );
    }
}
