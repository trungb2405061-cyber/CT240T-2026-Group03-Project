package com.ctu.datvephim.security;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.ctu.datvephim.concurrent.BookingOperationCoordinator;
import com.ctu.datvephim.service.AuthService;
import com.ctu.datvephim.service.BookingService;
import com.ctu.datvephim.service.DanhGiaService;
import com.ctu.datvephim.service.MovieService;
import com.ctu.datvephim.service.PhongChieuService;
import com.ctu.datvephim.service.SuatChieuService;

import tools.jackson.databind.ObjectMapper;

/**
 * Kiểm thử nền tảng quản lý, phân quyền API quản lý/đánh giá và Spring Bean dùng chung (Bước V – Đợt 1).
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@DisplayName("Admin Foundation Security & Spring Bean Integration Test")
class AdminSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private AuthService authService;

    @Test
    @DisplayName("CoreConfig & BookingConfig đăng ký đầy đủ Bean dùng chung cho TV1, TV2 và TV3")
    void kiemTraSpringBeanDungChung() {
        assertNotNull(applicationContext.getBean(BookingOperationCoordinator.class));
        assertNotNull(applicationContext.getBean(MovieService.class));
        assertNotNull(applicationContext.getBean(PhongChieuService.class));
        assertNotNull(applicationContext.getBean(SuatChieuService.class));
        assertNotNull(applicationContext.getBean(DanhGiaService.class));
        assertNotNull(applicationContext.getBean(BookingService.class));
        assertNotNull(applicationContext.getBean("danhGiaRepository"));

        assertEquals(1, applicationContext.getBeansOfType(BookingOperationCoordinator.class).size());
        assertEquals(1, applicationContext.getBeansOfType(PhongChieuService.class).size());
        assertEquals(1, applicationContext.getBeansOfType(DanhGiaService.class).size());
    }

    @Test
    @DisplayName("Cho phép tải các trang HTML, CSS và JS khu vực quản lý")
    void phucVuTaiNguyenTinhKhuVucQuanLy() throws Exception {
        String[] adminPages = {
            "/pages/admin/index.html",
            "/pages/admin/movies.html",
            "/pages/admin/rooms.html",
            "/pages/admin/seats.html",
            "/pages/admin/showtimes.html"
        };

        for (String page : adminPages) {
            mockMvc.perform(get(page))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("data-auth-required")))
                    .andExpect(content().string(containsString("data-private")));
        }

        String[] adminAssets = {
            "/css/admin.css",
            "/js/components/adminLayout.js",
            "/js/pages/admin/index.js",
            "/js/pages/admin/placeholder.js"
        };

        for (String asset : adminAssets) {
            mockMvc.perform(get(asset))
                    .andExpect(status().isOk());
        }
    }

    @Test
    @DisplayName("D03: Chưa đăng nhập hoặc token sai gọi /api/admin/** và API ghi đánh giá nhận 401 UNAUTHENTICATED")
    void d03_chuaDangNhapBiTuChoi401() throws Exception {
        mockMvc.perform(get("/api/admin/movies"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));

        mockMvc.perform(post("/api/admin/rooms"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));

        mockMvc.perform(delete("/api/admin/rooms/PC001/seats/G01")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-khong-hop-le"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));

        mockMvc.perform(post("/api/movies/P001/reviews"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));

        mockMvc.perform(put("/api/reviews/DG001"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));

        mockMvc.perform(delete("/api/reviews/DG001"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));

        // GET /api/movies/{maPhim}/reviews là công khai: không bị Spring Security chặn 401/403
        mockMvc.perform(get("/api/movies/P001/reviews"))
                .andExpect(status().is(not(401)))
                .andExpect(status().is(not(403)));
    }

    @Test
    @DisplayName("D04 & D16: KHACH_HANG bị 403 trên /api/admin/**; QUAN_LY bị 403 trên đặt vé & ghi đánh giá")
    void d04VaD16_phanQuyenHaiVaiTro() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String customerEmail = "kh.adm." + suffix + "@example.com";
        String managerEmail = "ql.adm." + suffix + "@example.com";

        String regBody = """
                {
                  "hoTen": "Khach Hang Test",
                  "email": "%s",
                  "matKhau": "MatKhau123!",
                  "soDienThoai": "0912345678",
                  "ngaySinh": "2004-05-15",
                  "diaChi": "Can Tho",
                  "gioiTinh": "Nam"
                }
                """.formatted(customerEmail);
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regBody))
                .andExpect(status().isCreated());

        authService.taoQuanLy(
                "QL-" + suffix, "QuanLy123!", "Quan Ly Test",
                managerEmail, "0909000111", LocalDate.of(1995, 1, 1), "Can Tho", "Nam");

        String customerToken = dangNhap(customerEmail, "MatKhau123!");
        String managerToken = dangNhap(managerEmail, "QuanLy123!");

        // D04: KHACH_HANG gọi /api/admin/** (GET, POST, PUT, DELETE) đều nhận 403 FORBIDDEN
        mockMvc.perform(get("/api/admin/movies")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));

        mockMvc.perform(post("/api/admin/rooms")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));

        mockMvc.perform(put("/api/admin/showtimes/SC001/price")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));

        mockMvc.perform(delete("/api/admin/rooms/PC001/seats/G01")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));

        // D16: QUAN_LY bị 403 trên đặt vé và ghi đánh giá, nhưng qua được lớp Security trên /api/admin/**
        mockMvc.perform(post("/api/bookings")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maSuatChieu\":\"SC001\",\"danhSachMaGhe\":[\"G01\"]}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));

        mockMvc.perform(post("/api/movies/P001/reviews")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));

        mockMvc.perform(put("/api/reviews/DG001")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));

        mockMvc.perform(delete("/api/reviews/DG001")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));

        // QUAN_LY gọi /api/admin/movies không bị chặn 401/403 (chưa có Controller ở Đợt 1 nên trả 404 NOT_FOUND)
        mockMvc.perform(get("/api/admin/movies")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().is(not(401)))
                .andExpect(status().is(not(403)));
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
}
