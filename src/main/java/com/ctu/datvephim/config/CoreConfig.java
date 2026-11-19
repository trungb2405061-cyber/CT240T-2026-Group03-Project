
package com.ctu.datvephim.config;

import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.repository.InMemoryRepository;
import com.ctu.datvephim.service.MovieService;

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
}
