package com.ctu.datvephim.concurrent;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Kiểm thử chuyên sâu vòng đời và xử lý đồng thời của {@link BackgroundNotificationService} (J01..J12).
 *
 * Sử dụng {@link CountDownLatch}, {@link CyclicBarrier} và {@link ExecutorService} có kiểm soát
 * để tái hiện chính xác các điểm xen ngang mà không phụ thuộc vào {@code Thread.sleep}.
 */
@DisplayName("Notification Lifecycle Concurrency Test (BE-06: J01..J12)")
@Timeout(value = 30, unit = TimeUnit.SECONDS)
class NotificationLifecycleConcurrencyTest {

    private final List<BackgroundNotificationService> services = new ArrayList<>();
    private final List<ExecutorService> pools = new ArrayList<>();

    @AfterEach
    void tearDown() {
        for (BackgroundNotificationService service : services) {
            try {
                service.dongLai();
            } catch (RuntimeException ignored) {
            }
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
                "khach@example.com",
                "Thông báo " + id);
    }

    /**
     * ExecutorService bọc bên ngoài cho phép đếm số lần execute() và tạm dừng có kiểm soát
     * ngay giữa quá trình gửi các Worker trong khoiDong().
     */
    private static final class ControlledExecutor extends AbstractExecutorService {
        private final ExecutorService delegate;
        final AtomicInteger executeCount = new AtomicInteger(0);
        private final int pauseAtWorkerIndex;
        final CountDownLatch reachedPausePoint = new CountDownLatch(1);
        final CountDownLatch allowContinue = new CountDownLatch(1);
        private final int failAtWorkerIndex;

        ControlledExecutor(ExecutorService delegate, int pauseAtWorkerIndex, int failAtWorkerIndex) {
            this.delegate = delegate;
            this.pauseAtWorkerIndex = pauseAtWorkerIndex;
            this.failAtWorkerIndex = failAtWorkerIndex;
        }

