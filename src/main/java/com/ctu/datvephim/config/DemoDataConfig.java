package com.ctu.datvephim.config;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;

import com.ctu.datvephim.model.Ghe;
import com.ctu.datvephim.model.LoaiGhe;
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TheLoai;
import com.ctu.datvephim.model.TrangThaiPhongChieu;
import com.ctu.datvephim.model.TrangThaiSuatChieu;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.service.MovieService;
import com.ctu.datvephim.service.SuatChieuService;

/**
 * Nạp dữ liệu mẫu để phát triển và demo REST API.
 *
 * Chỉ hoạt động khi kích hoạt Spring Profile "dev".
 * Không tác động đến các Repository của môi trường test mặc định.
 */
@Configuration
@Profile("dev")
public class DemoDataConfig {

    @Bean
    public CommandLineRunner napDuLieuDemo(
            MovieService movieService,
            SuatChieuService suatChieuService,
            @Qualifier("phongChieuRepository")
            IGenericRepository<PhongChieu, String> phongRepository) {

        return args -> {

            // ========================================
            // 1. TẠO PHIM MẪU
            // ========================================

            Phim phim1 = new Phim(
                    "P001",
                    "Chuyen Tau Bi An",
                    LocalDate.of(2025, 1, 1),
                    120,
                    "Nguyen Van A",
                    "Viet Nam",
                    "Mot hanh trinh day bi an va thu thach.",
                    docAnhTuClasspath("static/images/movies/P001.jpg"),
                    List.of(new TheLoai(
                            "TL01", "Hanh dong", "Phim hanh dong")),
                    List.of("Dien vien A", "Dien vien B"),
                    true
            );

            Phim phim2 = new Phim(
                    "P002",
                    "Hanh Trinh Tuong Lai",
                    LocalDate.of(2025, 2, 1),
                    105,
                    "Tran Van B",
                    "Viet Nam",
                    "Cau chuyen phieu luu trong tuong lai.",
                    docAnhTuClasspath("static/images/movies/P002.jpg"),
                    List.of(new TheLoai(
                            "TL02", "Vien tuong", "Phim vien tuong")),
                    List.of("Dien vien C", "Dien vien D"),
                    true
            );

            // Lưu qua MovieService hiện có.
            movieService.themPhim(phim1);
            movieService.themPhim(phim2);

            // ========================================
            // 2. TẠO PHÒNG CHIẾU VÀ DANH SÁCH GHẾ
            // ========================================

            PhongChieu phong = new PhongChieu(
                    "PC001",
                    "Phong chieu so 1",
                    TrangThaiPhongChieu.HOAT_DONG
            );

            // Tạo 6 ghế: 4 ghế thường và 2 ghế VIP.
            for (int i = 1; i <= 6; i++) {

                boolean laGheVip = (i >= 5);

                LoaiGhe loaiGhe = laGheVip
                        ? LoaiGhe.GHE_VIP
                        : LoaiGhe.GHE_THUONG;

                BigDecimal phuPhi = laGheVip
                        ? new BigDecimal("20000")
                        : BigDecimal.ZERO;

                Ghe ghe = new Ghe(
                        String.format("G%02d", i),
                        "A" + i,
                        loaiGhe,
                        phong,
                        phuPhi
                );

                phong.themGhe(ghe);
            }

            // Lưu vào Repository dùng chung của CoreConfig.
            phongRepository.save(
                    phong.getMaPhongChieu(),
                    phong
            );

            // ========================================
            // 3. TẠO SUẤT CHIẾU TRONG TƯƠNG LAI
            // ========================================

            LocalDateTime batDau1 = LocalDateTime.now()
                    .plusDays(2)
                    .withHour(19)
                    .withMinute(0)
                    .withSecond(0)
                    .withNano(0);

            LocalDateTime batDau2 = batDau1.plusDays(1);

            SuatChieu suat1 = new SuatChieu(
                    "SC001",
                    batDau1,
                    batDau1.plusMinutes(135),
                    new BigDecimal("80000"),
                    phong,
                    TrangThaiSuatChieu.SAP_CHIEU,
                    phim1
            );

            SuatChieu suat2 = new SuatChieu(
                    "SC002",
                    batDau2,
                    batDau2.plusMinutes(120),
                    new BigDecimal("90000"),
                    phong,
                    TrangThaiSuatChieu.SAP_CHIEU,
                    phim2
            );

            // Lưu qua SuatChieuService để áp dụng
            // các quy tắc nghiệp vụ đã có.
            suatChieuService.themSuatChieu(suat1);
            suatChieuService.themSuatChieu(suat2);

            System.out.println(
                    "[DEV] Da nap du lieu demo thanh cong: "
                    + "2 phim, 1 phong, 6 ghe, 2 suat chieu.");
        };
    }

    /**
     * Đọc dữ liệu ảnh bìa mẫu từ classpath (hoạt động ổn định cả khi chạy từ source lẫn Executable JAR).
     */
    static byte[] docAnhTuClasspath(String classpathLocation) {
        ClassPathResource resource = new ClassPathResource(classpathLocation);
        try (InputStream inputStream = resource.getInputStream()) {
            return inputStream.readAllBytes();
        } catch (IOException ex) {
            throw new IllegalStateException("Không thể nạp ảnh bìa demo từ classpath: " + classpathLocation, ex);
        }
    }
}
