package com.ctu.datvephim.testutil;

import java.time.Instant;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import com.ctu.datvephim.model.NguoiDung;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.security.SessionTokenService;

/**
 * Cấu hình kiểm thử thay {@link SessionTokenService} bằng phiên bản dùng {@link MutableClock}
 * để kiểm chứng hết hạn Bearer Token trực tiếp qua HTTP (A11) mà không cần {@code Thread.sleep()}.
 */
@TestConfiguration
public class TokenClockTestConfig {

    @Bean
    public MutableClock mutableClock() {
        return new MutableClock(Instant.now());
    }

    @Bean
    @Primary
    public SessionTokenService testSessionTokenService(
            @Qualifier("nguoiDungRepository") IGenericRepository<NguoiDung, String> nguoiDungRepository,
            MutableClock mutableClock) {
        return new SessionTokenService(nguoiDungRepository, mutableClock, SessionTokenService.THOI_HAN_MAC_DINH);
    }
}