        @Override
        public void execute(Runnable command) {
            int current = executeCount.incrementAndGet();
            if (current == pauseAtWorkerIndex) {
                reachedPausePoint.countDown();
                try {
                    allowContinue.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            if (current == failAtWorkerIndex) {
                throw new RejectedExecutionException("Lỗi giả lập khi gửi Worker thứ " + current);
            }
            delegate.execute(command);
        }

        @Override
        public void shutdown() {
            delegate.shutdown();
        }

        @Override
        public List<Runnable> shutdownNow() {
            return delegate.shutdownNow();
        }

        @Override
        public boolean isShutdown() {
            return delegate.isShutdown();
        }

        @Override
        public boolean isTerminated() {
            return delegate.isTerminated();
        }

        @Override
        public boolean awaitTermination(long timeout, TimeUnit unit) throws InterruptedException {
            return delegate.awaitTermination(timeout, unit);
        }
    }

    @Test
    @DisplayName("J01, J02, J03: Nhiều luồng gọi khoiDong() đồng thời chỉ gửi đúng số Worker cấu hình")
    void j01_j02_j03_nhieuLuongKhoiDongDongThoi_chiKhoiChayMotLan() throws Exception {
        int soWorker = 3;
        int soLuongGoi = 8;
        ControlledExecutor controlled = new ControlledExecutor(trackPool(soWorker), -1, -1);
        BackgroundNotificationService service = trackService(new BackgroundNotificationService(
                t -> { },
                soWorker,
                20,
                Duration.ofMillis(500),
                Duration.ofSeconds(5),
                Duration.ofSeconds(1),
                controlled));

        assertEquals(NotificationServiceState.NEW, service.getTrangThai());

        ExecutorService callers = trackPool(soLuongGoi);
        CyclicBarrier barrier = new CyclicBarrier(soLuongGoi);
        List<Future<Void>> futures = new ArrayList<>();
        for (int i = 0; i < soLuongGoi; i++) {
            futures.add(callers.submit(() -> {
                barrier.await(5, TimeUnit.SECONDS);
                service.khoiDong();
                return null;
            }));
        }

        for (Future<Void> f : futures) {
            f.get(5, TimeUnit.SECONDS);
        }

        // Gọi lặp thêm lần nữa vẫn an toàn (J02)
        service.khoiDong();

        assertEquals(NotificationServiceState.RUNNING, service.getTrangThai());
        assertEquals(soWorker, controlled.executeCount.get(),
                "Chỉ được phép gửi đúng số lượng Worker đã cấu hình vào ExecutorService");
    }

    @Test
    @DisplayName("J04 (Điểm xen ngang có kiểm soát): dongLai() gọi đúng lúc khoiDong() đang gửi dở Worker không gây RejectedExecutionException")
    void j04_khoiDongXenNgangDongLai_khongNemRejectedExecutionException() throws Exception {
        int soWorker = 3;
        ControlledExecutor controlled = new ControlledExecutor(trackPool(soWorker), 1, -1);
        BackgroundNotificationService service = trackService(new BackgroundNotificationService(
                t -> { },
                soWorker,
                20,
                Duration.ofMillis(500),
                Duration.ofSeconds(5),
                Duration.ofSeconds(1),
                controlled));

        ExecutorService runner = trackPool(2);
        CountDownLatch dongLaiBatDau = new CountDownLatch(1);

        Future<Void> startFuture = runner.submit(() -> {
            service.khoiDong();
            return null;
        });

        // Chờ khoiDong() đang giữ khóa vòng đời và dừng ở Worker thứ 1
        assertTrue(controlled.reachedPausePoint.await(5, TimeUnit.SECONDS));

        Future<Void> stopFuture = runner.submit(() -> {
            dongLaiBatDau.countDown();
            service.dongLai();
            return null;
        });

        assertTrue(dongLaiBatDau.await(5, TimeUnit.SECONDS));
        // Nhả cho khoiDong() gửi nốt Worker 2 và 3
        controlled.allowContinue.countDown();

        assertDoesNotThrow(() -> startFuture.get(5, TimeUnit.SECONDS),
                "khoiDong() không được ném RejectedExecutionException khi dongLai() gọi đồng thời");
        assertDoesNotThrow(() -> stopFuture.get(5, TimeUnit.SECONDS));

        assertEquals(soWorker, controlled.executeCount.get());
        assertEquals(NotificationServiceState.TERMINATED, service.getTrangThai());
        assertFalse(service.isDangNhanTacVu());
    }

    @Test
    @DisplayName("J04 (Đua trực tiếp nhiều vòng): khoiDong() và dongLai() xuất phát cùng lúc luôn kết thúc ở TERMINATED")
    void j04_duaDongThoiKhoiDongVaDongLaiNhieuVong() throws Exception {
        ExecutorService runner = trackPool(2);

        for (int round = 0; round < 20; round++) {
            BackgroundNotificationService service = trackService(
                    new BackgroundNotificationService(t -> { }, 2, 10, Duration.ofSeconds(3)));
            CyclicBarrier barrier = new CyclicBarrier(2);
            AtomicReference<Throwable> unexpectedError = new AtomicReference<>();

            Future<?> fStart = runner.submit(() -> {
                try {
                    barrier.await(5, TimeUnit.SECONDS);
                    service.khoiDong();
                } catch (IllegalStateException expectedWhenStopWins) {
                    // Hợp lệ nếu dongLai() chiếm khóa vòng đời trước khoiDong()
                } catch (Throwable ex) {
                    unexpectedError.set(ex);
                }
            });

            Future<?> fStop = runner.submit(() -> {
                try {
                    barrier.await(5, TimeUnit.SECONDS);
                    service.dongLai();
                } catch (Throwable ex) {
                    unexpectedError.set(ex);
                }
            });

            fStart.get(5, TimeUnit.SECONDS);
            fStop.get(5, TimeUnit.SECONDS);

            if (unexpectedError.get() != null) {
                throw new AssertionError("Phát sinh ngoại lệ ngoài dự kiến ở vòng " + round, unexpectedError.get());
            }
            assertEquals(NotificationServiceState.TERMINATED, service.getTrangThai());
            assertFalse(service.isDangNhanTacVu());
        }
    }

    @Test
    @DisplayName("3.2.C: Nếu gửi Worker thất bại giữa chừng, dịch vụ thu hồi Worker đã gửi và không báo RUNNING")
    void khoiDongLoiGiuaChung_khongBaoRunningGiaTao() {
        ControlledExecutor controlled = new ControlledExecutor(trackPool(3), -1, 2);
        BackgroundNotificationService service = trackService(new BackgroundNotificationService(
                t -> { },
                3,
                10,
                Duration.ofMillis(500),
                Duration.ofSeconds(2),
                Duration.ofSeconds(1),
                controlled));

        assertThrows(RejectedExecutionException.class, service::khoiDong);
        assertTrue(service.getTrangThai() == NotificationServiceState.SHUTTING_DOWN
                || service.getTrangThai() == NotificationServiceState.TERMINATED);
        assertFalse(service.isDangNhanTacVu());
        assertTrue(controlled.isShutdown());
    }

    @Test
    @DisplayName("J05, J06, J07, J09: Đóng trực tiếp từ NEW, từ chối gửi mới và từ chối khởi động lại")
    void j05_j06_j07_j09_dongTuNewVaTuChoiKhoiDongLai() throws Exception {
        BackgroundNotificationService service = trackService(
                new BackgroundNotificationService(t -> { }, 2, 5, Duration.ofSeconds(2)));

        // J06: Cho phép gửi tác vụ khi đang ở trạng thái NEW
        service.guiThongBao(task("N1"));
        service.guiThongBao(task("N2"));
        assertEquals(2, service.demSoTacVuDangCho());
        assertEquals(NotificationServiceState.NEW, service.getTrangThai());

        // J05: Đóng trực tiếp dịch vụ chưa từng khởi động
        service.dongLai();
        assertEquals(NotificationServiceState.TERMINATED, service.getTrangThai());
        assertEquals(0, service.demSoTacVuDangCho());

        // J07 & J09: Không nhận tác vụ mới và không cho khởi động lại
        assertThrows(IllegalStateException.class, () -> service.guiThongBao(task("N3")));
        assertThrows(IllegalStateException.class, service::khoiDong);
    }

    @Test
    @DisplayName("J08 & J10: Nhiều luồng gọi dongLai() đồng thời cùng chờ Worker xử lý hết tác vụ đã nhận")
    void j08_j10_nhieuLuongDongLaiDongThoi_choWorkerXuLyHet() throws Exception {
        CountDownLatch workerDangXuLy = new CountDownLatch(1);
        CountDownLatch choPhepHoanTat = new CountDownLatch(1);
        AtomicInteger daXuLy = new AtomicInteger(0);

        BackgroundNotificationService service = trackService(new BackgroundNotificationService(
                t -> {
                    workerDangXuLy.countDown();
                    choPhepHoanTat.await(5, TimeUnit.SECONDS);
                    daXuLy.incrementAndGet();
                },
                1,
                10,
                Duration.ofSeconds(5)));

        service.khoiDong();
        service.guiThongBao(task("T1"));
        service.guiThongBao(task("T2"));
        service.guiThongBao(task("T3"));
        assertTrue(workerDangXuLy.await(5, TimeUnit.SECONDS));

        int soLuongDong = 4;
        ExecutorService closers = trackPool(soLuongDong);
        CyclicBarrier barrier = new CyclicBarrier(soLuongDong);
        AtomicBoolean coLuongKetThucSom = new AtomicBoolean(false);
        AtomicBoolean daMoCong = new AtomicBoolean(false);

        List<Future<Void>> futures = new ArrayList<>();
        for (int i = 0; i < soLuongDong; i++) {
            futures.add(closers.submit(() -> {
                barrier.await(5, TimeUnit.SECONDS);
                service.dongLai();
                if (!daMoCong.get()) {
                    coLuongKetThucSom.set(true);
                }
                return null;
            }));
        }

        // Chờ đến khi trạng thái chuyển sang SHUTTING_DOWN
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (service.getTrangThai() == NotificationServiceState.RUNNING && System.nanoTime() < deadline) {
            Thread.yield();
        }
        assertEquals(NotificationServiceState.SHUTTING_DOWN, service.getTrangThai());

        // Mở cổng cho Worker xử lý hết T1, T2, T3
        daMoCong.set(true);
        choPhepHoanTat.countDown();

        for (Future<Void> f : futures) {
            f.get(5, TimeUnit.SECONDS);
        }

        assertFalse(coLuongKetThucSom.get(), "Không luồng dongLai() nào được kết thúc trước khi Worker hoàn tất");
        assertEquals(3, daXuLy.get());
        assertEquals(0, service.demSoTacVuDangCho());
        assertEquals(NotificationServiceState.TERMINATED, service.getTrangThai());
    }

    @Test
    @DisplayName("J11 & 3.2.D: Handler không phản hồi tín hiệu ngắt thì giữ trạng thái SHUTTING_DOWN, không báo TERMINATED giả tạo")
    void j11_handlerKhongPhanHoiInterrupt_khongBaoTerminatedGiaTao() throws Exception {
        CountDownLatch daVaoHandler = new CountDownLatch(1);
        CountDownLatch giaiPhongCuoiTest = new CountDownLatch(1);

        BackgroundNotificationService service = trackService(new BackgroundNotificationService(
                t -> {
                    daVaoHandler.countDown();
                    // Giả lập handler ngoan cố bỏ qua tín hiệu ngắt cho đến khi test dọn dẹp
                    boolean interrupted = false;
                    while (true) {
                        try {
                            if (giaiPhongCuoiTest.await(5, TimeUnit.SECONDS)) {
                                break;
                            }
                        } catch (InterruptedException e) {
                            interrupted = true;
                        }
                    }
                    if (interrupted) {
                        Thread.currentThread().interrupt();
                    }
                },
                1,
                5,
                Duration.ofMillis(200),
                Duration.ofMillis(80),
                Duration.ofMillis(80),
                null));

        try {
            service.khoiDong();
            service.guiThongBao(task("STUCK"));
            service.guiThongBao(task("QUEUED"));
            assertTrue(daVaoHandler.await(5, TimeUnit.SECONDS));

            service.dongLai();

            // Worker chưa kết thúc nên tuyệt đối không được báo TERMINATED giả tạo
            assertEquals(NotificationServiceState.SHUTTING_DOWN, service.getTrangThai());
            assertEquals(0, service.demSoTacVuDangCho(), "Tác vụ còn tồn trong hàng đợi phải được thu dọn");
        } finally {
            giaiPhongCuoiTest.countDown();
        }

        // Sau khi handler thoát, gọi lại dongLai() phải xác lập TERMINATED
        service.dongLai();
        assertEquals(NotificationServiceState.TERMINATED, service.getTrangThai());
    }

    @Test
    @DisplayName("J12: Luồng phụ đang chờ dongLai() bị interrupt sẽ khôi phục cờ ngắt và thoát ngay")
    void j12_luongPhuChoDongLaiBiNgat_khoiPhucCoNgat() throws Exception {
        CountDownLatch daVaoHandler = new CountDownLatch(1);
        CountDownLatch moHandler = new CountDownLatch(1);

        BackgroundNotificationService service = trackService(new BackgroundNotificationService(
                t -> {
                    daVaoHandler.countDown();
                    moHandler.await(5, TimeUnit.SECONDS);
                },
                1,
                5,
                Duration.ofSeconds(5)));

        service.khoiDong();
        service.guiThongBao(task("T1"));
        assertTrue(daVaoHandler.await(5, TimeUnit.SECONDS));

        ExecutorService pool = trackPool(1);
        Future<?> mainCloser = pool.submit((Callable<Void>) () -> {
            service.dongLai();
            return null;
        });

        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (service.getTrangThai() != NotificationServiceState.SHUTTING_DOWN
                && System.nanoTime() < deadline) {
            Thread.yield();
        }

        AtomicBoolean coNgatDuocKhoiPhuc = new AtomicBoolean(false);
        CountDownLatch secondEntered = new CountDownLatch(1);
        Thread secondCloser = new Thread(() -> {
            secondEntered.countDown();
            service.dongLai();
            coNgatDuocKhoiPhuc.set(Thread.currentThread().isInterrupted());
        }, "test-second-closer");

        try {
            secondCloser.start();
            assertTrue(secondEntered.await(5, TimeUnit.SECONDS));
            long waitDeadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
            while (secondCloser.getState() != Thread.State.WAITING
                    && System.nanoTime() < waitDeadline) {
                Thread.yield();
            }

            secondCloser.interrupt();
            secondCloser.join(5000);
            assertFalse(secondCloser.isAlive());
            assertTrue(coNgatDuocKhoiPhuc.get(), "Luồng chờ dongLai() bị ngắt phải giữ cờ interrupt");
        } finally {
            moHandler.countDown();
            mainCloser.get(5, TimeUnit.SECONDS);
        }
    }
}
