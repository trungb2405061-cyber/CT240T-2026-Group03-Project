package com.ctu.datvephim.service;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.ctu.datvephim.concurrent.BackgroundNotificationService;
import com.ctu.datvephim.concurrent.NotificationHandler;
import com.ctu.datvephim.concurrent.NotificationTask;
import com.ctu.datvephim.concurrent.NotificationType;
import com.ctu.datvephim.exception.BookingNotAllowedException;
import com.ctu.datvephim.model.Ghe;
import com.ctu.datvephim.model.HoaDon;
import com.ctu.datvephim.model.KhachHang;
import com.ctu.datvephim.model.LoaiGhe;
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TrangThaiHoaDon;
import com.ctu.datvephim.model.TrangThaiPhongChieu;
import com.ctu.datvephim.model.TrangThaiSuatChieu;
import com.ctu.datvephim.model.TrangThaiTaiKhoan;
import com.ctu.datvephim.model.VeXemPhim;
import com.ctu.datvephim.pattern.factory.DatVeNotificationCreator;
import com.ctu.datvephim.pattern.factory.HuyVeNotificationCreator;
import com.ctu.datvephim.pattern.factory.NotificationTaskCreator;
import com.ctu.datvephim.pattern.observer.BookingEvent;
import com.ctu.datvephim.pattern.observer.DefaultBookingEventPublisher;
import com.ctu.datvephim.pattern.observer.NotificationBookingListener;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.repository.InMemoryRepository;

/**
 * Kiểm thử tích hợp Observer Pattern, Factory Method và BackgroundNotificationService khi hủy đơn đặt vé.
 *
 * Sử dụng BookingService và Repository thực tế.
 * Không sử dụng Spring ApplicationContext hoặc Mockito.
 */
@DisplayName("Tich hop Observer, Factory va Worker khi huy don")
class BookingCancellationNotificationIntegrationTest {

    private BackgroundNotificationService notificationService;

    /**
     * Đảm bảo Worker được đóng sau mỗi bài kiểm thử.
     */
    @AfterEach
    void dongWorkerSauMoiTest() {
        if (notificationService != null) {
            notificationService.dongLai();
        }
    }

    /**
     * Chứa các đối tượng phục vụ một bài kiểm thử.
     */
    private record BoiCanh(
            BookingService bookingService,
            KhachHang khachHang,
            CopyOnWriteArrayList<BookingEvent> suKienDaPhat) {
    }

