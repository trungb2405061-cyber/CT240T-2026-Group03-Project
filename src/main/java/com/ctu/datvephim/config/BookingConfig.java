package com.ctu.datvephim.config;

import java.time.Duration;
import java.util.Map;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.ctu.datvephim.concurrent.BackgroundNotificationService;
import com.ctu.datvephim.concurrent.BookingOperationCoordinator;
import com.ctu.datvephim.concurrent.ConsoleNotificationHandler;
import com.ctu.datvephim.concurrent.NotificationHandler;
import com.ctu.datvephim.concurrent.NotificationType;
import com.ctu.datvephim.model.HoaDon;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.VeXemPhim;
import com.ctu.datvephim.pattern.factory.DatVeNotificationCreator;
import com.ctu.datvephim.pattern.factory.HuyVeNotificationCreator;
import com.ctu.datvephim.pattern.factory.NotificationTaskCreator;
import com.ctu.datvephim.pattern.observer.BookingEventPublisher;
import com.ctu.datvephim.pattern.observer.DefaultBookingEventPublisher;
import com.ctu.datvephim.pattern.observer.LoggingBookingListener;
import com.ctu.datvephim.pattern.observer.NotificationBookingListener;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.repository.InMemoryRepository;
import com.ctu.datvephim.service.BookingService;

/**
 * Cấu hình các Bean phục vụ chức năng đặt vé và thông báo chạy nền.
 *
 * Tái sử dụng Repository vé, suất chiếu và {@link BookingOperationCoordinator} từ {@link CoreConfig}.
 * Đọc các thông số cấu hình Worker và hàng đợi từ {@code application.properties} rồi truyền
 * vào {@link BackgroundNotificationService} của tầng Java Core.
 */
@Configuration
public class BookingConfig {

    /**
     * Đăng ký Repository hóa đơn.
     *
     * @return Repository hóa đơn
     */
    @Bean
    public IGenericRepository<HoaDon, String> hoaDonRepository() {
        return new InMemoryRepository<>();
    }

    /**
     * Đăng ký bộ xử lý thông báo tại Console.
     *
     * @return NotificationHandler
     */
    @Bean
    public NotificationHandler notificationHandler() {
        return new ConsoleNotificationHandler();
    }

    /**
     * Tạo dịch vụ xử lý thông báo nền từ các thuộc tính cấu hình {@code app.notification.*}.
     *
     * @param handler bộ xử lý thông báo
     * @param workers số lượng Worker chạy song song (phải lớn hơn 0)
     * @param queueCapacity sức chứa tối đa của hàng đợi thông báo (phải lớn hơn 0)
     * @param enqueueTimeoutMs thời gian chờ tối đa khi hàng đợi đầy tính theo mili-giây (phải lớn hơn 0)
     * @param shutdownTimeoutSeconds thời gian tối đa chờ xử lý hết hàng đợi khi đóng tính theo giây (phải lớn hơn 0)
     * @return BackgroundNotificationService đã cấu hình
     * @throws IllegalArgumentException nếu một thông số cấu hình không lớn hơn 0
     */
    @Bean(destroyMethod = "dongLai")
    public BackgroundNotificationService backgroundNotificationService(
            NotificationHandler handler,
            @Value("${app.notification.workers:2}") int workers,
            @Value("${app.notification.queue-capacity:100}") int queueCapacity,
            @Value("${app.notification.enqueue-timeout-ms:1000}") long enqueueTimeoutMs,
            @Value("${app.notification.shutdown-timeout-seconds:30}") long shutdownTimeoutSeconds) {
        if (workers <= 0) {
            throw new IllegalArgumentException("Cấu hình app.notification.workers phải lớn hơn 0!");
        }
        if (queueCapacity <= 0) {
            throw new IllegalArgumentException("Cấu hình app.notification.queue-capacity phải lớn hơn 0!");
        }
        if (enqueueTimeoutMs <= 0) {
            throw new IllegalArgumentException("Cấu hình app.notification.enqueue-timeout-ms phải lớn hơn 0!");
        }
        if (shutdownTimeoutSeconds <= 0) {
            throw new IllegalArgumentException("Cấu hình app.notification.shutdown-timeout-seconds phải lớn hơn 0!");
        }
        return new BackgroundNotificationService(
                handler,
                workers,
                queueCapacity,
                Duration.ofMillis(enqueueTimeoutMs),
                Duration.ofSeconds(shutdownTimeoutSeconds));
    }

