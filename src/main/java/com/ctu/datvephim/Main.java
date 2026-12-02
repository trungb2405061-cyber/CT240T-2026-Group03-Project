package com.ctu.datvephim;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import com.ctu.datvephim.concurrent.BackgroundNotificationService;
import com.ctu.datvephim.concurrent.BookingOperationCoordinator;
import com.ctu.datvephim.concurrent.ConsoleNotificationHandler;
import com.ctu.datvephim.concurrent.NotificationType;
import com.ctu.datvephim.exception.SeatUnavailableException;
import com.ctu.datvephim.model.*;
import com.ctu.datvephim.pattern.factory.*;
import com.ctu.datvephim.pattern.observer.*;
import com.ctu.datvephim.pattern.strategy.*;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.repository.InMemoryRepository;
import com.ctu.datvephim.service.*;

/**
 * Chương trình kiểm thử tích hợp hệ thống đặt vé xem phim.
 *
 * Kết nối các Service, Repository, Design Patterns và dịch vụ xử lý thông báo nền của Java Core.
 *
 * Dữ liệu chỉ tồn tại trong bộ nhớ của lần chạy.
 */
public class Main {

    public static void main(String[] args) throws Exception {

        // 1. Khởi tạo Repository dùng chung.
        IGenericRepository<NguoiDung, String> nguoiDungRepo =
                new InMemoryRepository<>();

        IGenericRepository<Phim, String> phimRepo =
                new InMemoryRepository<>();

        IGenericRepository<PhongChieu, String> phongRepo =
                new InMemoryRepository<>();

        IGenericRepository<SuatChieu, String> suatRepo =
                new InMemoryRepository<>();

        IGenericRepository<HoaDon, String> hoaDonRepo =
                new InMemoryRepository<>();

        IGenericRepository<VeXemPhim, String> veRepo =
                new InMemoryRepository<>();

        IGenericRepository<DanhGiaPhim, String> danhGiaRepo =
                new InMemoryRepository<>();

        // 2. Khởi tạo hệ thống thông báo nền.
        BackgroundNotificationService notificationService =
                new BackgroundNotificationService(
                        new ConsoleNotificationHandler(), 2, 100
                );

        // 3. Khởi tạo Observer.
        BookingEventPublisher publisher =
                new DefaultBookingEventPublisher();

        // 4. Khởi tạo Factory Method.
        Map<NotificationType, NotificationTaskCreator> creators =
                Map.of(
                    NotificationType.DAT_VE_THANH_CONG,
                    new DatVeNotificationCreator(),

                    NotificationType.HUY_VE,
                    new HuyVeNotificationCreator()
                );

        // 5. Đăng ký các Listener với Publisher.
        publisher.dangKyListener(
                new LoggingBookingListener()
        );

        publisher.dangKyListener(
                new NotificationBookingListener(
                        notificationService, creators
                )
        );

        // 6. Khởi tạo bộ điều phối khóa dùng chung và tất cả Service.
        BookingOperationCoordinator coordinator =
                new BookingOperationCoordinator();

        AuthService authService =
                new AuthService(nguoiDungRepo);

        MovieService movieService =
                new MovieService(phimRepo, suatRepo, coordinator);

        PhongChieuService phongService =
                new PhongChieuService(
                        phongRepo,
                        suatRepo,
                        veRepo
                );

        SuatChieuService suatService =
                new SuatChieuService(
                        suatRepo, veRepo, phongRepo, phimRepo
                );

        BookingService bookingService =
                new BookingService(
                        hoaDonRepo, veRepo, suatRepo, publisher, coordinator
                );

        DanhGiaService danhGiaService =
                new DanhGiaService(
                        danhGiaRepo, phimRepo, veRepo
                );

        // 7. Khởi động Worker thông báo.
        notificationService.khoiDong();

        try {
            System.out.println(
                "===== DEMO JAVA CORE: HE THONG DAT VE XEM PHIM ====="
            );

            // 8. Kiểm thử đăng ký và đăng nhập.
            KhachHang khach1 = authService.dangKy(
                    "KH01", "MatKhau123",
                    "Nguyen Van A", "a@example.com",
                    "0901234567",
                    LocalDate.of(2000, 1, 1),
                    "Can Tho", "Nam"
            );

            KhachHang khach2 = authService.dangKy(
                    "KH02", "MatKhau456",
                    "Tran Thi B", "b@example.com",
                    "0909876543",
                    LocalDate.of(2001, 2, 2),
                    "Can Tho", "Nu"
            );

            NguoiDung nguoiDung = authService.dangNhap(
                    "a@example.com", "MatKhau123"
            );

            kiemTra(
                    nguoiDung.getId().equals(khach1.getId()),
                    "Dang nhap sai tai khoan"
            );

            System.out.println(
                    "[OK] Dang ky va dang nhap: "
                    + nguoiDung.getHoTen()
            );

            // 9. Kiểm thử quản lý phim.
            Phim phim = new Phim(
                    "P01",
                    "Phim Demo",
                    LocalDate.of(2025, 1, 1),
                    120,
                    "Dao dien A",
                    "Viet Nam",
                    "Phim de kiem thu tich hop",
                    null,
                    List.of(),
                    List.of(),
                    true
            );

            movieService.themPhim(phim);

            // 10. Kiểm thử quản lý phòng chiếu.
            PhongChieu phong = new PhongChieu(
                    "PC01",
                    "Phong 1",
                    TrangThaiPhongChieu.HOAT_DONG
            );

            phongService.themPhongChieu(phong);

            phongService.themGhe(
                    "PC01",
                    new Ghe(
                            "A1", "A1",
                            LoaiGhe.GHE_THUONG,
                            phong, BigDecimal.ZERO
                    )
            );

            phongService.themGhe(
                    "PC01",
                    new Ghe(
                            "A2", "A2",
                            LoaiGhe.GHE_THUONG,
                            phong, BigDecimal.valueOf(10000)
                    )
            );

            phongService.themGhe(
                    "PC01",
                    new Ghe(
                            "A3", "A3",
                            LoaiGhe.GHE_THUONG,
                            phong, BigDecimal.ZERO
                    )
            );

            kiemTra(
                    movieService.layPhimDangKinhDoanh().size() == 1,
                    "Khong lay duoc phim"
            );

            kiemTra(
                    phongService.layDanhSachGhe("PC01").size() == 3,
                    "Khong lay duoc ghe"
            );

            System.out.println(
                    "[OK] Phim, phong chieu va ghe da duoc luu"
            );

            // 11. Tạo hai suất chiếu có thời gian và giá khác nhau.
            LocalDateTime batDau1 =
                    LocalDateTime.now()
                            .plusDays(2)
                            .withSecond(0)
                            .withNano(0);

            LocalDateTime batDau2 = batDau1.plusDays(1);

            suatService.themSuatChieu(
                    new SuatChieu(
                            "SC01",
                            batDau1,
                            batDau1.plusMinutes(135),
                            BigDecimal.valueOf(80000),
                            phong,
                            TrangThaiSuatChieu.SAP_CHIEU,
                            phim
                    )
            );

            suatService.themSuatChieu(
                    new SuatChieu(
                            "SC02",
                            batDau2,
                            batDau2.plusMinutes(135),
                            BigDecimal.valueOf(60000),
                            phong,
                            TrangThaiSuatChieu.SAP_CHIEU,
                            phim
                    )
            );

            // 12. Kiểm thử Strategy.
            List<SuatChieu> theoGio =
                    suatService.laySuatChieuCoTheDatVe();

            List<SuatChieu> theoGia =
                    suatService.laySuatChieuCoTheDatVe(
                            new SapXepTheoGiaVe()
                    );

            kiemTra(
                    theoGio.size() == 2
                    && "SC01".equals(
                            theoGio.get(0).getMaSuatChieu()
                    ),
                    "Strategy thoi gian sai"
            );

            kiemTra(
                    theoGia.size() == 2
                    && "SC02".equals(
                            theoGia.get(0).getMaSuatChieu()
                    ),
                    "Strategy gia ve sai"
            );

            System.out.println(
                    "[OK] Strategy theo gio: " + maSuat(theoGio)
                    + "; theo gia: " + maSuat(theoGia)
            );

            // 13. Đặt vé thành công.
            // Sau khi lưu, BookingService phát BookingEvent.
            // Listener dùng Factory Method tạo NotificationTask.
            // Worker tiếp nhận và xử lý thông báo.
            HoaDon hoaDon = bookingService.taoDonDatVe(
                    khach1,
                    "SC01",
                    List.of("A1", "A2")
            );

            kiemTra(
                    hoaDonRepo.existsById(hoaDon.getMaHoaDon()),
                    "Hoa don chua duoc luu"
            );

            kiemTra(
                    veRepo.count() == 2,
                    "So ve luu sai"
            );

            System.out.println(
                    "[OK] Dat ve: " + hoaDon.getMaHoaDon()
                    + " / " + hoaDon.getTongTien()
            );

            // 14. Kiểm thử ngăn đặt trùng ghế.
            try {
                bookingService.taoDonDatVe(
                        khach2,
                        "SC01",
                        List.of("A1")
                );

                throw new AssertionError(
                        "LOI: Ghe A1 bi dat trung"
                );

            } catch (SeatUnavailableException dungNhuMongDoi) {
                System.out.println(
                        "[OK] Tu choi dat trung ghe A1"
                );
            }

            // 15. Kiểm thử hủy riêng một vé.
            String maVeA2 = hoaDon.getDanhSachVe()
                    .stream()
                    .filter(ve ->
                            "A2".equals(ve.getGhe().getMaGhe())
                    )
                    .findFirst()
                    .orElseThrow()
                    .getMaVe();

            bookingService.huyVe(maVeA2, khach1);

            kiemTra(
                    hoaDon.getSoLuongVeConHieuLuc() == 1,
                    "Huy ve khong cap nhat hoa don"
            );

            System.out.println(
                    "[OK] Huy rieng ve A2, con "
                    + hoaDon.getSoLuongVeConHieuLuc()
                    + " ve hieu luc"
            );

            // 16. Kiểm tra hai luồng đặt cùng ghế A3.
            kiemTraSoGheKhongBiDatTrung(
                    bookingService, khach1, khach2
            );

            System.out.println(
                    "[OK] Kiem tra dat ve dong thoi thanh cong"
            );

            // 17. Kiểm tra đọc đánh giá.
            // Các suất đang ở tương lai nên chưa được đánh giá.
            kiemTra(
                    danhGiaService
                            .layDanhGiaTheoPhim("P01")
                            .isEmpty(),
                    "Danh sach danh gia ban dau phai rong"
            );

            System.out.println(
                    "[OK] DanhGiaService tra ve danh sach rong"
            );

            // 18. Kiểm tra dữ liệu đã lưu.
            System.out.println(
                    "[OK] Repositories: phim=" + phimRepo.count()
                    + ", phong=" + phongRepo.count()
                    + ", suat=" + suatRepo.count()
                    + ", hoaDon=" + hoaDonRepo.count()
                    + ", ve=" + veRepo.count()
            );

            System.out.println(
                    "===== DEMO JAVA CORE THANH CONG ====="
            );

        } finally {
            // Xử lý hết thông báo đã nhận và đóng Worker.
            notificationService.dongLai();
        }
    }