    /**
     * Khởi tạo các Repository, BookingService,
     * Publisher, Listener, Factory và Worker thực tế.
     */
    private BoiCanh taoBoiCanh(NotificationHandler handler)
            throws Exception {

        // 1. Repository độc lập cho mỗi bài test
        IGenericRepository<HoaDon, String> hoaDonRepository =
                new InMemoryRepository<>();

        IGenericRepository<VeXemPhim, String> veRepository =
                new InMemoryRepository<>();

        IGenericRepository<SuatChieu, String> suatChieuRepository =
                new InMemoryRepository<>();

        // 2. Tạo khách hàng hợp lệ
        KhachHang khachHang = new KhachHang(
                "KH01",
                "hash",
                TrangThaiTaiKhoan.HOAT_DONG,
                "Nguyen Van A",
                "a@example.com",
                "0901234567",
                LocalDate.of(2000, 1, 1),
                "Can Tho",
                "Nam");

        // 3. Tạo phim đang kinh doanh
        Phim phim = new Phim(
                "P01",
                "Phim kiem thu",
                LocalDate.of(2025, 1, 1),
                120,
                "Dao dien",
                "Viet Nam",
                "Mo ta",
                null,
                List.of(),
                List.of(),
                true);

        // 4. Tạo phòng chiếu và ghế
        PhongChieu phong = new PhongChieu(
                "PC01",
                "Phong 1",
                TrangThaiPhongChieu.HOAT_DONG);

        Ghe ghe = new Ghe(
                "A1",
                "A1",
                LoaiGhe.GHE_THUONG,
                phong,
                BigDecimal.ZERO);

        phong.themGhe(ghe);

        // 5. Tạo suất chiếu trong tương lai
        LocalDateTime batDau =
                LocalDateTime.now().plusDays(2);

        SuatChieu suat = new SuatChieu(
                "SC01",
                batDau,
                batDau.plusHours(2),
                new BigDecimal("80000"),
                phong,
                TrangThaiSuatChieu.SAP_CHIEU,
                phim);

        suatChieuRepository.save(
                suat.getMaSuatChieu(), suat);

        // 6. Tạo dịch vụ thông báo nền
        notificationService =
                new BackgroundNotificationService(
                        handler,
                        1,
                        20,
                        Duration.ofSeconds(5));

        // 7. Tạo hai Factory Method
        Map<NotificationType, NotificationTaskCreator> creators =
                Map.of(
                    NotificationType.DAT_VE_THANH_CONG,
                    new DatVeNotificationCreator(),

                    NotificationType.HUY_VE,
                    new HuyVeNotificationCreator()
                );

        // 8. Tạo Publisher
        DefaultBookingEventPublisher publisher =
                new DefaultBookingEventPublisher();

        // 9. Listener ghi nhận sự kiện để kiểm thử
        CopyOnWriteArrayList<BookingEvent> suKienDaPhat =
                new CopyOnWriteArrayList<>();

        publisher.dangKyListener(suKienDaPhat::add);

        // 10. Listener chuyển sự kiện thành thông báo
        publisher.dangKyListener(
                new NotificationBookingListener(
                        notificationService, creators));

        // 11. Khởi động Worker
        notificationService.khoiDong();

        // 12. Tạo BookingService dùng Repository thật
        BookingService bookingService = new BookingService(
                hoaDonRepository,
                veRepository,
                suatChieuRepository,
                publisher);

        return new BoiCanh(
                bookingService,
                khachHang,
                suKienDaPhat);
    }

    /**
     * Đếm số sự kiện HUY_VE đã được Publisher phát.
     */
    private long demSuKienHuy(BoiCanh boiCanh) {
        return boiCanh.suKienDaPhat().stream()
                .filter(event ->
                        event.getLoaiSuKien()
                                == NotificationType.HUY_VE)
                .count();
    }

    // =================================================
    // TEST 1: HỦY THÀNH CÔNG - OBSERVER, FACTORY, WORKER
    // =================================================

    @Test
    @DisplayName("Huy don thanh cong: Observer -> Factory -> Worker")
    void huyDonThanhCong_taoThongBaoVaWorkerXuLy()
            throws Exception {

        // Arrange: Chuẩn bị cơ chế ghi nhận thông báo hủy
        CountDownLatch daXuLyHuy = new CountDownLatch(1);

        AtomicReference<NotificationTask> tacVuHuy =
                new AtomicReference<>();

        AtomicInteger soLanXuLyHuy =
                new AtomicInteger();

        BoiCanh boiCanh = taoBoiCanh(task -> {
            if (task.getLoaiThongBao()
                    == NotificationType.HUY_VE) {

                tacVuHuy.set(task);
                soLanXuLyHuy.incrementAndGet();
                daXuLyHuy.countDown();
            }
        });

        // Act 1: Đặt một ghế thành công
        HoaDon don = boiCanh.bookingService().taoDonDatVe(
                boiCanh.khachHang(),
                "SC01",
                List.of("A1"));

        // Ghế đã được đặt
        assertFalse(
                boiCanh.bookingService()
                        .kiemTraGheTrong("SC01", "A1"));

        // Act 2: Hủy đơn
        boiCanh.bookingService().huyDonDatVe(
                don.getMaHoaDon(),
                boiCanh.khachHang());

        // Assert 1: Kiểm tra nghiệp vụ hủy
        assertEquals(
                TrangThaiHoaDon.DA_HUY,
                don.getTrangThai());

        assertTrue(
                don.getDanhSachVe().get(0).kiemTraVeDaHuy());

        assertEquals(
                0,
                don.getTongTien().compareTo(BigDecimal.ZERO));

        // Ghế đã được giải phóng
        assertTrue(
                boiCanh.bookingService()
                        .kiemTraGheTrong("SC01", "A1"));

        // Assert 2: Observer phát đúng một sự kiện HUY_VE
        assertEquals(1, demSuKienHuy(boiCanh));

        // Assert 3: Worker thực sự xử lý thông báo
        assertTrue(
                daXuLyHuy.await(5, TimeUnit.SECONDS),
                "Worker khong xu ly thong bao HUY_VE dung han");

        assertEquals(1, soLanXuLyHuy.get());

        // Assert 4: Factory tạo NotificationTask chính xác
        NotificationTask task = tacVuHuy.get();

        assertNotNull(task);

        assertEquals(
                NotificationType.HUY_VE,
                task.getLoaiThongBao());

        assertEquals(
                don.getMaHoaDon(),
                task.getMaHoaDon());

        assertEquals(
                boiCanh.khachHang().getEmail(),
                task.getEmailNguoiNhan());

        assertTrue(
                task.getNoiDung().contains("hủy vé"));
    }

