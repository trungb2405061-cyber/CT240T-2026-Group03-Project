package com.ctu.datvephim.integration;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.ctu.datvephim.model.HoaDon;
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TrangThaiHoaDon;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.service.AuthService;
import com.ctu.datvephim.testutil.BookingTestFixture;
import com.ctu.datvephim.testutil.MutableClock;
import com.ctu.datvephim.testutil.TokenClockTestConfig;

import tools.jackson.databind.ObjectMapper;

/**
 * Kiểm thử tích hợp cho giao diện quản lý đơn đặt vé (Thành viên 3 – Bước IV).
 *
 * Bao gồm:
 * - Quyền tải toàn bộ tài nguyên tĩnh HTML/CSS/JS của quản lý đơn.
 * - Các kịch bản tích hợp C01–C17 (trừ lỗi mất kết nối trình duyệt C14)
 *   với Spring Security, BookingManagementController và SessionTokenService thật.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TokenClockTestConfig.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@DisplayName("Booking Management UI & Integration Test (TV3 - Bước IV)")
class BookingManagementUiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AuthService authService;

    @Autowired
    private MutableClock mutableClock;

    @Autowired
    @Qualifier("phimRepository")
    private IGenericRepository<Phim, String> phimRepository;

    @Autowired
    @Qualifier("phongChieuRepository")
    private IGenericRepository<PhongChieu, String> phongRepository;

    @Autowired
    @Qualifier("suatChieuRepository")
    private IGenericRepository<SuatChieu, String> suatRepository;

    @Autowired
    @Qualifier("hoaDonRepository")
    private IGenericRepository<HoaDon, String> hoaDonRepository;

    private BookingTestFixture.DuLieu duLieu;

    @BeforeEach
    void setUp() throws Exception {
        duLieu = BookingTestFixture.napDuLieu(
                phimRepository,
                phongRepository,
                suatRepository);
    }

    private void dangKyKhachHang(String email) throws Exception {
        String body = """
                {
                  "hoTen": "Khach Hang TV3",
                  "email": "%s",
                  "matKhau": "MatKhau123!",
                  "soDienThoai": "0912345678",
                  "ngaySinh": "2004-05-15",
                  "diaChi": "Can Tho",
                  "gioiTinh": "Nam"
                }
                """.formatted(email);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }

    private String dangNhap(String email, String matKhau) throws Exception {
        String body = """
                {
                  "email": "%s",
                  "matKhau": "%s"
                }
                """.formatted(email, matKhau);

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("accessToken")
                .asString();
    }

    private String datVe(String token, String maSuat, String... danhSachMaGhe) throws Exception {
        StringBuilder gheJson = new StringBuilder();
        for (int i = 0; i < danhSachMaGhe.length; i++) {
            if (i > 0) {
                gheJson.append(", ");
            }
            gheJson.append("\"").append(danhSachMaGhe[i]).append("\"");
        }

        String body = """
                {
                  "maSuatChieu": "%s",
                  "danhSachMaGhe": [%s]
                }
                """.formatted(maSuat, gheJson);

        MvcResult result = mockMvc.perform(post("/api/bookings")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("maDon")
                .asString();
    }

    @Test
    @DisplayName("Phục vụ đầy đủ tài nguyên tĩnh HTML, CSS, JS của quản lý đơn")
    void phucVuTaiNguyenTinhQuanLyDon() throws Exception {
        mockMvc.perform(get("/pages/bookings.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-auth-required")))
                .andExpect(content().string(containsString("data-private")))
                .andExpect(content().string(containsString("/css/bookings.css")))
                .andExpect(content().string(containsString("/js/pages/bookings.js")));

        mockMvc.perform(get("/pages/booking-detail.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-auth-required")))
                .andExpect(content().string(containsString("data-private")))
                .andExpect(content().string(containsString("/css/bookings.css")))
                .andExpect(content().string(containsString("/js/pages/booking-detail.js")));

        String[] staticAssets = {
            "/css/bookings.css",
            "/js/api/bookingManagementApi.js",
            "/js/components/bookingCard.js",
            "/js/pages/bookings.js",
            "/js/pages/booking-detail.js"
        };

        for (String asset : staticAssets) {
            mockMvc.perform(get(asset))
                    .andExpect(status().isOk());
        }
    }

    @Test
    @DisplayName("C01-C12: Lịch sử rỗng -> đặt vé -> xem lịch sử/chi tiết -> bảo vệ quyền sở hữu -> hủy đơn -> giải phóng ghế")
    void kiemThuLuongQuanLyDonDayDu() throws Exception {
        String suffix = duLieu.maSuat().substring(3);
        String emailOwner = "owner." + suffix + "@example.com";
        String emailOther = "other." + suffix + "@example.com";

        dangKyKhachHang(emailOwner);
        dangKyKhachHang(emailOther);

        String ownerToken = dangNhap(emailOwner, "MatKhau123!");
        String otherToken = dangNhap(emailOther, "MatKhau123!");

        // C02: Khách hàng mới chưa có đơn -> mảng rỗng.
        mockMvc.perform(get("/api/bookings/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // Đặt 2 đơn cho cùng khách hàng (đơn 1 ghế G01, đơn 2 ghế G02).
        String maDon1 = datVe(ownerToken, duLieu.maSuat(), "G01");
        String maDon2 = datVe(ownerToken, duLieu.maSuat(), "G02");

        // C01: Xem lịch sử đơn hiển thị đúng 2 đơn của chủ sở hữu.
        mockMvc.perform(get("/api/bookings/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // C04: Xem chi tiết đơn hợp lệ.
        mockMvc.perform(get("/api/bookings/" + maDon1)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maDon").value(maDon1))
                .andExpect(jsonPath("$.maSuatChieu").value(duLieu.maSuat()))
                .andExpect(jsonPath("$.trangThai").value("CHUA_THANH_TOAN"))
                .andExpect(jsonPath("$.tongTien").value(80000))
                .andExpect(jsonPath("$.danhSachVe[0].maGhe").value("G01"))
                .andExpect(jsonPath("$.danhSachVe[0].trangThai").value("DA_DAT"));

        // C05: Đơn không tồn tại -> 404 NOT_FOUND.
        mockMvc.perform(get("/api/bookings/HD-KHONG-TON-TAI")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));

        // C06 & C10: Khách hàng khác không được xem hoặc hủy đơn -> 404 NOT_FOUND (không tiết lộ đơn tồn tại).
        mockMvc.perform(get("/api/bookings/" + maDon1)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));

        mockMvc.perform(post("/api/bookings/" + maDon1 + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));

        // C07 & C11: Chủ đơn hủy đơn chưa thanh toán -> 200 OK, trạng thái DA_HUY, tongTien = 0.
        mockMvc.perform(post("/api/bookings/" + maDon1 + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trangThai").value("DA_HUY"))
                .andExpect(jsonPath("$.tongTien").value(0))
                .andExpect(jsonPath("$.danhSachVe[0].trangThai").value("DA_HUY"));

        // C12: Ghế G01 được giải phóng về TRONG, còn G02 vẫn DA_DAT.
        mockMvc.perform(get("/api/showtimes/" + duLieu.maSuat() + "/seats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].maGhe").value("G01"))
                .andExpect(jsonPath("$[0].trangThai").value("TRONG"))
                .andExpect(jsonPath("$[1].maGhe").value("G02"))
                .andExpect(jsonPath("$[1].trangThai").value("DA_DAT"));

        // C08: Hủy lại đơn đã hủy -> 409 BOOKING_NOT_ALLOWED.
        mockMvc.perform(post("/api/bookings/" + maDon1 + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("BOOKING_NOT_ALLOWED"));

        // C09: Đơn đã thanh toán không đủ điều kiện hủy -> 409 BOOKING_NOT_ALLOWED.
        HoaDon hoaDonDaThanhToan = hoaDonRepository.findById(maDon2).orElseThrow();
        hoaDonDaThanhToan.capNhatTrangThai(TrangThaiHoaDon.DA_THANH_TOAN);
        hoaDonRepository.update(maDon2, hoaDonDaThanhToan);

        mockMvc.perform(post("/api/bookings/" + maDon2 + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("BOOKING_NOT_ALLOWED"));
    }

    @Test
    @DisplayName("C03, C13, C15, C16: Chưa đăng nhập/token sai nhận 401; QUAN_LY nhận 403 nhưng không mất phiên")
    void kiemThuPhanQuyenVaXacThucQuanLyDon() throws Exception {
        String suffix = duLieu.maSuat().substring(3);
        String managerEmail = "ql.tv3." + suffix + "@example.com";

        authService.taoQuanLy(
                "QL-" + suffix,
                "QuanLy123!",
                "Quan ly kiem thu TV3",
                managerEmail,
                "0909123456",
                LocalDate.of(1995, 1, 1),
                "Can Tho",
                "Nam");

        String managerToken = dangNhap(managerEmail, "QuanLy123!");

        // C03: Chưa đăng nhập truy cập lịch sử/chi tiết/hủy -> 401 UNAUTHENTICATED.
        mockMvc.perform(get("/api/bookings/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));

        mockMvc.perform(get("/api/bookings/HD001"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));

        // C13: Token không hợp lệ -> 401 UNAUTHENTICATED.
        mockMvc.perform(get("/api/bookings/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-khong-hop-le"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));

        // C15 & C16: QUAN_LY bị từ chối 403 FORBIDDEN trên API quản lý đơn cá nhân của khách hàng.
        mockMvc.perform(get("/api/bookings/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));

        mockMvc.perform(get("/api/bookings/HD001")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));

        mockMvc.perform(post("/api/bookings/HD001/cancel")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));

        // Phiên hợp lệ của QUAN_LY không bị thu hồi sau khi nhận 403.
        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vaiTro").value("QUAN_LY"));
    }

    @Test
    @DisplayName("C17: Phiên hết hạn trước khi hủy đơn -> 401 UNAUTHENTICATED và đơn vẫn giữ nguyên trạng thái")
    void phienHetHanKhiHuyDonNhan401VaGiuNguyenDon() throws Exception {
        String suffix = duLieu.maSuat().substring(3);
        String email = "expire." + suffix + "@example.com";

        dangKyKhachHang(email);
        String token = dangNhap(email, "MatKhau123!");
        String maDon = datVe(token, duLieu.maSuat(), "G01");

        // Tua đồng hồ vượt quá TTL 2 giờ của Bearer Token.
        mutableClock.tien(Duration.ofHours(2).plusSeconds(1));

        // C17: Gửi yêu cầu hủy bằng token đã hết hạn -> 401 UNAUTHENTICATED.
        mockMvc.perform(post("/api/bookings/" + maDon + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));

        // Đăng nhập lại và xác nhận đơn vẫn còn nguyên CHUA_THANH_TOAN.
        String newToken = dangNhap(email, "MatKhau123!");
        mockMvc.perform(get("/api/bookings/" + maDon)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + newToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trangThai").value("CHUA_THANH_TOAN"))
                .andExpect(jsonPath("$.tongTien").value(80000));
    }
}
