package com.ctu.datvephim.config;

import java.time.LocalDate;
import java.util.logging.Logger;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;

import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.ValidationException;
import com.ctu.datvephim.service.AuthService;

/**
 * Nạp tài khoản quản lý mẫu phục vụ trình diễn hệ thống trong Spring Profile {@code dev}.
 *
 * Mật khẩu quản lý được đọc từ biến môi trường {@code CT240_DEMO_MANAGER_PASSWORD},
 * không lưu mật khẩu thuần trong mã nguồn và không ghi mật khẩu ra Console/Log.
 * Nếu biến môi trường chưa được cấu hình, ứng dụng dev vẫn khởi động bình thường
 * để sử dụng các chức năng khách hàng và ghi thông báo rõ ràng.
 */
@Configuration
@Profile("dev")
public class DemoManagerConfig {

    private static final Logger LOGGER = Logger.getLogger(DemoManagerConfig.class.getName());

    /** Tên biến môi trường thống nhất chứa mật khẩu tài khoản quản lý demo. */
    public static final String ENV_DEMO_MANAGER_PASSWORD = "CT240_DEMO_MANAGER_PASSWORD";

    /** Mã tài khoản quản lý demo mặc định. */
    public static final String DEMO_MANAGER_ID = "QL-DEMO-01";

    /** Email đăng nhập của tài khoản quản lý demo mặc định. */
    public static final String DEMO_MANAGER_EMAIL = "manager.demo@example.com";

    /**
     * Khởi tạo tài khoản quản lý demo thông qua {@link AuthService#taoQuanLy} khi kích hoạt profile {@code dev}.
     *
     * @param authService dịch vụ xác thực Java Core dùng chung
     * @param environment môi trường Spring để đọc biến môi trường {@code CT240_DEMO_MANAGER_PASSWORD}
     * @return CommandLineRunner thực hiện nạp tài khoản quản lý demo
     */
    @Bean
    public CommandLineRunner napTaiKhoanQuanLyDemo(AuthService authService, Environment environment) {
        return args -> {
            String matKhau = environment.getProperty(ENV_DEMO_MANAGER_PASSWORD);
            if (matKhau == null || matKhau.isBlank()) {
                LOGGER.info("[DEV] Chưa cấu hình biến môi trường " + ENV_DEMO_MANAGER_PASSWORD
                        + "; bỏ qua nạp tài khoản quản lý demo.");
                return;
            }

            try {
                if (authService.emailDaTonTai(DEMO_MANAGER_EMAIL)) {
                    LOGGER.info("[DEV] Tài khoản quản lý demo đã tồn tại, bỏ qua bước tạo lặp.");
                    return;
                }

                authService.taoQuanLy(
                        DEMO_MANAGER_ID,
                        matKhau,
                        "Quản lý rạp phim",
                        DEMO_MANAGER_EMAIL,
                        "0900000001",
                        LocalDate.of(1995, 1, 1),
                        "Cần Thơ",
                        "Nam");

                LOGGER.info("[DEV] Đã nạp tài khoản quản lý demo: "
                        + DEMO_MANAGER_EMAIL + " (" + DEMO_MANAGER_ID + ").");
            } catch (DuplicateKeyException ex) {
                LOGGER.info("[DEV] Tài khoản quản lý demo đã tồn tại (" + DEMO_MANAGER_ID + "), bỏ qua.");
            } catch (ValidationException ex) {
                throw new IllegalStateException(
                        "Giá trị cấu hình " + ENV_DEMO_MANAGER_PASSWORD
                                + " không hợp lệ: " + ex.getMessage(),
                        ex);
            }
        };
    }
}