    /**
     * Đăng ký Factory tạo thông báo đặt vé.
     *
     * @return DatVeNotificationCreator
     */
    @Bean
    public DatVeNotificationCreator datVeNotificationCreator() {
        return new DatVeNotificationCreator();
    }

    /**
     * Đăng ký Factory tạo thông báo hủy vé.
     *
     * @return HuyVeNotificationCreator
     */
    @Bean
    public HuyVeNotificationCreator huyVeNotificationCreator() {
        return new HuyVeNotificationCreator();
    }

    /**
     * Đăng ký Listener ghi log sự kiện.
     *
     * @return LoggingBookingListener
     */
    @Bean
    public LoggingBookingListener loggingBookingListener() {
        return new LoggingBookingListener();
    }

    /**
     * Kết nối Factory với Listener gửi thông báo nền.
     *
     * @param notificationService dịch vụ thông báo nền
     * @param datVeCreator Factory tạo thông báo đặt vé
     * @param huyVeCreator Factory tạo thông báo hủy vé
     * @return NotificationBookingListener
     */
    @Bean
    public NotificationBookingListener notificationBookingListener(
            BackgroundNotificationService notificationService,
            DatVeNotificationCreator datVeCreator,
            HuyVeNotificationCreator huyVeCreator) {
        Map<NotificationType, NotificationTaskCreator> creators = Map.of(
                NotificationType.DAT_VE_THANH_CONG, datVeCreator,
                NotificationType.HUY_VE, huyVeCreator);
        return new NotificationBookingListener(notificationService, creators);
    }

    /**
     * Đăng ký một Publisher dùng chung cho toàn bộ luồng đặt/hủy vé.
     *
     * @param notificationListener Listener gửi thông báo
     * @param loggingListener Listener ghi log
     * @return BookingEventPublisher
     */
    @Bean
    public BookingEventPublisher bookingEventPublisher(
            NotificationBookingListener notificationListener,
            LoggingBookingListener loggingListener) {
        DefaultBookingEventPublisher publisher = new DefaultBookingEventPublisher();
        publisher.dangKyListener(notificationListener);
        publisher.dangKyListener(loggingListener);
        return publisher;
    }

    /**
     * Đăng ký BookingService và tái sử dụng Repository cùng Coordinator đã có.
     *
     * @param hoaDonRepository Repository hóa đơn
     * @param veRepository Repository vé
     * @param suatChieuRepository Repository suất chiếu
     * @param eventPublisher Publisher phát sự kiện
     * @param bookingOperationCoordinator bộ điều phối khóa đọc/ghi dùng chung
     * @return BookingService
     */
    @Bean
    public BookingService bookingService(
            @Qualifier("hoaDonRepository") IGenericRepository<HoaDon, String> hoaDonRepository,
            @Qualifier("veRepository") IGenericRepository<VeXemPhim, String> veRepository,
            @Qualifier("suatChieuRepository") IGenericRepository<SuatChieu, String> suatChieuRepository,
            BookingEventPublisher eventPublisher,
            BookingOperationCoordinator bookingOperationCoordinator) {
        return new BookingService(
                hoaDonRepository,
                veRepository,
                suatChieuRepository,
                eventPublisher,
                bookingOperationCoordinator);
    }

    /**
     * Khởi động Worker khi ứng dụng đã sẵn sàng.
     *
     * @param notificationService dịch vụ thông báo nền
     * @return ApplicationListener
     */
    @Bean
    public ApplicationListener<ApplicationReadyEvent> backgroundNotificationStarter(
            BackgroundNotificationService notificationService) {
        return event -> notificationService.khoiDong();
    }
}
