package com.ctu.datvephim.pattern.observer;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.ctu.datvephim.concurrent.NotificationType;

class DefaultBookingEventPublisherTest {
    private DefaultBookingEventPublisher publisher;
    private BookingEvent event;
    @BeforeEach
    void setUp() {
        publisher = new DefaultBookingEventPublisher();
        event = new BookingEvent(NotificationType.DAT_VE_THANH_CONG,"HD001","abc@gmail.com");
    }

    @Test
    @DisplayName("Đăng ký Listener thành công")
    void testDangKyListener() {
        // Arrange
        AtomicInteger soLanNhan = new AtomicInteger(0);
        BookingEventListener listener =e -> soLanNhan.incrementAndGet();
        publisher.dangKyListener(listener);
        // Act
        publisher.phatSuKien(event);
        // Assert
        assertEquals(1, soLanNhan.get());
    }

    @Test
    @DisplayName("Hủy đăng ký Listener thành công")
    void testHuyDangKyListener() {
        // Arrange
        AtomicInteger soLanNhan = new AtomicInteger(0);
        BookingEventListener listener =e -> soLanNhan.incrementAndGet();
        publisher.dangKyListener(listener);
        // Act
        publisher.huyDangKyListener(listener);
        publisher.phatSuKien(event);
        // Assert
        assertEquals(0, soLanNhan.get());
    }

    @Test
    @DisplayName("Hai Listener cùng nhận được sự kiện")
    void testHaiListenerCungNhanSuKien() {
        // Arrange
        AtomicInteger soLanNhan1 = new AtomicInteger(0);
        AtomicInteger soLanNhan2 = new AtomicInteger(0);
        BookingEventListener listener1 =e -> soLanNhan1.incrementAndGet();
        BookingEventListener listener2 =e -> soLanNhan2.incrementAndGet();
        publisher.dangKyListener(listener1);
        publisher.dangKyListener(listener2);
        // Act
        publisher.phatSuKien(event);
        // Assert
        assertEquals(1, soLanNhan1.get());
        assertEquals(1, soLanNhan2.get());
    }
    @Test
    @DisplayName("Một Listener lỗi không ảnh hưởng Listener còn lại")
    void testListenerLoiVanTiepTucGoiListenerKhac() {
        // Arrange
        AtomicInteger soLanNhan = new AtomicInteger(0);
        BookingEventListener listenerLoi = e -> {throw new RuntimeException("Lỗi Listener");};
        BookingEventListener listenerBinhThuong =e -> soLanNhan.incrementAndGet();
        publisher.dangKyListener(listenerLoi);
        publisher.dangKyListener(listenerBinhThuong);
        // Act
        publisher.phatSuKien(event);
        // Assert
        assertEquals(1, soLanNhan.get());
    }
    @Test @DisplayName("Đăng ký cùng một Listener hai lần - chỉ nhận một lần")
    void testDangKyTrung() {
        AtomicInteger soLanNhan = new AtomicInteger(0);
        BookingEventListener listener = e -> soLanNhan.incrementAndGet();
        publisher.dangKyListener(listener);
        publisher.dangKyListener(listener);
        publisher.phatSuKien(event);
        assertEquals(1, soLanNhan.get());
    }

    @Test @DisplayName("Listener được gọi theo thứ tự đăng ký")
    void testThuTuGoi() {
        List<String> thuTu = new ArrayList<>();
        publisher.dangKyListener(e -> thuTu.add("A"));
        publisher.dangKyListener(e -> thuTu.add("B"));
        publisher.phatSuKien(event);
        assertEquals(List.of("A", "B"), thuTu);
    }

    @Test @DisplayName("Hủy đăng ký Listener chưa đăng ký - không lỗi")
    void testHuyDangKyChuaDangKy() {
        assertDoesNotThrow(() -> publisher.huyDangKyListener(e -> { }));
    }

    @Test @DisplayName("Hủy đăng ký Listener null")
    void testHuyDangKyNull() {
        assertThrows(NullPointerException.class, () -> publisher.huyDangKyListener(null));
    }
    @Test
    @DisplayName("Không cho đăng ký Listener null")
    void testDangKyListenerNull() {
        assertThrows(NullPointerException.class,() -> publisher.dangKyListener(null));
    }

    @Test
    @DisplayName("Không cho phát sự kiện null")
    void testPhatSuKienNull() {
        assertThrows(NullPointerException.class,() -> publisher.phatSuKien(null));
    }

	@Test
	@DisplayName("Hủy Listener trong lúc phát sự kiện không gây lỗi")
	void testHuyListenerTrongLucPhatSuKien() {
	    // Arrange
	    AtomicInteger soLanNhan = new AtomicInteger(0);
	
	    BookingEventListener[] listenerB =
	            new BookingEventListener[1];
	
	    BookingEventListener listenerA = event -> {
	        publisher.huyDangKyListener(listenerB[0]);
	    };
	
	    listenerB[0] = event -> soLanNhan.incrementAndGet();
	
	    publisher.dangKyListener(listenerA);
	    publisher.dangKyListener(listenerB[0]);
	
	    // Act - Lần phát thứ nhất
	    publisher.phatSuKien(event);
	
	    // Act - Lần phát thứ hai
	    publisher.phatSuKien(event);
	
	    // Assert
	    assertEquals(1, soLanNhan.get());
}

}
