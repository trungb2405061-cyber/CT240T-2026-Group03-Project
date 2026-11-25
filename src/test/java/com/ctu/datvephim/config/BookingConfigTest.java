package com.ctu.datvephim.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import com.ctu.datvephim.concurrent.BackgroundNotificationService;
import com.ctu.datvephim.pattern.observer.BookingEventPublisher;
import com.ctu.datvephim.service.BookingService;

/**
 * Kiểm thử các Bean được đăng ký trong BookingConfig.
 */
@SpringBootTest
class BookingConfigTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private BookingService bookingService;

    @Autowired
    private BookingEventPublisher bookingEventPublisher;

    @Autowired
    private BackgroundNotificationService backgroundNotificationService;

    @Test
    @DisplayName("BookingConfig đăng ký đầy đủ các Bean")
    void cacBeanBookingDuocDangKy() {
        assertNotNull(bookingService);
        assertNotNull(bookingEventPublisher);
        assertNotNull(backgroundNotificationService);
        assertEquals(1,applicationContext.getBeansOfType(BookingService.class).size());
        assertEquals(1,applicationContext.getBeansOfType(BookingEventPublisher.class).size());
        assertEquals(1,applicationContext.getBeansOfType(BackgroundNotificationService.class).size());
    }
}