    /**
     * Tạo chuỗi mã suất chiếu để quan sát thứ tự sắp xếp.
     */
    private static String maSuat(List<SuatChieu> danhSach) {

        return danhSach.stream()
                .map(SuatChieu::getMaSuatChieu)
                .reduce((a, b) -> a + ", " + b)
                .orElse("(rong)");
    }

    /**
     * Dừng kịch bản demo nếu điều kiện kiểm tra không đạt.
     */
    private static void kiemTra(
            boolean dieuKien, String thongBao) {

        if (!dieuKien) {
            throw new IllegalStateException(thongBao);
        }
    }

    /**
     * Kiểm tra hai yêu cầu đặt cùng một ghế.
     * Chỉ một yêu cầu được phép đặt thành công.
     */
    private static void kiemTraSoGheKhongBiDatTrung(
            BookingService bookingService,
            KhachHang khach1,
            KhachHang khach2) throws Exception {

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch batDau = new CountDownLatch(1);

        try {
            Future<Boolean> f1 = executor.submit(
                    () -> datGheDongThoi(
                            bookingService, khach1, batDau
                    )
            );

            Future<Boolean> f2 = executor.submit(
                    () -> datGheDongThoi(
                            bookingService, khach2, batDau
                    )
            );

            batDau.countDown();

            int soLanThanhCong =
                    (f1.get() ? 1 : 0)
                    + (f2.get() ? 1 : 0);

            kiemTra(
                    soLanThanhCong == 1,
                    "Ghe A3 phai chi duoc dat mot lan"
            );

        } finally {
            executor.shutdown();
        }
    }

    /**
     * Thực hiện yêu cầu đặt ghế trong một luồng riêng.
     */
    private static boolean datGheDongThoi(
            BookingService bookingService,
            KhachHang khach,
            CountDownLatch batDau) throws Exception {

        batDau.await();

        try {
            bookingService.taoDonDatVe(
                    khach, "SC01", List.of("A3")
            );

            return true;

        } catch (SeatUnavailableException dungNhuMongDoi) {
            return false;
        }
    }
}
