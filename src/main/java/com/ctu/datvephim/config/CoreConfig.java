package com.ctu.datvephim.config;

import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.VeXemPhim;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.repository.InMemoryRepository;
import com.ctu.datvephim.service.MovieService;
import com.ctu.datvephim.service.SuatChieuService;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CoreConfig {

    // Bean Repository phim
    @Bean
    public IGenericRepository<Phim, String> phimRepository() {
        return new InMemoryRepository<>();
    }

    // Bean Repository suất chiếu
    @Bean
    public IGenericRepository<SuatChieu, String> suatChieuRepository() {
        return new InMemoryRepository<>();
    }

    // Bean Repository phòng chiếu
    @Bean
    public IGenericRepository<PhongChieu, String> phongChieuRepository() {
        return new InMemoryRepository<>();
    }

    // Bean Repository vé xem phim
    @Bean
    public IGenericRepository<VeXemPhim, String> veRepository() {
        return new InMemoryRepository<>();
    }

    // Bean MovieService
    @Bean
    public MovieService movieService(
            @Qualifier("phimRepository")
            IGenericRepository<Phim, String> phimRepository,

            @Qualifier("suatChieuRepository")
            IGenericRepository<SuatChieu, String> suatChieuRepository) {

        return new MovieService(
            phimRepository,
            suatChieuRepository
        );
    }

    // Bean SuatChieuService (dùng chung phimRepository và suatChieuRepository với MovieService)
    @Bean
    public SuatChieuService suatChieuService(
            @Qualifier("suatChieuRepository")
            IGenericRepository<SuatChieu, String> suatChieuRepository,

            @Qualifier("veRepository")
            IGenericRepository<VeXemPhim, String> veRepository,

            @Qualifier("phongChieuRepository")
            IGenericRepository<PhongChieu, String> phongChieuRepository,

            @Qualifier("phimRepository")
            IGenericRepository<Phim, String> phimRepository) {

        return new SuatChieuService(
            suatChieuRepository,
            veRepository,
            phongChieuRepository,
            phimRepository
        );
    }
}
