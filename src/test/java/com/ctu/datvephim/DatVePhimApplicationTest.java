package com.ctu.datvephim;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import com.ctu.datvephim.controller.MovieController;
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.service.MovieService;

@SpringBootTest
class DatVePhimApplicationTest {

    @Autowired private ApplicationContext applicationContext;
    @Autowired private MovieController movieController;
    @Autowired private MovieService movieService;

    @Autowired @Qualifier("phimRepository")
    private IGenericRepository<Phim, String> phimRepository;

    @Autowired @Qualifier("suatChieuRepository")
    private IGenericRepository<SuatChieu, String> suatChieuRepository;

    @Test
    @DisplayName("contextLoads: Spring tạo được ApplicationContext")
    void contextLoads() {
        assertNotNull(applicationContext);
    }

    @Test
    @DisplayName("Các Bean cần cho API danh sách phim đã được đăng ký")
    void cacBeanCanThietTonTai() {
        assertNotNull(movieController);
        assertNotNull(movieService);
        assertTrue(applicationContext.containsBean("movieService"), "Thiếu Bean movieService");
    }

    @Test
    @DisplayName("Hai Repository là hai kho riêng, MovieService là singleton")
    void repositoryRiengBietVaServiceLaSingleton() {
        assertNotSame(phimRepository, suatChieuRepository);
        assertSame(applicationContext.getBean(MovieService.class), movieService);
    }

    @Test
    @DisplayName("MovieService do Spring cung cấp gọi được nghiệp vụ lấy phim")
    void movieServiceHoatDong() {
        assertNotNull(movieService.layPhimDangKinhDoanh());
    }
}