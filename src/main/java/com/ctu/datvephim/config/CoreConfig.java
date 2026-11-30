package com.ctu.datvephim.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.ctu.datvephim.concurrent.BookingOperationCoordinator;
import com.ctu.datvephim.model.DanhGiaPhim;
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.VeXemPhim;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.repository.InMemoryRepository;
import com.ctu.datvephim.service.DanhGiaService;
import com.ctu.datvephim.service.MovieService;
import com.ctu.datvephim.service.PhongChieuService;
import com.ctu.datvephim.service.SuatChieuService;

/**
 * Cấu hình Dependency Injection cho các Repository, Service Java Core
 * và thành phần điều phối xử lý đồng thời dùng chung trong toàn hệ thống.
 */
@Configuration
public class CoreConfig {

    /**
     * Bean điều phối khóa đọc/ghi dùng chung giữa quản lý, đặt vé và đánh giá phim.
     *
     * @return BookingOperationCoordinator dùng chung
     */
    @Bean
    public BookingOperationCoordinator bookingOperationCoordinator() {
        return new BookingOperationCoordinator();
    }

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

    // Bean Repository đánh giá phim (Bước V)
    @Bean
    public IGenericRepository<DanhGiaPhim, String> danhGiaRepository() {
        return new InMemoryRepository<>();
    }

    // Bean MovieService (dùng chung coordinator để bảo đảm nhất quán dữ liệu phim)
    @Bean
    public MovieService movieService(
            @Qualifier("phimRepository")
            IGenericRepository<Phim, String> phimRepository,
            @Qualifier("suatChieuRepository")
            IGenericRepository<SuatChieu, String> suatChieuRepository,
            BookingOperationCoordinator bookingOperationCoordinator) {
        return new MovieService(
                phimRepository,
                suatChieuRepository,
                bookingOperationCoordinator);
    }

    // Bean PhongChieuService (Bước V - dùng chung phongChieuRepository, suatChieuRepository, veRepository)
    @Bean
    public PhongChieuService phongChieuService(
            @Qualifier("phongChieuRepository")
            IGenericRepository<PhongChieu, String> phongChieuRepository,
            @Qualifier("suatChieuRepository")
            IGenericRepository<SuatChieu, String> suatChieuRepository,
            @Qualifier("veRepository")
            IGenericRepository<VeXemPhim, String> veRepository) {
        return new PhongChieuService(
                phongChieuRepository,
                suatChieuRepository,
                veRepository);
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
                phimRepository);
    }

    // Bean DanhGiaService (Bước V - dùng chung danhGiaRepository, phimRepository, veRepository)
    @Bean
    public DanhGiaService danhGiaService(
            @Qualifier("danhGiaRepository")
            IGenericRepository<DanhGiaPhim, String> danhGiaRepository,
            @Qualifier("phimRepository")
            IGenericRepository<Phim, String> phimRepository,
            @Qualifier("veRepository")
            IGenericRepository<VeXemPhim, String> veRepository) {
        return new DanhGiaService(
                danhGiaRepository,
                phimRepository,
                veRepository);
    }
}
