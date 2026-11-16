package com.ctu.datvephim.pattern.observer;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.ctu.datvephim.concurrent.NotificationType;

/**
 * Kiểm thử đơn vị cho LoggingBookingListener.
 *
 * Kiểm tra khả năng tiếp nhận sự kiện, ghi log
 * và xử lý dữ liệu đầu vào không hợp lệ.
 */
class LoggingBookingListenerTest {

    /**
     * Kiểm tra Listener ghi log khi nhận sự kiện hợp lệ.
     */
    @Test
    @DisplayName("Nhận sự kiện hợp lệ và ghi log")
    void testNhanSuKienHopLe() {
        // Arrange
        LoggingBookingListener listener =
                new LoggingBookingListener();

        BookingEvent event = new BookingEvent(
                NotificationType.DAT_VE_THANH_CONG,
                "HD001",
                "abc@gmail.com"
        );

        // Act & Assert
        assertDoesNotThrow(
                () -> listener.onBookingEvent(event)
        );
    }

    /**
     * Kiểm tra nội dung log có loại sự kiện và mã hóa đơn,
     * đồng thời không chứa email người nhận.
     */
    @Test
    @DisplayName("Log thông tin sự kiện nhưng không ghi email")
    void testLogKhongChuaEmailNguoiNhan() {
        // Arrange
        LoggingBookingListener listener =
                new LoggingBookingListener();

        BookingEvent event = new BookingEvent(
                NotificationType.DAT_VE_THANH_CONG,
                "HD001",
                "abc@gmail.com"
        );

        Logger logger = Logger.getLogger(
                LoggingBookingListener.class.getName()
        );

        List<LogRecord> logRecords = new ArrayList<>();

        Handler handler = new Handler() {
            @Override
            public void publish(LogRecord record) {
                logRecords.add(record);
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };

        Level mucLogBanDau = logger.getLevel();

        // Act
        try {
            handler.setLevel(Level.ALL);
            logger.setLevel(Level.ALL);
            logger.addHandler(handler);

            listener.onBookingEvent(event);

            // Assert
            assertFalse(logRecords.isEmpty());

            String noiDungLog =
                    logRecords.get(0).getMessage();

            assertTrue(
                    noiDungLog.contains("DAT_VE_THANH_CONG")
            );

            assertTrue(
                    noiDungLog.contains("HD001")
            );

            assertFalse(
                    noiDungLog.contains("abc@gmail.com")
            );

        } finally {
            // Dọn dẹp Handler sau khi kiểm thử
            logger.removeHandler(handler);
            logger.setLevel(mucLogBanDau);
        }
    }

    /**
     * Kiểm tra Listener không chấp nhận sự kiện null.
     */
    @Test
    @DisplayName("Không chấp nhận sự kiện null")
    void testSuKienNull() {
        // Arrange
        LoggingBookingListener listener =
                new LoggingBookingListener();

        // Act & Assert
        assertThrows(
                NullPointerException.class,
                () -> listener.onBookingEvent(null)
        );
    }
}