    // =================================================
    // TEST 2: HỦY THẤT BẠI - KHÔNG PHÁT THÊM SỰ KIỆN
    // =================================================

    @Test
    @DisplayName("Huy don lan hai that bai: khong phat them HUY_VE")
    void huyDonThatBai_khongPhatThemSuKien()
            throws Exception {

        BoiCanh boiCanh = taoBoiCanh(task -> { });

        // Arrange: Tạo đơn hợp lệ
        HoaDon don = boiCanh.bookingService().taoDonDatVe(
                boiCanh.khachHang(),
                "SC01",
                List.of("A1"));

        // Hủy lần đầu thành công
        boiCanh.bookingService().huyDonDatVe(
                don.getMaHoaDon(),
                boiCanh.khachHang());

        assertEquals(1, demSuKienHuy(boiCanh));

        // Act: Cố gắng hủy lại đơn đã hủy
        assertThrows(
                BookingNotAllowedException.class,
                () -> boiCanh.bookingService().huyDonDatVe(
                        don.getMaHoaDon(),
                        boiCanh.khachHang()));

        // Assert: Không phát thêm sự kiện HUY_VE
        assertEquals(1, demSuKienHuy(boiCanh));

        // Trạng thái vẫn là DA_HUY
        assertEquals(
                TrangThaiHoaDon.DA_HUY,
                don.getTrangThai());
    }

    // =================================================
    // TEST 3: WORKER LỖI - KHÔNG ĐẢO NGƯỢC VIỆC HỦY
    // =================================================

    @Test
    @DisplayName("Handler loi: huy don van thanh cong")
    void handlerLoi_huyDonKhongBiDaoNguoc()
            throws Exception {

        CountDownLatch workerDaNhanHuy =
                new CountDownLatch(1);

        // Arrange: Giả lập lỗi trong Handler
        BoiCanh boiCanh = taoBoiCanh(task -> {
            if (task.getLoaiThongBao()
                    == NotificationType.HUY_VE) {

                workerDaNhanHuy.countDown();

                throw new IllegalStateException(
                        "Loi gui thong bao gia lap");
            }
        });

        // Tạo đơn hợp lệ
        HoaDon don = boiCanh.bookingService().taoDonDatVe(
                boiCanh.khachHang(),
                "SC01",
                List.of("A1"));

        // Act: Hủy đơn vẫn phải thành công
        assertDoesNotThrow(
                () -> boiCanh.bookingService().huyDonDatVe(
                        don.getMaHoaDon(),
                        boiCanh.khachHang()));

        // Chờ Worker nhận thông báo hủy
        assertTrue(
                workerDaNhanHuy.await(5, TimeUnit.SECONDS));

        // Assert: Nghiệp vụ đã thành công không bị đảo ngược
        assertEquals(
                TrangThaiHoaDon.DA_HUY,
                don.getTrangThai());

        assertTrue(
                don.getDanhSachVe().get(0).kiemTraVeDaHuy());

        assertTrue(
                boiCanh.bookingService()
                        .kiemTraGheTrong("SC01", "A1"));

        assertEquals(1, demSuKienHuy(boiCanh));
    }
}
