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
            Phim phim3 = new Phim(
                    "P003",
                    "Dem Cuoi Cung",
                    LocalDate.of(2025, 3, 1),
                    110,
                    "Le Van C",
                    "Viet Nam",
                    "Mot vu an bi an can duoc giai ma.",
                    docAnhTuClasspath("static/images/movies/P001.jpg"),
                    List.of(new TheLoai("TL03", "Trinh tham", "Phim trinh tham")),
                    List.of("Dien vien E", "Dien vien F"),
                    true
            );

            Phim phim4 = new Phim(
                    "P004",
                    "Mua Thu Ha Noi",
                    LocalDate.of(2025, 4, 1),
                    98,
                    "Pham Thi D",
                    "Viet Nam",
                    "Cau chuyen tinh cam nhe nhang.",
                    docAnhTuClasspath("static/images/movies/P001.jpg"),
                    List.of(new TheLoai("TL04", "Tinh cam", "Phim tinh cam")),
                    List.of("Dien vien G", "Dien vien H"),
                    true
            );

            Phim phim5 = new Phim(
                    "P005",
                    "Phieu Luu Rung Xanh",
                    LocalDate.of(2025, 5, 1),
                    90,
                    "Hoang Van E",
                    "Viet Nam",
                    "Hoat hinh danh cho ca gia dinh.",
                    docAnhTuClasspath("static/images/movies/P001.jpg"),
                    List.of(new TheLoai("TL05", "Hoat hinh", "Phim hoat hinh")),
                    List.of("Dien vien I", "Dien vien K"),
                    true
            );

            // Phim ngung kinh doanh: dung de thu chuc nang "mo lai kinh doanh".
            // Khong tao suat chieu cho phim nay vi nghiep vu tu choi phim da ngung.
            Phim phim6 = new Phim(
                    "P006",
                    "Ban Nhac Cu",
                    LocalDate.of(2024, 6, 1),
                    100,
                    "Vo Thi F",
                    "Viet Nam",
                    "Phim da ngung chieu.",
                    docAnhTuClasspath("static/images/movies/P001.jpg"),
                    List.of(new TheLoai("TL06", "Chinh kich", "Phim chinh kich")),
                    List.of("Dien vien L", "Dien vien M"),
                    false
            );

            // Lưu qua MovieService hiện có.
            movieService.themPhim(phim1);
            movieService.themPhim(phim2);
            movieService.themPhim(phim3);
            movieService.themPhim(phim4);
            movieService.themPhim(phim5);
            movieService.themPhim(phim6);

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
            PhongChieu phong2 = new PhongChieu(
                    "PC002",
                    "Phong chieu so 2",
                    TrangThaiPhongChieu.HOAT_DONG
            );
            for (int i = 1; i <= 8; i++) {
                boolean laGheVip = (i >= 6);
                phong2.themGhe(new Ghe(
                        String.format("G2-%02d", i),
                        "B" + i,
                        laGheVip ? LoaiGhe.GHE_VIP : LoaiGhe.GHE_THUONG,
                        phong2,
                        laGheVip ? new BigDecimal("20000") : BigDecimal.ZERO));
            }
            phongRepository.save(phong2.getMaPhongChieu(), phong2);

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
            LocalDateTime batDau3 = batDau1.withHour(14);          // PC002, 14:00
            LocalDateTime batDau4 = batDau1;                       // PC002, 19:00
            LocalDateTime batDau5 = batDau2.plusDays(1).withHour(14); // PC001, 14:00

            suatChieuService.themSuatChieu(new SuatChieu("SC003", batDau3,
                    batDau3.plusMinutes(125), new BigDecimal("70000"),
                    phong2, TrangThaiSuatChieu.SAP_CHIEU, phim3));
            suatChieuService.themSuatChieu(new SuatChieu("SC004", batDau4,
                    batDau4.plusMinutes(113), new BigDecimal("110000"),
                    phong2, TrangThaiSuatChieu.SAP_CHIEU, phim4));
            suatChieuService.themSuatChieu(new SuatChieu("SC005", batDau5,
                    batDau5.plusMinutes(105), new BigDecimal("95000"),
                    phong, TrangThaiSuatChieu.SAP_CHIEU, phim5));

            System.out.println("[DEV] Da nap du lieu demo thanh cong: "
                    + "6 phim (1 phim ngung kinh doanh), 2 phong, 14 ghe, 5 suat chieu.");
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
