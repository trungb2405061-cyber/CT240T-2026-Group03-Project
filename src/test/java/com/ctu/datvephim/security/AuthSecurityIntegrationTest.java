package com.ctu.datvephim.security;

import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.ctu.datvephim.model.NguoiDung;
import com.ctu.datvephim.model.QuanLy;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.service.AuthService;
import com.ctu.datvephim.testutil.MutableClock;
import com.ctu.datvephim.testutil.TokenClockTestConfig;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TokenClockTestConfig.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@DisplayName("Auth & Spring Security Integration Test")
class AuthSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AuthService authService;

    @Autowired
    private SessionTokenService sessionTokenService;

    @Autowired
    private MutableClock mutableClock;

    @Autowired
    @Qualifier("nguoiDungRepository")
    private IGenericRepository<NguoiDung, String> nguoiDungRepository;

    @BeforeEach
    void setUp() {
        for (NguoiDung nguoiDung : nguoiDungRepository.findAll()) {
            sessionTokenService.thuHoiTatCaTokenCuaTaiKhoan(nguoiDung.getId());
            nguoiDungRepository.deleteById(nguoiDung.getId());
        }
    }

    @Test
    @DisplayName("A08: API công khai Bước I và II vẫn truy cập không cần token, kể cả khi gửi kèm token sai")
    void a08_apiCongKhaiKhongCanToken() throws Exception {
        mockMvc.perform(get("/api/movies"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/showtimes/available"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/movies")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-khong-ton-tai"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("A11: Token hết hạn sau 2 giờ bị từ chối trực tiếp qua HTTP (401 UNAUTHENTICATED)")
    void a11_tokenHetHanQuaHttp() throws Exception {
        authService.dangKy("KH001", "MatKhau123!", "Nguyen Van A",
                "a@example.com", "0912345678", LocalDate.of(2004, 5, 15), "Can Tho", "Nam");
        String token = dangNhapLayToken("a@example.com", "MatKhau123!");

        // Ngay trước mốc 2 giờ: vẫn truy cập được
        mutableClock.tien(Duration.ofHours(2).minusSeconds(1));
        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());

        // Vượt mốc 2 giờ: bị từ chối với 401 UNAUTHENTICATED
        mutableClock.tien(Duration.ofSeconds(1));
        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));
    }

    @Test
    @DisplayName("Luồng đầy đủ A01-A14: Đăng ký -> Đăng nhập -> Cập nhật email -> Đổi mật khẩu -> Thu hồi token -> Đăng xuất")
    void luongXacThucVaHoSoDayDu() throws Exception {
        // 1. Đăng ký khách hàng (A01): backend sinh mã KH001...
        String registerBody = """
                {
                  "hoTen": "Nguyen Van A",
                  "email": "NguyenVanA@Example.com",
                  "matKhau": "MatKhau123!",
                  "soDienThoai": "+84 912 345 678",
                  "ngaySinh": "2004-05-15",
                  "diaChi": "Can Tho",
                  "gioiTinh": "Nam"
                }
                """;
        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.maTaiKhoan").value(startsWith("KH")))
                .andExpect(jsonPath("$.email").value("nguyenvana@example.com"))
                .andExpect(jsonPath("$.soDienThoai").value("0912345678"))
                .andExpect(jsonPath("$.vaiTro").value("KHACH_HANG"))
                .andExpect(jsonPath("$.matKhauHash").doesNotExist())
                .andReturn();

        String maTaiKhoan = objectMapper.readTree(regResult.getResponse().getContentAsString())
                .get("maTaiKhoan").asString();

        // A06: Sai mật khẩu và sai email trả cùng thông báo
        MvcResult saiMatKhau = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nguyenvana@example.com\",\"matKhau\":\"SaiMatKhau1!\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("INVALID_CREDENTIALS"))
                .andReturn();
        MvcResult saiEmail = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"khongtontai@example.com\",\"matKhau\":\"MatKhau123!\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("INVALID_CREDENTIALS"))
                .andReturn();
        assertEquals(
                objectMapper.readTree(saiMatKhau.getResponse().getContentAsString()).get("message").asString(),
                objectMapper.readTree(saiEmail.getResponse().getContentAsString()).get("message").asString());

        // 2. Đăng nhập đúng thông tin (A05)
        String token1 = dangNhapLayToken("nguyenvana@example.com", "MatKhau123!");
        String token2 = dangNhapLayToken("nguyenvana@example.com", "MatKhau123!");

        // 3. Truy cập GET /api/users/me bằng token hợp lệ (A10)
        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maTaiKhoan").value(maTaiKhoan))
                .andExpect(jsonPath("$.matKhau").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.matKhauHash").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.accessToken").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.phienBanXacThuc").doesNotHaveJsonPath());

        // 4. Cập nhật hồ sơ cá nhân bao gồm đổi email -> token hiện tại vẫn hợp lệ (A13)
        String updateBody = """
                {
                  "hoTen": "Nguyen Van B",
                  "email": "NguyenVanB@Example.com",
                  "soDienThoai": "0987654321",
                  "ngaySinh": "2004-05-15",
                  "diaChi": "Hau Giang",
                  "gioiTinh": "Nam"
                }
                """;
        mockMvc.perform(put("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hoTen").value("Nguyen Van B"))
                .andExpect(jsonPath("$.email").value("nguyenvanb@example.com"))
                .andExpect(jsonPath("$.soDienThoai").value("0987654321"));

        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("nguyenvanb@example.com"));

        // Đổi mật khẩu sai mật khẩu cũ -> 401 và KHÔNG làm mất token hiện tại
        mockMvc.perform(put("/api/users/me/password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"matKhauCu\":\"SaiMatKhau!\",\"matKhauMoi\":\"MatKhauMoi456!\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("INVALID_CREDENTIALS"));
        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1))
                .andExpect(status().isOk());

        // 5. Đổi mật khẩu thành công -> thu hồi TẤT CẢ token cũ (A14)
        String changePwdBody = """
                {
                  "matKhauCu": "MatKhau123!",
                  "matKhauMoi": "MatKhauMoi456!"
                }
                """;
        mockMvc.perform(put("/api/users/me/password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(changePwdBody))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));
        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token2))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));

        // Mật khẩu cũ không đăng nhập lại được
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nguyenvanb@example.com\",\"matKhau\":\"MatKhau123!\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("INVALID_CREDENTIALS"));

        // Đăng nhập bằng mật khẩu mới rồi đăng xuất (A12)
        String tokenMoi = dangNhapLayToken("nguyenvanb@example.com", "MatKhauMoi456!");
        mockMvc.perform(post("/api/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenMoi))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenMoi))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));
    }

    @Test
    @DisplayName("Phân quyền Spring Security: Chưa đăng nhập -> 401, QUAN_LY vào /api/bookings -> 403 FORBIDDEN")
    void phanQuyenDatVeChoQuanLyVaKhachChuaDangNhap() throws Exception {
        QuanLy quanLy = authService.taoQuanLy(
                "QL001", "AdminPass123!", "Quản Lý Hệ Thống",
                "admin@example.com", "0900000001",
                LocalDate.of(1995, 1, 1), "Can Tho", "Nam");
        assertEquals("QUAN_LY", quanLy.getVaiTro());

        String adminToken = dangNhapLayToken("admin@example.com", "AdminPass123!");

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"))
                .andExpect(jsonPath("$.path").value("/api/bookings"));

        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vaiTro").value("QUAN_LY"));

        mockMvc.perform(post("/api/bookings")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("FORBIDDEN"))
                .andExpect(jsonPath("$.path").value("/api/bookings"));

        mockMvc.perform(get("/api/bookings/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));
    }

    @Test
    @DisplayName("A07: Khóa tài khoản thu hồi vĩnh viễn token cũ và chặn đăng nhập mới")
    void khoaTaiKhoanThuHoiVinhVienTokenVaChanDangNhap() throws Exception {
        NguoiDung kh = authService.dangKy(
                "KH003", "MatKhau123!", "Khach Bi Khoa",
                "locked@example.com", "0911111111",
                LocalDate.of(2000, 1, 1), "Can Tho", "Nam");
        String token = dangNhapLayToken("locked@example.com", "MatKhau123!");

        kh.khoaTaiKhoan();

        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"locked@example.com\",\"matKhau\":\"MatKhau123!\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("INVALID_CREDENTIALS"));

        // Mở khóa lại cũng không thể tái sử dụng token cũ đã bị thu hồi
        kh.kichHoatTaiKhoan();
        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));
    }
    
    @Test
    @DisplayName("API tài khoản và đăng xuất từ chối request chưa xác thực")
    void apiTaiKhoanYeuCauXacThuc() throws Exception {
        String[] endpoints = {
            "GET /api/users/me",
            "PUT /api/users/me",
            "PUT /api/users/me/password",
            "POST /api/auth/logout"
        };

        for (String endpoint : endpoints) {
            String[] parts = endpoint.split(" ", 2);

            for (String token : new String[] {null, "invalid-token"}) {
                var builder = request(HttpMethod.valueOf(parts[0]), parts[1]);

                if (token != null) {
                    builder.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
                }
                if ("PUT".equals(parts[0])) {
                    builder.contentType(MediaType.APPLICATION_JSON).content("{}");
                }

                mockMvc.perform(builder)
                        .andExpect(status().isUnauthorized())
                        .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));
            }
        }
    }

    @Test
    @DisplayName("API tra cứu công khai không phụ thuộc trạng thái đăng nhập và vai trò")
    void apiCongKhaiKhongPhuThuocVaiTro() throws Exception {
        authService.dangKy("KH001", "MatKhau123!", "Khach hang",
                "customer@example.com", "0912345678", null, null, null);

        authService.taoQuanLy("QL001", "MatKhau123!", "Quan ly",
                "manager@example.com", "0987654321", null, null, null);

        String tokenKh = dangNhapLayToken("customer@example.com", "MatKhau123!");
        String tokenQl = dangNhapLayToken("manager@example.com", "MatKhau123!");

        String[] endpoints = {
            "/api/movies",
            "/api/movies/P-KHONG-TON-TAI",
            "/api/movies/P-KHONG-TON-TAI/showtimes",
            "/api/showtimes/available",
            "/api/showtimes/SC-KHONG-TON-TAI",
            "/api/showtimes/SC-KHONG-TON-TAI/seats",
            "/api/movies/P-KHONG-TON-TAI/reviews"
        };

        for (String endpoint : endpoints) {
            for (String token : new String[] {null, "invalid-token", tokenKh, tokenQl}) {
                var builder = get(endpoint);
                if (token != null) {
                    builder.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
                }

                int httpStatus = mockMvc.perform(builder).andReturn().getResponse().getStatus();
                assertTrue(httpStatus == 200 || httpStatus == 404,
                        endpoint + " không được bị chặn bởi xác thực hoặc phân quyền");
            }
        }
    }
    
    @Test
    @DisplayName("Quản lý có thể quản lý hồ sơ, đăng xuất và đổi mật khẩu an toàn")
    void quanLyQuanLyHoSoVaPhien() throws Exception {
        authService.taoQuanLy("QL001", "MatKhau123!", "Quan ly",
                "manager@example.com", "0912345678", null, null, null);

        String tokenA = dangNhapLayToken("manager@example.com", "MatKhau123!");
        String tokenB = dangNhapLayToken("manager@example.com", "MatKhau123!");

        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maTaiKhoan").value("QL001"))
                .andExpect(jsonPath("$.vaiTro").value("QUAN_LY"))
                .andExpect(jsonPath("$.matKhauHash").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.matKhau").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.accessToken").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.phienBanXacThuc").doesNotHaveJsonPath());

        String updateBody = """
                {
                    "hoTen": "Quan ly moi",
                    "email": "manager-new@example.com",
                    "soDienThoai": "0987654321"
                }
                """;

        mockMvc.perform(put("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON).content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("manager-new@example.com"))
                .andExpect(jsonPath("$.vaiTro").value("QUAN_LY"));

        // Đăng xuất một phiên không ảnh hưởng phiên còn lại.
        mockMvc.perform(post("/api/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));

        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isOk());

        String changeBody = """
                {
                    "matKhauCu": "MatKhau123!",
                    "matKhauMoi": "MatKhauMoi456!"
                }
                """;

        mockMvc.perform(put("/api/users/me/password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON).content(changeBody))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));

        String tokenMoi = dangNhapLayToken("manager-new@example.com", "MatKhauMoi456!");
        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenMoi))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vaiTro").value("QUAN_LY"));
    }
    
    private String dangNhapLayToken(String email, String matKhau) throws Exception {
        String body = "{\"email\":\"" + email + "\",\"matKhau\":\"" + matKhau + "\"}";

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(7200))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.matKhau").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.matKhauHash").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.phienBanXacThuc").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.nguoiDung").doesNotHaveJsonPath())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("accessToken").asString();
    }
}
