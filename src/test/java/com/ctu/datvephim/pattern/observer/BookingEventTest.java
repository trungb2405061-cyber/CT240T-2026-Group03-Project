package com.ctu.datvephim.pattern.observer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.ctu.datvephim.concurrent.NotificationType;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Kiểm thử đơn vị cho lớp BookingEvent.
 *
 * Kiểm tra việc khởi tạo sự kiện, kiểm tra dữ liệu đầu vào,
 * lấy thông tin sự kiện và bảo vệ thông tin người nhận.
 */
class BookingEventTest {

    @Test
    @DisplayName("Tạo sự kiện hợp lệ và chuẩn hóa dữ liệu")
    void taoHopLe() {
        // Arrange
        NotificationType loai = NotificationType.HUY_VE;
        String maHoaDon = "  HD01 ";
        String email = " a@x.com ";

        // Act
        BookingEvent event =new BookingEvent(loai, maHoaDon, email);

        // Assert
        assertEquals(NotificationType.HUY_VE,event.getLoaiSuKien());
        assertEquals("HD01",event.getMaHoaDon());
        assertEquals("a@x.com",event.getEmailNguoiNhan());
    }

    @Test
    @DisplayName("Loại sự kiện null")
    void loaiSuKienNull() {
        // Act & Assert
        assertThrows(
                NullPointerException.class,() -> new BookingEvent(null, "HD01", "a@x.com"));
    }

    @Test
    @DisplayName("Mã hóa đơn null")
    void maHoaDonNull() {
        // Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> new BookingEvent(NotificationType.HUY_VE,null,"a@x.com" ));
    }

    @Test
    @DisplayName("Mã hóa đơn rỗng hoặc chỉ chứa khoảng trắng")
    void maHoaDonRong() {
        // Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> new BookingEvent( NotificationType.HUY_VE, "  ","a@x.com"));
    }

    @Test
    @DisplayName("Email null")
    void emailNull() {
        // Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> new BookingEvent( NotificationType.HUY_VE,"HD01",null)
        );
    }
    @Test
    @DisplayName("Email rỗng hoặc chỉ chứa khoảng trắng")
    void emailRong() {
        // Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> new BookingEvent(NotificationType.HUY_VE,"HD01", "   "));
    }
    @Test
    @DisplayName("toString không để lộ email người nhận")
    void toStringKhongLoEmail() {
        // Arrange
        BookingEvent event = new BookingEvent(NotificationType.HUY_VE,"HD01","a@x.com"
        );
        // Act
        String ketQua = event.toString();
        // Assert
        assertFalse(ketQua.contains("a@x.com"));
        assertTrue(ketQua.contains("HD01"));
    }
}
