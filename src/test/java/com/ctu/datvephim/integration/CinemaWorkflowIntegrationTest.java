package com.ctu.datvephim.integration;

import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MvcResult;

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
import com.ctu.datvephim.model.VeXemPhim;

import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.testutil.AdminApiTestBase;

import tools.jackson.databind.JsonNode;

/**
 * Kiểm thử tích hợp nghiệp vụ quản lý, đặt vé, hủy đơn và đánh giá phim.
 *
 * Sử dụng Controller, Service, Security và Repository thực tế trong cùng Spring ApplicationContext.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("cinema-workflow-test")
@DirtiesContext(
        classMode = DirtiesContext.ClassMode.AFTER_CLASS
)
@DisplayName("Cinema Business Workflow Integration Tests")
class CinemaWorkflowIntegrationTest extends AdminApiTestBase {

    @Autowired
    @Qualifier("phongChieuRepository")
    private IGenericRepository<PhongChieu, String> phongRepo;

    @Autowired
    @Qualifier("suatChieuRepository")
    private IGenericRepository<SuatChieu, String> suatRepo;

    @Autowired
    @Qualifier("veRepository")
    private IGenericRepository<VeXemPhim, String> veRepo;

    @Autowired
    @Qualifier("hoaDonRepository")
    private IGenericRepository<HoaDon, String> hoaDonRepo;

    /**
     * Kiểm tra luồng nghiệp vụ hoàn chỉnh giữa quản lý và khách hàng.
     */
    @Test
    @DisplayName(
        "Manager configuration, customer booking, "
        + "cancellation and movie reviews"
    )
    void completeCinemaWorkflow() throws Exception {

        // ========================================
        // 1. Chuẩn bị tài khoản và mã dữ liệu.
        // ========================================

        String manager = tokenQuanLy();

        String customer = tokenKhachHang();

        String anotherCustomer = tokenKhachHang();

        String maPhim = ma("P-INT-");

        String maPhong = ma("PC-INT-");

        String maPhongKhac = ma("PC-OTHER-");

        String maSuat = ma("SC-INT-");

        String movieUrl = "/api/movies/" + maPhim;

        String adminMovieUrl = "/api/admin/movies/" + maPhim;

        String adminShowtimeUrl = "/api/admin/showtimes/" + maSuat;

        String seatsUrl = "/api/showtimes/" + maSuat + "/seats";

        // ========================================
        // 2. Quản lý thêm phim qua REST API thật.
        // ========================================

        Map<String, Object> movieBody =
                new LinkedHashMap<>();

        movieBody.put("maPhim", maPhim);

        movieBody.put(
                "tenPhim",
                "Phim tich hop " + maPhim
        );

        movieBody.put(
                "ngayPhatHanh",
                LocalDate.now().minusDays(30).toString()
        );

        movieBody.put("thoiLuong", 120);

        movieBody.put("tenDaoDien", "Dao dien test");

        movieBody.put("quocGia", "Viet Nam");

        movieBody.put("moTa", "Phim kiem thu tich hop");

        movieBody.put(
                "theLoai",
                List.of(
                    Map.of(
                        "maTheLoai", "TL-INT",
                        "tenTheLoai", "Phieu luu",
                        "moTa", ""
                    )
                )
        );

        movieBody.put(
                "dienVien",
                List.of("Dien vien A", "Dien vien B")
        );

        guiPost(
                "/api/admin/movies",
                manager,
                movieBody
        )
        .andExpect(status().isCreated())
        .andExpect(
                jsonPath("$.maPhim").value(maPhim)
        )
        .andExpect(
                jsonPath("$.dangKinhDoanh").value(true)
        );

        // Khách chưa đăng nhập nhìn thấy phim vừa tạo.
        mockMvc.perform(get(movieUrl))
                .andExpect(status().isOk())
                .andExpect(
                    jsonPath("$.maPhim").value(maPhim)
                );

        mockMvc.perform(get("/api/movies"))
                .andExpect(status().isOk())
                .andExpect(
                    jsonPath("$[*].maPhim", hasItem(maPhim))
                );

        // ========================================
        // 3. Quản lý tạo phòng chiếu.
        // ========================================

        guiPost(
                "/api/admin/rooms",
                manager,
                Map.of(
                    "maPhongChieu", maPhong,
                    "tenPhongChieu", "Phong tich hop"
                )
        )
        .andExpect(status().isCreated())
        .andExpect(
                jsonPath("$.trangThai").value("HOAT_DONG")
        )
        .andExpect(
                jsonPath("$.soLuongGhe").value(0)
        );

        // Tạo phòng khác hợp lệ để kiểm tra đổi phòng.
        taoPhongCoGhe(manager, maPhongKhac, 2);

        String adminSeatsUrl =
                "/api/admin/rooms/" + maPhong + "/seats";

        // ========================================
        // 4. Thêm ghế thường và ghế VIP.
        // ========================================

        guiPost(
                adminSeatsUrl,
                manager,
                Map.of(
                    "maGhe", "G1",
                    "soGhe", "A1",
                    "loaiGhe", "GHE_THUONG",
                    "phuPhi", 0
                )
        )
        .andExpect(status().isCreated());

        guiPost(
                adminSeatsUrl,
                manager,
                Map.of(
                    "maGhe", "G2",
                    "soGhe", "A2",
                    "loaiGhe", "GHE_VIP",
                    "phuPhi", 20000
                )
        )
        .andExpect(status().isCreated());

        guiGet(
                "/api/admin/rooms/" + maPhong,
                manager
        )
        .andExpect(status().isOk())
        .andExpect(
                jsonPath("$.soLuongGhe").value(2)
        );

        // ========================================
        // 5. Quản lý tạo suất chiếu trong tương lai.
        // ========================================

        LocalDateTime batDau = gioChieu(3);

        taoSuat(
                manager,
                maSuat,
                maPhim,
                maPhong,
                batDau,
                80000
        )
        .andExpect(status().isCreated())
        .andExpect(
                jsonPath("$.maSuatChieu").value(maSuat)
        )
        .andExpect(
                jsonPath("$.trangThai").value("SAP_CHIEU")
        );

        // ========================================
        // 6. Kiểm tra các API công khai với cả 3 trạng thái truy cập.
        // ========================================

        List<String> publicUrls = List.of(

                "/api/movies",

                movieUrl,

                movieUrl + "/showtimes",

                "/api/showtimes/available",

                "/api/showtimes/" + maSuat,

                seatsUrl,

                movieUrl + "/reviews"
        );

        for (String url : publicUrls) {

            // Người chưa đăng nhập.
            mockMvc.perform(get(url))
                    .andExpect(status().isOk());

            // Khách hàng.
            guiGet(url, customer)
                    .andExpect(status().isOk());

            // Quản lý.
            guiGet(url, manager)
                    .andExpect(status().isOk());
        }

        mockMvc.perform(
                get(movieUrl + "/showtimes")
                        .param("sort", "time")
        )
        .andExpect(status().isOk())
        .andExpect(
                jsonPath(
                    "$[*].maSuatChieu",
                    hasItem(maSuat)
                )
        );

        mockMvc.perform(
                get("/api/showtimes/available")
        )
        .andExpect(status().isOk())
        .andExpect(
                jsonPath(
                    "$[*].maSuatChieu",
                    hasItem(maSuat)
                )
        );

        // ========================================
        // 7. Kiểm tra sơ đồ ghế và giá dự kiến.
        // ========================================

        assertSeat(
                seatsUrl, "G1", "TRONG", 80000
        );

        assertSeat(
                seatsUrl, "G2", "TRONG", 100000
        );

        // ========================================
        // 8. Khách hàng đặt đồng thời hai ghế trong cùng một đơn.
        // ========================================

        MvcResult bookingResult = datVe(
                customer,
                maSuat,
                "G1",
                "G2"
        );

        assertEquals(
                201,
                bookingResult.getResponse().getStatus()
        );

        JsonNode booking = json(bookingResult);

        String maDon =
                booking.get("maDon").asString();

        assertEquals(
                "CHUA_THANH_TOAN",
                booking.get("trangThai").asString()
        );

        assertEquals(
                2,
                booking.get("danhSachVe").size()
        );

        assertMoney(
                180000,
                booking.get("tongTien").decimalValue()
        );

        assertSeat(
                seatsUrl, "G1", "DA_DAT", 80000
        );

        assertSeat(
                seatsUrl, "G2", "DA_DAT", 100000
        );

        // ========================================
        // 9. Khách hàng khác đặt ghế đã được đặt.
        // ========================================

        guiPost(
                "/api/bookings",
                anotherCustomer,
                Map.of(
                    "maSuatChieu", maSuat,
                    "danhSachMaGhe", List.of("G1")
                )
        )
        .andExpect(status().isConflict())
        .andExpect(
                jsonPath("$.error")
                    .value("SEAT_UNAVAILABLE")
        );

        // Đơn thất bại không tạo hóa đơn dư.
        guiGet(
                "/api/bookings/me",
                anotherCustomer
        )
        .andExpect(status().isOk())
        .andExpect(
                jsonPath("$.length()").value(0)
        );

        // ========================================
        // 10. Kiểm tra lịch sử và quyền sở hữu.
        // ========================================

        guiGet("/api/bookings/me", customer)
                .andExpect(status().isOk())
                .andExpect(
                    jsonPath("$[*].maDon", hasItem(maDon))
                );

        String bookingUrl =
                "/api/bookings/" + maDon;

        guiGet(bookingUrl, customer)
                .andExpect(status().isOk())
                .andExpect(
                    jsonPath("$.maDon").value(maDon)
                );

        guiGet(bookingUrl, anotherCustomer)
                .andExpect(status().isNotFound())
                .andExpect(
                    jsonPath("$.error").value("NOT_FOUND")
                );

        guiPost(
                bookingUrl + "/cancel",
                anotherCustomer,
                null
        )
        .andExpect(status().isNotFound());

        // ========================================
        // 11. Quản lý không được sửa suất chiếu đang có vé hiệu lực.
        // ========================================

        guiPut(
                adminShowtimeUrl + "/price",
                manager,
                Map.of("giaVeCoBan", 90000)
        )
        .andExpect(status().isConflict())
        .andExpect(
                jsonPath("$.error")
                    .value("ADMIN_OPERATION_NOT_ALLOWED")
        );

        guiPut(
                adminShowtimeUrl + "/time",
                manager,
                Map.of(
                    "thoiGianBatDau",
                    batDau.plusDays(1).toString(),

                    "thoiGianKetThuc",
                    batDau.plusDays(1)
                          .plusMinutes(150)
                          .toString()
                )
        )
        .andExpect(status().isConflict())
        .andExpect(
                jsonPath("$.error")
                    .value("ADMIN_OPERATION_NOT_ALLOWED")
        );

        guiPut(
                adminShowtimeUrl + "/room",
                manager,
                Map.of("maPhongChieu", maPhongKhac)
        )
        .andExpect(status().isConflict())
        .andExpect(
                jsonPath("$.error")
                    .value("ADMIN_OPERATION_NOT_ALLOWED")
        );

        guiPost(
                adminShowtimeUrl + "/cancel",
                manager,
                null
        )
        .andExpect(status().isConflict())
        .andExpect(
                jsonPath("$.error")
                    .value("ADMIN_OPERATION_NOT_ALLOWED")
        );

        // Các thao tác thất bại không làm đổi dữ liệu.
        guiGet(adminShowtimeUrl, manager)
                .andExpect(status().isOk())
                .andExpect(
                    jsonPath("$.giaVeCoBan").value(80000)
                )
                .andExpect(
                    jsonPath("$.maPhongChieu").value(maPhong)
                )
                .andExpect(
                    jsonPath("$.trangThai").value("SAP_CHIEU")
                );

        // ========================================
        // 12. Khách hàng chưa xem phim không thể gửi đánh giá.
        // ========================================

        guiPost(
                movieUrl + "/reviews",
                customer,
                reviewBody(5, "Phim hay")
        )
        .andExpect(status().isConflict())
        .andExpect(
                jsonPath("$.error").value("REVIEW_NOT_ALLOWED")
        );

        // ========================================
        // 13. Khách hàng hủy đơn của chính mình.
        // ========================================

        guiPost(
                bookingUrl + "/cancel",
                customer,
                null
        )
        .andExpect(status().isOk())
        .andExpect(
                jsonPath("$.trangThai").value("DA_HUY")
        )
        .andExpect(
                jsonPath("$.tongTien").value(0)
        )
        .andExpect(
                jsonPath("$.danhSachVe[0].trangThai")
                    .value("DA_HUY")
        )
        .andExpect(
                jsonPath("$.danhSachVe[1].trangThai")
                    .value("DA_HUY")
        );

        assertSeat(
                seatsUrl, "G1", "TRONG", 80000
        );

        assertSeat(
                seatsUrl, "G2", "TRONG", 100000
        );

        // Không còn vé hiệu lực của suất chiếu.
        assertTrueNoActiveTickets(maSuat);

        // ========================================
        // 14. Sau khi hủy đơn, quản lý đổi giá khi điều kiện nghiệp vụ cho phép.
        // ========================================

        guiPut(
                adminShowtimeUrl + "/price",
                manager,
                Map.of("giaVeCoBan", 90000)
        )
        .andExpect(status().isOk())
        .andExpect(
                jsonPath("$.giaVeCoBan").value(90000)
        );

        assertSeat(
                seatsUrl, "G1", "TRONG", 90000
        );

        assertSeat(
                seatsUrl, "G2", "TRONG", 110000
        );

        // Khách hàng khác có thể đặt lại ghế.
        MvcResult secondBooking = datVe(
                anotherCustomer,
                maSuat,
                "G1"
        );

        assertEquals(
                201,
                secondBooking.getResponse().getStatus()
        );

        JsonNode secondOrder = json(secondBooking);

        assertMoney(
                90000,
                secondOrder.get("tongTien").decimalValue()
        );

        String secondOrderId =
                secondOrder.get("maDon").asString();

        guiPost(
                "/api/bookings/" + secondOrderId + "/cancel",
                anotherCustomer,
                null
        )
        .andExpect(status().isOk());

        // ========================================
        // 15. Quản lý hủy suất chiếu hợp lệ.
        // ========================================

        guiPost(
                adminShowtimeUrl + "/cancel",
                manager,
                null
        )
        .andExpect(status().isOk())
        .andExpect(
                jsonPath("$.trangThai").value("DA_HUY")
        );

        // ========================================
        // 16. Tạo fixture lịch sử hợp lệ riêng.
        // ========================================

        String reviewer = createHistoricalReviewer(maPhim);

        String reviewsUrl =
                movieUrl + "/reviews";

        assertReviewStatistics(
                maPhim, manager, 0.0, 0
        );

        // ========================================
        // 17. Tạo đánh giá.
        // ========================================

        MvcResult reviewResult = guiPost(
                reviewsUrl,
                reviewer,
                reviewBody(5, "Danh gia tich hop")
        )
        .andExpect(status().isCreated())
        .andExpect(
                jsonPath("$.cuaToi").value(true)
        )
        .andReturn();

        String maDanhGia = json(reviewResult)
                .get("maDanhGia")
                .asString();

        String reviewUrl =
                "/api/reviews/" + maDanhGia;

        assertReviewStatistics(
                maPhim, manager, 5.0, 1
        );

        // Không được đánh giá trùng phim.
        guiPost(
                reviewsUrl,
                reviewer,
                reviewBody(4, "Danh gia trung")
        )
        .andExpect(status().isConflict())
        .andExpect(
                jsonPath("$.error").value("DUPLICATE_RESOURCE")
        );

        // ========================================
        // 18. Kiểm tra quyền sở hữu đánh giá.
        // ========================================

        mockMvc.perform(get(reviewsUrl))
                .andExpect(status().isOk())
                .andExpect(
                    jsonPath("$[0].cuaToi").value(false)
                );

        guiGet(reviewsUrl, reviewer)
                .andExpect(status().isOk())
                .andExpect(
                    jsonPath("$[0].cuaToi").value(true)
                );

        guiGet(reviewsUrl, anotherCustomer)
                .andExpect(status().isOk())
                .andExpect(
                    jsonPath("$[0].cuaToi").value(false)
                );

        guiPut(
                reviewUrl,
                anotherCustomer,
                reviewBody(1, "Khong co quyen")
        )
        .andExpect(status().isNotFound());

        guiDelete(
                reviewUrl,
                anotherCustomer
        )
        .andExpect(status().isNotFound());

        // ========================================
        // 19. Sửa đánh giá.
        // ========================================

        guiPut(
                reviewUrl,
                reviewer,
                reviewBody(3, "Danh gia da cap nhat")
        )
        .andExpect(status().isNoContent());

        assertReviewStatistics(
                maPhim, manager, 3.0, 1
        );

        // ========================================
        // 20. Quản lý cập nhật phim đang có đánh giá.
        // ========================================

        Map<String, Object> updateBody =
                new LinkedHashMap<>(movieBody);

        updateBody.remove("maPhim");

        updateBody.put(
                "tenPhim",
                "Phim da cap nhat " + maPhim
        );

        guiPut(
                adminMovieUrl,
                manager,
                updateBody
        )
        .andExpect(status().isOk())
        .andExpect(
                jsonPath("$.tenPhim")
                    .value("Phim da cap nhat " + maPhim)
        );

        // Cập nhật phim không làm mất thống kê.
        assertReviewStatistics(
                maPhim, manager, 3.0, 1
        );

        // ========================================
        // 21. Xóa đánh giá cuối cùng.
        // ========================================

        guiDelete(reviewUrl, reviewer)
                .andExpect(status().isNoContent());

        assertReviewStatistics(
                maPhim, manager, 0.0, 0
        );

        mockMvc.perform(get(reviewsUrl))
                .andExpect(status().isOk())
                .andExpect(
                    jsonPath("$.length()").value(0)
                );

        // ========================================
        // 22. Ngừng và mở lại kinh doanh phim.
        // ========================================

        guiPost(
                adminMovieUrl + "/deactivate",
                manager,
                null
        )
        .andExpect(status().isOk())
        .andExpect(
                jsonPath("$.dangKinhDoanh").value(false)
        );

        mockMvc.perform(get(movieUrl))
                .andExpect(status().isNotFound());

        mockMvc.perform(get(reviewsUrl))
                .andExpect(status().isNotFound());

        guiPost(
                adminMovieUrl + "/activate",
                manager,
                null
        )
        .andExpect(status().isOk())
        .andExpect(
                jsonPath("$.dangKinhDoanh").value(true)
        );

        mockMvc.perform(get(movieUrl))
                .andExpect(status().isOk());
    }

    /**
     * Kiểm tra trạng thái và giá dự kiến của ghế.
     */
    private void assertSeat(
            String url,
            String maGhe,
            String expectedStatus,
            int expectedPrice
    ) throws Exception {

        JsonNode seats = json(
                mockMvc.perform(get(url))
                        .andExpect(status().isOk())
        );

        for (int i = 0; i < seats.size(); i++) {

            JsonNode seat = seats.get(i);

            if (maGhe.equals(
                    seat.get("maGhe").asString()
            )) {

                assertEquals(
                        expectedStatus,
                        seat.get("trangThai").asString()
                );

                assertMoney(
                        expectedPrice,
                        seat.get("giaVeDuKien").decimalValue()
                );

                return;
            }
        }

        fail("Không tìm thấy ghế " + maGhe);
    }

    /**
     * So sánh tiền theo giá trị, không phụ thuộc scale của BigDecimal.
     */
    private void assertMoney(
            int expected,
            BigDecimal actual
    ) {

        assertEquals(
                0,
                BigDecimal.valueOf(expected)
                          .compareTo(actual)
        );
    }

    /**
     * Xác nhận không còn vé đang đặt của suất chiếu.
     */
    private void assertTrueNoActiveTickets(
            String maSuat
    ) {

        assertEquals(
                0,
                veRepo.findAllBy(
                    ve -> maSuat.equals(
                            ve.getSuatChieu()
                              .getMaSuatChieu()
                        )
                        && ve.kiemTraVeDaDat()
                ).size()
        );
    }

    /**
     * Tạo body dùng chung cho API đánh giá.
     */
    private Map<String, Object> reviewBody(
            int score,
            String content
    ) {

        return Map.of(
                "diem", score,
                "noiDung", content
        );
    }

    /**
     * Kiểm tra thống kê ở cả API công khai và API quản lý.
     */
    private void assertReviewStatistics(
            String maPhim,
            String manager,
            double expectedScore,
            int expectedCount
    ) throws Exception {

        mockMvc.perform(
                get("/api/movies/" + maPhim)
        )
        .andExpect(status().isOk())
        .andExpect(
                jsonPath("$.xepHang").value(expectedScore)
        )
        .andExpect(
                jsonPath("$.soLuongDanhGia")
                    .value(expectedCount)
        );

        guiGet(
                "/api/admin/movies/" + maPhim,
                manager
        )
        .andExpect(status().isOk())
        .andExpect(
                jsonPath("$.xepHang").value(expectedScore)
        )
        .andExpect(
                jsonPath("$.soLuongDanhGia")
                    .value(expectedCount)
        );
    }

    /**
     * Chuẩn bị một khách hàng có vé hợp lệ của suất chiếu đã kết thúc.
     *
     * Chỉ sử dụng lưu trực tiếp Repository cho fixture lịch sử, không thay đổi quy tắc nghiệp vụ.
     */
    private String createHistoricalReviewer(String maPhim) throws Exception {

        String suffix = ma("RV-");

        String email =
                suffix.toLowerCase() + "@example.com";

        String password = "ReviewTest123!";

        KhachHang khach = authService.dangKy(

                "KH-" + suffix,

                password,

                "Khach hang danh gia",

                email,

                soDienThoai(),

                LocalDate.of(2000, 1, 1),

                "Can Tho",

                null
        );

        Phim phim = phimRepo.findById(maPhim)
                .orElseThrow();

        PhongChieu phong = new PhongChieu(

                "PC-" + suffix,

                "Phong lich su",

                TrangThaiPhongChieu.HOAT_DONG
        );

        Ghe ghe = new Ghe(

                "G-" + suffix,

                "A1",

                LoaiGhe.GHE_THUONG,

                phong,

                BigDecimal.ZERO
        );

        phong.themGhe(ghe);

        phongRepo.save(
                phong.getMaPhongChieu(),
                phong
        );

        LocalDateTime batDau =
                LocalDateTime.now().minusDays(3);

        LocalDateTime lucDat =
                batDau.minusDays(1);

        BigDecimal gia = BigDecimal.valueOf(80000);

        SuatChieu suat = new SuatChieu(

                "SC-" + suffix,

                batDau,

                batDau.plusMinutes(phim.getThoiLuong()),

                gia,

                phong,

                TrangThaiSuatChieu.DA_KET_THUC,

                phim
        );

        suatRepo.save(
                suat.getMaSuatChieu(),
                suat
        );

        VeXemPhim ve = new VeXemPhim(

                "VE-" + suffix,

                suat,

                ghe,

                lucDat,

                khach,

                gia
        );

        HoaDon don = new HoaDon(

                "HD-" + suffix,

                lucDat,

                khach,

                TrangThaiHoaDon.DA_THANH_TOAN
        );

        don.themVe(ve);

        veRepo.save(ve.getMaVe(), ve);

        hoaDonRepo.save(
                don.getMaHoaDon(),
                don
        );

        // Đăng nhập qua REST API để lấy token thật.
        MvcResult loginResult = mockMvc.perform(

                post("/api/auth/login")

                    .contentType(
                        MediaType.APPLICATION_JSON
                    )

                    .content(
                        objectMapper.writeValueAsString(
                            Map.of(
                                "email", email,
                                "matKhau", password
                            )
                        )
                    )
        )
        .andExpect(status().isOk())
        .andExpect(
                jsonPath("$.vaiTro").value("KHACH_HANG")
        )
        .andReturn();

        return json(loginResult)
                .get("accessToken")
                .asString();
    }
}