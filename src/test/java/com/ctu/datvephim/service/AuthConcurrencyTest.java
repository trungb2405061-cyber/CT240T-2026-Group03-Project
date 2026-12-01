package com.ctu.datvephim.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.ctu.datvephim.exception.AuthenticationException;
import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.model.KhachHang;
import com.ctu.datvephim.model.NguoiDung;
import com.ctu.datvephim.model.snapshot.AccountSnapshot;
import com.ctu.datvephim.repository.InMemoryRepository;
import com.ctu.datvephim.security.SessionTokenService;
import com.ctu.datvephim.service.AuthService.KetQuaXacThuc;

@Timeout(30)
@DisplayName("Kiểm thử tính nhất quán của tài khoản và phiên xác thực")
class AuthConcurrencyTest {

    private static final String MA = "KH001";
    private static final String EMAIL = "a@example.com";
    private static final String MAT_KHAU_CU = "OldPassword123";
    private static final String MAT_KHAU_MOI = "NewPassword456";

    private RepositoryKiemThu repository;
    private AuthService authService;
    private SessionTokenService tokenService;
    private KhachHang khachHang;

    @BeforeEach
    void setUp() throws Exception {
        repository = new RepositoryKiemThu();
        authService = new AuthService(repository);
        tokenService = new SessionTokenService(repository);
        khachHang = authService.dangKy(MA, MAT_KHAU_CU, "Nguyen Van A",
                EMAIL, "0912345678", null, null, null);
    }

