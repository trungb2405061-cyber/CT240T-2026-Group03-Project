package com.ctu.datvephim.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ctu.datvephim.exception.AuthenticationException;
import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.ValidationException;
import com.ctu.datvephim.model.KhachHang;
import com.ctu.datvephim.model.NguoiDung;
import com.ctu.datvephim.model.TrangThaiTaiKhoan;
import com.ctu.datvephim.repository.IGenericRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService Unit Test")
class AuthServiceTest {
    private static final String MA_TAI_KHOAN = "KH001";
    private static final String EMAIL = "khachhang@example.com";
    private static final String MAT_KHAU = "MatKhau123";
    private static final String SO_DIEN_THOAI = "0901234567";
    @Mock
    private IGenericRepository<NguoiDung, String> nguoiDungRepository;
    @InjectMocks
    private AuthService authService;

    // ======================= CÁC PHƯƠNG THỨC HỖ TRỢ =======================

    /**
     * Cấu hình Repository giả thực thi Predicate trên danh sách người dùng.
     */
    private List<NguoiDung> cauHinhTimNguoiDung() {
        List<NguoiDung> danhSach = new ArrayList<>();
        when(nguoiDungRepository.findAllBy(ArgumentMatchers.<Predicate<? super NguoiDung>>any())).thenAnswer(invocation -> {
            Predicate<? super NguoiDung> dieuKien = invocation.getArgument(0);
            return danhSach.stream().filter(dieuKien).collect(Collectors.toList());
        });

        return danhSach;
    }

    /**
     * Tạo người dùng giả lập chỉ có email.
     */
    private NguoiDung taoNguoiDungCoEmail(String email) {
        NguoiDung nguoiDung = mock(NguoiDung.class);
        when(nguoiDung.getEmail()).thenReturn(email);
        return nguoiDung;
    }

    /**
     * Tạo người dùng giả lập có email và hash mật khẩu.
     */
    private NguoiDung taoNguoiDungCoHash(String email, String matKhauHash) {
        NguoiDung nguoiDung = mock(NguoiDung.class);
        when(nguoiDung.getEmail()).thenReturn(email);
        when(nguoiDung.getMatKhauHash()).thenReturn(matKhauHash);
        return nguoiDung;
    }

    /**
     * Tạo hash PBKDF2 hợp lệ với số vòng lặp thấp để phục vụ dữ liệu kiểm thử.
     * AuthService sẽ đọc số vòng lặp từ chuỗi hash khi xác thực mật khẩu.
     */
    private String taoHashKiemThu(String matKhau) {
        byte[] salt = "0123456789abcdef".getBytes(StandardCharsets.UTF_8);
        PBEKeySpec keySpec = new PBEKeySpec(matKhau.toCharArray(), salt, 1000, 256);
        try {
            byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(keySpec).getEncoded();
            Base64.Encoder encoder = Base64.getEncoder();
            return "pbkdf2-sha256$1000$" + encoder.encodeToString(salt) + "$" + encoder.encodeToString(hash);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Không thể tạo hash kiểm thử!", e);
        } finally {
            keySpec.clearPassword();
        }
    }

    // ======================= 1. KIỂM THỬ CONSTRUCTOR =======================
    
    @Test
    @DisplayName("Khởi tạo AuthService với Repository hợp lệ")
    void testConstructor_RepositoryHopLe() {
        // Arrange
        // Act
        AuthService service = new AuthService(nguoiDungRepository);
        // Assert
        assertNotNull(service);
    }

    @Test
    @DisplayName("Khởi tạo AuthService với Repository null")
    void testConstructor_RepositoryNull_ThrowsException() {
        // Arrange
        // Act & Assert
        assertThrows(NullPointerException.class, () -> new AuthService(null));
    }

    // ======================= 2. KIỂM THỬ dangKy() =======================

