package com.ctu.datvephim.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import com.ctu.datvephim.service.AuthService;
import com.ctu.datvephim.service.MovieService;
import com.ctu.datvephim.service.PhongChieuService;
import com.ctu.datvephim.service.SuatChieuService;

@DisplayName("Kiem thu che do khoi chay va du lieu demo (R03, R04, R06)")
class DemoProfileTest {

    private ApplicationContextRunner runner(String... props) {
        return new ApplicationContextRunner()
                .withUserConfiguration(CoreConfig.class, AuthConfig.class, BookingConfig.class,
                        DemoDataConfig.class, DemoManagerConfig.class, ReviewDemoDataConfig.class)
                .withPropertyValues(props);
    }

    @Test
    @DisplayName("R03: Khong kich hoat profile demo thi khong nap du lieu mau")
    void r03_cheDoMacDinhKhongCoDuLieu() {
        runner().run(context -> {
            assertEquals(null, context.getStartupFailure());
            assertTrue(context.getBeansOfType(CommandLineRunner.class).isEmpty());
            assertTrue(context.getBean(MovieService.class).layTatCaPhim().isEmpty());
        });
    }

    @Test
    @DisplayName("R04: Profile dev nap du phim, phong, ghe thuong/VIP va suat chieu tuong lai")
    void r04_profileDevNapDuLieu() {
        runner("spring.profiles.active=dev", "CT240_DEMO_MANAGER_PASSWORD=").run(context -> {
            assertEquals(null, context.getStartupFailure());
            Map<String, CommandLineRunner> runners = context.getBeansOfType(CommandLineRunner.class);
            for (CommandLineRunner r : runners.values()) {
                r.run();
            }
            MovieService movies = context.getBean(MovieService.class);
            assertEquals(5, movies.layPhimDangKinhDoanh().size());
            assertFalse(movies.timPhimTheoMa("P006").isDangKinhDoanh());
            assertEquals(5, context.getBean(SuatChieuService.class).laySuatChieuCoTheDatVe().size());
            assertEquals(8, context.getBean(PhongChieuService.class).layDanhSachGhe("PC002").size());
        });
    }

    @Test
    @DisplayName("R06: Profile dev khong co mat khau demo van khoi dong, khong tao tai khoan quan ly")
    void r06_khongCoMatKhauDemo() {
        runner("spring.profiles.active=dev", "CT240_DEMO_MANAGER_PASSWORD=").run(context -> {
            assertEquals(null, context.getStartupFailure());
            for (CommandLineRunner r : context.getBeansOfType(CommandLineRunner.class).values()) {
                r.run();
            }
            assertFalse(context.getBean(AuthService.class)
                    .emailDaTonTai(DemoManagerConfig.DEMO_MANAGER_EMAIL));
        });
    }
}