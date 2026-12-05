package com.ctu.datvephim.integration;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MvcResult;

import com.ctu.datvephim.config.AuthConfig;
import com.ctu.datvephim.config.BookingConfig;
import com.ctu.datvephim.config.CoreConfig;
import com.ctu.datvephim.config.DemoDataConfig;
import com.ctu.datvephim.config.DemoManagerConfig;
import com.ctu.datvephim.config.ReviewDemoDataConfig;
import com.ctu.datvephim.model.DanhGiaPhim;
import com.ctu.datvephim.model.KhachHang;
import com.ctu.datvephim.model.LoaiGhe;
import com.ctu.datvephim.model.NguoiDung;
import com.ctu.datvephim.model.QuanLy;
import com.ctu.datvephim.service.AuthService;
import com.ctu.datvephim.service.DanhGiaService;
import com.ctu.datvephim.service.MovieService;
import com.ctu.datvephim.service.PhongChieuService;
import com.ctu.datvephim.testutil.AdminApiTestBase;

import tools.jackson.databind.JsonNode;

/**
 * Kiểm thử hồi quy tích hợp toàn hệ thống (Bước VI – Công việc 3.6 & 3.7).
 *
 * Bổ sung phần kiểm chứng còn thiếu cho ma trận 43 REST API, vòng đời phiên/token,
 * toàn bộ 17 trang giao diện tĩnh và kịch bản nạp dữ liệu demo ({@code dev,review-demo}).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("system-regression-test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@DisplayName("System Regression Integration Tests (43 Endpoints, Auth Lifecycle, UI Assets, Demo Data)")
class SystemRegressionIntegrationTest extends AdminApiTestBase {

    @Test
    @DisplayName("Hồi quy 6 API xác thực & hồ sơ: đăng ký, đăng nhập đa phiên, hồ sơ, đăng xuất riêng phiên, đổi mật khẩu thu hồi token cũ")
    void hoiQuyXacThucHoSoVaThuHoiToken() throws Exception {
        // 1. Chưa đăng nhập bị từ chối 401 UNAUTHENTICATED trên các endpoint tài khoản
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));
        mockMvc.perform(put("/api/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));
        mockMvc.perform(put("/api/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));
        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));

        // 2. Đăng ký tài khoản khách hàng mới
        String email = "reg." + ma("U").toLowerCase() + "@example.com";
        String oldPass = "OldSecret123!";
        String newPass = "NewSecret456!";

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "hoTen", "Nguyen Hồi Quy",
                                "email", email,
                                "matKhau", oldPass,
                                "soDienThoai", soDienThoai(),
                                "ngaySinh", "2003-08-20",
                                "diaChi", "Can Tho",
                                "gioiTinh", "Nam"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.vaiTro").value("KHACH_HANG"))
                .andExpect(jsonPath("$.matKhauHash").doesNotExist());

        // 3. Đăng nhập hai phiên độc lập (tokenA, tokenB)
        String tokenA = loginForToken(email, oldPass);
        String tokenB = loginForToken(email, oldPass);

        // 4. Xem và cập nhật hồ sơ cá nhân
        guiGet("/api/users/me", tokenA)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hoTen").value("Nguyen Hồi Quy"))
                .andExpect(jsonPath("$.matKhauHash").doesNotExist());

        guiPut("/api/users/me", tokenA, Map.of(
                        "hoTen", "Nguyen Da Cap Nhat",
                        "email", email,
                        "soDienThoai", "0988776655",
                        "ngaySinh", "2003-08-20",
                        "diaChi", "Ninh Kieu, Can Tho",
                        "gioiTinh", "Nam"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hoTen").value("Nguyen Da Cap Nhat"))
                .andExpect(jsonPath("$.soDienThoai").value("0988776655"));

        // 5. Đăng xuất phiên B chỉ thu hồi tokenB, không ảnh hưởng tokenA
        guiPost("/api/auth/logout", tokenB, null)
                .andExpect(status().isNoContent());

        guiGet("/api/users/me", tokenB)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));

        guiGet("/api/users/me", tokenA)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hoTen").value("Nguyen Da Cap Nhat"));

        // 6. Đổi mật khẩu trên phiên A vô hiệu hóa tokenA và từ chối mật khẩu cũ
        guiPut("/api/users/me/password", tokenA, Map.of(
                        "matKhauCu", oldPass,
                        "matKhauMoi", newPass))
                .andExpect(status().isNoContent());

        guiGet("/api/users/me", tokenA)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "matKhau", oldPass))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("INVALID_CREDENTIALS"));

        // 7. Đăng nhập lại bằng mật khẩu mới hoạt động bình thường
        String tokenMoi = loginForToken(email, newPass);
        guiGet("/api/users/me", tokenMoi)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hoTen").value("Nguyen Da Cap Nhat"));
    }

    @Test
    @DisplayName("Hồi quy nhóm API quản trị phòng, ghế, suất chiếu, tìm kiếm và Strategy sắp xếp (K02..K05, K13, K14, J25)")
    void hoiQuyQuanTriPhongGheSuatChieuVaStrategyCongKhai() throws Exception {
        String manager = tokenQuanLy();
        String maPhim = ma("P-REG-");
        String maPhong1 = ma("PC-REG1-");
        String maPhong2 = ma("PC-REG2-");
        String maSuat1 = ma("SC-REG1-");
        String maSuat2 = ma("SC-REG2-");

        // 1. Tạo phim và xác nhận xuất hiện ở GET /api/admin/movies & GET /api/movies?keyword=
        Map<String, Object> movieBody = new LinkedHashMap<>();
        movieBody.put("maPhim", maPhim);
        movieBody.put("tenPhim", "Sieu Pham " + maPhim);
        movieBody.put("ngayPhatHanh", LocalDate.now().minusDays(10).toString());
        movieBody.put("thoiLuong", 120);
        movieBody.put("tenDaoDien", "Dao Dien Reg");
        movieBody.put("quocGia", "Viet Nam");
        movieBody.put("moTa", "Phim kiem thu hoi quy");
        movieBody.put("theLoai", List.of(Map.of("maTheLoai", "TL-REG", "tenTheLoai", "Hanh dong", "moTa", "")));
        movieBody.put("dienVien", List.of("Dien vien 1"));

        guiPost("/api/admin/movies", manager, movieBody).andExpect(status().isCreated());
        guiGet("/api/admin/movies", manager)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].maPhim", hasItem(maPhim)));
        mockMvc.perform(get("/api/movies").param("keyword", maPhim))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].maPhim", hasItem(maPhim)));

        // 2. Quản lý phòng: tạo, danh sách, đổi tên, đổi trạng thái BAO_TRI -> HOAT_DONG
        guiPost("/api/admin/rooms", manager, Map.of("maPhongChieu", maPhong1, "tenPhongChieu", "Phong 1"))
                .andExpect(status().isCreated());
        guiPost("/api/admin/rooms", manager, Map.of("maPhongChieu", maPhong2, "tenPhongChieu", "Phong 2"))
                .andExpect(status().isCreated());

        guiGet("/api/admin/rooms", manager)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].maPhongChieu", hasItem(maPhong1)));

        guiPut("/api/admin/rooms/" + maPhong1, manager, Map.of("tenPhongChieu", "Phong 1 VIP"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tenPhongChieu").value("Phong 1 VIP"));

        guiPut("/api/admin/rooms/" + maPhong1 + "/status", manager, Map.of("trangThai", "BAO_TRI"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trangThai").value("BAO_TRI"));
        guiPut("/api/admin/rooms/" + maPhong1 + "/status", manager, Map.of("trangThai", "HOAT_DONG"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trangThai").value("HOAT_DONG"));

        // 3. Quản lý ghế: thêm, xem danh sách, cập nhật loại/phụ phí, xóa ghế chưa có lịch sử vé
        themGhe(manager, maPhong1, "G1", 0).andExpect(status().isCreated());
        themGhe(manager, maPhong1, "G2", 0).andExpect(status().isCreated());
        themGhe(manager, maPhong2, "G1", 0).andExpect(status().isCreated());

        guiGet("/api/admin/rooms/" + maPhong1 + "/seats", manager)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        guiPut("/api/admin/rooms/" + maPhong1 + "/seats/G2", manager,
                        Map.of("loaiGhe", "GHE_VIP", "phuPhi", 25000))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.loaiGhe").value("GHE_VIP"))
                .andExpect(jsonPath("$.phuPhi").value(25000));

        guiDelete("/api/admin/rooms/" + maPhong1 + "/seats/G2", manager)
                .andExpect(status().isNoContent());

        guiGet("/api/admin/rooms/" + maPhong1 + "/seats", manager)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // 4. Quản lý suất chiếu: tạo 2 suất khác giờ & khác giá, kiểm tra K14 trùng lịch (409 SCHEDULE_CONFLICT)
        LocalDateTime gio1 = gioChieu(4);
        LocalDateTime gio2 = gioChieu(6);

        taoSuat(manager, maSuat1, maPhim, maPhong1, gio1, 95000).andExpect(status().isCreated());
        taoSuat(manager, maSuat2, maPhim, maPhong1, gio2, 65000).andExpect(status().isCreated());

        // K14: Trùng khung giờ và phòng -> 409 SCHEDULE_CONFLICT
        taoSuat(manager, ma("SC-DUP-"), maPhim, maPhong1, gio1.plusMinutes(30), 80000)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("SCHEDULE_CONFLICT"));

        guiGet("/api/admin/showtimes", manager)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].maSuatChieu", hasItem(maSuat1)));

        // Strategy sắp xếp theo giá (SC-REG2 65k đứng trước SC-REG1 95k) và từ chối sort sai (J25)
        JsonNode byPrice = json(mockMvc.perform(get("/api/movies/" + maPhim + "/showtimes").param("sort", "price"))
                .andExpect(status().isOk()));
        assertEquals(maSuat2, byPrice.get(0).get("maSuatChieu").asString());
        assertEquals(maSuat1, byPrice.get(1).get("maSuatChieu").asString());

        mockMvc.perform(get("/api/movies/" + maPhim + "/showtimes").param("sort", "invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));
        mockMvc.perform(get("/api/showtimes/available").param("sort", "invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));

        // 5. Cập nhật giờ, đổi phòng hợp lệ và kiểm tra ràng buộc trạng thái (không dùng /status để hủy)
        LocalDateTime gioMoi = gioChieu(8);
        guiPut("/api/admin/showtimes/" + maSuat1 + "/time", manager, Map.of(
                        "thoiGianBatDau", gioMoi.toString(),
                        "thoiGianKetThuc", gioMoi.plusMinutes(150).toString()))
                .andExpect(status().isOk());

        guiPut("/api/admin/showtimes/" + maSuat1 + "/room", manager, Map.of("maPhongChieu", maPhong2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maPhongChieu").value(maPhong2));

        // Không được truyền DA_HUY qua /status (phải dùng /cancel) và không được nhảy cóc trạng thái
        guiPut("/api/admin/showtimes/" + maSuat1 + "/status", manager, Map.of("trangThai", "DA_HUY"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));

        guiPut("/api/admin/showtimes/" + maSuat1 + "/status", manager, Map.of("trangThai", "DA_KET_THUC"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ADMIN_OPERATION_NOT_ALLOWED"));
    }

    @Test
    @DisplayName("3.6.G: Toàn bộ 17 trang giao diện HTML tĩnh được phục vụ HTTP 200 và trang riêng tư có đánh dấu bảo vệ")
    void phucVuDayDu17TrangGiaoDienTinh() throws Exception {
        List<String> publicPages = List.of(
                "/index.html",
                "/pages/movies.html",
                "/pages/movie-detail.html",
                "/pages/showtimes.html",
                "/pages/showtime-detail.html",
                "/pages/login.html",
                "/pages/register.html",
                "/pages/seats.html");

        for (String page : publicPages) {
            mockMvc.perform(get(page)).andExpect(status().isOk());
        }

        List<String> protectedPages = List.of(
                "/pages/profile.html",
                "/pages/change-password.html",
                "/pages/bookings.html",
                "/pages/booking-detail.html",
                "/pages/admin/index.html",
                "/pages/admin/movies.html",
                "/pages/admin/rooms.html",
                "/pages/admin/seats.html",
                "/pages/admin/showtimes.html");

        for (String page : protectedPages) {
            mockMvc.perform(get(page))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("data-auth-required")))
                    .andExpect(content().string(containsString("data-private")));
        }
    }

    @Test
    @DisplayName("3.7.E: Kích hoạt đồng thời profile dev và review-demo nạp đủ phim, phòng ghế thường/VIP, quản lý và khách hàng đánh giá")
    void kiemTraCauHinhDuLieuDemoDevVaReviewDemo() {
        ApplicationContextRunner demoRunner = new ApplicationContextRunner()
                .withUserConfiguration(
                        CoreConfig.class,
                        AuthConfig.class,
                        BookingConfig.class,
                        DemoDataConfig.class,
                        DemoManagerConfig.class,
                        ReviewDemoDataConfig.class)
                .withPropertyValues(
                        "spring.profiles.active=dev,review-demo",
                        "CT240_DEMO_MANAGER_PASSWORD=DemoManager123!",
                        "CT240_DEMO_REVIEW_PASSWORD=DemoReview123!");

        demoRunner.run(context -> {
            assertEquals(null, context.getStartupFailure());

            // Thực thi các CommandLineRunner nạp dữ liệu demo theo đúng vòng đời Spring Boot
            Map<String, CommandLineRunner> runners = context.getBeansOfType(CommandLineRunner.class);
            assertEquals(3, runners.size());
            for (CommandLineRunner runner : runners.values()) {
                runner.run();
            }

            MovieService movieService = context.getBean(MovieService.class);
            PhongChieuService phongService = context.getBean(PhongChieuService.class);
            AuthService authService = context.getBean(AuthService.class);
            DanhGiaService danhGiaService = context.getBean(DanhGiaService.class);

            // 1. 5 phim dang kinh doanh tu DemoDataConfig + P-REVIEW-DEMO; P006 da ngung
            assertEquals(6, movieService.layPhimDangKinhDoanh().size());
            assertEquals(7, movieService.layTatCaPhim().size());

            // 2. Phòng PC001 có đủ ghế thường và ghế VIP
            var ghePhong1 = phongService.layDanhSachGhe("PC001");
            assertEquals(6, ghePhong1.size());
            assertTrue(ghePhong1.stream().anyMatch(g -> g.getLoaiGhe() == LoaiGhe.GHE_THUONG));
            assertTrue(ghePhong1.stream().anyMatch(g -> g.getLoaiGhe() == LoaiGhe.GHE_VIP));

            // 3. Tài khoản quản lý demo đăng nhập được
            NguoiDung manager = authService.dangNhap(DemoManagerConfig.DEMO_MANAGER_EMAIL, "DemoManager123!");
            assertTrue(manager instanceof QuanLy);

            // 4. Khách hàng review demo có vé lịch sử hợp lệ và gửi được đánh giá trên P-REVIEW-DEMO
            NguoiDung reviewer = authService.dangNhap(ReviewDemoDataConfig.DEMO_EMAIL, "DemoReview123!");
            assertTrue(reviewer instanceof KhachHang);
            DanhGiaPhim review = danhGiaService.guiDanhGia(
                    (KhachHang) reviewer, ReviewDemoDataConfig.DEMO_MOVIE_ID, 5, "Demo danh gia");
            assertNotNull(review);
            assertEquals(1, movieService.timPhimTheoMa(ReviewDemoDataConfig.DEMO_MOVIE_ID).getSoLuongDanhGia());
            assertFalse(danhGiaService.layDanhGiaTheoPhim(ReviewDemoDataConfig.DEMO_MOVIE_ID).isEmpty());
        });
    }

    private String loginForToken(String email, String matKhau) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "matKhau", matKhau))))
                .andExpect(status().isOk())
                .andReturn();
        return json(result).get("accessToken").asString();
    }
}
