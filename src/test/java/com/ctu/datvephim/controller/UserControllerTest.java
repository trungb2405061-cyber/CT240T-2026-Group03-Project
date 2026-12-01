package com.ctu.datvephim.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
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
import com.ctu.datvephim.model.QuanLy;
import com.ctu.datvephim.model.TrangThaiTaiKhoan;
import com.ctu.datvephim.model.snapshot.AccountSnapshot;
import com.ctu.datvephim.security.CurrentUserService;
import com.ctu.datvephim.security.SessionTokenService;
import com.ctu.datvephim.service.AuthService;

@WebMvcTest(UserController.class)
@Import({ SecurityConfig.class, GlobalExceptionHandler.class })
@DisplayName("UserController REST API Test")
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private CurrentUserService currentUserService;

    @MockitoBean
    private SessionTokenService sessionTokenService;

    private KhachHang taoKhachHang() {
        return new KhachHang(
                "KH001", "hash-cu", TrangThaiTaiKhoan.HOAT_DONG,
                "Nguyen Van A", "a@example.com", "0912345678",
                LocalDate.of(2004, 5, 15), "Can Tho", "Nam", 50);
    }

    @Test
    @DisplayName("A09: API hồ sơ từ chối request không có token (HTTP 401 UNAUTHENTICATED)")
    void a09_khongCoTokenTra401() throws Exception {
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"))
                .andExpect(jsonPath("$.path").value("/api/users/me"));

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
    }

    @Test
    @DisplayName("A10: Token hợp lệ truy cập GET /api/users/me thành công và không lộ dữ liệu nhạy cảm")
    void a10_tokenHopLeXemHoSo() throws Exception {
        KhachHang kh = taoKhachHang();
        when(sessionTokenService.xacThucToken("token-hop-le")).thenReturn(Optional.of(kh));
        when(currentUserService.layNguoiDungHienTai()).thenReturn(kh);

        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-hop-le"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maTaiKhoan").value("KH001"))
                .andExpect(jsonPath("$.hoTen").value("Nguyen Van A"))
                .andExpect(jsonPath("$.email").value("a@example.com"))
                .andExpect(jsonPath("$.vaiTro").value("KHACH_HANG"))
                .andExpect(jsonPath("$.diemTichLuy").value(50))
                .andExpect(jsonPath("$.matKhauHash").doesNotExist())
                .andExpect(jsonPath("$.accessToken").doesNotExist());
    }

    @Test
    @DisplayName("Tài khoản QUAN_LY vẫn xem được hồ sơ cá nhân GET /api/users/me")
    void quanLyXemHoSoCaNhan() throws Exception {
        QuanLy ql = new QuanLy(
                "QL001", "hash-ql", TrangThaiTaiKhoan.HOAT_DONG,
                "Admin", "admin@example.com", "0900000001",
                LocalDate.of(1995, 1, 1), "Can Tho", "Nam");
        when(sessionTokenService.xacThucToken("token-ql")).thenReturn(Optional.of(ql));
        when(currentUserService.layNguoiDungHienTai()).thenReturn(ql);

        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-ql"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maTaiKhoan").value("QL001"))
                .andExpect(jsonPath("$.vaiTro").value("QUAN_LY"));
    }

    @Test
    @DisplayName("A11: Token sai hoặc đã hết hạn bị từ chối với HTTP 401 UNAUTHENTICATED")
    void a11_tokenHetHanBiTuChoi() throws Exception {
        when(sessionTokenService.xacThucToken("token-het-han")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-het-han"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));
    }

    @Test
    @DisplayName("A13: PUT /api/users/me chỉ cập nhật hồ sơ của tài khoản đang đăng nhập")
    void a13_capNhatHoSoCuaChinhMinh() throws Exception {
        KhachHang kh = taoKhachHang();
        KhachHang khMoi = new KhachHang(
                "KH001", "hash-cu", TrangThaiTaiKhoan.HOAT_DONG,
                "Nguyen Van Moi", "moi@example.com", "0988888888",
                LocalDate.of(2004, 6, 1), "Vinh Long", "Nam", 50);

        when(sessionTokenService.xacThucToken("token-kh1")).thenReturn(Optional.of(kh));
        when(currentUserService.layMaTaiKhoanHienTai()).thenReturn("KH001");
        when(authService.capNhatThongTinCaNhanSnapshot(
                eq("KH001"), eq("Nguyen Van Moi"), eq("moi@example.com"),
                eq("0988888888"), eq(LocalDate.of(2004, 6, 1)), eq("Vinh Long"), eq("Nam")))
                .thenReturn(AccountSnapshot.from(khMoi));

        // Client cố gửi thêm maTaiKhoan của người khác và vaiTro=QUAN_LY nhưng backend bỏ qua
        String body = """
                {
                  "maTaiKhoan": "KH999",
                  "vaiTro": "QUAN_LY",
                  "hoTen": "Nguyen Van Moi",
                  "email": "moi@example.com",
                  "soDienThoai": "0988888888",
                  "ngaySinh": "2004-06-01",
                  "diaChi": "Vinh Long",
                  "gioiTinh": "Nam"
                }
                """;

        mockMvc.perform(put("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-kh1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maTaiKhoan").value("KH001"))
                .andExpect(jsonPath("$.hoTen").value("Nguyen Van Moi"))
                .andExpect(jsonPath("$.email").value("moi@example.com"))
                .andExpect(jsonPath("$.vaiTro").value("KHACH_HANG"));

        verify(authService).capNhatThongTinCaNhanSnapshot(
                eq("KH001"), eq("Nguyen Van Moi"), eq("moi@example.com"),
                eq("0988888888"), eq(LocalDate.of(2004, 6, 1)), eq("Vinh Long"), eq("Nam"));
    }

    @Test
    @DisplayName("Cập nhật hồ sơ trùng email người khác trả HTTP 409 DUPLICATE_RESOURCE")
    void capNhatHoSoTrungEmailTra409() throws Exception {
        KhachHang kh = taoKhachHang();
        when(sessionTokenService.xacThucToken("token-kh1")).thenReturn(Optional.of(kh));
        when(currentUserService.layMaTaiKhoanHienTai()).thenReturn("KH001");
        when(authService.capNhatThongTinCaNhanSnapshot(eq("KH001"), any(), any(), any(), any(), any(), any()))
                .thenThrow(new DuplicateKeyException("Email đã được tài khoản khác sử dụng!"));

        String body = """
                {
                  "hoTen": "Nguyen Van A",
                  "email": "nguoi_khac@example.com",
                  "soDienThoai": "0912345678"
                }
                """;

        mockMvc.perform(put("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-kh1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("DUPLICATE_RESOURCE"));
    }

    @Test
    @DisplayName("A14: Đổi mật khẩu thành công trả HTTP 204 và thu hồi tất cả token cũ")
    void a14_doiMatKhauThuHoiTatCaToken() throws Exception {
        KhachHang kh = taoKhachHang();
        when(sessionTokenService.xacThucToken("token-kh1")).thenReturn(Optional.of(kh));
        when(currentUserService.layNguoiDungHienTai()).thenReturn(kh);

        String body = """
                {
                  "matKhauCu": "MatKhau123!",
                  "matKhauMoi": "MatKhauMoi456!"
                }
                """;

        mockMvc.perform(put("/api/users/me/password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-kh1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNoContent());

        verify(authService).doiMatKhauTheoMa("KH001", "MatKhau123!", "MatKhauMoi456!");
        verify(sessionTokenService).donDepTokenLoiThoi("KH001");
        verify(sessionTokenService, never()).thuHoiTatCaTokenCuaTaiKhoan(any());
    }

    @Test
    @DisplayName("Đổi mật khẩu sai mật khẩu cũ trả HTTP 401 và không thu hồi token")
    void doiMatKhauSaiMatKhauCuTra401() throws Exception {
        KhachHang kh = taoKhachHang();
        when(sessionTokenService.xacThucToken("token-kh1")).thenReturn(Optional.of(kh));
        when(currentUserService.layNguoiDungHienTai()).thenReturn(kh);
        doThrow(new AuthenticationException("Email hoặc mật khẩu hiện tại không đúng!"))
        		.when(authService).doiMatKhauTheoMa("KH001", "SaiMatKhauCu", "MatKhauMoi456!");

        String body = """
                {
                  "matKhauCu": "SaiMatKhauCu",
                  "matKhauMoi": "MatKhauMoi456!"
                }
                """;

        mockMvc.perform(put("/api/users/me/password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-kh1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("INVALID_CREDENTIALS"));

        verify(sessionTokenService, never()).donDepTokenLoiThoi(any());
        verify(sessionTokenService, never()).thuHoiTatCaTokenCuaTaiKhoan(any());
    }

    @Test
    @DisplayName("Đổi mật khẩu mới không hợp lệ trả HTTP 400 INVALID_PARAMETER")
    void doiMatKhauMoiKhongHopLeTra400() throws Exception {
        KhachHang kh = taoKhachHang();
        when(sessionTokenService.xacThucToken("token-kh1")).thenReturn(Optional.of(kh));
        when(currentUserService.layNguoiDungHienTai()).thenReturn(kh);
        doThrow(new ValidationException("Mật khẩu phải có ít nhất 8 ký tự!"))
        		.when(authService).doiMatKhauTheoMa("KH001", "MatKhau123!", "123");

        String body = """
                {
                  "matKhauCu": "MatKhau123!",
                  "matKhauMoi": "123"
                }
                """;

        mockMvc.perform(put("/api/users/me/password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-kh1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));

        verify(sessionTokenService, never()).donDepTokenLoiThoi(any());
        verify(sessionTokenService, never()).thuHoiTatCaTokenCuaTaiKhoan(any());
    }
}