    @Test
    @DisplayName("Đăng ký khách hàng thành công")
    void testDangKy_ThanhCong() throws Exception {
        // Arrange
        cauHinhTimNguoiDung();
        // Act
        KhachHang ketQua = authService.dangKy(" KH001 ", "MatKhau123", " Nguyen Van A ", " KHACHHANG@EXAMPLE.COM ", " 0901234567 ", null, null, null);
        // Assert
        assertNotNull(ketQua);
        assertEquals(MA_TAI_KHOAN, ketQua.getId());
        assertEquals("Nguyen Van A", ketQua.getHoTen());
        assertEquals(EMAIL, ketQua.getEmail());
        assertEquals(SO_DIEN_THOAI, ketQua.getSoDienThoai());
        assertEquals("", ketQua.getDiaChi());
        assertEquals("", ketQua.getGioiTinh());
        assertNull(ketQua.getNgaySinh());
        assertEquals(TrangThaiTaiKhoan.HOAT_DONG, ketQua.getTrangThaiTaiKhoan());
        assertNotEquals(MAT_KHAU, ketQua.getMatKhauHash());
        assertTrue(ketQua.getMatKhauHash().startsWith("pbkdf2-sha256$210000$"));
        verify(nguoiDungRepository, times(1)).save(MA_TAI_KHOAN, ketQua);
    }

