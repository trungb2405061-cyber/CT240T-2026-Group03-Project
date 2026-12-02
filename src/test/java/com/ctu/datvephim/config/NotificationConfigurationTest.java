package com.ctu.datvephim.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import com.ctu.datvephim.Main;
import com.ctu.datvephim.concurrent.BackgroundNotificationService;
import com.ctu.datvephim.concurrent.ConsoleNotificationHandler;
import com.ctu.datvephim.concurrent.NotificationServiceState;

/**
 * Kiểm thử cấu hình {@code app.notification.*}, thu hồi Worker khi đóng Spring Context
 * và khả năng tương thích của {@link Main} (J35..J39).
 */
@DisplayName("Notification Configuration & Quality Verification Test (BE-10: J35..J39)")
class NotificationConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(CoreConfig.class, BookingConfig.class);

    @Test
    @DisplayName("J35 & J37: Cấu hình hợp lệ được áp dụng đúng và đóng ApplicationContext thu hồi Worker về TERMINATED")
    void j35_j37_cauHinhHopLeVaDongContextThuHoiWorker() {
        final BackgroundNotificationService[] captured = new BackgroundNotificationService[1];

        contextRunner
                .withPropertyValues(
                        "app.notification.workers=4",
                        "app.notification.queue-capacity=250",
                        "app.notification.enqueue-timeout-ms=1500",
                        "app.notification.shutdown-timeout-seconds=15")
                .run(context -> {
                    BackgroundNotificationService service = context.getBean(BackgroundNotificationService.class);
                    captured[0] = service;

                    assertEquals(4, service.getSoLuongWorker());
                    assertEquals(250, service.getSucChuaHangDoi());
                    assertEquals(Duration.ofMillis(1500), service.getThoiGianChoGuiTacVu());
                    assertEquals(Duration.ofSeconds(15), service.getThoiGianChoDongLai());

                    // Khởi động giống ApplicationReadyEvent
                    service.khoiDong();
                    assertEquals(NotificationServiceState.RUNNING, service.getTrangThai());
                });

        // Sau khi contextRunner.run(...) kết thúc, Spring Context đã đóng và gọi destroyMethod = "dongLai"
        assertEquals(NotificationServiceState.TERMINATED, captured[0].getTrangThai());
    }

    @Test
    @DisplayName("J36: Cấu hình số Worker, sức chứa hàng đợi hoặc timeout không hợp lệ báo lỗi rõ ràng")
    void j36_cauHinhKhongHopLe_baoLoiKhoiTaoContext() {
        BookingConfig config = new BookingConfig();
        ConsoleNotificationHandler handler = new ConsoleNotificationHandler();

        assertThrows(IllegalArgumentException.class,
                () -> config.backgroundNotificationService(handler, 0, 100, 1000, 30));
        assertThrows(IllegalArgumentException.class,
                () -> config.backgroundNotificationService(handler, 2, 0, 1000, 30));
        assertThrows(IllegalArgumentException.class,
                () -> config.backgroundNotificationService(handler, 2, 100, 0, 30));
        assertThrows(IllegalArgumentException.class,
                () -> config.backgroundNotificationService(handler, 2, 100, 1000, -5));

        contextRunner
                .withPropertyValues("app.notification.queue-capacity=0")
                .run(context -> assertTrue(context.getStartupFailure() != null,
                        "Context phải thất bại khi queue-capacity không hợp lệ"));
    }

    @Test
    @DisplayName("J38: Giá trị mặc định và kiểm tra tham số constructor phản ánh đúng hợp đồng JavaDoc")
    void j38_kiemTraThongSoMacDinhVaHopDongConstructor() {
        assertEquals(Duration.ofMillis(1000), BackgroundNotificationService.THOI_GIAN_CHO_GUI_MAC_DINH);
        assertEquals(Duration.ofSeconds(30), BackgroundNotificationService.THOI_GIAN_CHO_DONG_MAC_DINH);

        ConsoleNotificationHandler handler = new ConsoleNotificationHandler();
        BackgroundNotificationService service = new BackgroundNotificationService(handler, 2, 50);
        try {
            assertEquals(Duration.ofMillis(1000), service.getThoiGianChoGuiTacVu());
            assertEquals(Duration.ofSeconds(30), service.getThoiGianChoDongLai());
            assertEquals(50, service.getSucChuaHangDoi());
        } finally {
            service.dongLai();
        }

        assertThrows(NullPointerException.class,
                () -> new BackgroundNotificationService(handler, 2, 10, null, Duration.ofSeconds(5)));
        assertThrows(IllegalArgumentException.class,
                () -> new BackgroundNotificationService(handler, 2, 10, Duration.ZERO, Duration.ofSeconds(5)));
    }

    @Test
    @DisplayName("3.4.C & J39: Chương trình minh họa Java Core Main.java tương thích với các constructor đã refactoring")
    void j39_mainJavaCoreChayThanhCong() {
        assertDoesNotThrow(() -> Main.main(new String[0]));
    }
}
