package com.ctu.datvephim.pattern.observer;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.ctu.datvephim.concurrent.BackgroundNotificationService;
import com.ctu.datvephim.concurrent.NotificationTask;
import com.ctu.datvephim.concurrent.NotificationType;
import com.ctu.datvephim.pattern.factory.DatVeNotificationCreator;
import com.ctu.datvephim.pattern.factory.HuyVeNotificationCreator;
import com.ctu.datvephim.pattern.factory.NotificationTaskCreator;

class NotificationBookingListenerTest {
    private BackgroundNotificationService notificationService;
    private NotificationTaskCreator datVeCreator;
    private NotificationTaskCreator huyVeCreator;
    private NotificationBookingListener listener;
    private NotificationTask task;

    @BeforeEach
    void setUp() {
        // Arrange
        notificationService =mock(BackgroundNotificationService.class);
        datVeCreator =mock(DatVeNotificationCreator.class);
        huyVeCreator = mock(HuyVeNotificationCreator.class);
        task = new NotificationTask(
                "TASK001",
                NotificationType.DAT_VE_THANH_CONG,
                "HD001",
                "abc@gmail.com",
                "Đặt vé thành công"
        );
        Map<NotificationType, NotificationTaskCreator> creators =
                Map.of(
                        NotificationType.DAT_VE_THANH_CONG,
                        datVeCreator,
                        NotificationType.HUY_VE,
                        huyVeCreator);
        listener = new NotificationBookingListener( notificationService,creators);
    }

    @Test
    @DisplayName("Sự kiện đặt vé sử dụng đúng Creator")
    void testDatVeSuDungDungCreator() throws Exception {
        // Arrange
        BookingEvent event = new BookingEvent(
                NotificationType.DAT_VE_THANH_CONG,
                "HD001",
                "abc@gmail.com"
        );
        when(datVeCreator.taoTask("HD001","abc@gmail.com")).thenReturn(task);
        // Act
        listener.onBookingEvent(event);
        // Assert
        verify(datVeCreator).taoTask("HD001","abc@gmail.com"
        );
        verify(notificationService).guiThongBao(task);
    }

    @Test
    @DisplayName("Sự kiện hủy vé sử dụng đúng Creator")
    void testHuyVeSuDungDungCreator() throws Exception {
        // Arrange
        BookingEvent event = new BookingEvent(
                NotificationType.HUY_VE,
                "HD001",
                "abc@gmail.com"
        );
        NotificationTask taskHuy = new NotificationTask(
                "TASK002",
                NotificationType.HUY_VE,
                "HD001",
                "abc@gmail.com",
                "Hủy vé thành công"
        );
        when(huyVeCreator.taoTask("HD001","abc@gmail.com")).thenReturn(taskHuy);
        // Act
        listener.onBookingEvent(event);
        // Assert
        verify(huyVeCreator).taoTask("HD001","abc@gmail.com" );
        verify(notificationService).guiThongBao(taskHuy);
    }

    @Test
    @DisplayName("Lỗi gửi thông báo không làm văng lỗi ra ngoài")
    void testGuiThongBaoLoiKhongAnhHuongNghiepVu()
            throws Exception {

        // Arrange
        BookingEvent event = new BookingEvent(
                NotificationType.DAT_VE_THANH_CONG,
                "HD001",
                "abc@gmail.com");

        when(datVeCreator.taoTask("HD001","abc@gmail.com")).thenReturn(task);
        doThrow(new RuntimeException("Lỗi hàng đợi")).when(notificationService).guiThongBao(task);

        // Act & Assert
        assertDoesNotThrow(() -> listener.onBookingEvent(event));
    }
    @Test @DisplayName("Chưa cấu hình Creator cho loại sự kiện - bỏ qua, không lỗi")
    void testChuaCauHinhCreator() throws Exception {
        NotificationBookingListener chiCoDatVe = new NotificationBookingListener(
                notificationService, Map.of(NotificationType.DAT_VE_THANH_CONG, datVeCreator));
        BookingEvent event = new BookingEvent(NotificationType.HUY_VE, "HD001", "abc@gmail.com");

        assertDoesNotThrow(() -> chiCoDatVe.onBookingEvent(event));
        verify(notificationService, never()).guiThongBao(any());
    }

    @Test @DisplayName("Luồng bị gián đoạn - khôi phục cờ ngắt, không ném lỗi")
    void testGuiThongBaoBiGianDoan() throws Exception {
        Thread.interrupted(); // xóa cờ ngắt cũ
        try {
            BookingEvent event = new BookingEvent(NotificationType.DAT_VE_THANH_CONG, "HD001", "abc@gmail.com");
            when(datVeCreator.taoTask("HD001", "abc@gmail.com")).thenReturn(task);
            doThrow(new InterruptedException("ngắt")).when(notificationService).guiThongBao(task);

            assertDoesNotThrow(() -> listener.onBookingEvent(event));
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted(); // dọn cờ để không ảnh hưởng test khác
        }
    }

    @Test @DisplayName("Constructor - tham số null")
    void testConstructorNull() {
        assertThrows(NullPointerException.class, () -> new NotificationBookingListener(null, Map.of()));
        assertThrows(NullPointerException.class, () -> new NotificationBookingListener(notificationService, null));
    }

    @Test
    @DisplayName("Không chấp nhận sự kiện null")
    void testSuKienNull() {
        assertThrows(
                NullPointerException.class,() -> listener.onBookingEvent(null)
        );
    }

    @Test
    @DisplayName("Creator phát sinh lỗi khi tạo tác vụ - không ném lỗi ra ngoài")
    void testCreatorPhatSinhLoi() throws InterruptedException {
        // Arrange
        BookingEvent event = new BookingEvent(
                NotificationType.DAT_VE_THANH_CONG,
                "HD001",
                "abc@gmail.com"
        );

        when(datVeCreator.taoTask("HD001", "abc@gmail.com"))
                .thenThrow(new IllegalStateException("Lỗi tạo tác vụ"));

        // Act & Assert
        assertDoesNotThrow(() -> listener.onBookingEvent(event));

        // Creator đã được gọi nhưng dịch vụ không nhận tác vụ
        verify(datVeCreator).taoTask("HD001", "abc@gmail.com");
        verify(notificationService, never()).guiThongBao(any());
    }

    @Test
    @DisplayName("Constructor - bảng Creator chứa khóa null")
    void testConstructorBangCreatorChuaKhoaNull() {
        // Arrange
        Map<NotificationType, NotificationTaskCreator> creators =
                new java.util.HashMap<>();

        creators.put(null, datVeCreator);

        // Act & Assert
        assertThrows(
                NullPointerException.class,
                () -> new NotificationBookingListener(
                        notificationService,
                        creators
                )
        );
    }

    @Test
    @DisplayName("Constructor - bảng Creator chứa giá trị null")
    void testConstructorBangCreatorChuaGiaTriNull() {
        // Arrange
        Map<NotificationType, NotificationTaskCreator> creators =
                new java.util.HashMap<>();

        creators.put(NotificationType.DAT_VE_THANH_CONG, null);

        // Act & Assert
        assertThrows(
                NullPointerException.class,
                () -> new NotificationBookingListener(
                        notificationService,
                        creators
                )
        );
    }

}
