package com.ctu.datvephim.concurrent;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.ctu.datvephim.exception.SeatUnavailableException;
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
import com.ctu.datvephim.pattern.factory.DatVeNotificationCreator;
import com.ctu.datvephim.pattern.factory.HuyVeNotificationCreator;
import com.ctu.datvephim.pattern.factory.NotificationTaskCreator;
import com.ctu.datvephim.pattern.observer.DefaultBookingEventPublisher;
import com.ctu.datvephim.pattern.observer.NotificationBookingListener;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.repository.InMemoryRepository;
import com.ctu.datvephim.service.BookingService;

/**
 * Kiểm thử hàng đợi Producer - Consumer, log nguyên tử và phối hợp Design Pattern (J13..J34).
 */
@DisplayName("Notification Queue, Log & Pattern Concurrency Test (J13..J34)")
@Timeout(value = 30, unit = TimeUnit.SECONDS)
class NotificationQueueConcurrencyTest {

    private final List<BackgroundNotificationService> services = new ArrayList<>();
    private final List<ExecutorService> pools = new ArrayList<>();

    @AfterEach
    void tearDown() {
        for (BackgroundNotificationService service : services) {
            service.dongLai();
        }
        for (ExecutorService pool : pools) {
            pool.shutdownNow();
        }
        services.clear();
        pools.clear();
    }

    private ExecutorService trackPool(int threads) {
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        pools.add(pool);
        return pool;
    }

    private BackgroundNotificationService trackService(BackgroundNotificationService service) {
        services.add(service);
        return service;
    }

    private static NotificationTask task(String id) {
        return new NotificationTask(
                id,
                NotificationType.DAT_VE_THANH_CONG,
                "HD-" + id,
                "khach." + id + "@example.com",
                "Nội dung thông báo " + id);
    }

    @Test
    @DisplayName("J15 & J16: Hàng đợi đầy bằng CountDownLatch không vượt sức chứa và từ chối sau timeout cấu hình")
    void j15_j16_hangDoiDay_khongVuotSucChuaVaTuChoiDungTimeout() throws Exception {
        CountDownLatch workerBatDau = new CountDownLatch(1);
        CountDownLatch moCongWorker = new CountDownLatch(1);
        Set<String> daXuLy = ConcurrentHashMap.newKeySet();
        CountDownLatch xuLyDuBaTacVu = new CountDownLatch(3);

        BackgroundNotificationService service = trackService(new BackgroundNotificationService(
                t -> {
                    workerBatDau.countDown();
                    moCongWorker.await(5, TimeUnit.SECONDS);
                    daXuLy.add(t.getMaTacVu());
                    xuLyDuBaTacVu.countDown();
                },
                1,
                2,
                Duration.ofMillis(120),
                Duration.ofSeconds(5)));

        service.khoiDong();
        // T1 vào Worker và bị giữ lại
        service.guiThongBao(task("T1"));
        assertTrue(workerBatDau.await(5, TimeUnit.SECONDS));

        // T2 và T3 lấp đầy hàng đợi sức chứa 2
        service.guiThongBao(task("T2"));
        service.guiThongBao(task("T3"));
        assertEquals(2, service.demSoTacVuDangCho());

        // T4 vượt quá sức chứa và hết timeout 120ms -> bị từ chối rõ ràng
        assertThrows(IllegalStateException.class, () -> service.guiThongBao(task("T4")));
        assertEquals(2, service.demSoTacVuDangCho(), "Số tác vụ chờ không được vượt quá sức chứa 2");

        // Giải phóng Worker -> xử lý đúng T1, T2, T3
        moCongWorker.countDown();
        assertTrue(xuLyDuBaTacVu.await(5, TimeUnit.SECONDS));
        service.dongLai();

        assertEquals(Set.of("T1", "T2", "T3"), daXuLy);
        assertEquals(NotificationServiceState.TERMINATED, service.getTrangThai());
    }