    @Test
    @DisplayName("G08: Không cấp token từ kết quả xác thực đã lỗi thời")
    void khongCapTokenTuMatKhauCu() throws Exception {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        CountDownLatch daXacThuc = new CountDownLatch(1);
        CountDownLatch choPhepCapToken = new CountDownLatch(1);
        try {
            Future<String> ketQua = executor.submit(() -> {
                KetQuaXacThuc xacThuc = authService.xacThucDangNhap(EMAIL, MAT_KHAU_CU);
                daXacThuc.countDown();
                assertTrue(choPhepCapToken.await(10, TimeUnit.SECONDS));
                return tokenService.taoTokenSauXacThuc(xacThuc);
            });

            assertTrue(daXacThuc.await(10, TimeUnit.SECONDS));
            authService.doiMatKhauTheoMa(MA, MAT_KHAU_CU, MAT_KHAU_MOI);
            tokenService.donDepTokenLoiThoi(MA);
            choPhepCapToken.countDown();

            ExecutionException loi = assertThrows(ExecutionException.class,
                    () -> ketQua.get(10, TimeUnit.SECONDS));
            assertInstanceOf(AuthenticationException.class, loi.getCause());
        } finally {
            choPhepCapToken.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    @DisplayName("G12-G13: Đổi mật khẩu vô hiệu hóa token cũ nhưng không xóa token mới")
    void doiMatKhauBaoVeTokenMoi() throws Exception {
        String tokenCu = tokenService.taoTokenSauXacThuc(
                authService.xacThucDangNhap(EMAIL, MAT_KHAU_CU));

        authService.doiMatKhauTheoMa(MA, MAT_KHAU_CU, MAT_KHAU_MOI);
        assertTrue(tokenService.xacThucToken(tokenCu).isEmpty());

        String tokenMoi = tokenService.taoTokenSauXacThuc(
                authService.xacThucDangNhap(EMAIL, MAT_KHAU_MOI));
        tokenService.donDepTokenLoiThoi(MA);

        assertTrue(tokenService.xacThucToken(tokenMoi).isPresent());
    }

    @Test
    @DisplayName("G09: Hai yêu cầu đổi mật khẩu từ cùng mật khẩu cũ chỉ một thành công")
    void haiLuotDoiMatKhauDongThoi() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch batDau = new CountDownLatch(1);
        try {
            Future<Boolean> luongA = executor.submit(() -> {
                assertTrue(batDau.await(10, TimeUnit.SECONDS));
                return thuDoiMatKhau("PasswordNewAAA");
            });
            Future<Boolean> luongB = executor.submit(() -> {
                assertTrue(batDau.await(10, TimeUnit.SECONDS));
                return thuDoiMatKhau("PasswordNewBBB");
            });
            batDau.countDown();

            boolean a = luongA.get(10, TimeUnit.SECONDS);
            boolean b = luongB.get(10, TimeUnit.SECONDS);
            assertNotEquals(a, b, "Chỉ một yêu cầu được đổi mật khẩu thành công");
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    @DisplayName("G11: Repository lỗi không làm thay đổi hash và phiên bản xác thực")
    void rollbackKhiDoiMatKhauThatBai() throws Exception {
        String hashCu = khachHang.getMatKhauHash();
        long phienBanCu = khachHang.getPhienBanXacThuc();
        String token = tokenService.taoTokenSauXacThuc(
                authService.xacThucDangNhap(EMAIL, MAT_KHAU_CU));

        repository.gayLoiCapNhat = true;
        assertThrows(IllegalStateException.class,
                () -> authService.doiMatKhauTheoMa(MA, MAT_KHAU_CU, MAT_KHAU_MOI));

        assertEquals(hashCu, khachHang.getMatKhauHash());
        assertEquals(phienBanCu, khachHang.getPhienBanXacThuc());
        assertTrue(tokenService.xacThucToken(token).isPresent());
    }

    @Test
    @DisplayName("G17: Kích hoạt lại tài khoản không làm token cũ có hiệu lực trở lại")
    void kichHoatLaiKhongKhoiPhucTokenCu() throws Exception {
        String tokenCu = tokenService.taoTokenSauXacThuc(
                authService.xacThucDangNhap(EMAIL, MAT_KHAU_CU));

        khachHang.khoaTaiKhoan();
        khachHang.kichHoatTaiKhoan();
        assertTrue(tokenService.xacThucToken(tokenCu).isEmpty());

        String tokenMoi = tokenService.taoTokenSauXacThuc(
                authService.xacThucDangNhap(EMAIL, MAT_KHAU_CU));
        assertTrue(tokenService.xacThucToken(tokenMoi).isPresent());
    }

    @Test
    @DisplayName("G15: Thu hồi tất cả phiên làm mất hiệu lực kết quả xác thực đang chờ")
    void thuHoiTatCaPhienVoHieuHoaXacThucCu() throws Exception {
        KetQuaXacThuc ketQua = authService.xacThucDangNhap(EMAIL, MAT_KHAU_CU);
        tokenService.thuHoiTatCaTokenCuaTaiKhoan(MA);

        assertThrows(AuthenticationException.class,
                () -> tokenService.taoTokenSauXacThuc(ketQua));
    }

    @Test
    @DisplayName("Snapshot không thay đổi và vẫn bảo toàn đối tượng tài khoản")
    void snapshotHoSoBatBien() throws Exception {
        AccountSnapshot hoSoCu = AccountSnapshot.from(khachHang);
        AccountSnapshot hoSoMoi = authService.capNhatThongTinCaNhanSnapshot(
                MA, "Nguyen Van B", "b@example.com", "0987654321", null, null, null);

        assertEquals("Nguyen Van A", hoSoCu.hoTen());
        assertEquals(EMAIL, hoSoCu.email());
        assertEquals("Nguyen Van B", hoSoMoi.hoTen());
        assertEquals("b@example.com", hoSoMoi.email());
        assertEquals("0987654321", hoSoMoi.soDienThoai());
        assertSame(khachHang, repository.findById(MA).orElseThrow());
    }

    @Test
    @DisplayName("G05: Cập nhật hồ sơ thất bại phải khôi phục dữ liệu cũ")
    void rollbackHoSoKhiRepositoryLoi() {
        AccountSnapshot hoSoCu = AccountSnapshot.from(khachHang);
        repository.gayLoiCapNhat = true;

        assertThrows(IllegalStateException.class,
                () -> authService.capNhatThongTinCaNhanSnapshot(
                        MA, "Nguyen Van B", "b@example.com", "0987654321", null, null, null));

        assertEquals(hoSoCu, AccountSnapshot.from(khachHang));
        assertSame(khachHang, repository.findById(MA).orElseThrow());
    }

    @Test
    @DisplayName("G02: Hai yêu cầu đăng ký cùng email chỉ một thành công")
    void dangKyTrungEmailDongThoi() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch batDau = new CountDownLatch(1);
        try {
            Future<Boolean> luongA = executor.submit(() -> {
                assertTrue(batDau.await(10, TimeUnit.SECONDS));
                return thuDangKy("KH002");
            });
            Future<Boolean> luongB = executor.submit(() -> {
                assertTrue(batDau.await(10, TimeUnit.SECONDS));
                return thuDangKy("KH003");
            });
            batDau.countDown();

            assertNotEquals(luongA.get(10, TimeUnit.SECONDS), luongB.get(10, TimeUnit.SECONDS));
            assertEquals(1, repository.findAllBy(
                    nd -> "duplicate@example.com".equals(nd.getEmail())).size());
        } finally {
            executor.shutdownNow();
        }
    }

    private boolean thuDoiMatKhau(String matKhauMoi) throws Exception {
        try {
            authService.doiMatKhauTheoMa(MA, MAT_KHAU_CU, matKhauMoi);
            return true;
        } catch (AuthenticationException e) {
            return false;
        }
    }

    private boolean thuDangKy(String maTaiKhoan) throws Exception {
        try {
            authService.dangKy(maTaiKhoan, MAT_KHAU_CU, "Khach hang test",
                    "duplicate@example.com", "0912345678", null, null, null);
            return true;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    private static class RepositoryKiemThu extends InMemoryRepository<NguoiDung, String> {
        private boolean gayLoiCapNhat;

        @Override
        public void update(String id, NguoiDung entity) throws EntityNotFoundException {
            if (gayLoiCapNhat)
                throw new IllegalStateException("Lỗi Repository mô phỏng");
            super.update(id, entity);
        }
    }
}