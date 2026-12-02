package com.ctu.datvephim.service;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;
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
import com.ctu.datvephim.model.TrangThaiVe;
import com.ctu.datvephim.model.VeXemPhim;
import com.ctu.datvephim.model.snapshot.BookingSnapshot;
import com.ctu.datvephim.model.snapshot.SeatAvailabilitySnapshot;
import com.ctu.datvephim.pattern.observer.BookingEvent;
import com.ctu.datvephim.pattern.observer.BookingEventListener;
import com.ctu.datvephim.pattern.observer.BookingEventPublisher;
import com.ctu.datvephim.repository.InMemoryRepository;

/** Kiểm thử xen ngang giữa đọc snapshot và nghiệp vụ đặt/hủy vé thuộc TV2. */
class BookingSnapshotConcurrencyTest {
    private static final class CountingPublisher implements BookingEventPublisher {
        private final AtomicInteger eventCount = new AtomicInteger();
        @Override
        public void dangKyListener(BookingEventListener listener) {
        }
        @Override
        public void huyDangKyListener(BookingEventListener listener) {
        }
        @Override
        public void phatSuKien(BookingEvent event) {
            eventCount.incrementAndGet();
        }
        int getEventCount() {
            return eventCount.get();
        }
    }
    /**
     * Repository kiểm thử có điểm dừng để điều khiển
     * chính xác thời điểm xen ngang giữa các luồng.
     */
    private static final class BlockingVeRepository extends InMemoryRepository<VeXemPhim, String> {
        private final AtomicInteger saveAttempts = new AtomicInteger();
        private final AtomicBoolean blockFirstUpdate =new AtomicBoolean(false);
        private volatile int blockSaveAttempt = -1;
        private volatile boolean failBlockedSave;
        private volatile CountDownLatch operationBlocked = new CountDownLatch(1);
        private volatile CountDownLatch allowOperation =new CountDownLatch(1);
        void blockNextUpdate() {
            operationBlocked = new CountDownLatch(1);
            allowOperation = new CountDownLatch(1);
            blockFirstUpdate.set(true);
        }
        void blockSaveAttempt(int attempt, boolean failAfterRelease) {
            operationBlocked = new CountDownLatch(1);
            allowOperation = new CountDownLatch(1);
            saveAttempts.set(0);
            blockSaveAttempt = attempt;
            failBlockedSave = failAfterRelease;
        }
        boolean awaitBlockedOperation() throws InterruptedException {
            return operationBlocked.await(5, TimeUnit.SECONDS);
        }
        void releaseOperation() {
            allowOperation.countDown();
        }
        private void awaitRelease() {
            operationBlocked.countDown();
            try {
                if (!allowOperation.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException( "Quá thời gian chờ giải phóng điểm dừng kiểm thử");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException( "Luồng kiểm thử bị gián đoạn", e);
            }
        }
        @Override
        public void update(String id, VeXemPhim ve) throws EntityNotFoundException {
            super.update(id, ve);
            if (blockFirstUpdate.compareAndSet(true, false)) {
                awaitRelease();
            }
        }
        @Override
        public void save(String id, VeXemPhim ve) throws DuplicateKeyException {
            int attempt = saveAttempts.incrementAndGet();
            if (attempt == blockSaveAttempt) {
                awaitRelease();
                blockSaveAttempt = -1;
                if (failBlockedSave) {
                    throw new IllegalStateException( "Lỗi giả lập tại lần lưu vé thứ hai");
                }
            }

            super.save(id, ve);
        }
    }
    private record Fixture(
        BookingService service,
        InMemoryRepository<HoaDon, String> hoaDonRepository,
        BlockingVeRepository veRepository,
        InMemoryRepository<SuatChieu, String> suatChieuRepository,
        SuatChieu suatChieu,
        KhachHang khachHang,
        CountingPublisher publisher
    ) {}

