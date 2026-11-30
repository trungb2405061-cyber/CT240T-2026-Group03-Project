package com.ctu.datvephim.concurrent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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
import com.ctu.datvephim.pattern.observer.DefaultBookingEventPublisher;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.repository.InMemoryRepository;
import com.ctu.datvephim.service.BookingService;

/**
 * Kiểm thử cơ chế phối hợp xử lý đồng thời {@link BookingOperationCoordinator} (LK01–LK07).
 */
@DisplayName("BookingOperationCoordinator & Lock Ordering Test (LK01–LK07)")
class BookingOperationCoordinatorTest {

    @Test
    @DisplayName("LK01: Nhiều luồng đọc được phép cùng giữ Read Lock đồng thời")
    void lk01_nhieuReadLockDongThoi() throws Exception {
        BookingOperationCoordinator coordinator = new BookingOperationCoordinator();
        CountDownLatch caHaiDaVao = new CountDownLatch(2);
        CountDownLatch choThoat = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Runnable reader = () -> coordinator.thucThiDoc(() -> {
                caHaiDaVao.countDown();
                try {
                    assertTrue(choThoat.await(5, TimeUnit.SECONDS));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });

            Future<?> f1 = executor.submit(reader);
            Future<?> f2 = executor.submit(reader);

            assertTrue(caHaiDaVao.await(5, TimeUnit.SECONDS),
                    "Cả hai luồng đọc phải cùng vào được Read Lock đồng thời");
            assertEquals(2, coordinator.getReadLockCount());

            choThoat.countDown();
            f1.get(5, TimeUnit.SECONDS);
            f2.get(5, TimeUnit.SECONDS);
            assertEquals(0, coordinator.getReadLockCount());
        } finally {
            choThoat.countDown();
            executor.shutdownNow();
            executor.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    @Test
    @DisplayName("LK02: Luồng Write Lock phải chờ cho đến khi Read Lock được giải phóng")
    void lk02_writeLockChoReadLock() throws Exception {
        BookingOperationCoordinator coordinator = new BookingOperationCoordinator();
        CountDownLatch readerDaGiu = new CountDownLatch(1);
        CountDownLatch choReaderThoat = new CountDownLatch(1);
        CountDownLatch writerDaVao = new CountDownLatch(1);
        AtomicBoolean writerVaoKhiConReader = new AtomicBoolean(false);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<?> readerFuture = executor.submit(() -> coordinator.thucThiDoc(() -> {
                readerDaGiu.countDown();
                try {
                    assertTrue(choReaderThoat.await(5, TimeUnit.SECONDS));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }));

            assertTrue(readerDaGiu.await(5, TimeUnit.SECONDS));

            Future<?> writerFuture = executor.submit(() -> coordinator.thucThiGhi(() -> {
                if (choReaderThoat.getCount() > 0) {
                    writerVaoKhiConReader.set(true);
                }
                writerDaVao.countDown();
            }));

            // Trong lúc Reader còn giữ khóa, Writer không được phép vào.
            assertFalse(writerDaVao.await(150, TimeUnit.MILLISECONDS),
                    "Write Lock không được vào khi Read Lock đang được giữ");

            choReaderThoat.countDown();
            readerFuture.get(5, TimeUnit.SECONDS);
            writerFuture.get(5, TimeUnit.SECONDS);

            assertFalse(writerVaoKhiConReader.get());
            assertFalse(coordinator.isWriteLocked());
            assertEquals(0, coordinator.getReadLockCount());
        } finally {
            choReaderThoat.countDown();
            executor.shutdownNow();
            executor.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    @Test
    @DisplayName("LK03: Luồng Read Lock phải chờ khi Write Lock đang được giữ (không đọc cấu hình đang sửa)")
    void lk03_readLockChoWriteLock() throws Exception {
        BookingOperationCoordinator coordinator = new BookingOperationCoordinator();
        CountDownLatch writerDaGiu = new CountDownLatch(1);
        CountDownLatch choWriterThoat = new CountDownLatch(1);
        CountDownLatch readerDaVao = new CountDownLatch(1);
        AtomicInteger giaTriCauHinh = new AtomicInteger(0);
        AtomicInteger giaTriReaderDocDuoc = new AtomicInteger(-1);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<?> writerFuture = executor.submit(() -> coordinator.thucThiGhi(() -> {
                giaTriCauHinh.set(1); // trạng thái trung gian
                writerDaGiu.countDown();
                try {
                    assertTrue(choWriterThoat.await(5, TimeUnit.SECONDS));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                giaTriCauHinh.set(2); // trạng thái hoàn tất
            }));

            assertTrue(writerDaGiu.await(5, TimeUnit.SECONDS));

            Future<?> readerFuture = executor.submit(() -> coordinator.thucThiDoc(() -> {
                giaTriReaderDocDuoc.set(giaTriCauHinh.get());
                readerDaVao.countDown();
            }));

            assertFalse(readerDaVao.await(150, TimeUnit.MILLISECONDS),
                    "Read Lock không được đọc khi Write Lock đang cập nhật cấu hình");

            choWriterThoat.countDown();
            writerFuture.get(5, TimeUnit.SECONDS);
            readerFuture.get(5, TimeUnit.SECONDS);

            assertEquals(2, giaTriReaderDocDuoc.get(),
                    "Reader phải nhìn thấy trạng thái cấu hình hoàn tất sau khi Writer giải phóng khóa");
            assertFalse(coordinator.isWriteLocked());
            assertEquals(0, coordinator.getReadLockCount());
        } finally {
            choWriterThoat.countDown();
            executor.shutdownNow();
            executor.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    @Test
    @DisplayName("LK04: Ngoại lệ trong vùng Read/Write Lock luôn giải phóng khóa; chặn nâng cấp Read -> Write")
    void lk04_ngoaiLeGiaiPhongKhoaVaChanNangCapKhoa() {
        BookingOperationCoordinator coordinator = new BookingOperationCoordinator();

        assertThrows(RuntimeException.class, () -> coordinator.thucThiDoc(() -> {
            assertEquals(1, coordinator.getReadHoldCount());
            throw new RuntimeException("Lỗi giả lập trong Read Lock");
        }));
        assertEquals(0, coordinator.getReadLockCount());

        assertThrows(RuntimeException.class, () -> coordinator.thucThiGhi(() -> {
            assertTrue(coordinator.isWriteLockedByCurrentThread());
            throw new RuntimeException("Lỗi giả lập trong Write Lock");
        }));
        assertFalse(coordinator.isWriteLocked());

        // Kiểm tra chặn nâng cấp trực tiếp từ Read Lock lên Write Lock trên cùng luồng
        assertThrows(IllegalStateException.class, () -> coordinator.thucThiDoc(() -> {
            coordinator.thucThiGhi(() -> { });
        }));
        assertEquals(0, coordinator.getReadLockCount());
        assertFalse(coordinator.isWriteLocked());
    }

    @Test
    @DisplayName("LK05 & LK06: Đặt cùng ghế chỉ 1 người thành công; đặt 2 ghế khác nhau cả 2 cùng thành công")
    void lk05VaLk06_datCungGheVaDatKhacGheQuaCoordinator() throws Exception {
        BookingOperationCoordinator coordinator = new BookingOperationCoordinator();
        IGenericRepository<HoaDon, String> hoaDonRepo = new InMemoryRepository<>();
        IGenericRepository<VeXemPhim, String> veRepo = new InMemoryRepository<>();
        IGenericRepository<SuatChieu, String> suatRepo = new InMemoryRepository<>();
        BookingService bookingService = new BookingService(
                hoaDonRepo, veRepo, suatRepo, new DefaultBookingEventPublisher(), coordinator);

        String maSuat = "SC-LK-" + System.nanoTime();
        taoDuLieuSuatChieu(suatRepo, maSuat);
        KhachHang kh1 = taoKhachHang("KH-LK-1", "lk1@example.com");
        KhachHang kh2 = taoKhachHang("KH-LK-2", "lk2@example.com");

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            // LK05: Hai khách cùng đặt ghế G01
            CountDownLatch sanSang1 = new CountDownLatch(2);
            CountDownLatch batDau1 = new CountDownLatch(1);
            Callable<Boolean> taskSame1 = () -> {
                sanSang1.countDown();
                assertTrue(batDau1.await(5, TimeUnit.SECONDS));
                try {
                    bookingService.taoDonDatVe(kh1, maSuat, List.of("G01"));
                    return true;
                } catch (SeatUnavailableException ex) {
                    return false;
                }
            };
            Callable<Boolean> taskSame2 = () -> {
                sanSang1.countDown();
                assertTrue(batDau1.await(5, TimeUnit.SECONDS));
                try {
                    bookingService.taoDonDatVe(kh2, maSuat, List.of("G01"));
                    return true;
                } catch (SeatUnavailableException ex) {
                    return false;
                }
            };

            Future<Boolean> r1 = executor.submit(taskSame1);
            Future<Boolean> r2 = executor.submit(taskSame2);
            assertTrue(sanSang1.await(5, TimeUnit.SECONDS));
            batDau1.countDown();
            int thanhCongCungGhe = (r1.get(10, TimeUnit.SECONDS) ? 1 : 0)
                    + (r2.get(10, TimeUnit.SECONDS) ? 1 : 0);
            assertEquals(1, thanhCongCungGhe, "LK05: Chỉ 1 khách được đặt thành công cùng ghế G01");

            // LK06: Hai khách đặt 2 ghế khác nhau (G02 và G03) đồng thời -> cả hai cùng thành công
            CountDownLatch sanSang2 = new CountDownLatch(2);
            CountDownLatch batDau2 = new CountDownLatch(1);
            Future<HoaDon> d1 = executor.submit(() -> {
                sanSang2.countDown();
                assertTrue(batDau2.await(5, TimeUnit.SECONDS));
                return bookingService.taoDonDatVe(kh1, maSuat, List.of("G02"));
            });
            Future<HoaDon> d2 = executor.submit(() -> {
                sanSang2.countDown();
                assertTrue(batDau2.await(5, TimeUnit.SECONDS));
                return bookingService.taoDonDatVe(kh2, maSuat, List.of("G03"));
            });

            assertTrue(sanSang2.await(5, TimeUnit.SECONDS));
            batDau2.countDown();
            assertEquals("CHUA_THANH_TOAN", d1.get(10, TimeUnit.SECONDS).getTrangThai().name());
            assertEquals("CHUA_THANH_TOAN", d2.get(10, TimeUnit.SECONDS).getTrangThai().name());
            assertEquals(3L, hoaDonRepo.count());
            assertEquals(0, coordinator.getReadLockCount());
        } finally {
            executor.shutdownNow();
            executor.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    @Test
    @DisplayName("LK07: Observer chỉ phát sự kiện sau khi đã giải phóng toàn bộ khóa phối hợp và khóa ghế")
    void lk07_observerPhatSauKhiGiaiPhongToanBoKhoa() throws Exception {
        BookingOperationCoordinator coordinator = new BookingOperationCoordinator();
        DefaultBookingEventPublisher publisher = new DefaultBookingEventPublisher();

        String maSuat = "SC-LK07-" + System.nanoTime();
        AtomicInteger soSuKien = new AtomicInteger(0);
        AtomicBoolean thayKhoaConGiu = new AtomicBoolean(false);

        publisher.dangKyListener(event -> {
            soSuKien.incrementAndGet();
            ReentrantLock khoaGhe = SeatLockManager.layKhoa(maSuat, "G01");
            if (coordinator.getReadHoldCount() > 0
                    || coordinator.isWriteLockedByCurrentThread()
                    || khoaGhe.isHeldByCurrentThread()) {
                thayKhoaConGiu.set(true);
            }
        });

        IGenericRepository<HoaDon, String> hoaDonRepo = new InMemoryRepository<>();
        IGenericRepository<VeXemPhim, String> veRepo = new InMemoryRepository<>();
        IGenericRepository<SuatChieu, String> suatRepo = new InMemoryRepository<>();
        BookingService bookingService = new BookingService(
                hoaDonRepo, veRepo, suatRepo, publisher, coordinator);

        taoDuLieuSuatChieu(suatRepo, maSuat);
        KhachHang kh = taoKhachHang("KH-LK07", "lk07@example.com");

        HoaDon hoaDon = bookingService.taoDonDatVe(kh, maSuat, List.of("G01"));
        bookingService.huyDonDatVe(hoaDon.getMaHoaDon(), kh);

        assertEquals(2, soSuKien.get(), "Phải phát đủ 2 sự kiện (đặt vé và hủy vé)");
        assertFalse(thayKhoaConGiu.get(),
                "Observer không được chạy khi khóa phối hợp hoặc khóa ghế vẫn đang được giữ");
    }

    private void taoDuLieuSuatChieu(IGenericRepository<SuatChieu, String> suatRepo, String maSuat) throws Exception {
        Phim phim = new Phim(
                "P-" + maSuat, "Phim LK", LocalDate.of(2025, 1, 1), 120,
                "Đạo diễn", "Việt Nam", "Mô tả", null, List.of(), List.of(), true);
        PhongChieu phong = new PhongChieu("PC-" + maSuat, "Phòng LK", TrangThaiPhongChieu.HOAT_DONG);
        for (int i = 1; i <= 3; i++) {
            phong.themGhe(new Ghe("G0" + i, "A" + i, LoaiGhe.GHE_THUONG, phong, BigDecimal.ZERO));
        }
        SuatChieu suat = new SuatChieu(
                maSuat,
                LocalDateTime.now().plusDays(2),
                LocalDateTime.now().plusDays(2).plusHours(2),
                new BigDecimal("80000"),
                phong,
                TrangThaiSuatChieu.SAP_CHIEU,
                phim);
        suatRepo.save(maSuat, suat);
    }

    private KhachHang taoKhachHang(String id, String email) {
        return new KhachHang(
                id, "hash", TrangThaiTaiKhoan.HOAT_DONG,
                "Khách hàng LK", email, "0912345678",
                LocalDate.of(2000, 1, 1), "Cần Thơ", "Nam");
    }
}
