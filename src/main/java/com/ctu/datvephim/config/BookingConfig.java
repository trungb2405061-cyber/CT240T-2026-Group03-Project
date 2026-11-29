package com.ctu.datvephim.config;

import java.util.Map;

import org.springframework.beans.factory.annotation.Qualifier;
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
 * Cấu hình các Bean phục vụ chức năng đặt vé và thông báo.
 *
 * Tái sử dụng Repository vé và suất chiếu từ CoreConfig.
 * Chỉ đăng ký thêm Repository hóa đơn.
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
     * Tạo dịch vụ xử lý thông báo nền.
     *
     * @param handler bộ xử lý thông báo
     * @return BackgroundNotificationService
     */
    @Bean(destroyMethod = "dongLai")
    public BackgroundNotificationService backgroundNotificationService(NotificationHandler handler) {
        return new BackgroundNotificationService(handler, 2, 100);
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
        return new NotificationBookingListener(notificationService,creators);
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
        DefaultBookingEventPublisher publisher =new DefaultBookingEventPublisher();
        publisher.dangKyListener(notificationListener);
        publisher.dangKyListener(loggingListener);
        return publisher;
    }
    /**
     * Đăng ký BookingService và tái sử dụng Repository đã có.
     *
     * @param hoaDonRepository Repository hóa đơn
     * @param veRepository Repository vé
     * @param suatChieuRepository Repository suất chiếu
     * @param eventPublisher Publisher phát sự kiện
     * @return BookingService
     */
    @Bean
    public BookingService bookingService(
            @Qualifier("hoaDonRepository")
            IGenericRepository<HoaDon, String> hoaDonRepository,
            @Qualifier("veRepository")
            IGenericRepository<VeXemPhim, String> veRepository,
            @Qualifier("suatChieuRepository")
            IGenericRepository<SuatChieu, String> suatChieuRepository,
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
    public ApplicationListener<ApplicationReadyEvent>
            backgroundNotificationStarter(BackgroundNotificationService notificationService) {
        return event -> notificationService.khoiDong();
    }
}