    private Fixture taoFixture() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "");
        var hoaDonRepository = new InMemoryRepository<HoaDon, String>();
        var veRepository = new BlockingVeRepository();
        var suatChieuRepository = new InMemoryRepository<SuatChieu, String>();
        Phim phim = new Phim(
            "P-" + suffix, "Phim kiểm thử",LocalDate.of(2025, 1, 1),
            120,"Đạo diễn","Việt Nam", "Mô tả", null, List.of(),List.of(),  true);
        PhongChieu phong = new PhongChieu("PC-" + suffix, "Phòng kiểm thử", TrangThaiPhongChieu.HOAT_DONG);
        phong.themGhe(new Ghe( "G01", "A1", LoaiGhe.GHE_THUONG, phong,BigDecimal.ZERO));
        phong.themGhe(new Ghe( "G02", "A2", LoaiGhe.GHE_VIP,phong, new BigDecimal("20000")));
        String maSuat = "SC-" + suffix;
        LocalDateTime batDau = LocalDateTime.now().plusDays(2);
        SuatChieu suat = new SuatChieu(maSuat,batDau,batDau.plusHours(2),new BigDecimal("80000"),phong, TrangThaiSuatChieu.SAP_CHIEU, phim );
        suatChieuRepository.save(maSuat, suat);
        KhachHang khachHang = new KhachHang( "KH-" + suffix,"hash", TrangThaiTaiKhoan.HOAT_DONG, "Khách kiểm thử",
            "test-" + suffix + "@example.com", "0901234567",LocalDate.of(2000, 1, 1), "Cần Thơ", "Nam" );
        CountingPublisher publisher =new CountingPublisher();
        BookingService service = new BookingService( hoaDonRepository,veRepository,suatChieuRepository,publisher);
        return new Fixture( service, hoaDonRepository,veRepository,suatChieuRepository, suat,khachHang, publisher);
    }
    /**
     * Xác nhận luồng đọc đang thực sự chờ khóa,
     * thay vì chỉ chạy sau khi thao tác ghi kết thúc.
     */
    private void assertReaderIsWaiting( AtomicReference<Thread> readerThread)throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
        while (System.nanoTime() < deadline) {
            Thread thread = readerThread.get();
            if (thread != null) {
                Thread.State state = thread.getState();
                if (state == Thread.State.WAITING || state == Thread.State.TIMED_WAITING) {
                    return;
                }
                if (state == Thread.State.TERMINATED) {
                    fail( "Luồng đọc kết thúc trước khi nghiệp vụ ghi được giải phóng" );
                }
            }
 Thread.onSpinWait();
        }
        fail("Luồng đọc không chờ khóa nghiệp vụ như mong đợi");
    }
    // H19
    @Test
    @DisplayName("H19 - Đọc chi tiết hóa đơn không thấy trạng thái trung gian khi hủy")
    void docChiTietDonTrongLucHuyPhaiChoDenKhiHoanTat()throws Exception {
        Fixture f = taoFixture();
        HoaDon don = f.service().taoDonDatVe(
            f.khachHang(),f.suatChieu().getMaSuatChieu(),List.of("G01", "G02"));
        f.veRepository().blockNextUpdate();
        ExecutorService executor = Executors.newFixedThreadPool(2);
        AtomicReference<Thread> readerThread =new AtomicReference<>();
        CountDownLatch readerStarted =new CountDownLatch(1);
        try {
            Future<?> cancelFuture = executor.submit(() -> {
                f.service().huyDonDatVe( don.getMaHoaDon(), f.khachHang());
                return null;
            });
            assertTrue(f.veRepository().awaitBlockedOperation(),"Luồng hủy phải dừng tại lần cập nhật vé đầu tiên" );
            Future<BookingSnapshot> readFuture = executor.submit(() -> {
                    readerThread.set(Thread.currentThread());
                    readerStarted.countDown();
                    return f.service().layChiTietDonSnapshot( don.getMaHoaDon() );
                });
            assertTrue(readerStarted.await(5, TimeUnit.SECONDS));
            assertReaderIsWaiting(readerThread);
            f.veRepository().releaseOperation();
            cancelFuture.get(5, TimeUnit.SECONDS);
            BookingSnapshot snapshot = readFuture.get(5, TimeUnit.SECONDS);
            assertEquals( TrangThaiHoaDon.DA_HUY.name(),snapshot.trangThai() );
            assertEquals( 0, snapshot.tongTien().compareTo(BigDecimal.ZERO) );
            assertTrue(snapshot.danhSachVe().stream()
                .allMatch(ve ->TrangThaiVe.DA_HUY.name().equals(ve.trangThai()))
            );
        } finally {
            f.veRepository().releaseOperation();
            executor.shutdownNow();
            assertTrue( executor.awaitTermination(5, TimeUnit.SECONDS));
        }
    }
    // H20
    @Test
    @DisplayName("H20 - Lịch sử trả từng hóa đơn nhất quán khi một đơn đang hủy")
    void docLichSuTrongLucHuyTraHoaDonNhatQuan()throws Exception {
        Fixture f = taoFixture();
        HoaDon don = f.service().taoDonDatVe(
            f.khachHang(),f.suatChieu().getMaSuatChieu(),List.of("G01", "G02"));
        f.veRepository().blockNextUpdate();
        ExecutorService executor = Executors.newFixedThreadPool(2);
        AtomicReference<Thread> readerThread =new AtomicReference<>();
        CountDownLatch readerStarted = new CountDownLatch(1);
        try {
            Future<?> cancelFuture = executor.submit(() -> {
                f.service().huyDonDatVe( don.getMaHoaDon(), f.khachHang() );
                return null;
            });
            assertTrue( f.veRepository().awaitBlockedOperation());
            Future<List<BookingSnapshot>> readFuture =
                executor.submit(() -> {
                    readerThread.set(Thread.currentThread());
                    readerStarted.countDown();
                    return f.service().layLichSuDatVeSnapshot(f.khachHang().getId());
                });

            assertTrue(readerStarted.await(5, TimeUnit.SECONDS));
            assertReaderIsWaiting(readerThread);
            f.veRepository().releaseOperation();
            cancelFuture.get(5, TimeUnit.SECONDS);
            List<BookingSnapshot> history = readFuture.get(5, TimeUnit.SECONDS);
            assertEquals(1, history.size());
            assertEquals( don.getMaHoaDon(), history.get(0).maDon());
            assertEquals( TrangThaiHoaDon.DA_HUY.name(), history.get(0).trangThai());
            assertEquals( 0, history.get(0).tongTien().compareTo(BigDecimal.ZERO));
            assertTrue(history.get(0).danhSachVe().stream()
                .allMatch(ve -> TrangThaiVe.DA_HUY.name().equals(ve.trangThai())) );

        } finally {
            f.veRepository().releaseOperation();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
        }
    }
    // H21
    @Test
    @DisplayName("H21 - Snapshot sơ đồ ghế chờ thao tác đặt nhiều ghế hoàn tất")
    void snapshotSoDoGheChoDatNhieuGheHoanTat() throws Exception {
        Fixture f = taoFixture();
        f.veRepository().blockSaveAttempt(2, false);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        AtomicReference<Thread> readerThread = new AtomicReference<>();
        CountDownLatch readerStarted = new CountDownLatch(1);
        try {
            Future<BookingSnapshot> bookingFuture = executor.submit(() ->
                    f.service().taoDonDatVeSnapshot( f.khachHang(), f.suatChieu().getMaSuatChieu(),List.of("G01", "G02")));
            assertTrue(f.veRepository().awaitBlockedOperation(),"Lệnh đặt phải dừng ở lần lưu vé thứ hai");
            Future<SeatAvailabilitySnapshot> seatFuture =
                executor.submit(() -> {
                    readerThread.set(Thread.currentThread());
                    readerStarted.countDown();
                    return f.service().laySoDoGheSnapshot( f.suatChieu().getMaSuatChieu());
                });
            assertTrue(readerStarted.await(5, TimeUnit.SECONDS));
            assertReaderIsWaiting(readerThread);
            f.veRepository().releaseOperation();
            BookingSnapshot booking = bookingFuture.get(5, TimeUnit.SECONDS);
            SeatAvailabilitySnapshot seats = seatFuture.get(5, TimeUnit.SECONDS);
            assertEquals(TrangThaiHoaDon.CHUA_THANH_TOAN.name(),booking.trangThai());
            assertEquals(2, booking.danhSachVe().size());
            assertEquals( new BigDecimal("180000"), booking.tongTien());
            assertEquals( 2, seats.danhSachGhe().stream() .filter(ghe -> "DA_DAT".equals(ghe.trangThai())).count() );
            assertEquals(1, f.hoaDonRepository().count());
            assertEquals(2, f.veRepository().count());
            assertEquals(1, f.publisher().getEventCount());
        } finally {
            f.veRepository().releaseOperation();
            executor.shutdownNow();
            assertTrue( executor.awaitTermination(5, TimeUnit.SECONDS) );
        }
    }
    // H22
    @Test
    @DisplayName("H22 - Snapshot sơ đồ ghế không thấy vé tạm thời khi đặt bị rollback")
    void snapshotSoDoGheSauRollbackKhongThayVeTam()
            throws Exception {
        Fixture f = taoFixture();
        f.veRepository().blockSaveAttempt(2, true);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        AtomicReference<Thread> readerThread = new AtomicReference<>();
        CountDownLatch readerStarted =new CountDownLatch(1);
        try {
            Future<BookingSnapshot> bookingFuture =
                executor.submit(() ->
                    f.service().taoDonDatVeSnapshot( f.khachHang(), f.suatChieu().getMaSuatChieu(), List.of("G01", "G02") ));
            assertTrue(
                f.veRepository().awaitBlockedOperation(),
                "Lệnh đặt phải dừng ở lần lưu vé thứ hai"
            );
            Future<SeatAvailabilitySnapshot> seatFuture =
                executor.submit(() -> {
                    readerThread.set(Thread.currentThread());
                    readerStarted.countDown();
                    return f.service().laySoDoGheSnapshot( f.suatChieu().getMaSuatChieu() );
                });
            assertTrue(readerStarted.await(5, TimeUnit.SECONDS));
            assertReaderIsWaiting(readerThread);
            f.veRepository().releaseOperation();
            ExecutionException bookingError = assertThrows(
                ExecutionException.class, () -> bookingFuture.get(5, TimeUnit.SECONDS) );
            assertInstanceOf(IllegalStateException.class, bookingError.getCause());
            SeatAvailabilitySnapshot seats =seatFuture.get(5, TimeUnit.SECONDS);
            assertEquals( 0, seats.danhSachGhe().stream() .filter(ghe -> "DA_DAT".equals(ghe.trangThai())).count() );
            assertEquals(0, f.hoaDonRepository().count());
            assertEquals(0, f.veRepository().count());
            assertEquals(0, f.publisher().getEventCount());
        } finally {
            f.veRepository().releaseOperation();
            executor.shutdownNow();
            assertTrue( executor.awaitTermination(5, TimeUnit.SECONDS));
        }
    }
}