    @Test
    @DisplayName("J18 (Cạnh tranh đóng cưỡng bức): Producer đang chờ hàng đợi đầy khi Worker dừng không để lọt tác vụ mồ côi")
    void j18_producerChoHangDoiDayKhiDongCuongBuc_khongDeLotTacVuMoCoi() throws Exception {
        CountDownLatch workerBatDau = new CountDownLatch(1);
        BackgroundNotificationService service = trackService(new BackgroundNotificationService(
                t -> {
                    workerBatDau.countDown();
                    // Chờ cho đến khi bị shutdownNow() ngắt
                    Thread.sleep(10_000);
                },
                1,
                1,
                Duration.ofSeconds(2),
                Duration.ofMillis(100),
                Duration.ofSeconds(2),
                null));

        service.khoiDong();
        service.guiThongBao(task("T1"));
        assertTrue(workerBatDau.await(5, TimeUnit.SECONDS));
        service.guiThongBao(task("T2")); // Hàng đợi (capacity=1) đầy

        CountDownLatch producerEntered = new CountDownLatch(1);
        AtomicReference<Throwable> producerError = new AtomicReference<>();
        Thread producer = new Thread(() -> {
            producerEntered.countDown();
            try {
                service.guiThongBao(task("T3"));
            } catch (Throwable ex) {
                producerError.set(ex);
            }
        }, "producer-during-forced-shutdown");

        producer.start();
        assertTrue(producerEntered.await(5, TimeUnit.SECONDS));
        long waitDeadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
        while (producer.getState() != Thread.State.TIMED_WAITING
                && producer.getState() != Thread.State.WAITING
                && System.nanoTime() < waitDeadline) {
            Thread.yield();
        }

        // Đóng dịch vụ: sau 100ms Worker bị ngắt và hàng đợi được dọn
        service.dongLai();
        producer.join(5000);

        assertFalse(producer.isAlive());
        assertEquals(0, service.demSoTacVuDangCho(),
                "Không được còn bất kỳ tác vụ nào bị bỏ quên trong hàng đợi sau khi dịch vụ đã đóng");
        assertEquals(NotificationServiceState.TERMINATED, service.getTrangThai());
        if (producerError.get() != null) {
            assertTrue(producerError.get() instanceof IllegalStateException);
        }
    }

    @Test
    @DisplayName("J22: ConsoleNotificationHandler từ chối null và nhiều Worker ghi song song không bị trộn dòng")
    void j22_consoleNotificationHandler_khongTronDongKhiNhieuWorkerGhiSongSong() throws Exception {
        ConsoleNotificationHandler consoleHandler = new ConsoleNotificationHandler();
        assertThrows(IllegalArgumentException.class, () -> consoleHandler.xuLy(null));

        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        PrintStream captureOut = new PrintStream(buffer, true, StandardCharsets.UTF_8);

        int soTacVu = 40;
        BackgroundNotificationService service = trackService(
                new BackgroundNotificationService(consoleHandler, 4, 50, Duration.ofSeconds(5)));

        try {
            System.setOut(captureOut);
            service.khoiDong();

            ExecutorService producers = trackPool(4);
            CyclicBarrier barrier = new CyclicBarrier(4);
            List<Future<Void>> futures = new ArrayList<>();
            for (int p = 0; p < 4; p++) {
                final int base = p * 10;
                futures.add(producers.submit(() -> {
                    barrier.await(5, TimeUnit.SECONDS);
                    for (int i = 1; i <= 10; i++) {
                        service.guiThongBao(task("LOG-" + (base + i)));
                    }
                    return null;
                }));
            }
            for (Future<Void> f : futures) {
                f.get(5, TimeUnit.SECONDS);
            }
            service.dongLai();
        } finally {
            System.setOut(originalOut);
            captureOut.close();
        }

        String rawOutput = buffer.toString(StandardCharsets.UTF_8);
        List<String> lines = rawOutput.lines().toList();
        // Mỗi khối thông báo gồm đúng 9 dòng liền nhau
        assertEquals(soTacVu * 9, lines.size(), "Tổng số dòng Console phải bằng đúng 9 dòng * số thông báo");

        Set<String> seenTasks = ConcurrentHashMap.newKeySet();
        for (int offset = 0; offset < lines.size(); offset += 9) {
            assertEquals("================================", lines.get(offset));
            assertEquals("ĐANG XỬ LÝ THÔNG BÁO", lines.get(offset + 1));
            assertEquals("================================", lines.get(offset + 2));
            assertTrue(lines.get(offset + 3).startsWith("Mã tác vụ: LOG-"));
            String maTacVu = lines.get(offset + 3).substring("Mã tác vụ: ".length());
            seenTasks.add(maTacVu);
            assertEquals("Loại: DAT_VE_THANH_CONG", lines.get(offset + 4));
            assertEquals("Mã hóa đơn: HD-" + maTacVu, lines.get(offset + 5));
            assertEquals("Người nhận: khach." + maTacVu + "@example.com", lines.get(offset + 6));
            assertEquals("Nội dung: Nội dung thông báo " + maTacVu, lines.get(offset + 7));
            assertEquals("================================", lines.get(offset + 8));
        }
        assertEquals(soTacVu, seenTasks.size());
    }

