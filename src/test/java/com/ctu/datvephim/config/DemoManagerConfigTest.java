package com.ctu.datvephim.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.CommandLineRunner;
import org.springframework.mock.env.MockEnvironment;

import com.ctu.datvephim.model.NguoiDung;
import com.ctu.datvephim.repository.InMemoryRepository;
import com.ctu.datvephim.service.AuthService;

/**
 * Kiểm thử cấu hình nạp tài khoản quản lý demo {@link DemoManagerConfig} (D01).
 */
@DisplayName("DemoManagerConfig Unit Test (D01)")
class DemoManagerConfigTest {

    @Test
    @DisplayName("D01: Khi có biến môi trường hợp lệ, tạo tài khoản QUAN_LY qua AuthService và đăng nhập được")
    void d01_taoQuanLyDemoKhiCoMatKhauHopLe() throws Exception {
        InMemoryRepository<NguoiDung, String> repo = new InMemoryRepository<>();
        AuthService authService = new AuthService(repo);
        MockEnvironment env = new MockEnvironment()
                .withProperty(DemoManagerConfig.ENV_DEMO_MANAGER_PASSWORD, "QuanLyDemo123!");

        DemoManagerConfig config = new DemoManagerConfig();
        CommandLineRunner runner = config.napTaiKhoanQuanLyDemo(authService, env);
        runner.run();

        assertTrue(authService.emailDaTonTai(DemoManagerConfig.DEMO_MANAGER_EMAIL));
        NguoiDung daDangNhap = authService.dangNhap(
                DemoManagerConfig.DEMO_MANAGER_EMAIL, "QuanLyDemo123!");
        assertEquals(DemoManagerConfig.DEMO_MANAGER_ID, daDangNhap.getId());
        assertEquals("QUAN_LY", daDangNhap.getVaiTro());

        // Chạy lại lần 2 không gây lỗi trùng tài khoản
        runner.run();
        assertEquals(1L, repo.count());
    }

    @Test
    @DisplayName("Khi chưa cấu hình biến môi trường, ứng dụng vẫn khởi động an toàn và không tạo quản lý")
    void boQuaAnToanKhiChuaCauHinhMatKhau() throws Exception {
        InMemoryRepository<NguoiDung, String> repo = new InMemoryRepository<>();
        AuthService authService = new AuthService(repo);
        MockEnvironment env = new MockEnvironment();

        CommandLineRunner runner = new DemoManagerConfig().napTaiKhoanQuanLyDemo(authService, env);
        runner.run();

        assertFalse(authService.emailDaTonTai(DemoManagerConfig.DEMO_MANAGER_EMAIL));
        assertEquals(0L, repo.count());
    }

    @Test
    @DisplayName("Khi mật khẩu cấu hình không hợp lệ (< 8 ký tự), báo lỗi rõ ràng và không lộ mật khẩu")
    void baoLoiKhiMatKhauCauHinhKhongHopLe() {
        InMemoryRepository<NguoiDung, String> repo = new InMemoryRepository<>();
        AuthService authService = new AuthService(repo);
        MockEnvironment env = new MockEnvironment()
                .withProperty(DemoManagerConfig.ENV_DEMO_MANAGER_PASSWORD, "12345");

        CommandLineRunner runner = new DemoManagerConfig().napTaiKhoanQuanLyDemo(authService, env);
        IllegalStateException ex = assertThrows(IllegalStateException.class, runner::run);

        assertTrue(ex.getMessage().contains(DemoManagerConfig.ENV_DEMO_MANAGER_PASSWORD));
        assertFalse(ex.getMessage().contains("12345"));
    }
}
