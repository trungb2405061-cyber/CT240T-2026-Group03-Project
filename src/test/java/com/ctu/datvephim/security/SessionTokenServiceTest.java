package com.ctu.datvephim.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import com.ctu.datvephim.dto.request.ChangePasswordRequest;
import com.ctu.datvephim.dto.request.LoginRequest;
import com.ctu.datvephim.dto.request.RegisterRequest;
import com.ctu.datvephim.dto.response.LoginResponse;
import com.ctu.datvephim.model.KhachHang;
import com.ctu.datvephim.model.NguoiDung;
import com.ctu.datvephim.model.QuanLy;
import com.ctu.datvephim.model.TrangThaiTaiKhoan;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.repository.InMemoryRepository;
import com.ctu.datvephim.service.AccountIdGenerator;
import com.ctu.datvephim.testutil.MutableClock;

@DisplayName("SessionTokenService, CurrentUserService & AccountIdGenerator Unit Test")
class SessionTokenServiceTest {

    private IGenericRepository<NguoiDung, String> nguoiDungRepository;
    private MutableClock clock;
    private SessionTokenService tokenService;
    private CurrentUserService currentUserService;
    private AccountIdGenerator accountIdGenerator;

    private KhachHang khachHang1;
    private KhachHang khachHang2;
    private QuanLy quanLy;