    @Test
    @DisplayName("J20, J30..J34: Hàng đợi đầy không làm mất đơn đặt vé; phát sự kiện sau khi nhả khóa và không đọc lại Model mutable")
    void j20_j30_den_j34_phoiHopBookingObserverFactoryVaProducerConsumer() throws Exception {
        IGenericRepository<HoaDon, String> hoaDonRepo = new InMemoryRepository<>();
        IGenericRepository<VeXemPhim, String> veRepo = new InMemoryRepository<>();
        IGenericRepository<SuatChieu, String> suatRepo = new InMemoryRepository<>();
        BookingOperationCoordinator coordinator = new BookingOperationCoordinator();

        KhachHang kh1 = new KhachHang(
                "KH01", "hash-bi-mat", TrangThaiTaiKhoan.HOAT_DONG,
                "Nguyen Van A", "ban-dau@example.com", "0901234567",
                LocalDate.of(2000, 1, 1), "Can Tho", "Nam");
        KhachHang kh2 = new KhachHang(
                "KH02", "hash-bi-mat-2", TrangThaiTaiKhoan.HOAT_DONG,
                "Tran Thi B", "khach2@example.com", "0909876543",
                LocalDate.of(2001, 2, 2), "Can Tho", "Nu");

        Phim phim = new Phim(
                "P01", "Phim Test", LocalDate.of(2026, 1, 1), 120,
                "Dao Dien", "VN", "", null, List.of(), List.of(), true);
        PhongChieu phong = new PhongChieu("PC01", "Phong 1", TrangThaiPhongChieu.HOAT_DONG);
        phong.themGhe(new Ghe("A1", "A1", LoaiGhe.GHE_THUONG, phong, BigDecimal.ZERO));
        phong.themGhe(new Ghe("A2", "A2", LoaiGhe.GHE_THUONG, phong, BigDecimal.ZERO));
        phong.themGhe(new Ghe("A3", "A3", LoaiGhe.GHE_THUONG, phong, BigDecimal.ZERO));

        LocalDateTime batDau = LocalDateTime.now().plusDays(2);
        SuatChieu sc = new SuatChieu(
                "SC01", batDau, batDau.plusHours(2),
                BigDecimal.valueOf(80000), phong, TrangThaiSuatChieu.SAP_CHIEU, phim);
        suatRepo.save("SC01", sc);

        CountDownLatch chanWorker = new CountDownLatch(1);
        CountDownLatch workerNhanTacVuDau = new CountDownLatch(1);
        List<NotificationTask> cacTacVuDaXuLy = new java.util.concurrent.CopyOnWriteArrayList<>();

        // Hàng đợi cực nhỏ (capacity = 1, timeout gửi = 60ms) để kiểm tra J20 (hàng đợi đầy)
        BackgroundNotificationService notificationService = trackService(new BackgroundNotificationService(
                t -> {
                    workerNhanTacVuDau.countDown();
                    chanWorker.await(5, TimeUnit.SECONDS);
                    cacTacVuDaXuLy.add(t);
                },
                1,
                1,
                Duration.ofMillis(60),
                Duration.ofSeconds(5)));
        notificationService.khoiDong();

        Map<NotificationType, NotificationTaskCreator> creators = Map.of(
                NotificationType.DAT_VE_THANH_CONG, new DatVeNotificationCreator(),
                NotificationType.HUY_VE, new HuyVeNotificationCreator());

        DefaultBookingEventPublisher publisher = new DefaultBookingEventPublisher();
        AtomicInteger tongSuKien = new AtomicInteger(0);
        AtomicBoolean khongConGiuKhoaNghiepVu = new AtomicBoolean(true);

        // Listener kiểm chứng J33: tại thời điểm phát Observer, mọi khóa phối hợp đã được giải phóng hoàn toàn
        publisher.dangKyListener(event -> {
            tongSuKien.incrementAndGet();
            if (coordinator.getReadHoldCount() > 0 || coordinator.isWriteLockedByCurrentThread()) {
                khongConGiuKhoaNghiepVu.set(false);
            }
            // Nếu khóa đọc/ghi còn bị giữ, chiemKhoaGhi() ngay trên luồng hiện tại sẽ ném lỗi nâng cấp khóa
            try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaGhi()) {
                // Chiếm được Write Lock chứng tỏ Read Lock đã được giải phóng trước khi phát sự kiện
            } catch (RuntimeException ex) {
                khongConGiuKhoaNghiepVu.set(false);
            }
        });
        publisher.dangKyListener(new NotificationBookingListener(notificationService, creators));

