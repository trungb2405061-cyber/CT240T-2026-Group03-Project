package com.ctu.datvephim.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.testutil.BookingTestFixture;

import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class BookingFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    @Qualifier("phimRepository")
    private IGenericRepository<Phim, String> phimRepository;

    @Autowired
    @Qualifier("phongChieuRepository")
    private IGenericRepository<PhongChieu, String> phongRepository;

    @Autowired
    @Qualifier("suatChieuRepository")
    private IGenericRepository<SuatChieu, String> suatRepository;

    private BookingTestFixture.DuLieu duLieu;

    @BeforeEach
    void setUp() throws Exception {
        duLieu = BookingTestFixture.napDuLieu(
                phimRepository,
                phongRepository,
                suatRepository);
    }

    /**
     * Đăng ký một tài khoản qua REST API và trả email dùng để login.
     */
    private void dangKy(String email) throws Exception {

        String body = """
                {
                  "hoTen": "Khach Hang Test",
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

    /**
     * Đăng nhập qua API thật và trích xuất token từ JSON.
     */
    private String dangNhap(String email) throws Exception {

        String body = """
                {
                  "email": "%s",
                  "matKhau": "MatKhau123!"
                }
                """.formatted(email);

        MvcResult result = mockMvc.perform(
                post("/api/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(
                result.getResponse().getContentAsString())
                .get("accessToken").asString();
    }

    @Test
    void luongDatVeVaHuyDonDayDu() throws Exception {

        // 1. Tạo hai tài khoản độc lập.
        String suffix = duLieu.maSuat().substring(3);

        String email1 = "kh1." + suffix + "@example.com";
        String email2 = "kh2." + suffix + "@example.com";

        dangKy(email1);
        dangKy(email2);

        String token1 = dangNhap(email1);
        String token2 = dangNhap(email2);

        // 2. Tra cứu phim.
        mockMvc.perform(get("/api/movies/" + duLieu.maPhim()))
                .andExpect(status().isOk());

        // 3. Tra cứu suất chiếu.
        mockMvc.perform(get("/api/showtimes/" + duLieu.maSuat()))
                .andExpect(status().isOk());

        // 4. Kiểm tra ghế trước khi đặt.
        mockMvc.perform(get(
                "/api/showtimes/" + duLieu.maSuat() + "/seats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].trangThai")
                        .value("TRONG"));

        // 5. Đặt hai ghế qua API.
        String bookingBody = """
                {
                  "maSuatChieu": "%s",
                  "danhSachMaGhe": ["G01", "G02"]
                }
                """.formatted(duLieu.maSuat());

        MvcResult bookingResult = mockMvc.perform(
                post("/api/bookings")
                    .header(HttpHeaders.AUTHORIZATION,
                            "Bearer " + token1)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(bookingBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.trangThai")
                        .value("CHUA_THANH_TOAN"))
                .andExpect(jsonPath("$.tongTien")
                        .value(180000))
                .andExpect(jsonPath("$.danhSachVe.length()")
                        .value(2))
                .andReturn();

        String maDon = objectMapper.readTree(
                bookingResult.getResponse().getContentAsString())
                .get("maDon").asString();

        // 6. Ghế đã chuyển sang trạng thái DA_DAT.
        mockMvc.perform(get(
                "/api/showtimes/" + duLieu.maSuat() + "/seats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].trangThai")
                        .value("DA_DAT"))
                .andExpect(jsonPath("$[1].trangThai")
                        .value("DA_DAT"));

        // 7. KH001 xem lịch sử.
        mockMvc.perform(get("/api/bookings/me")
                    .header(HttpHeaders.AUTHORIZATION,
                            "Bearer " + token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].maDon")
                        .value(maDon));

        // 8. KH001 xem chi tiết.
        mockMvc.perform(get("/api/bookings/" + maDon)
                    .header(HttpHeaders.AUTHORIZATION,
                            "Bearer " + token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maDon").value(maDon));

        // 9. KH002 không được xem đơn của KH001.
        mockMvc.perform(get("/api/bookings/" + maDon)
                    .header(HttpHeaders.AUTHORIZATION,
                            "Bearer " + token2))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("NOT_FOUND"));

        // 10. KH002 không được hủy đơn của KH001.
        mockMvc.perform(post(
                "/api/bookings/" + maDon + "/cancel")
                    .header(HttpHeaders.AUTHORIZATION,
                            "Bearer " + token2))
                .andExpect(status().isNotFound());

        // 11. KH001 hủy đơn.
        mockMvc.perform(post(
                "/api/bookings/" + maDon + "/cancel")
                    .header(HttpHeaders.AUTHORIZATION,
                            "Bearer " + token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trangThai")
                        .value("DA_HUY"))
                .andExpect(jsonPath("$.tongTien")
                        .value(0))
                .andExpect(jsonPath("$.danhSachVe[0].trangThai")
                        .value("DA_HUY"));

        // 12. Ghế được giải phóng.
        mockMvc.perform(get(
                "/api/showtimes/" + duLieu.maSuat() + "/seats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].trangThai")
                        .value("TRONG"))
                .andExpect(jsonPath("$[1].trangThai")
                        .value("TRONG"));

        // 13. Đơn đã hủy không thể hủy tiếp.
        mockMvc.perform(post(
                "/api/bookings/" + maDon + "/cancel")
                    .header(HttpHeaders.AUTHORIZATION,
                            "Bearer " + token1))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error")
                        .value("BOOKING_NOT_ALLOWED"));

        // 14. KH002 có thể đặt ghế vừa được giải phóng.
        String bookingBody2 = """
                {
                  "maSuatChieu": "%s",
                  "danhSachMaGhe": ["G01"]
                }
                """.formatted(duLieu.maSuat());

        mockMvc.perform(post("/api/bookings")
                    .header(HttpHeaders.AUTHORIZATION,
                            "Bearer " + token2)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(bookingBody2))
                .andExpect(status().isCreated());
    }

    @Test
    void khongCoTokenKhongTruyCapDuocQuanLyDon()
            throws Exception {

        mockMvc.perform(get("/api/bookings/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error")
                        .value("UNAUTHENTICATED"));

        mockMvc.perform(post(
                "/api/bookings/HD999/cancel"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error")
                        .value("UNAUTHENTICATED"));
    }
}