    @BeforeEach
    void setUp() throws Exception {
        nguoiDungRepository = new InMemoryRepository<>();
        clock = new MutableClock(Instant.parse("2026-11-23T10:00:00Z"));
        tokenService = new SessionTokenService(nguoiDungRepository, clock, Duration.ofHours(2));
        currentUserService = new CurrentUserService(nguoiDungRepository);
        accountIdGenerator = new AccountIdGenerator(nguoiDungRepository);

        khachHang1 = new KhachHang(
                "KH001", "hash-kh1", TrangThaiTaiKhoan.HOAT_DONG,
                "Nguyễn Văn A", "a@example.com", "0912345678",
                LocalDate.of(2004, 5, 15), "Cần Thơ", "Nam");
        khachHang2 = new KhachHang(
                "KH002", "hash-kh2", TrangThaiTaiKhoan.HOAT_DONG,
                "Trần Thị B", "b@example.com", "0987654321",
                LocalDate.of(2003, 3, 20), "Cần Thơ", "Nữ");
        quanLy = new QuanLy(
                "QL001", "hash-ql1", TrangThaiTaiKhoan.HOAT_DONG,
                "Quản Lý", "admin@example.com", "0900000001",
                LocalDate.of(1995, 1, 1), "Cần Thơ", "Nam");

        nguoiDungRepository.save(khachHang1.getId(), khachHang1);
        nguoiDungRepository.save(khachHang2.getId(), khachHang2);
        nguoiDungRepository.save(quanLy.getId(), quanLy);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("A10: Tạo token ngẫu nhiên đủ mạnh (không phải JWT) và xác thực thành công")
    void taoVaXacThucTokenHopLe() {
        String token1 = tokenService.taoToken(khachHang1);
        String token2 = tokenService.taoToken(khachHang1);

        assertNotNull(token1);
        assertTrue(token1.length() >= 40, "Token 32 byte Base64 URL-safe phải đủ dài");
        assertFalse(token1.contains("."), "Token opaque không phải JWT có dấu chấm");
        assertFalse(token1.contains("KH001"), "Token không chứa mã tài khoản");
        assertNotEquals(token1, token2, "Mỗi phiên đăng nhập tạo token khác nhau");
        assertEquals(7200L, tokenService.getThoiHanGiay());

        Optional<NguoiDung> ketQua = tokenService.xacThucToken(token1);
        assertTrue(ketQua.isPresent());
        assertEquals("KH001", ketQua.get().getId());
    }

    @Test
    @DisplayName("A11: Token hết hạn sau 2 giờ bị từ chối")
    void tokenHetHanBiTuChoi() {
        String token = tokenService.taoToken(khachHang1);

        // Trước khi hết hạn 1 giây vẫn hợp lệ
        clock.tien(Duration.ofHours(2).minusSeconds(1));
        assertTrue(tokenService.xacThucToken(token).isPresent());

        // Đúng mốc 2 giờ: hết hạn và bị xóa khỏi bộ nhớ
        clock.tien(Duration.ofSeconds(1));
        assertTrue(tokenService.xacThucToken(token).isEmpty());
    }

    @Test
    @DisplayName("A12: Thu hồi token khi đăng xuất làm mất hiệu lực token đó nhưng giữ phiên khác")
    void thuHoiTokenKhiDangXuat() {
        String token1 = tokenService.taoToken(khachHang1);
        String token2 = tokenService.taoToken(khachHang1);

        tokenService.thuHoiToken(token1);

        assertTrue(tokenService.xacThucToken(token1).isEmpty());
        assertTrue(tokenService.xacThucToken(token2).isPresent());
    }

    @Test
    @DisplayName("A14: Thu hồi toàn bộ token của tài khoản sau khi đổi mật khẩu không ảnh hưởng tài khoản khác")
    void thuHoiTatCaTokenCuaTaiKhoan() {
        String tokenKh1A = tokenService.taoToken(khachHang1);
        String tokenKh1B = tokenService.taoToken(khachHang1);
        String tokenKh2 = tokenService.taoToken(khachHang2);

        tokenService.thuHoiTatCaTokenCuaTaiKhoan("KH001");

        assertTrue(tokenService.xacThucToken(tokenKh1A).isEmpty());
        assertTrue(tokenService.xacThucToken(tokenKh1B).isEmpty());
        assertTrue(tokenService.xacThucToken(tokenKh2).isPresent());
    }

    @Test
    @DisplayName("A07: Tài khoản bị khóa bị từ chối cấp token và bị thu hồi vĩnh viễn mọi token cũ")
    void taiKhoanBiKhoaKhongDuocCapVaThuHoiVinhVienTokenCu() {
        String token1 = tokenService.taoToken(khachHang1);
        String token2 = tokenService.taoToken(khachHang1);
        assertTrue(tokenService.xacThucToken(token1).isPresent());

        khachHang1.khoaTaiKhoan();

        assertTrue(tokenService.xacThucToken(token1).isEmpty());
        assertThrows(IllegalStateException.class, () -> tokenService.taoToken(khachHang1));

        // Kể cả khi mở khóa lại tài khoản, các token cũ đã bị thu hồi sạch nên không dùng lại được
        khachHang1.kichHoatTaiKhoan();
        assertTrue(tokenService.xacThucToken(token1).isEmpty());
        assertTrue(tokenService.xacThucToken(token2).isEmpty());
    }

    @Test
    @DisplayName("Token null, rỗng hoặc không tồn tại trả Optional rỗng")
    void tokenKhongHopLeTraRong() {
        assertTrue(tokenService.xacThucToken(null).isEmpty());
        assertTrue(tokenService.xacThucToken("   ").isEmpty());
        assertTrue(tokenService.xacThucToken("token-khong-ton-tai").isEmpty());
    }

    @Test
    @DisplayName("Trích xuất Bearer Token từ header Authorization")
    void trichXuatBearerToken() {
        assertEquals(Optional.of("abc123"), SessionTokenService.trichXuatBearerToken("Bearer abc123"));
        assertEquals(Optional.of("abc123"), SessionTokenService.trichXuatBearerToken("bearer   abc123  "));
        assertTrue(SessionTokenService.trichXuatBearerToken(null).isEmpty());
        assertTrue(SessionTokenService.trichXuatBearerToken("Basic dXNlcjpwYXNz").isEmpty());
        assertTrue(SessionTokenService.trichXuatBearerToken("Bearer ").isEmpty());
        assertTrue(SessionTokenService.trichXuatBearerToken("Bearer abc def").isEmpty());
    }

    @Test
    @DisplayName("CurrentUserService hỗ trợ AuthenticatedUser, phân biệt vai trò và kiểm tra trạng thái hoạt động")
    void currentUserServicePhanBietVaiTroVaTrangThai() {
        // Chưa đăng nhập
        assertThrows(AuthenticationCredentialsNotFoundException.class, () -> currentUserService.layNguoiDungHienTai());

        // Khách hàng đăng nhập bằng AuthenticatedUser (Principal chuẩn từ Filter)
        AuthenticatedUser khPrincipal = new AuthenticatedUser("KH001", "KHACH_HANG");
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        khPrincipal, null, List.of(new SimpleGrantedAuthority("ROLE_KHACH_HANG"))));
        assertEquals("KH001", currentUserService.layMaTaiKhoanHienTai());
        assertEquals(khachHang1, currentUserService.layKhachHangHienTai());

