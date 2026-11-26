package com.ctu.datvephim.testutil;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;

import com.ctu.datvephim.DatVePhimApplication;
import com.ctu.datvephim.model.NguoiDung;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.security.SessionTokenService;
import com.ctu.datvephim.service.AuthService;

/**
 * Chương trình khởi động Spring Boot phục vụ kiểm thử giao diện tài khoản.
 *
 * Chỉ nằm trong src/test/java.
 * Không sử dụng để phát hành sản phẩm.
 */
public class ManagerUiTestLauncher {

    public static void main(String[] args) {

        SpringApplication application =
                new SpringApplication(
                        DatVePhimApplication.class,
                        FixtureConfig.class
                );

        application.setAdditionalProfiles(
                "dev",
                "ui-test"
        );

        application.run(args);
    }

    /**
     * Cấu hình chỉ dành cho kiểm thử UI.
     */
    @TestConfiguration(proxyBeanMethods = false)
    @Profile("ui-test")
    public static class FixtureConfig {

        /**
         * Tạo tài khoản quản lý kiểm thử bằng AuthService thực tế.
         */
        @Bean
        public CommandLineRunner napQuanLyKiemThu(
                AuthService authService) {

            return args -> {

                String password = System.getenv(
                        "CT240_TEST_MANAGER_PASSWORD"
                );

                if (password == null
                        || password.isBlank()
                        || password.length() < 8) {

                    throw new IllegalStateException(
                            "Can cau hinh bien moi truong "
                            + "CT240_TEST_MANAGER_PASSWORD "
                            + "co it nhat 8 ky tu."
                    );
                }

                authService.taoQuanLy(
                        "QL-UI-TEST",
                        password,
                        "Quan ly kiem thu",
                        "manager.test@example.com",
                        "0912345678",
                        LocalDate.of(2000, 1, 1),
                        "Can Tho",
                        null
                );

                System.out.println(
                        "[UI TEST] Da tao tai khoan quan ly kiem thu."
                );
            };
        }

        /**
         * Cho phép kiểm thử token hết hạn mà không cần chờ đủ hai giờ.
         *
         * Chỉ sử dụng trong chương trình khởi động kiểm thử này.
         */
        @Bean
        @Primary
        public SessionTokenService uiTestTokenService(
                @Qualifier("nguoiDungRepository")
                IGenericRepository<NguoiDung, String>
                        nguoiDungRepository) {

            String seconds = System.getenv(
                    "CT240_TEST_TOKEN_SECONDS"
            );

            long ttl = 7200;

            if (seconds != null
                    && !seconds.isBlank()) {

                ttl = Long.parseLong(seconds);
            }

            return new SessionTokenService(
                    nguoiDungRepository,
                    Clock.systemUTC(),
                    Duration.ofSeconds(ttl)
            );
        }
    }
}
