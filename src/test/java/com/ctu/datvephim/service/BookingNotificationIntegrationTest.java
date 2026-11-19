package com.ctu.datvephim.service;

import java.util.Map;
import com.ctu.datvephim.concurrent.NotificationType;
import com.ctu.datvephim.pattern.factory.DatVeNotificationCreator;
import com.ctu.datvephim.pattern.factory.HuyVeNotificationCreator;
import com.ctu.datvephim.pattern.factory.NotificationTaskCreator;
import com.ctu.datvephim.pattern.observer.BookingEventPublisher;
import com.ctu.datvephim.pattern.observer.DefaultBookingEventPublisher;
import com.ctu.datvephim.pattern.observer.LoggingBookingListener;
import com.ctu.datvephim.pattern.observer.NotificationBookingListener;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;

import com.ctu.datvephim.concurrent.BackgroundNotificationService;
import com.ctu.datvephim.concurrent.ConsoleNotificationHandler;
import com.ctu.datvephim.model.Ghe;
import com.ctu.datvephim.model.HoaDon;
import com.ctu.datvephim.model.KhachHang;
import com.ctu.datvephim.model.LoaiGhe;
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TrangThaiPhongChieu;
import com.ctu.datvephim.model.TrangThaiSuatChieu;
import com.ctu.datvephim.model.TrangThaiTaiKhoan;
import com.ctu.datvephim.model.VeXemPhim;
import com.ctu.datvephim.repository.IGenericRepository;

/**
 * Kiểm thử tích hợp luồng đặt vé với dịch vụ xử lý thông báo nền.
 * Sử dụng Repository mock để tập trung kiểm tra BookingService, BackgroundNotificationService và ConsoleNotificationHandler hoạt động cùng nhau.
 */
@DisplayName("Booking Notification Integration Test")
class BookingNotificationIntegrationTest {

    @Test
    @DisplayName("Đặt vé thành công - 3 Worker xử lý và Console hiển thị thông báo")
    void datVeThanhCong_ThongBaoDuocWorkerXuLyVaInRaConsole() throws Exception {
        IGenericRepository<HoaDon, String> hoaDonRepository = mock(IGenericRepository.class);
        IGenericRepository<VeXemPhim, String> veRepository = mock(IGenericRepository.class);
        IGenericRepository<SuatChieu, String> suatChieuRepository = mock(IGenericRepository.class);
        KhachHang khachHang = new KhachHang("KH01", "hash", TrangThaiTaiKhoan.HOAT_DONG,
                "Nguyen Van A", "a@example.com", "0901234567", LocalDate.of(2000, 1, 1), "CT", "Nam");
        Phim phim = new Phim("P01", "Phim A", LocalDate.of(2025, 1, 1), 120, "Dao dien", "VN", "", null, List.of(), List.of(), true);
        PhongChieu phong = new PhongChieu(
        	    "PC01",
        	    "Phong 1",
        	    TrangThaiPhongChieu.HOAT_DONG
        	);
        Ghe ghe = new Ghe("A1", "A1", LoaiGhe.GHE_THUONG, phong, BigDecimal.ZERO);
        phong.themGhe(ghe);
        SuatChieu suatChieu = new SuatChieu("SC01", LocalDateTime.now().plusDays(2), LocalDateTime.now().plusDays(2).plusHours(2),
                BigDecimal.valueOf(60000), phong, TrangThaiSuatChieu.SAP_CHIEU, phim);
        when(suatChieuRepository.findById("SC01")).thenReturn(Optional.of(suatChieu));
        when(veRepository.findAllBy(ArgumentMatchers.<Predicate<? super VeXemPhim>>any())).thenAnswer(invocation -> List.of());

        ByteArrayOutputStream consoleOutput = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        PrintStream capturedOut = new PrintStream(consoleOutput, true, StandardCharsets.UTF_8);
        BackgroundNotificationService notificationService =
                new BackgroundNotificationService(new ConsoleNotificationHandler(), 3, 100);
        // Bảng tra cứu: loại sự kiện -> Creator tạo thông báo tương ứng
        Map<NotificationType, NotificationTaskCreator> creators = Map.of(
                NotificationType.DAT_VE_THANH_CONG, new DatVeNotificationCreator(),
                NotificationType.HUY_VE, new HuyVeNotificationCreator());

        // Publisher + đăng ký Listener gửi thông báo
        BookingEventPublisher eventPublisher = new DefaultBookingEventPublisher();
        eventPublisher.dangKyListener(new NotificationBookingListener(notificationService, creators));
        try {
            System.setOut(capturedOut);
            notificationService.khoiDong();
            BookingService bookingService = new BookingService(
                    hoaDonRepository, veRepository, suatChieuRepository, eventPublisher);
            HoaDon hoaDon = bookingService.taoDonDatVe(khachHang, "SC01", List.of("A1"));
            assertNotNull(hoaDon);
            assertEquals(1, hoaDon.getSoLuongVe());
            verify(hoaDonRepository).save(eq(hoaDon.getMaHoaDon()), same(hoaDon));
            // Đóng dịch vụ sẽ chờ các Worker xử lý hết tác vụ đã tiếp nhận.
            notificationService.dongLai();
            String output = consoleOutput.toString(StandardCharsets.UTF_8);
            assertTrue(output.contains("ĐANG XỬ LÝ THÔNG BÁO"));
            assertTrue(output.contains(hoaDon.getMaHoaDon()));
            assertTrue(output.contains(khachHang.getEmail()));
            assertTrue(output.contains("DAT_VE_THANH_CONG"));
        } finally {
            notificationService.dongLai();
            System.setOut(originalOut);
            capturedOut.close();
        }
    }
}
