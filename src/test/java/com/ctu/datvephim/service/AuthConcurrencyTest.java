package com.ctu.datvephim.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeoutException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.ctu.datvephim.exception.AuthenticationException;
import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.model.KhachHang;
import com.ctu.datvephim.model.NguoiDung;
import com.ctu.datvephim.model.TrangThaiTaiKhoan;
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
            String matKhauThanhCong = a ? "PasswordNewAAA" : "PasswordNewBBB";
            String matKhauThatBai = a ? "PasswordNewBBB" : "PasswordNewAAA";

            assertSame(khachHang, authService.dangNhap(EMAIL, matKhauThanhCong));
            assertThrows(AuthenticationException.class,
                    () -> authService.dangNhap(EMAIL, matKhauThatBai));
            assertThrows(AuthenticationException.class,
                    () -> authService.dangNhap(EMAIL, MAT_KHAU_CU));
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
    @DisplayName("G15: Thu hồi toàn bộ phiên vô hiệu hóa token cũ và xác thực đang chờ")
    void thuHoiTatCaPhienVoHieuHoaXacThucCu() throws Exception {
        String tokenCu = tokenService.taoToken(khachHang);

        kiemTraTuChoiCapTokenSauThayDoi(() -> {
            tokenService.thuHoiTatCaTokenCuaTaiKhoan(MA);
            return null;
        });

        assertTrue(tokenService.xacThucToken(tokenCu).isEmpty());

        String tokenMoi = tokenService.taoTokenSauXacThuc(
                authService.xacThucDangNhap(EMAIL, MAT_KHAU_CU));
        assertTrue(tokenService.xacThucToken(tokenMoi).isPresent());
    }
    
    @Test
    @DisplayName("G16: Khóa tài khoản trong lúc đăng nhập ngăn việc cấp token")
    void khoaTaiKhoanDongThoiVoiDangNhap() throws Exception {
        String tokenCu = tokenService.taoToken(khachHang);

        kiemTraTuChoiCapTokenSauThayDoi(() -> {
            khachHang.khoaTaiKhoan();
            return null;
        });

        assertEquals(TrangThaiTaiKhoan.TAM_KHOA, khachHang.getTrangThaiTaiKhoan());
        assertTrue(tokenService.xacThucToken(tokenCu).isEmpty());

        assertThrows(AuthenticationException.class,
                () -> authService.dangNhap(EMAIL, MAT_KHAU_CU));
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
    
    @Test
    @DisplayName("G03: Hai tài khoản cập nhật cùng email chỉ một thành công")
    void capNhatTrungEmailDongThoi() throws Exception {
        authService.dangKy("KH002", MAT_KHAU_CU, "Nguyen Van B",
                "b@example.com", "0987654321", null, null, null);

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch batDau = new CountDownLatch(1);
        try {
            Future<Boolean> luongA = executor.submit(() -> {
                choLatch(batDau);
                return thuCapNhatEmail(MA);
            });
            Future<Boolean> luongB = executor.submit(() -> {
                choLatch(batDau);
                return thuCapNhatEmail("KH002");
            });
            batDau.countDown();

            boolean a = luongA.get(10, TimeUnit.SECONDS);
            boolean b = luongB.get(10, TimeUnit.SECONDS);

            assertNotEquals(a, b, "Chỉ một tài khoản được cập nhật email thành công");
            assertEquals(1, repository.findAllBy(
                    nd -> "shared@example.com".equals(nd.getEmail())).size());

            NguoiDung khac = repository.findById(a ? "KH002" : MA).orElseThrow();
            assertEquals(a ? "b@example.com" : EMAIL, khac.getEmail());
            assertEquals(2, repository.findAll().size());
        } finally {
            batDau.countDown();
            executor.shutdownNow();
        }
    }
    
    @Test
    @DisplayName("G04: Đọc hồ sơ đồng thời với cập nhật không nhận dữ liệu trung gian")
    void docHoSoTrongLucCapNhat() throws Exception {
        CountDownLatch daDoiTen = new CountDownLatch(1);
        CountDownLatch choCapNhatTiep = new CountDownLatch(1);
        CountDownLatch daBatDauDoc = new CountDownLatch(1);

        KhachHang kh = new KhachHang("KH003", "hash-kiem-thu", TrangThaiTaiKhoan.HOAT_DONG,
                "Ten Cu", "old@example.com", "0911111111", null, null, null) {
            @Override
            public void setEmail(String email) {
                daDoiTen.countDown();
                choLatch(choCapNhatTiep);
                super.setEmail(email);
            }
        };
        repository.save(kh.getId(), kh);

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<AccountSnapshot> capNhat = executor.submit(() ->
                    authService.capNhatThongTinCaNhanSnapshot(kh.getId(), "Ten Moi",
                            "new@example.com", "0988888888", null, null, null));

            choLatch(daDoiTen);

            Future<AccountSnapshot> docHoSo = executor.submit(() -> {
                daBatDauDoc.countDown();
                return AccountSnapshot.from(kh);
            });

            choLatch(daBatDauDoc);
            assertThrows(TimeoutException.class, () -> docHoSo.get(200, TimeUnit.MILLISECONDS),
                    "Không được đọc snapshot khi hồ sơ đang cập nhật dở");

            choCapNhatTiep.countDown();

            AccountSnapshot ketQuaCapNhat = capNhat.get(10, TimeUnit.SECONDS);
            AccountSnapshot ketQuaDoc = docHoSo.get(10, TimeUnit.SECONDS);

            assertEquals(ketQuaCapNhat, ketQuaDoc);
            assertEquals("Ten Moi", ketQuaDoc.hoTen());
            assertEquals("new@example.com", ketQuaDoc.email());
            assertEquals("0988888888", ketQuaDoc.soDienThoai());
        } finally {
            choCapNhatTiep.countDown();
            executor.shutdownNow();
        }
    }
    
    @Test
    @DisplayName("G10: Thay đổi email trước khi cấp token làm kết quả xác thực cũ không còn phù hợp")
    void doiEmailDongThoiVoiDangNhap() throws Exception {
        String tokenCu = tokenService.taoToken(khachHang);

        kiemTraTuChoiCapTokenSauThayDoi(() ->
                authService.capNhatThongTinCaNhanSnapshot(MA, "Nguyen Van A",
                        "new-email@example.com", "0912345678", null, null, null));

        assertTrue(tokenService.xacThucToken(tokenCu).isPresent(),
                "Cập nhật hồ sơ không mặc định thu hồi phiên hiện tại");

        assertThrows(AuthenticationException.class,
                () -> authService.dangNhap(EMAIL, MAT_KHAU_CU));

        KetQuaXacThuc ketQuaMoi = authService.xacThucDangNhap("new-email@example.com", MAT_KHAU_CU);
        String tokenMoi = tokenService.taoTokenSauXacThuc(ketQuaMoi);
        assertTrue(tokenService.xacThucToken(tokenMoi).isPresent());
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

    private boolean thuCapNhatEmail(String maTaiKhoan) throws Exception {
        try {
            authService.capNhatThongTinCaNhanSnapshot(maTaiKhoan, "Khach hang test",
                    "shared@example.com", "0912345678", null, null, null);
            return true;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    private static void choLatch(CountDownLatch latch) {
        try {
            assertTrue(latch.await(10, TimeUnit.SECONDS), "Quá thời gian chờ đồng bộ kiểm thử");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        }
    }
    
    /**
     * Tạm dừng đăng nhập sau khi xác minh mật khẩu nhưng trước khi cấp token.
     */
    private void kiemTraTuChoiCapTokenSauThayDoi(Callable<?> thayDoi) throws Exception {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        CountDownLatch daXacThuc = new CountDownLatch(1);
        CountDownLatch choCapToken = new CountDownLatch(1);

        try {
            Future<String> ketQua = executor.submit(() -> {
                KetQuaXacThuc xacThuc = authService.xacThucDangNhap(EMAIL, MAT_KHAU_CU);
                daXacThuc.countDown();
                choLatch(choCapToken);
                return tokenService.taoTokenSauXacThuc(xacThuc);
            });

            choLatch(daXacThuc);
            thayDoi.call();
            choCapToken.countDown();

            ExecutionException loi = assertThrows(ExecutionException.class,
                    () -> ketQua.get(10, TimeUnit.SECONDS));
            assertInstanceOf(AuthenticationException.class, loi.getCause());
        } finally {
            choCapToken.countDown();
            executor.shutdownNow();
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