        // Quản lý đăng nhập: lấy được NguoiDung nhưng bị chặn AccessDeniedException khi gọi layKhachHangHienTai()
        AuthenticatedUser qlPrincipal = new AuthenticatedUser("QL001", "QUAN_LY");
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        qlPrincipal, null, List.of(new SimpleGrantedAuthority("ROLE_QUAN_LY"))));
        assertEquals("QL001", currentUserService.layNguoiDungHienTai().getId());
        assertThrows(AccessDeniedException.class, () -> currentUserService.layKhachHangHienTai());

        // Tài khoản bị khóa sau khi đăng nhập -> từ chối
        quanLy.khoaTaiKhoan();
        assertThrows(AuthenticationCredentialsNotFoundException.class, () -> currentUserService.layNguoiDungHienTai());
    }

    @Test
    @DisplayName("AccountIdGenerator sinh mã KH001, KH002... và tự bỏ qua mã đã tồn tại trong Repository")
    void accountIdGeneratorBoQuaMaDaTonTai() {
        // Trong setUp đã có sẵn KH001 và KH002 nên mã tiếp theo phải là KH003, KH004
        assertEquals("KH003", accountIdGenerator.taoMaKhachHang());
        assertEquals("KH004", accountIdGenerator.taoMaKhachHang());
    }

    @Test
    @DisplayName("DTO xác thực che mật khẩu và accessToken trong toString()")
    void dtoCheThongTinNhayCamTrongToString() {
        RegisterRequest reg = new RegisterRequest("A", "a@example.com", "SecretPass123!", "0912345678", null, null, null);
        LoginRequest login = new LoginRequest("a@example.com", "SecretPass123!");
        ChangePasswordRequest pwd = new ChangePasswordRequest("OldSecret1!", "NewSecret2!");
        LoginResponse res = LoginResponse.of("super-secret-token-value", 7200, khachHang1);

        assertFalse(reg.toString().contains("SecretPass123!"));
        assertFalse(login.toString().contains("SecretPass123!"));
        assertFalse(pwd.toString().contains("OldSecret1!"));
        assertFalse(pwd.toString().contains("NewSecret2!"));
        assertFalse(res.toString().contains("super-secret-token-value"));
    }
    
    @Test
    @DisplayName("CurrentUserService từ chối principal không đúng hợp đồng")
    void currentUserServiceTuChoiPrincipalKhongChuan() {
        List<Object> principals = List.of(khachHang1, "KH001");

        for (Object principal : principals) {
            SecurityContextHolder.getContext().setAuthentication(
                    UsernamePasswordAuthenticationToken.authenticated(
                            principal, null, List.of(new SimpleGrantedAuthority("ROLE_KHACH_HANG"))));

            assertThrows(AuthenticationCredentialsNotFoundException.class,
                    () -> currentUserService.layNguoiDungHienTai());
        }
    }
    
    @Test
    @DisplayName("CurrentUserService từ chối tài khoản không tồn tại hoặc vai trò không khớp")
    void currentUserServiceTuChoiTaiKhoanKhongHopLe() {
        AuthenticatedUser saiVaiTro = new AuthenticatedUser("KH001", "QUAN_LY");
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        saiVaiTro, null, List.of(new SimpleGrantedAuthority("ROLE_QUAN_LY"))));

        assertThrows(AuthenticationCredentialsNotFoundException.class,
                () -> currentUserService.layNguoiDungHienTai());

        AuthenticatedUser dungVaiTro = new AuthenticatedUser("KH001", "KHACH_HANG");
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        dungVaiTro, null, List.of(new SimpleGrantedAuthority("ROLE_KHACH_HANG"))));

        assertEquals("KH001", currentUserService.layMaTaiKhoanHienTai());

        nguoiDungRepository.deleteById("KH001");
        assertThrows(AuthenticationCredentialsNotFoundException.class,
                () -> currentUserService.layNguoiDungHienTai());
    }

    @Test
    @DisplayName("SessionTokenService từ chối thời hạn không dương và bỏ qua tham số thu hồi rỗng")
    void sessionTokenServiceKiemTraThamSoBienVaDonDep() {
        assertThrows(IllegalArgumentException.class,
                () -> new SessionTokenService(nguoiDungRepository, clock, Duration.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> new SessionTokenService(nguoiDungRepository, clock, Duration.ofSeconds(-5)));

        // Bỏ qua an toàn khi tham số thu hồi / dọn dẹp null hoặc chỉ có khoảng trắng
        tokenService.thuHoiToken(null);
        tokenService.thuHoiToken("   ");
        tokenService.thuHoiTatCaTokenCuaTaiKhoan(null);
        tokenService.thuHoiTatCaTokenCuaTaiKhoan("   ");
        tokenService.donDepTokenLoiThoi(null);
        tokenService.donDepTokenLoiThoi("   ");

        // Header Bearer chứa khoảng trắng bên trong token bị từ chối
        assertTrue(SessionTokenService.trichXuatBearerToken("Bearer token1 token2").isEmpty());

        // Tạo token 1, cho hết hạn rồi tạo token 2 để kích hoạt dọn phiên hết hạn
        String tokenCu = tokenService.taoToken(khachHang1);
        clock.tien(Duration.ofHours(3));
        String tokenMoi = tokenService.taoToken(khachHang1);
        assertTrue(tokenService.xacThucToken(tokenCu).isEmpty());
        assertTrue(tokenService.xacThucToken(tokenMoi).isPresent());

        // Tài khoản bị xóa khỏi Repository thì không xác thực được token và không được cấp mới
        nguoiDungRepository.deleteById("KH001");
        assertTrue(tokenService.xacThucToken(tokenMoi).isEmpty());
        assertThrows(IllegalStateException.class, () -> tokenService.taoToken(khachHang1));
    }
}
