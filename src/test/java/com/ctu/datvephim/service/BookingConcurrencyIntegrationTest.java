package com.ctu.datvephim.service;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.ctu.datvephim.concurrent.BookingOperationCoordinator;
import com.ctu.datvephim.concurrent.SeatLockManager;
import com.ctu.datvephim.exception.BookingNotAllowedException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.SeatUnavailableException;
import com.ctu.datvephim.exception.ScheduleConflictException;
import com.ctu.datvephim.exception.ValidationException;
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
import com.ctu.datvephim.pattern.observer.BookingEvent;
import com.ctu.datvephim.pattern.observer.BookingEventListener;
import com.ctu.datvephim.pattern.observer.BookingEventPublisher;
import com.ctu.datvephim.repository.InMemoryRepository;

/** Kiểm thử đồng thời nghiệp vụ đặt/hủy vé thuộc phạm vi TV2. */
class BookingConcurrencyIntegrationTest {
    private static final class CountingPublisher implements BookingEventPublisher {
        private int eventCount;
        @Override
        public synchronized void dangKyListener(BookingEventListener listener) {
        }
        @Override
        public synchronized void huyDangKyListener(BookingEventListener listener) {
        }
        @Override
        public synchronized void phatSuKien(BookingEvent event) {
            eventCount++;
        }
        synchronized int getEventCount() {
            return eventCount;
        }
    }
    private record Fixture(
        BookingService service,
        InMemoryRepository<HoaDon, String> hoaDonRepository,
        InMemoryRepository<VeXemPhim, String> veRepository,
        InMemoryRepository<SuatChieu, String> suatChieuRepository,
        SuatChieu suatChieu,
        PhongChieu phongChieu,
        Phim phim,
        KhachHang khachHang1,
        KhachHang khachHang2,
        CountingPublisher publisher
    ) {}
    private Fixture taoFixture() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "");
        var hoaDonRepository = new InMemoryRepository<HoaDon, String>();
        var veRepository = new InMemoryRepository<VeXemPhim, String>();
        var suatChieuRepository = new InMemoryRepository<SuatChieu, String>();
        Phim phim = new Phim(
            "P-" + suffix, "Phim kiểm thử", LocalDate.of(2025, 1, 1),
            120, "Đạo diễn", "Việt Nam", "Mô tả", null,
            List.of(), List.of(), true
        );
        PhongChieu phong = new PhongChieu( "PC-" + suffix, "Phòng kiểm thử", TrangThaiPhongChieu.HOAT_DONG );
        phong.themGhe(new Ghe("G01", "A1", LoaiGhe.GHE_THUONG, phong, BigDecimal.ZERO));
        phong.themGhe(new Ghe("G02", "A2", LoaiGhe.GHE_VIP, phong, new BigDecimal("20000")));
        String maSuat = "SC-" + suffix;
        LocalDateTime batDau = LocalDateTime.now().plusDays(2);
        SuatChieu suat = new SuatChieu(
            maSuat, batDau, batDau.plusHours(2), new BigDecimal("80000"),
            phong, TrangThaiSuatChieu.SAP_CHIEU, phim
        );
        suatChieuRepository.save(maSuat, suat);
        KhachHang kh1 = taoKhachHang("KH1-" + suffix);
        KhachHang kh2 = taoKhachHang("KH2-" + suffix);
        CountingPublisher publisher = new CountingPublisher();
        BookingService service = new BookingService( hoaDonRepository, veRepository, suatChieuRepository, publisher);
        return new Fixture(service, hoaDonRepository, veRepository,
            suatChieuRepository, suat, phong, phim, kh1, kh2, publisher);
    }

    private KhachHang taoKhachHang(String id) {
        return new KhachHang(
            id, "hash", TrangThaiTaiKhoan.HOAT_DONG, "Khách kiểm thử",
            id + "@example.com", "0901234567", LocalDate.of(2000, 1, 1),
            "Cần Thơ", "Nam"
        );
    }
    private List<Boolean> chayDongThoi(List<Callable<Boolean>> tacVu) throws Exception {
        CountDownLatch sanSang = new CountDownLatch(tacVu.size());
        CountDownLatch batDau = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(tacVu.size());
        List<Future<Boolean>> futures = new ArrayList<>();
        try {
            for (Callable<Boolean> viec : tacVu) {
                futures.add(executor.submit(() -> {
                    sanSang.countDown();
                    if (!batDau.await(5, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Không nhận được tín hiệu bắt đầu");
                    }
                    return viec.call();
                }));
            }
            assertTrue(sanSang.await(5, TimeUnit.SECONDS), "Các luồng phải sẵn sàng");
            batDau.countDown();
            List<Boolean> ketQua = new ArrayList<>();
            for (Future<Boolean> future : futures) {
                ketQua.add(future.get(10, TimeUnit.SECONDS));
            }
            return ketQua;
        } finally {
            batDau.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
        }
    }
    private Callable<Boolean> datVe(
            Fixture f, KhachHang kh, String maSuat, List<String> maGhe) {
        return () -> {
            try {
                f.service().taoDonDatVe(kh, maSuat, maGhe);
                return true;
            } catch (SeatUnavailableException | BookingNotAllowedException e) {
                return false;
            }
        };
    }
    private Callable<Boolean> huyDon(Fixture f, String maDon, KhachHang kh) {
        return () -> {
            try {
                f.service().huyDonDatVe(maDon, kh);
                return true;
            } catch (BookingNotAllowedException e) {
                return false;
            }
        };
    }

    private long demVeDangDat(Fixture f, String maSuat, String maGhe) {
        return f.veRepository().findAll().stream()
            .filter(VeXemPhim::kiemTraVeDaDat)
            .filter(ve -> maSuat.equals(ve.getSuatChieu().getMaSuatChieu()))
            .filter(ve -> maGhe.equals(ve.getGhe().getMaGhe()))
            .count();
    }

    // H05
    @Test
    @DisplayName("H05 - Ngoại lệ nghiệp vụ không làm rò khóa ghế")
    void ngoaiLeTrongVungGiuKhoaVanGiaiPhongKhoa() throws Exception {
        Fixture f = taoFixture();
        Ghe ghe = f.phongChieu().getDanhSachGhe().stream()
            .filter(g -> "G01".equals(g.getMaGhe())).findFirst().orElseThrow();
        VeXemPhim veDaTonTai = new VeXemPhim(
            "VE-CU", f.suatChieu(), ghe, LocalDateTime.now(),
            f.khachHang1(), f.suatChieu().getGiaVe().add(ghe.getPhuPhi())
        );
        f.veRepository().save("VE-CU", veDaTonTai);

        assertThrows(SeatUnavailableException.class, () ->
            f.service().taoDonDatVe(f.khachHang2(),
                f.suatChieu().getMaSuatChieu(), List.of("G01")));

        assertFalse(SeatLockManager.layKhoa(
            f.suatChieu().getMaSuatChieu(), "G01").isLocked());
        assertEquals(0, f.hoaDonRepository().count());
    }

    // H08
    @Test
    @DisplayName("H08 - Nhiều khách cùng đặt một ghế chỉ tạo một vé hiệu lực")
    void nhieuKhachCungDatMotGheChiMotThanhCong() throws Exception {
        Fixture f = taoFixture();
        List<Callable<Boolean>> tacVu = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            KhachHang kh = taoKhachHang("KH-H08-" + i + "-" + UUID.randomUUID());
            tacVu.add(datVe(f, kh, f.suatChieu().getMaSuatChieu(), List.of("G01")));
        }

        List<Boolean> ketQua = chayDongThoi(tacVu);
        assertEquals(1, ketQua.stream().filter(Boolean::booleanValue).count());
        assertEquals(1, f.hoaDonRepository().count());
        assertEquals(1, f.veRepository().count());
        assertEquals(1, demVeDangDat(f, f.suatChieu().getMaSuatChieu(), "G01"));
        assertEquals(1, f.publisher().getEventCount());
    }

    // H09
    @Test
    @DisplayName("H09 - Hai nhóm ghế ngược thứ tự không deadlock và không đặt trùng")
    void haiNhomGheNguocThuTuKhongDeadlock() throws Exception {
        Fixture f = taoFixture();
        List<Boolean> ketQua = chayDongThoi(List.of(
            datVe(f, f.khachHang1(), f.suatChieu().getMaSuatChieu(), List.of("G01", "G02")),
            datVe(f, f.khachHang2(), f.suatChieu().getMaSuatChieu(), List.of("G02", "G01"))
        ));

        assertEquals(1, ketQua.stream().filter(Boolean::booleanValue).count());
        assertEquals(1, f.hoaDonRepository().count());
        assertEquals(2, f.veRepository().count());
        assertEquals(1, demVeDangDat(f, f.suatChieu().getMaSuatChieu(), "G01"));
        assertEquals(1, demVeDangDat(f, f.suatChieu().getMaSuatChieu(), "G02"));
    }

    // H10
    @Test
    @DisplayName("H10 - Hai khách đặt hai ghế khác nhau đồng thời đều thành công")
    void haiKhachDatHaiGheKhacNhauDongThoi() throws Exception {
        Fixture f = taoFixture();
        List<Boolean> ketQua = chayDongThoi(List.of(
            datVe(f, f.khachHang1(), f.suatChieu().getMaSuatChieu(), List.of("G01")),
            datVe(f, f.khachHang2(), f.suatChieu().getMaSuatChieu(), List.of("G02"))
        ));

        assertTrue(ketQua.stream().allMatch(Boolean::booleanValue));
        assertEquals(2, f.hoaDonRepository().count());
        assertEquals(2, f.veRepository().count());
        assertEquals(2, f.publisher().getEventCount());
    }

    // H11
    @Test
    @DisplayName("H11 - Cùng mã ghế ở hai suất chiếu khác nhau đều đặt được")
    void cungMaGheKhacSuatChieuVanDatDuoc() throws Exception {
        Fixture f = taoFixture();
        String maSuat2 = f.suatChieu().getMaSuatChieu() + "-2";
        LocalDateTime batDau2 = f.suatChieu().getThoiGianBatDau().plusDays(2);
        SuatChieu suat2 = new SuatChieu(
            maSuat2, batDau2, batDau2.plusHours(2), f.suatChieu().getGiaVe(),
            f.phongChieu(), TrangThaiSuatChieu.SAP_CHIEU, f.phim()
        );
        f.suatChieuRepository().save(maSuat2, suat2);

        List<Boolean> ketQua = chayDongThoi(List.of(
            datVe(f, f.khachHang1(), f.suatChieu().getMaSuatChieu(), List.of("G01")),
            datVe(f, f.khachHang2(), maSuat2, List.of("G01"))
        ));

        assertTrue(ketQua.stream().allMatch(Boolean::booleanValue));
        assertEquals(2, f.hoaDonRepository().count());
        assertEquals(2, f.veRepository().count());
        assertEquals(1, demVeDangDat(f, f.suatChieu().getMaSuatChieu(), "G01"));
        assertEquals(1, demVeDangDat(f, maSuat2, "G01"));
    }

    // H12
    @Test
    @DisplayName("H12 - Hai luồng cùng hủy một đơn không hủy thành công hai lần")
    void haiLuongCungHuyMotDonChiMotThanhCong() throws Exception {
        Fixture f = taoFixture();
        HoaDon don = f.service().taoDonDatVe(
            f.khachHang1(), f.suatChieu().getMaSuatChieu(), List.of("G01", "G02")
        );

        List<Boolean> ketQua = chayDongThoi(List.of(
            huyDon(f, don.getMaHoaDon(), f.khachHang1()),
            huyDon(f, don.getMaHoaDon(), f.khachHang1())
        ));

        assertEquals(1, ketQua.stream().filter(Boolean::booleanValue).count());
        HoaDon donSauHuy = f.hoaDonRepository().findById(don.getMaHoaDon()).orElseThrow();
        assertEquals(TrangThaiHoaDon.DA_HUY, donSauHuy.getTrangThai());
        assertTrue(f.veRepository().findAll().stream().noneMatch(VeXemPhim::kiemTraVeDaDat));
        assertEquals(2, f.publisher().getEventCount());
    }

    // H13
    @Test
    @DisplayName("H13 - Hủy đơn đồng thời đặt lại ghế không tạo hai vé hiệu lực")
    void huyDonDongThoiDatLaiGheKhongTaoVeTrung() throws Exception {
        Fixture f = taoFixture();
        HoaDon donCu = f.service().taoDonDatVe(
            f.khachHang1(), f.suatChieu().getMaSuatChieu(), List.of("G01")
        );

        Callable<Boolean> huyDonCu = () -> {
            f.service().huyDonDatVe(donCu.getMaHoaDon(), f.khachHang1());
            return true;
        };

        List<Boolean> ketQua = chayDongThoi(List.of(
            huyDonCu,
            datVe(f, f.khachHang2(), f.suatChieu().getMaSuatChieu(), List.of("G01"))
        ));

        assertTrue(ketQua.get(0), "Hủy đơn cũ phải thành công");
        assertEquals(TrangThaiHoaDon.DA_HUY,
            f.hoaDonRepository().findById(donCu.getMaHoaDon()).orElseThrow().getTrangThai());
        assertTrue(demVeDangDat(f, f.suatChieu().getMaSuatChieu(), "G01") <= 1);
        assertEquals(2 + (ketQua.get(1) ? 1 : 0), f.publisher().getEventCount());
    }

    // H14
    @Test
    @DisplayName("H14 - Hai luồng hủy hai vé cùng hóa đơn giữ trạng thái và tổng tiền nhất quán")
    void huyHaiVeCungHoaDonDongThoi() throws Exception {
        Fixture f = taoFixture();
        HoaDon don = f.service().taoDonDatVe(
            f.khachHang1(), f.suatChieu().getMaSuatChieu(), List.of("G01", "G02")
        );
        List<VeXemPhim> danhSachVe = f.veRepository().findAll();
        assertEquals(2, danhSachVe.size());

        Callable<Boolean> huyVe1 = () -> {
            try {
                f.service().huyVe(danhSachVe.get(0).getMaVe(), f.khachHang1());
                return true;
            } catch (BookingNotAllowedException e) {
                return false;
            }
        };
        Callable<Boolean> huyVe2 = () -> {
            try {
                f.service().huyVe(danhSachVe.get(1).getMaVe(), f.khachHang1());
                return true;
            } catch (BookingNotAllowedException e) {
                return false;
            }
        };

        List<Boolean> ketQua = chayDongThoi(List.of(huyVe1, huyVe2));
        assertTrue(ketQua.get(0));
        assertTrue(ketQua.get(1));

        HoaDon donSauHuy = f.hoaDonRepository().findById(don.getMaHoaDon()).orElseThrow();
        assertEquals(TrangThaiHoaDon.DA_HUY, donSauHuy.getTrangThai());
        assertEquals(0, donSauHuy.getSoLuongVeConHieuLuc());
        assertTrue(f.veRepository().findAll().stream().noneMatch(VeXemPhim::kiemTraVeDaDat));
        assertEquals(3, f.publisher().getEventCount());
    }

    // H17
    @Test
    @DisplayName("H17 - Đổi phòng đồng thời với đặt vé không tạo vé tham chiếu sai phòng")
    void doiPhongDongThoiDatVeGiuDungQuanHePhong() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "");

        var hoaDonRepository = new InMemoryRepository<HoaDon, String>();
        var veRepository = new InMemoryRepository<VeXemPhim, String>();
        var suatChieuRepository = new InMemoryRepository<SuatChieu, String>();
        var phongRepository = new InMemoryRepository<PhongChieu, String>();
        var phimRepository = new InMemoryRepository<Phim, String>();

        Phim phim = new Phim(
            "P-H17-" + suffix, "Phim H17", LocalDate.of(2025, 1, 1),
            120, "Đạo diễn", "Việt Nam", "Mô tả", null,
            List.of(), List.of(), true
        );
        phimRepository.save(phim.getMaPhim(), phim);

        PhongChieu phongCu = new PhongChieu(
            "PC-OLD-" + suffix, "Phòng cũ", TrangThaiPhongChieu.HOAT_DONG
        );
        phongCu.themGhe(new Ghe(
            "G01", "A1", LoaiGhe.GHE_THUONG, phongCu, BigDecimal.ZERO
        ));
        phongRepository.save(phongCu.getMaPhongChieu(), phongCu);

        PhongChieu phongMoi = new PhongChieu(
            "PC-NEW-" + suffix, "Phòng mới", TrangThaiPhongChieu.HOAT_DONG
        );
        phongMoi.themGhe(new Ghe(
            "G01", "A1", LoaiGhe.GHE_THUONG, phongMoi, BigDecimal.ZERO
        ));
        phongRepository.save(phongMoi.getMaPhongChieu(), phongMoi);

        String maSuat = "SC-H17-" + suffix;
        LocalDateTime batDau = LocalDateTime.now().plusDays(2);
        SuatChieu suat = new SuatChieu(
            maSuat, batDau, batDau.plusHours(2), new BigDecimal("80000"),
            phongCu, TrangThaiSuatChieu.SAP_CHIEU, phim
        );
        suatChieuRepository.save(maSuat, suat);

        KhachHang khachHang = taoKhachHang("KH-H17-" + suffix);
        CountingPublisher publisher = new CountingPublisher();
        BookingOperationCoordinator coordinator = new BookingOperationCoordinator();

        BookingService bookingService = new BookingService(
            hoaDonRepository, veRepository, suatChieuRepository, publisher, coordinator
        );
        SuatChieuService suatChieuService = new SuatChieuService(
            suatChieuRepository, veRepository, phongRepository, phimRepository
        );

        CountDownLatch sanSang = new CountDownLatch(2);
        CountDownLatch batDauDongThoi = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<Boolean> bookingFuture = executor.submit(() -> {
                sanSang.countDown();
                if (!batDauDongThoi.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Không nhận được tín hiệu bắt đầu");
                }
                bookingService.taoDonDatVe(khachHang, maSuat, List.of("G01"));
                return true;
            });

            Future<Boolean> roomChangeFuture = executor.submit(() -> {
                sanSang.countDown();
                if (!batDauDongThoi.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Không nhận được tín hiệu bắt đầu");
                }
                try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaGhi()) {
                    suatChieuService.doiPhongChieu(maSuat, phongMoi);
                    return true;
                } catch (ValidationException e) {
                    // Hợp lệ nếu đặt vé đã hoàn tất trước khi quản lý lấy Write Lock.
                    return false;
                } catch (EntityNotFoundException | ScheduleConflictException e) {
                    throw new IllegalStateException("Dữ liệu test H17 không hợp lệ", e);
                }
            });

            assertTrue(sanSang.await(5, TimeUnit.SECONDS));
            batDauDongThoi.countDown();

            assertTrue(bookingFuture.get(10, TimeUnit.SECONDS));
            boolean roomChanged = roomChangeFuture.get(10, TimeUnit.SECONDS);

            SuatChieu suatSauCung = suatChieuRepository.findById(maSuat).orElseThrow();
            VeXemPhim ve = veRepository.findAll().stream().findFirst().orElseThrow();

            assertEquals(1, hoaDonRepository.count());
            assertEquals(1, veRepository.count());
            assertEquals(
                suatSauCung.getPhongChieu().getMaPhongChieu(),
                ve.getGhe().getPhongChieu().getMaPhongChieu()
            );
            assertEquals("G01", ve.getGhe().getMaGhe());
            assertEquals(1, publisher.getEventCount());

            if (roomChanged) {
                assertEquals(phongMoi.getMaPhongChieu(),
                    suatSauCung.getPhongChieu().getMaPhongChieu());
            } else {
                assertEquals(phongCu.getMaPhongChieu(),
                    suatSauCung.getPhongChieu().getMaPhongChieu());
            }
        } finally {
            batDauDongThoi.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
        }
    }
}