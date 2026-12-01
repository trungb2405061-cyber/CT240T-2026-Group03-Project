package com.ctu.datvephim.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.ctu.datvephim.config.SecurityConfig;
import com.ctu.datvephim.exception.AuthenticationException;
import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.ValidationException;
import com.ctu.datvephim.exception.handler.GlobalExceptionHandler;
import com.ctu.datvephim.model.KhachHang;
import com.ctu.datvephim.model.TrangThaiTaiKhoan;
import com.ctu.datvephim.security.SessionTokenService;
import com.ctu.datvephim.service.AccountIdGenerator;
import com.ctu.datvephim.service.AuthService;
import com.ctu.datvephim.service.AuthService.KetQuaXacThuc;

@WebMvcTest(AuthController.class)
@Import({ SecurityConfig.class, GlobalExceptionHandler.class })
@DisplayName("AuthController REST API Test")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private SessionTokenService sessionTokenService;

    @MockitoBean
    private AccountIdGenerator accountIdGenerator;

    private KhachHang taoKhachHangMau() {
        return new KhachHang(
                "KH001",
                "pbkdf2-sha256$210000$salt$hash",
                TrangThaiTaiKhoan.HOAT_DONG,
                "Nguyen Van A",
                "nguyenvana@example.com",
                "0912345678",
                LocalDate.of(2004, 5, 15),
                "Can Tho",
                "Nam");
    }

    @Test
    @DisplayName("A01: Đăng ký khách hàng thành công trả HTTP 201 và không lộ mật khẩu")
    void a01_dangKyThanhCong() throws Exception {
        KhachHang kh = taoKhachHangMau();
        when(accountIdGenerator.taoMaKhachHang()).thenReturn("KH001");
        when(authService.dangKy(
                eq("KH001"), eq("MatKhau123!"), eq("Nguyen Van A"),
                eq("nguyenvana@example.com"), eq("0912345678"),
                eq(LocalDate.of(2004, 5, 15)), eq("Can Tho"), eq("Nam")))
                .thenReturn(kh);

        String body = """
                {
                  "hoTen": "Nguyen Van A",
                  "email": "nguyenvana@example.com",
                  "matKhau": "MatKhau123!",
                  "soDienThoai": "0912345678",
                  "ngaySinh": "2004-05-15",
                  "diaChi": "Can Tho",
                  "gioiTinh": "Nam"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.maTaiKhoan").value("KH001"))
                .andExpect(jsonPath("$.hoTen").value("Nguyen Van A"))
                .andExpect(jsonPath("$.email").value("nguyenvana@example.com"))
                .andExpect(jsonPath("$.soDienThoai").value("0912345678"))
                .andExpect(jsonPath("$.ngaySinh").value("2004-05-15"))
                .andExpect(jsonPath("$.vaiTro").value("KHACH_HANG"))
                .andExpect(jsonPath("$.trangThaiTaiKhoan").value("HOAT_DONG"))
                .andExpect(jsonPath("$.diemTichLuy").value(0))
                .andExpect(jsonPath("$.matKhau").doesNotExist())
                .andExpect(jsonPath("$.matKhauHash").doesNotExist());
    }

    @Test
    @DisplayName("A02: Đăng ký email trùng bị từ chối với HTTP 409 DUPLICATE_RESOURCE")
    void a02_dangKyEmailTrungTra409() throws Exception {
        when(accountIdGenerator.taoMaKhachHang()).thenReturn("KH001");
        when(authService.dangKy(eq("KH001"), any(), any(), any(), any(), any(), any(), any()))
                .thenThrow(new DuplicateKeyException("Email đã được đăng ký!"));

        String body = """
                {
                  "hoTen": "Nguyen Van A",
                  "email": "nguyenvana@example.com",
                  "matKhau": "MatKhau123!",
                  "soDienThoai": "0912345678"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("DUPLICATE_RESOURCE"))
                .andExpect(jsonPath("$.path").value("/api/auth/register"));
    }

    @Test
    @DisplayName("A03: Dữ liệu đăng ký thiếu, JSON sai định dạng hoặc sai quy tắc trả HTTP 400 INVALID_PARAMETER")
    void a03_dangKyDuLieuKhongHopLeTra400() throws Exception {
        List<String> cacBodyLoiDauVao = List.of(
                "{\"hoTen\":\"   \",\"email\":\"a@example.com\",\"matKhau\":\"MatKhau123!\",\"soDienThoai\":\"0912345678\"}",
                "{\"hoTen\":\"A\",\"matKhau\":\"MatKhau123!\",\"soDienThoai\":\"0912345678\"}",
                "{\"hoTen\":\"A\",\"email\":\"a@example.com\",\"matKhau\":\"MatKhau123!\",\"soDienThoai\":\"0912345678\",\"ngaySinh\":\"abc\"}",
                "{ json-khong-hop-le",
                "");

        for (String body : cacBodyLoiDauVao) {
            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"))
                    .andExpect(jsonPath("$.path").value("/api/auth/register"));
        }

        verifyNoInteractions(authService);

        when(accountIdGenerator.taoMaKhachHang()).thenReturn("KH001");
        when(authService.dangKy(eq("KH001"), any(), any(), any(), any(), any(), any(), any()))
                .thenThrow(new ValidationException("Mật khẩu phải có ít nhất 8 ký tự!"));

        String bodyMatKhauNgan = """
                {
                  "hoTen": "Nguyen Van A",
                  "email": "nguyenvana@example.com",
                  "matKhau": "123",
                  "soDienThoai": "0912345678"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyMatKhauNgan))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));
    }

    @Test
    @DisplayName("A04: Client gửi vaiTro=QUAN_LY vẫn chỉ tạo KHACH_HANG và không gọi taoQuanLy()")
    void a04_khongTheTuDangKyVaiTroQuanLy() throws Exception {
        KhachHang kh = taoKhachHangMau();
        when(accountIdGenerator.taoMaKhachHang()).thenReturn("KH001");
        when(authService.dangKy(eq("KH001"), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(kh);

        String bodyCoVaiTroQuanLy = """
                {
                  "hoTen": "Nguyen Van A",
                  "email": "nguyenvana@example.com",
                  "matKhau": "MatKhau123!",
                  "soDienThoai": "0912345678",
                  "vaiTro": "QUAN_LY",
                  "maTaiKhoan": "QL001"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyCoVaiTroQuanLy))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.maTaiKhoan").value("KH001"))
                .andExpect(jsonPath("$.vaiTro").value("KHACH_HANG"));

        verify(authService, never()).taoQuanLy(any(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("A05: Đăng nhập đúng thông tin trả HTTP 200 cùng Bearer Token")
    void a05_dangNhapThanhCong() throws Exception {
        KhachHang kh = taoKhachHangMau();
        KetQuaXacThuc ketQua = new KetQuaXacThuc(kh, kh.getEmail(), kh.getPhienBanXacThuc());
        when(authService.xacThucDangNhap("nguyenvana@example.com", "MatKhau123!")).thenReturn(ketQua);
        when(sessionTokenService.taoTokenSauXacThuc(ketQua)).thenReturn("opaque-random-token-123");
        when(sessionTokenService.getThoiHanGiay()).thenReturn(7200L);

        String body = """
                {
                  "email": "nguyenvana@example.com",
                  "matKhau": "MatKhau123!"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("opaque-random-token-123"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(7200))
                .andExpect(jsonPath("$.maTaiKhoan").value("KH001"))
                .andExpect(jsonPath("$.vaiTro").value("KHACH_HANG"));
    }

    @Test
    @DisplayName("A06: Đăng nhập sai mật khẩu bị từ chối với HTTP 401 INVALID_CREDENTIALS")
    void a06_dangNhapSaiMatKhauTra401() throws Exception {
    	when(authService.xacThucDangNhap("nguyenvana@example.com", "SaiMatKhau"))
                .thenThrow(new AuthenticationException("Email hoặc mật khẩu không đúng!"));

        String body = """
                {
                  "email": "nguyenvana@example.com",
                  "matKhau": "SaiMatKhau"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.message").value("Thông tin đăng nhập không hợp lệ"))
                .andExpect(jsonPath("$.path").value("/api/auth/login"));
    }

    @Test
    @DisplayName("A07: Tài khoản bị khóa không đăng nhập được (HTTP 401 INVALID_CREDENTIALS)")
    void a07_taiKhoanBiKhoaTra401() throws Exception {
    	when(authService.xacThucDangNhap("locked@example.com", "MatKhau123!"))
                .thenThrow(new AuthenticationException("Tài khoản hiện không thể đăng nhập!"));

        String body = """
                {
                  "email": "locked@example.com",
                  "matKhau": "MatKhau123!"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.message").value("Thông tin đăng nhập không hợp lệ"))
                .andExpect(jsonPath("$.path").value("/api/auth/login"));
    }

    @Test
    @DisplayName("A09: Đăng xuất không có token bị chặn với HTTP 401 UNAUTHENTICATED")
    void a09_dangXuatKhongCoTokenTra401() throws Exception {
        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"))
                .andExpect(jsonPath("$.path").value("/api/auth/logout"));
    }

    @Test
    @DisplayName("A12: Đăng xuất với token hợp lệ trả HTTP 204 và thu hồi token")
    void a12_dangXuatThuHoiToken() throws Exception {
        KhachHang kh = taoKhachHangMau();
        when(sessionTokenService.xacThucToken("token-hop-le")).thenReturn(Optional.of(kh));

        mockMvc.perform(post("/api/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-hop-le"))
                .andExpect(status().isNoContent());

        verify(sessionTokenService).thuHoiToken("token-hop-le");
    }
}
