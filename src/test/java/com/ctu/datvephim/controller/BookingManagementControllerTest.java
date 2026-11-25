package com.ctu.datvephim.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import com.ctu.datvephim.concurrent.NotificationType;
import com.ctu.datvephim.model.Ghe;
import com.ctu.datvephim.model.HoaDon;
import com.ctu.datvephim.model.KhachHang;
import com.ctu.datvephim.model.LoaiGhe;
import com.ctu.datvephim.model.NguoiDung;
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
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.security.SessionTokenService;
import com.ctu.datvephim.service.BookingService;

/**
 *
 * Kiểm thử REST API quản lý đơn đặt vé:
 *
 * Sử dụng Spring Security, BookingService và InMemoryRepository thực tế.
 */
@SpringBootTest
@AutoConfigureMockMvc
class BookingManagementControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BookingService bookingService;

    @Autowired
    private SessionTokenService sessionTokenService;

    @Autowired
    private BookingEventPublisher eventPublisher;

    @Autowired
    @Qualifier("nguoiDungRepository")
    private IGenericRepository<NguoiDung, String> nguoiDungRepository;

    @Autowired
    @Qualifier("phimRepository")
    private IGenericRepository<Phim, String> phimRepository;

    @Autowired
    @Qualifier("phongChieuRepository")
    private IGenericRepository<PhongChieu, String> phongChieuRepository;

    @Autowired
    @Qualifier("suatChieuRepository")
    private IGenericRepository<SuatChieu, String> suatChieuRepository;

    @Autowired
    @Qualifier("hoaDonRepository")
    private IGenericRepository<HoaDon, String> hoaDonRepository;

    @Autowired
    @Qualifier("veRepository")
    private IGenericRepository<VeXemPhim, String> veRepository;

    private final List<String> maDonDaTao = new ArrayList<>();

    private String maPhim;
    private String maPhong;
    private String maSuat;

    private KhachHang khachHangA;
    private KhachHang khachHangB;

    private String tokenA;
    private String tokenB;

    // =================================================
    // CHUẨN BỊ DỮ LIỆU TRƯỚC MỖI TEST
    // =================================================

    @BeforeEach
    void setUp() throws Exception {

        // Mỗi test sử dụng bộ mã riêng.
        String id = UUID.randomUUID()
                .toString()
                .replace("-", "");

        maPhim = "P-" + id;
        maPhong = "PC-" + id;
        maSuat = "SC-" + id;

        // 1. Tạo hai khách hàng.
        khachHangA = taoKhachHang(
                "KH-A-" + id,
                "a." + id + "@example.com");

        khachHangB = taoKhachHang(
                "KH-B-" + id,
                "b." + id + "@example.com");

        nguoiDungRepository.save(
                khachHangA.getId(), khachHangA);

        nguoiDungRepository.save(
                khachHangB.getId(), khachHangB);

        // 2. Tạo Bearer Token thật cho mỗi khách hàng.
        tokenA = sessionTokenService.taoToken(khachHangA);
        tokenB = sessionTokenService.taoToken(khachHangB);

        // 3. Tạo phim đang kinh doanh.
        Phim phim = new Phim(
                maPhim,
                "Phim kiem thu",
                LocalDate.of(2025, 1, 1),
                120,
                "Dao dien A",
                "Viet Nam",
                "Mo ta",
                null,
                List.of(),
                List.of(),
                true);

        // 4. Tạo phòng chiếu.
        PhongChieu phong = new PhongChieu(
                maPhong,
                "Phong kiem thu",
                TrangThaiPhongChieu.HOAT_DONG);

        // 5. Tạo hai ghế.
        Ghe gheThuong = new Ghe(
                "G01",
                "A1",
                LoaiGhe.GHE_THUONG,
                phong,
                BigDecimal.ZERO);

        Ghe gheVip = new Ghe(
                "G02",
                "A2",
                LoaiGhe.GHE_VIP,
                phong,
                new BigDecimal("20000"));

        phong.themGhe(gheThuong);
        phong.themGhe(gheVip);

        // 6. Tạo suất chiếu tương lai.
        LocalDateTime batDau =
                LocalDateTime.now().plusDays(3);

        SuatChieu suat = new SuatChieu(
                maSuat,
                batDau,
                batDau.plusHours(2),
                new BigDecimal("80000"),
                phong,
                TrangThaiSuatChieu.SAP_CHIEU,
                phim);

        // 7. Lưu vào Repository thật của Spring.
        phimRepository.save(maPhim, phim);
        phongChieuRepository.save(maPhong, phong);
        suatChieuRepository.save(maSuat, suat);
    }

    /**
     * Tạo một khách hàng phục vụ kiểm thử.
     */
    private KhachHang taoKhachHang(
            String ma,
            String email) {

        return new KhachHang(
                ma,
                "hash-test",
                TrangThaiTaiKhoan.HOAT_DONG,
                "Khach hang test",
                email,
                "0912345678",
                LocalDate.of(2000, 1, 1),
                "Can Tho",
                "Nam");
    }

    /**
     * Tạo đơn bằng BookingService thật.
     *
     * Không tự tạo hóa đơn hoặc vé thủ công.
     */
    private HoaDon taoDon(
            KhachHang khachHang,
            String... maGhe) throws Exception {

        HoaDon don = bookingService.taoDonDatVe(
                khachHang,
                maSuat,
                List.of(maGhe));

        maDonDaTao.add(don.getMaHoaDon());

        return don;
    }

    /**
     * Chuẩn hóa giá trị Authorization Header.
     */
    private String bearer(String token) {
        return "Bearer " + token;
    }

    // =================================================
    // DỌN DẸP DỮ LIỆU SAU MỖI TEST
    // =================================================

    @AfterEach
    void donDep() {

        // 1. Xóa các vé và hóa đơn do test tạo.
        for (String maDon : maDonDaTao) {

            hoaDonRepository.findById(maDon)
                    .ifPresent(don -> {
                        for (VeXemPhim ve : don.getDanhSachVe()) {
                            veRepository.deleteById(ve.getMaVe());
                        }
                    });

            hoaDonRepository.deleteById(maDon);
        }

        maDonDaTao.clear();

        // 2. Thu hồi token và xóa tài khoản test.
        if (khachHangA != null) {

            sessionTokenService.thuHoiTatCaTokenCuaTaiKhoan(
                    khachHangA.getId());

            nguoiDungRepository.deleteById(
                    khachHangA.getId());
        }

        if (khachHangB != null) {

            sessionTokenService.thuHoiTatCaTokenCuaTaiKhoan(
                    khachHangB.getId());

            nguoiDungRepository.deleteById(
                    khachHangB.getId());
        }

        // 3. Xóa suất chiếu, phòng và phim của test.
        if (maSuat != null) {
            suatChieuRepository.deleteById(maSuat);
        }

        if (maPhong != null) {
            phongChieuRepository.deleteById(maPhong);
        }

        if (maPhim != null) {
            phimRepository.deleteById(maPhim);
        }
    }

    // =================================================
    // C01 - XEM LỊCH SỬ ĐẶT VÉ THÀNH CÔNG
    // =================================================

    @Test
    @DisplayName("C01: Khach hang xem lich su thanh cong")
    void c01_xemLichSuThanhCong() throws Exception {

        HoaDon don = taoDon(khachHangA, "G01");

        mockMvc.perform(
                get("/api/bookings/me")
                    .header(
                        HttpHeaders.AUTHORIZATION,
                        bearer(tokenA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].maDon")
                        .value(don.getMaHoaDon()))
                .andExpect(jsonPath("$[0].maKhachHang")
                        .value(khachHangA.getId()))
                .andExpect(jsonPath("$[0].trangThai")
                        .value("CHUA_THANH_TOAN"));
    }

    // =================================================
    // C02 - CHƯA CÓ ĐƠN TRẢ DANH SÁCH RỖNG
    // =================================================

    @Test
    @DisplayName("C02: Chua co don tra mang rong")
    void c02_chuaCoDonTraMangRong() throws Exception {

        mockMvc.perform(
                get("/api/bookings/me")
                    .header(
                        HttpHeaders.AUTHORIZATION,
                        bearer(tokenA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // =================================================
    // C03 - CHƯA ĐĂNG NHẬP KHÔNG XEM ĐƯỢC LỊCH SỬ
    // =================================================

    @Test
    @DisplayName("C03: Khong dang nhap tra HTTP 401")
    void c03_khongDangNhapTra401() throws Exception {

        mockMvc.perform(get("/api/bookings/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error")
                        .value("UNAUTHENTICATED"));
    }

    // =================================================
    // C04 - KHÔNG XEM ĐƯỢC ĐƠN CỦA NGƯỜI KHÁC
    // =================================================

    @Test
    @DisplayName("C04: Khong xem duoc don cua nguoi khac")
    void c04_khongXemDonNguoiKhac() throws Exception {

        // Đơn thuộc KH-B.
        HoaDon donB = taoDon(khachHangB, "G01");

        // KH-A cố gắng xem đơn của KH-B.
        mockMvc.perform(
                get("/api/bookings/{maDon}",
                        donB.getMaHoaDon())
                    .header(
                        HttpHeaders.AUTHORIZATION,
                        bearer(tokenA)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("NOT_FOUND"));
    }

    // =================================================
    // C05 - XEM CHI TIẾT ĐƠN HỢP LỆ
    // =================================================

    @Test
    @DisplayName("C05: Xem chi tiet don hop le")
    void c05_xemChiTietDonHopLe() throws Exception {

        HoaDon don = taoDon(khachHangA, "G01");

        mockMvc.perform(
                get("/api/bookings/{maDon}",
                        don.getMaHoaDon())
                    .header(
                        HttpHeaders.AUTHORIZATION,
                        bearer(tokenA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maDon")
                        .value(don.getMaHoaDon()))
                .andExpect(jsonPath("$.maSuatChieu")
                        .value(maSuat))
                .andExpect(jsonPath("$.maKhachHang")
                        .value(khachHangA.getId()))
                .andExpect(jsonPath("$.tongTien")
                        .value(80000))
                .andExpect(jsonPath("$.danhSachVe.length()")
                        .value(1))
                .andExpect(jsonPath("$.danhSachVe[0].maGhe")
                        .value("G01"));
    }

    // =================================================
    // C06 - ĐƠN KHÔNG TỒN TẠI
    // =================================================

    @Test
    @DisplayName("C06: Don khong ton tai tra HTTP 404")
    void c06_donKhongTonTaiTra404() throws Exception {

        mockMvc.perform(
                get("/api/bookings/HD-KHONG-TON-TAI")
                    .header(
                        HttpHeaders.AUTHORIZATION,
                        bearer(tokenA)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error")
                        .value("NOT_FOUND"));
    }

    // =================================================
    // C07 - HỦY ĐƠN CHƯA THANH TOÁN THÀNH CÔNG
    // =================================================

    @Test
    @DisplayName("C07: Huy don chua thanh toan thanh cong")
    void c07_huyDonThanhCong() throws Exception {

        HoaDon don = taoDon(
                khachHangA, "G01", "G02");

        mockMvc.perform(
                post("/api/bookings/{maDon}/cancel",
                        don.getMaHoaDon())
                    .header(
                        HttpHeaders.AUTHORIZATION,
                        bearer(tokenA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maDon")
                        .value(don.getMaHoaDon()))
                .andExpect(jsonPath("$.trangThai")
                        .value("DA_HUY"))
                .andExpect(jsonPath("$.tongTien")
                        .value(0))
                .andExpect(jsonPath("$.danhSachVe.length()")
                        .value(2))
                .andExpect(jsonPath("$.danhSachVe[0].trangThai")
                        .value("DA_HUY"))
                .andExpect(jsonPath("$.danhSachVe[1].trangThai")
                        .value("DA_HUY"));

        // Kiểm tra dữ liệu nghiệp vụ thật.
        assertEquals(
                TrangThaiHoaDon.DA_HUY,
                don.getTrangThai());

        assertTrue(
                don.getDanhSachVe()
                    .stream()
                    .allMatch(VeXemPhim::kiemTraVeDaHuy));
    }

    // =================================================
    // C08 - HỦY LẠI ĐƠN ĐÃ HỦY
    // =================================================

    @Test
    @DisplayName("C08: Huy don da huy tra HTTP 409")
    void c08_huyDonDaHuyTra409() throws Exception {

        HoaDon don = taoDon(khachHangA, "G01");

        // Hủy thành công lần thứ nhất.
        bookingService.huyDonDatVe(
                don.getMaHoaDon(),
                khachHangA);

        // Cố gắng hủy lần thứ hai qua API.
        mockMvc.perform(
                post("/api/bookings/{maDon}/cancel",
                        don.getMaHoaDon())
                    .header(
                        HttpHeaders.AUTHORIZATION,
                        bearer(tokenA)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error")
                        .value("BOOKING_NOT_ALLOWED"));
    }

    // =================================================
    // C09 - KHÔNG HỦY ĐƠN ĐÃ THANH TOÁN
    // =================================================

    @Test
    @DisplayName("C09: Don da thanh toan khong duoc huy")
    void c09_huyDonDaThanhToanTra409() throws Exception {

        HoaDon don = taoDon(khachHangA, "G01");

        // Chỉ mô phỏng trạng thái đã thanh toán trong test.
        // Không xây dựng API thanh toán mới.
        don.capNhatTrangThai(
                TrangThaiHoaDon.DA_THANH_TOAN);

        mockMvc.perform(
                post("/api/bookings/{maDon}/cancel",
                        don.getMaHoaDon())
                    .header(
                        HttpHeaders.AUTHORIZATION,
                        bearer(tokenA)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error")
                        .value("BOOKING_NOT_ALLOWED"));

        assertEquals(
                TrangThaiHoaDon.DA_THANH_TOAN,
                don.getTrangThai());
    }

    // =================================================
    // C10 - KHÔNG HỦY ĐƯỢC ĐƠN NGƯỜI KHÁC
    // =================================================

    @Test
    @DisplayName("C10: Khong huy duoc don nguoi khac")
    void c10_khongHuyDonNguoiKhac() throws Exception {

        // Đơn thuộc KH-B.
        HoaDon donB = taoDon(khachHangB, "G01");

        // KH-A cố tình gọi API hủy.
        mockMvc.perform(
                post("/api/bookings/{maDon}/cancel",
                        donB.getMaHoaDon())
                    .header(
                        HttpHeaders.AUTHORIZATION,
                        bearer(tokenA)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("NOT_FOUND"));

        // Hóa đơn và vé không được thay đổi.
        assertEquals(
                TrangThaiHoaDon.CHUA_THANH_TOAN,
                donB.getTrangThai());

        assertTrue(
                donB.getDanhSachVe()
                    .get(0)
                    .kiemTraVeDaDat());
    }

    // =================================================
    // C11 - HỦY ĐƠN GIẢI PHÓNG GHẾ
    // =================================================

    @Test
    @DisplayName("C11: Huy don giai phong ghe")
    void c11_huyDonGiaiPhongGhe() throws Exception {

        HoaDon don = taoDon(khachHangA, "G01");

        // Trước khi hủy, ghế đã được đặt.
        assertFalse(
                bookingService.kiemTraGheTrong(
                        maSuat, "G01"));

        // Hủy đơn thông qua REST API.
        mockMvc.perform(
                post("/api/bookings/{maDon}/cancel",
                        don.getMaHoaDon())
                    .header(
                        HttpHeaders.AUTHORIZATION,
                        bearer(tokenA)))
                .andExpect(status().isOk());

        // Sau khi hủy, ghế phải được giải phóng.
        assertTrue(
                bookingService.kiemTraGheTrong(
                        maSuat, "G01"));

        // API trạng thái ghế vẫn hoạt động.
        mockMvc.perform(
                get("/api/showtimes/{maSuat}/seats",
                        maSuat))
                .andExpect(status().isOk());
    }

    // =================================================
    // C12 - HỦY ĐƠN PHÁT SỰ KIỆN HUY_VE
    // =================================================

    @Test
    @DisplayName("C12: Huy don phat dung su kien HUY_VE")
    void c12_huyDonPhatSuKien() throws Exception {

        HoaDon don = taoDon(khachHangA, "G01");

        AtomicInteger soSuKien =
                new AtomicInteger();

        AtomicReference<BookingEvent> suKien =
                new AtomicReference<>();

        // Tạo Listener phục vụ kiểm thử.
        BookingEventListener listener = event -> {

            if (event.getLoaiSuKien()
                    == NotificationType.HUY_VE
                    && event.getMaHoaDon()
                        .equals(don.getMaHoaDon())) {

                suKien.set(event);
                soSuKien.incrementAndGet();
            }
        };

        eventPublisher.dangKyListener(listener);

        try {

            // Gọi API hủy đơn.
            mockMvc.perform(
                    post("/api/bookings/{maDon}/cancel",
                            don.getMaHoaDon())
                        .header(
                            HttpHeaders.AUTHORIZATION,
                            bearer(tokenA)))
                    .andExpect(status().isOk());

            // Kiểm tra số lần phát sự kiện.
            assertEquals(1, soSuKien.get());

            // Kiểm tra nội dung sự kiện.
            assertNotNull(suKien.get());

            assertEquals(
                    NotificationType.HUY_VE,
                    suKien.get().getLoaiSuKien());

            assertEquals(
                    khachHangA.getEmail(),
                    suKien.get().getEmailNguoiNhan());

        } finally {

            // Không để Listener test ảnh hưởng test khác.
            eventPublisher.huyDangKyListener(listener);
        }
    }

    // =================================================
    // C13 - LỖI NGHIỆP VỤ TRẢ JSON THỐNG NHẤT
    // =================================================

    @Test
    @DisplayName("C13: Loi nghiep vu tra ApiErrorResponse")
    void c13_loiNghiepVuTraJsonThongNhat()
            throws Exception {

        HoaDon don = taoDon(khachHangA, "G01");

        // Tạo tình huống không được phép hủy.
        don.capNhatTrangThai(
                TrangThaiHoaDon.DA_THANH_TOAN);

        String url = "/api/bookings/"
                + don.getMaHoaDon()
                + "/cancel";

        mockMvc.perform(
                post(url)
                    .header(
                        HttpHeaders.AUTHORIZATION,
                        bearer(tokenA)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error")
                        .value("BOOKING_NOT_ALLOWED"))
                .andExpect(jsonPath("$.message").isString())
                .andExpect(jsonPath("$.path").value(url));
    }

    // =================================================
    // C14 - KHÔNG CÓ TOKEN KHÔNG ĐƯỢC HỦY ĐƠN
    // =================================================

    @Test
    @DisplayName("C14: Khong co token khong huy duoc don")
    void c14_khongCoTokenKhongHuyDuocDon()
            throws Exception {

        HoaDon don = taoDon(khachHangA, "G01");

        // Không gửi Authorization Header.
        mockMvc.perform(
                post("/api/bookings/{maDon}/cancel",
                        don.getMaHoaDon()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error")
                        .value("UNAUTHENTICATED"));

        // Đơn không được phép thay đổi.
        assertEquals(
                TrangThaiHoaDon.CHUA_THANH_TOAN,
                don.getTrangThai());
    }
}
