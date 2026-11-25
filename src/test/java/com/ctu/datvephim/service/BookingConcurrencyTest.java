package com.ctu.datvephim.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import java.util.concurrent.locks.ReentrantLock;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.ctu.datvephim.concurrent.SeatLockManager;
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

/**
 * Kiểm thử đặt vé đồng thời.
 *
 * Hai khách hàng cùng đặt một ghế thì chỉ một yêu cầu được thành công.
 */
class BookingConcurrencyTest {

    @Test
    @DisplayName("B14: Hai khách đặt cùng ghế đồng thời không tạo vé trùng")
    void haiKhachDatCungGheChiMotYeuCauThanhCong()throws Exception {
        // 1. Tạo Repository riêng cho bài kiểm thử.
        IGenericRepository<HoaDon, String> hoaDonRepository =new InMemoryRepository<>();
        IGenericRepository<VeXemPhim, String> veRepository =new InMemoryRepository<>();
        IGenericRepository<SuatChieu, String> suatChieuRepository =new InMemoryRepository<>();

        // 2. Tạo BookingService.
        BookingService bookingService = new BookingService(
                hoaDonRepository,
                veRepository,
                suatChieuRepository,
                new DefaultBookingEventPublisher()
        );
        String maSuatChieu ="SC-CONCURRENT-" + System.nanoTime();

        // 3. Tạo phim.
        Phim phim = new Phim(
                "P-CONCURRENT",
                "Phim kiểm thử",
                LocalDate.of(2025, 1, 1),
                120,
                "Đạo diễn",
                "Việt Nam",
                "Mô tả",
                null,
                List.of(),
                List.of(),
                true
        );

        // 4. Tạo phòng chiếu và ghế.
        PhongChieu phong = new PhongChieu(
                "PC-CONCURRENT",
                "Phòng kiểm thử",
                TrangThaiPhongChieu.HOAT_DONG
        );

        Ghe gheTranhChap = new Ghe(
                "G01",
                "A1",
                LoaiGhe.GHE_THUONG,
                phong,
                BigDecimal.ZERO
        );

        Ghe gheKhac = new Ghe(
                "G02",
                "A2",
                LoaiGhe.GHE_VIP,
                phong,
                new BigDecimal("20000")
        );

        phong.themGhe(gheTranhChap);
        phong.themGhe(gheKhac);

        // 5. Tạo suất chiếu trong tương lai.
        SuatChieu suatChieu = new SuatChieu(
                maSuatChieu,
                LocalDateTime.now().plusDays(2),
                LocalDateTime.now().plusDays(2).plusHours(2),
                new BigDecimal("80000"),
                phong,
                TrangThaiSuatChieu.SAP_CHIEU,
                phim
        );

        suatChieuRepository.save(
                maSuatChieu,
                suatChieu
        );

        // 6. Tạo hai khách hàng khác nhau.
        KhachHang khachHang1 = taoKhachHang(
                "KH-CONCURRENT-1",
                "a1@example.com"
        );

        KhachHang khachHang2 = taoKhachHang(
                "KH-CONCURRENT-2",
                "a2@example.com"
        );

        // 7. Tạo CountDownLatch để đồng bộ hai luồng.
        CountDownLatch sanSang =new CountDownLatch(2);

        CountDownLatch batDau =new CountDownLatch(1);

        ExecutorService executor =Executors.newFixedThreadPool(2);

        // 8. Tạo hai yêu cầu đặt cùng ghế G01.
        Callable<Boolean> yeuCau1 = taoYeuCau(
                bookingService,
                khachHang1,
                maSuatChieu,
                sanSang,
                batDau
        );

        Callable<Boolean> yeuCau2 = taoYeuCau(
                bookingService,
                khachHang2,
                maSuatChieu,
                sanSang,
                batDau
        );

        try {
            Future<Boolean> ketQua1 =executor.submit(yeuCau1);

            Future<Boolean> ketQua2 =executor.submit(yeuCau2);

            // Chờ cả hai luồng sẵn sàng.
            assertTrue(sanSang.await(5, TimeUnit.SECONDS),"Hai luồng phải sẵn sàng trước khi bắt đầu");

            // Cho hai luồng bắt đầu gần như đồng thời.
            batDau.countDown();
            boolean thanhCong1 =ketQua1.get(10, TimeUnit.SECONDS);
            boolean thanhCong2 =ketQua2.get(10, TimeUnit.SECONDS);

            // 9. Chỉ đúng một yêu cầu được thành công.
            assertEquals( 1,(thanhCong1 ? 1 : 0) + (thanhCong2 ? 1 : 0),"Chính xác một yêu cầu phải thành công");

            // 10. Kiểm tra không tạo trùng hóa đơn và vé.
            assertEquals( 1L,hoaDonRepository.count());

            assertEquals(1L,veRepository.count());

            // 11. Kiểm tra khóa ghế đã được giải phóng.
            ReentrantLock khoaGhe =SeatLockManager.layKhoa(maSuatChieu,"G01");
            assertTrue(!khoaGhe.isLocked(), "Khóa ghế phải được giải phóng");

            // 12. Ghế khác vẫn đặt được bình thường.
            bookingService.taoDonDatVe( khachHang2,maSuatChieu,List.of("G02"));

            assertEquals(2L, hoaDonRepository.count());
            assertEquals(2L, veRepository.count());

        } finally {
            // Luôn dừng ExecutorService sau khi kiểm thử.
            batDau.countDown();
            executor.shutdownNow();
            executor.awaitTermination(5,TimeUnit.SECONDS);
        }
    }

    /**
     * Tạo một luồng thực hiện yêu cầu đặt vé.
     *
     * @param service BookingService
     * @param khachHang khách hàng đặt vé
     * @param maSuatChieu mã suất chiếu
     * @param sanSang bộ đếm các luồng sẵn sàng
     * @param batDau tín hiệu bắt đầu
     * @return Callable trả về true nếu đặt thành công
     */
    private Callable<Boolean> taoYeuCau(
            BookingService service,
            KhachHang khachHang,
            String maSuatChieu,
            CountDownLatch sanSang,
            CountDownLatch batDau) {
        return () -> {
            sanSang.countDown();
            if (!batDau.await(5, TimeUnit.SECONDS)) {throw new IllegalStateException("Không nhận được tín hiệu bắt đầu");
            }
            try {
                service.taoDonDatVe(khachHang,maSuatChieu,List.of("G01"));
                return true;

            } catch (SeatUnavailableException ex) {
                return false;
            }
        };
    }

    /**
     * Tạo khách hàng kiểm thử.
     *
     * @param id mã khách hàng
     * @param email email khách hàng
     * @return KhachHang
     */
    private KhachHang taoKhachHang(
            String id,
            String email) {
        return new KhachHang(
                id,
                "hash",
                TrangThaiTaiKhoan.HOAT_DONG,
                "Khách hàng kiểm thử",
                email,
                "0912345678",
                LocalDate.of(2000, 1, 1),
                "Can Tho",
                "Nam"
        );
    }
}