    @Test
    @DisplayName("Đăng ký với mã tài khoản null - Ném IllegalArgumentException")
    void testDangKy_MaTaiKhoanNull_ThrowsException() {
        // Arrange
        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> authService.dangKy(null, MAT_KHAU, "Nguyen Van A", EMAIL, SO_DIEN_THOAI, null, null, null));
        verifyNoInteractions(nguoiDungRepository);
    }

    @Test
    @DisplayName("Đăng ký với mã tài khoản rỗng - Ném IllegalArgumentException")
    void testDangKy_MaTaiKhoanRong_ThrowsException() {
        // Arrange
        // Act & Assert
        assertThrows(IllegalArgumentException.class,() -> authService.dangKy("   ", MAT_KHAU, "Nguyen Van A", EMAIL, SO_DIEN_THOAI, null, null, null));
        verifyNoInteractions(nguoiDungRepository);
    }

    @Test
    @DisplayName("Đăng ký với họ tên rỗng - Ném IllegalArgumentException")
    void testDangKy_HoTenRong_ThrowsException() {
        // Arrange
        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> authService.dangKy(MA_TAI_KHOAN, MAT_KHAU, "   ", EMAIL, SO_DIEN_THOAI, null, null, null));
        verifyNoInteractions(nguoiDungRepository);
    }

    @Test
    @DisplayName("Đăng ký với email null - Ném IllegalArgumentException")
    void testDangKy_EmailNull_ThrowsException() {
        // Arrange
        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> authService.dangKy(MA_TAI_KHOAN, MAT_KHAU, "Nguyen Van A", null, SO_DIEN_THOAI, null, null, null));
        verifyNoInteractions(nguoiDungRepository);
    }

    @Test
    @DisplayName("Đăng ký với email sai định dạng - Ném ValidationException")
    void testDangKy_EmailSaiDinhDang_ThrowsException() {
        // Arrange
        // Act & Assert
        assertThrows(ValidationException.class, () -> authService.dangKy(MA_TAI_KHOAN, MAT_KHAU, "Nguyen Van A", "email-khong-hop-le", SO_DIEN_THOAI, null, null, null));
        verifyNoInteractions(nguoiDungRepository);
    }

    @Test
    @DisplayName("Đăng ký với số điện thoại rỗng - Ném IllegalArgumentException")
    void testDangKy_SoDienThoaiRong_ThrowsException() {
        // Arrange
        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> authService.dangKy(MA_TAI_KHOAN, MAT_KHAU, "Nguyen Van A", EMAIL, "   ", null, null, null));
        verifyNoInteractions(nguoiDungRepository);
    }

    @Test
    @DisplayName("Đăng ký với mật khẩu null - Ném ValidationException")
    void testDangKy_MatKhauNull_ThrowsException() {
        // Arrange
        // Act & Assert
        assertThrows(ValidationException.class, () -> authService.dangKy(MA_TAI_KHOAN, null, "Nguyen Van A", EMAIL, SO_DIEN_THOAI, null, null, null));
        verifyNoInteractions(nguoiDungRepository);
    }

    @Test
    @DisplayName("Đăng ký với mật khẩu rỗng - Ném ValidationException")
    void testDangKy_MatKhauRong_ThrowsException() {
        // Arrange
        // Act & Assert
        assertThrows(ValidationException.class, () -> authService.dangKy(MA_TAI_KHOAN, "   ", "Nguyen Van A", EMAIL, SO_DIEN_THOAI, null, null, null));
        verifyNoInteractions(nguoiDungRepository);
    }

    @Test
    @DisplayName("Đăng ký với mật khẩu ngắn hơn 8 ký tự - Ném ValidationException")
    void testDangKy_MatKhauQuaNgan_ThrowsException() {
        // Arrange
        // Act & Assert
        assertThrows(ValidationException.class, () -> authService.dangKy(MA_TAI_KHOAN, "abc123", "Nguyen Van A", EMAIL, SO_DIEN_THOAI, null, null, null));
        verifyNoInteractions(nguoiDungRepository);
    }

    @Test
    @DisplayName("Đăng ký với ngày sinh ở tương lai - Ném ValidationException")
    void testDangKy_NgaySinhTuongLai_ThrowsException() {
        // Arrange
        LocalDate ngaySinh = LocalDate.now().plusDays(1);
        // Act & Assert
        assertThrows(ValidationException.class, () -> authService.dangKy(MA_TAI_KHOAN, MAT_KHAU, "Nguyen Van A", EMAIL, SO_DIEN_THOAI, ngaySinh, null, null));
        verifyNoInteractions(nguoiDungRepository);
    }

    @Test
    @DisplayName("Đăng ký với email đã tồn tại - Ném DuplicateKeyException")
    void testDangKy_EmailDaTonTai_ThrowsException() throws DuplicateKeyException {
        // Arrange
        List<NguoiDung> danhSach = cauHinhTimNguoiDung();
        danhSach.add(taoNguoiDungCoEmail(EMAIL));
        // Act & Assert
        assertThrows(DuplicateKeyException.class, () -> authService.dangKy("KH002", MAT_KHAU, "Nguyen Van B", "KHACHHANG@EXAMPLE.COM", SO_DIEN_THOAI, null, null, null));
        verify(nguoiDungRepository, never()).save(anyString(), any(NguoiDung.class));
    }

    @Test
    @DisplayName("Đăng ký với mã tài khoản đã tồn tại - Ném DuplicateKeyException")
    void testDangKy_MaTaiKhoanDaTonTai_ThrowsException() throws Exception {
        // Arrange
        cauHinhTimNguoiDung();
        doThrow(new DuplicateKeyException("Mã tài khoản đã tồn tại")).when(nguoiDungRepository).save(eq(MA_TAI_KHOAN), any(NguoiDung.class));
        // Act & Assert
        assertThrows(DuplicateKeyException.class,() -> authService.dangKy(MA_TAI_KHOAN, MAT_KHAU, "Nguyen Van A", EMAIL, SO_DIEN_THOAI, null, null, null));
        verify(nguoiDungRepository, times(1)).save(eq(MA_TAI_KHOAN), any(NguoiDung.class));
    }

    // ======================= 3. KIỂM THỬ dangNhap() =======================

    @Test
    @DisplayName("Đăng nhập thành công")
    void testDangNhap_ThanhCong() throws Exception {
        // Arrange
        List<NguoiDung> danhSach = cauHinhTimNguoiDung();
        NguoiDung nguoiDung = taoNguoiDungCoHash(EMAIL, taoHashKiemThu(MAT_KHAU));
        when(nguoiDung.isTaiKhoanHoatDong()).thenReturn(true);
        danhSach.add(nguoiDung);
        // Act
        NguoiDung ketQua = authService.dangNhap(" KHACHHANG@EXAMPLE.COM ", MAT_KHAU);
        // Assert
        assertSame(nguoiDung, ketQua);
        verify(nguoiDungRepository, times(1)).findAllBy(ArgumentMatchers.<Predicate<? super NguoiDung>>any());
    }

    @Test
    @DisplayName("Đăng nhập với email null - Ném IllegalArgumentException")
    void testDangNhap_EmailNull_ThrowsException() {
        // Arrange
        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> authService.dangNhap(null, MAT_KHAU));
        verifyNoInteractions(nguoiDungRepository);
    }

    @Test
    @DisplayName("Đăng nhập với email sai định dạng - Ném ValidationException")
    void testDangNhap_EmailSaiDinhDang_ThrowsException() {
        // Arrange
        // Act & Assert
        assertThrows(ValidationException.class, () -> authService.dangNhap("email-khong-hop-le", MAT_KHAU));
        verifyNoInteractions(nguoiDungRepository);
    }

    @Test
    @DisplayName("Đăng nhập với mật khẩu null hoặc rỗng - Ném ValidationException")
    void testDangNhap_MatKhauRong_ThrowsException() {
        // Arrange
        // Act & Assert
        assertThrows(ValidationException.class, () -> authService.dangNhap(EMAIL, null));
        assertThrows(ValidationException.class, () -> authService.dangNhap(EMAIL, "   "));
        verifyNoInteractions(nguoiDungRepository);
    }

    @Test
    @DisplayName("Đăng nhập với email chưa đăng ký - Ném AuthenticationException")
    void testDangNhap_NguoiDungKhongTonTai_ThrowsException() {
        // Arrange
        cauHinhTimNguoiDung();
        // Act & Assert
        assertThrows(AuthenticationException.class, () -> authService.dangNhap(EMAIL, MAT_KHAU));
    }

    @Test
    @DisplayName("Đăng nhập với mật khẩu không chính xác - Ném AuthenticationException")
    void testDangNhap_MatKhauSai_ThrowsException() {
        // Arrange
        List<NguoiDung> danhSach = cauHinhTimNguoiDung();
        NguoiDung nguoiDung = taoNguoiDungCoHash(EMAIL, taoHashKiemThu(MAT_KHAU));
        danhSach.add(nguoiDung);
        // Act & Assert
        assertThrows(AuthenticationException.class, () -> authService.dangNhap(EMAIL, "MatKhauSai123"));
        verify(nguoiDung, never()).isTaiKhoanHoatDong();
    }

    @Test
    @DisplayName("Đăng nhập bằng tài khoản không hoạt động - Ném AuthenticationException")
    void testDangNhap_TaiKhoanKhongHoatDong_ThrowsException() {
        // Arrange
        List<NguoiDung> danhSach = cauHinhTimNguoiDung();
        NguoiDung nguoiDung = taoNguoiDungCoHash(EMAIL, taoHashKiemThu(MAT_KHAU));
        when(nguoiDung.isTaiKhoanHoatDong()).thenReturn(false);
        danhSach.add(nguoiDung);
        // Act & Assert
        assertThrows(AuthenticationException.class, () -> authService.dangNhap(EMAIL, MAT_KHAU));
    }

    @Test
    @DisplayName("Đăng nhập với chuỗi hash không hợp lệ - Ném AuthenticationException")
    void testDangNhap_MatKhauHashKhongHopLe_ThrowsException() {
        // Arrange
        List<NguoiDung> danhSach = cauHinhTimNguoiDung();
        NguoiDung nguoiDung = taoNguoiDungCoHash(EMAIL, "hash-khong-hop-le");
        danhSach.add(nguoiDung);
        // Act & Assert
        assertThrows(AuthenticationException.class, () -> authService.dangNhap(EMAIL, MAT_KHAU));
        verify(nguoiDung, never()).isTaiKhoanHoatDong();
    }

    // ======================= 4. KIỂM THỬ doiMatKhau() =======================

    @Test
    @DisplayName("Đổi mật khẩu thành công")
    void testDoiMatKhau_ThanhCong() throws Exception {
        // Arrange
        List<NguoiDung> danhSach = cauHinhTimNguoiDung();
        String hashCu = taoHashKiemThu(MAT_KHAU);
        NguoiDung nguoiDung = taoNguoiDungCoHash(EMAIL, hashCu);
        when(nguoiDung.isTaiKhoanHoatDong()).thenReturn(true);
        danhSach.add(nguoiDung);
        // Act
        authService.doiMatKhau(EMAIL, MAT_KHAU, "MatKhauMoi123");
        // Assert
        ArgumentCaptor<String> hashCaptor = ArgumentCaptor.forClass(String.class);
        verify(nguoiDung, times(1)).capNhatMatKhauHash(hashCaptor.capture());
        String hashMoi = hashCaptor.getValue();
        assertNotEquals(hashCu, hashMoi);
        assertTrue(hashMoi.startsWith("pbkdf2-sha256$210000$"));
    }

    @Test
    @DisplayName("Đổi mật khẩu với email sai định dạng - Ném ValidationException")
    void testDoiMatKhau_EmailSaiDinhDang_ThrowsException() {
        // Arrange
        // Act & Assert
        assertThrows(ValidationException.class, () -> authService.doiMatKhau("email-khong-hop-le", MAT_KHAU, "MatKhauMoi123"));
        verifyNoInteractions(nguoiDungRepository);
    }

    @Test
    @DisplayName("Đổi mật khẩu với mật khẩu hiện tại null - Ném ValidationException")
    void testDoiMatKhau_MatKhauCuNull_ThrowsException() {
        // Arrange
        // Act & Assert
        assertThrows(ValidationException.class, () -> authService.doiMatKhau(EMAIL, null, "MatKhauMoi123"));
        verifyNoInteractions(nguoiDungRepository);
    }

    @Test
    @DisplayName("Đổi mật khẩu với mật khẩu hiện tại rỗng - Ném ValidationException")
    void testDoiMatKhau_MatKhauCuRong_ThrowsException() {
        // Arrange
        // Act & Assert
        assertThrows(ValidationException.class, () -> authService.doiMatKhau(EMAIL, "   ", "MatKhauMoi123"));
        verifyNoInteractions(nguoiDungRepository);
    }

    @Test
    @DisplayName("Đổi mật khẩu cho tài khoản không tồn tại - Ném AuthenticationException")
    void testDoiMatKhau_NguoiDungKhongTonTai_ThrowsException() {
        // Arrange
        cauHinhTimNguoiDung();
        // Act & Assert
        assertThrows(AuthenticationException.class, () -> authService.doiMatKhau(EMAIL, MAT_KHAU, "MatKhauMoi123"));
    }

    @Test
    @DisplayName("Đổi mật khẩu với mật khẩu hiện tại không đúng - Ném AuthenticationException")
    void testDoiMatKhau_MatKhauCuSai_ThrowsException() {
        // Arrange
        List<NguoiDung> danhSach = cauHinhTimNguoiDung();
        NguoiDung nguoiDung = taoNguoiDungCoHash(EMAIL, taoHashKiemThu(MAT_KHAU));
        danhSach.add(nguoiDung);
        // Act & Assert
        assertThrows(AuthenticationException.class, () -> authService.doiMatKhau(EMAIL, "MatKhauSai123", "MatKhauMoi123"));
        verify(nguoiDung, never()).capNhatMatKhauHash(anyString());
        verify(nguoiDung, never()).isTaiKhoanHoatDong();
    }

    @Test
    @DisplayName("Đổi mật khẩu cho tài khoản không hoạt động - Ném AuthenticationException")
    void testDoiMatKhau_TaiKhoanKhongHoatDong_ThrowsException() {
        // Arrange
        List<NguoiDung> danhSach = cauHinhTimNguoiDung();
        NguoiDung nguoiDung = taoNguoiDungCoHash(EMAIL, taoHashKiemThu(MAT_KHAU));
        when(nguoiDung.isTaiKhoanHoatDong()).thenReturn(false);
        danhSach.add(nguoiDung);
        // Act & Assert
        assertThrows(AuthenticationException.class, () -> authService.doiMatKhau(EMAIL, MAT_KHAU, "MatKhauMoi123"));
        verify(nguoiDung, never()).capNhatMatKhauHash(anyString());
    }

    @Test
    @DisplayName("Đổi mật khẩu với mật khẩu mới null - Ném ValidationException")
    void testDoiMatKhau_MatKhauMoiNull_ThrowsException() {
        // Arrange
        List<NguoiDung> danhSach = cauHinhTimNguoiDung();
        NguoiDung nguoiDung = taoNguoiDungCoHash(EMAIL, taoHashKiemThu(MAT_KHAU));
        when(nguoiDung.isTaiKhoanHoatDong()).thenReturn(true);
        danhSach.add(nguoiDung);
        // Act & Assert
        assertThrows(ValidationException.class, () -> authService.doiMatKhau(EMAIL, MAT_KHAU, null));
        verify(nguoiDung, never()).capNhatMatKhauHash(anyString());
    }

    @Test
    @DisplayName("Đổi mật khẩu với mật khẩu mới rỗng - Ném ValidationException")
    void testDoiMatKhau_MatKhauMoiRong_ThrowsException() {
        // Arrange
        List<NguoiDung> danhSach = cauHinhTimNguoiDung();
        NguoiDung nguoiDung = taoNguoiDungCoHash(EMAIL, taoHashKiemThu(MAT_KHAU));
        when(nguoiDung.isTaiKhoanHoatDong()).thenReturn(true);
        danhSach.add(nguoiDung);
        // Act & Assert
        assertThrows(ValidationException.class, () -> authService.doiMatKhau(EMAIL, MAT_KHAU, "   "));
        verify(nguoiDung, never()).capNhatMatKhauHash(anyString());
    }

    @Test
    @DisplayName("Đổi mật khẩu với mật khẩu mới ngắn hơn 8 ký tự - Ném ValidationException")
    void testDoiMatKhau_MatKhauMoiQuaNgan_ThrowsException() {
        // Arrange
        List<NguoiDung> danhSach = cauHinhTimNguoiDung();
        NguoiDung nguoiDung = taoNguoiDungCoHash(EMAIL, taoHashKiemThu(MAT_KHAU));
        when(nguoiDung.isTaiKhoanHoatDong()).thenReturn(true);
        danhSach.add(nguoiDung);
        // Act & Assert
        assertThrows(ValidationException.class, () -> authService.doiMatKhau(EMAIL, MAT_KHAU, "abc123"));
        verify(nguoiDung, never()).capNhatMatKhauHash(anyString());
    }

    @Test
    @DisplayName("Mật khẩu mới trùng mật khẩu hiện tại - Ném ValidationException")
    void testDoiMatKhau_MatKhauMoiTrungMatKhauCu_ThrowsException() {
        // Arrange
        List<NguoiDung> danhSach = cauHinhTimNguoiDung();
        NguoiDung nguoiDung = taoNguoiDungCoHash(EMAIL, taoHashKiemThu(MAT_KHAU));
        when(nguoiDung.isTaiKhoanHoatDong()).thenReturn(true);
        danhSach.add(nguoiDung);
        // Act & Assert
        assertThrows(ValidationException.class, () -> authService.doiMatKhau(EMAIL, MAT_KHAU, MAT_KHAU));
        verify(nguoiDung, never()).capNhatMatKhauHash(anyString());
    }

    // ======================= 5. KIỂM THỬ emailDaTonTai() =======================

    @Test
    @DisplayName("Kiểm tra email đã được đăng ký")
    void testEmailDaTonTai_DaTonTai() throws Exception {
        // Arrange
        List<NguoiDung> danhSach = cauHinhTimNguoiDung();
        danhSach.add(taoNguoiDungCoEmail(EMAIL));
        // Act
        boolean ketQua = authService.emailDaTonTai(" KHACHHANG@EXAMPLE.COM ");
        // Assert
        assertTrue(ketQua);
    }

    @Test
    @DisplayName("Kiểm tra email chưa được đăng ký")
    void testEmailDaTonTai_ChuaTonTai() throws Exception {
        // Arrange
        cauHinhTimNguoiDung();
        // Act
        boolean ketQua = authService.emailDaTonTai("khac@example.com");
        // Assert
        assertFalse(ketQua);
    }

    @Test
    @DisplayName("Kiểm tra email null - Ném IllegalArgumentException")
    void testEmailDaTonTai_EmailNull_ThrowsException() {
        // Arrange
        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> authService.emailDaTonTai(null));
        verifyNoInteractions(nguoiDungRepository);
    }

    @Test
    @DisplayName("Kiểm tra email sai định dạng - Ném ValidationException")
    void testEmailDaTonTai_EmailSaiDinhDang_ThrowsException() {
        // Arrange
        // Act & Assert
        assertThrows(ValidationException.class, () -> authService.emailDaTonTai("email-khong-hop-le"));
        verifyNoInteractions(nguoiDungRepository);
    }
}