        BookingService bookingService = new BookingService(
                hoaDonRepo, veRepo, suatRepo, publisher, coordinator);

        // 1. Đơn 1 (A1): tác vụ thông báo vào Worker và bị chặn lại
        HoaDon don1 = bookingService.taoDonDatVe(kh1, "SC01", List.of("A1"));
        assertTrue(workerNhanTacVuDau.await(5, TimeUnit.SECONDS));

        // J34: Đổi email trên đối tượng KhachHang mutable sau khi đã đặt vé -> NotificationTask của đơn 1 vẫn giữ email cũ
        kh1.setEmail("da-doi-email@example.com");

        // 2. Đơn 2 (A2): làm đầy hàng đợi (capacity=1)
        HoaDon don2 = bookingService.taoDonDatVe(kh2, "SC01", List.of("A2"));

        // 3. Đơn 3 (A3) - J20: hàng đợi đang đầy quá 60ms, thông báo bị từ chối nhưng đặt vé VẪN thành công!
        HoaDon don3 = assertDoesNotThrow(() -> bookingService.taoDonDatVe(kh2, "SC01", List.of("A3")));
        assertTrue(hoaDonRepo.existsById(don3.getMaHoaDon()));
        assertEquals(3, veRepo.count());

        // 4. J32: Đặt trùng ghế A1 thất bại -> KHÔNG phát thêm sự kiện thành công
        assertThrows(SeatUnavailableException.class,
                () -> bookingService.taoDonDatVe(kh2, "SC01", List.of("A1")));
        assertEquals(3, tongSuKien.get(), "Thao tác đặt vé thất bại không được phát sự kiện");

        // Mở cổng cho Worker xử lý thông báo và thử hủy đơn 2 (J31)
        chanWorker.countDown();
        bookingService.huyDonDatVe(don2.getMaHoaDon(), kh2);
        notificationService.dongLai();

        assertEquals(4, tongSuKien.get());
        assertTrue(khongConGiuKhoaNghiepVu.get(),
                "J33: Không được giữ khóa BookingOperationCoordinator hoặc SeatLockManager khi phát Observer");

        // J34: Tác vụ đầu tiên giữ nguyên email tại thời điểm phát sự kiện, không đọc lại Model mutable và không chứa hash
        NotificationTask firstProcessed = cacTacVuDaXuLy.stream()
                .filter(t -> don1.getMaHoaDon().equals(t.getMaHoaDon()))
                .findFirst()
                .orElseThrow();
        assertEquals("ban-dau@example.com", firstProcessed.getEmailNguoiNhan());
        assertFalse(firstProcessed.getNoiDung().contains("hash-bi-mat"));
    }
}
