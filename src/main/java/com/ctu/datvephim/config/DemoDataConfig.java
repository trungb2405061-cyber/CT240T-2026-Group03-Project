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
                    "Mưa Đỏ",
                    LocalDate.of(2025, 8, 22),
                    124,
                    "Đặng Thái Huyền",
                    "Việt Nam",
                    "Tác phẩm điện ảnh chiến tranh - lịch sử tái hiện 81 ngày đêm bảo vệ Thành cổ Quảng Trị đầy bi tráng của những người lính trẻ năm 1972.",
                    docAnhTuClasspath("static/images/movies/P001.jpg"),
                    List.of(
                            new TheLoai("TL01", "Hành động", "Phim hành động"),
                            new TheLoai("TL07", "Chiến tranh - Lịch sử", "Phim chiến tranh lịch sử")),
                    List.of("Đỗ Nhật Hoàng", "Lê Hạ Anh", "Steven Nguyễn", "Hứa Vĩ Văn"),
                    true
            );

            Phim phim2 = new Phim(
                    "P002",
                    "Tử Chiến Trên Không",
                    LocalDate.of(2025, 9, 19),
                    118,
                    "Hàm Trần",
                    "Việt Nam",
                    "Cuộc đối đầu nghẹt thở trên không trung khi một chuyến bay bị nhóm không tặc có tổ chức khống chế, buộc phi hành đoàn và cảnh vệ phải mưu trí bảo vệ hành khách.",
                    docAnhTuClasspath("static/images/movies/P002.jpg"),
                    List.of(
                            new TheLoai("TL01", "Hành động", "Phim hành động"),
                            new TheLoai("TL08", "Giật gân", "Phim tâm lý giật gân")),
                    List.of("Thái Hòa", "Kaity Nguyễn", "Thanh Sơn", "Lợi Trần"),
                    true
            );
            Phim phim3 = new Phim(
                    "P003",
                    "Thám Tử Kiên: Kỳ Án Không Đầu",
                    LocalDate.of(2025, 4, 30),
                    131,
                    "Victor Vũ",
                    "Việt Nam",
                    "Lấy bối cảnh thời nhà Nguyễn, Thám tử Kiên lần theo hàng loạt vụ án bí ẩn liên quan đến lời đồn ma da để vén màn bí mật rúng động tại một ngôi làng hẻo lánh.",
                    docAnhTuClasspath("static/images/movies/P003.jpg"),
                    List.of(
                            new TheLoai("TL03", "Trinh thám", "Phim trinh thám phá án"),
                            new TheLoai("TL09", "Cổ trang", "Phim cổ trang kỳ bí")),
                    List.of("Quốc Huy", "Đinh Ngọc Diệp", "Quốc Anh", "Anh Phạm"),
                    true
            );

            Phim phim4 = new Phim(
                    "P004",
                    "Mai",
                    LocalDate.of(2024, 2, 10),
                    131,
                    "Trấn Thành",
                    "Việt Nam",
                    "Câu chuyện tình cảm - tâm lý sâu sắc xoay quanh Mai, người phụ nữ từng trải khao khát hạnh phúc giữa những định kiến gia đình và biến cố quá khứ.",
                    docAnhTuClasspath("static/images/movies/P004.jpg"),
                    List.of(
                            new TheLoai("TL04", "Tình cảm", "Phim tình cảm lãng mạn"),
                            new TheLoai("TL06", "Chính kịch", "Phim tâm lý chính kịch")),
                    List.of("Phương Anh Đào", "Tuấn Trần", "Trấn Thành", "Hồng Đào"),
                    true
            );

            Phim phim5 = new Phim(
                    "P005",
                    "Dế Mèn: Cuộc Phiêu Lưu Tới Xóm Lầy Lội",
                    LocalDate.of(2025, 5, 30),
                    84,
                    "Mai Phương",
                    "Việt Nam",
                    "Phim hoạt hình 3D lấy cảm hứng từ Dế Mèn phiêu lưu ký, theo chân Dế Mèn và Dế Trũi khám phá Xóm Lầy Lội và vượt qua âm mưu của Đại vương Ếch Cốm.",
                    docAnhTuClasspath("static/images/movies/P005.jpg"),
                    List.of(
                            new TheLoai("TL05", "Hoạt hình", "Phim hoạt hình"),
                            new TheLoai("TL02", "Phiêu lưu", "Phim phiêu lưu gia đình")),
                    List.of("Trần Hoàng Sơn", "Thái Văn Minh Vũ", "Nguyễn Anh Tuấn", "Hồ Tiến Đạt"),
                    true
            );

            // Phim ngung kinh doanh: dung de thu chuc nang "mo lai kinh doanh".
            // Khong tao suat chieu cho phim nay vi nghiep vu tu choi phim da ngung.
            Phim phim6 = new Phim(
                    "P006",
                    "Lật Mặt 7: Một Điều Ước",
                    LocalDate.of(2024, 4, 26),
                    138,
                    "Lý Hải",
                    "Việt Nam",
                    "Câu chuyện gia đình xúc động về người mẹ già 73 tuổi và năm người con trưởng thành cùng những lựa chọn đầy trăn trở trong cuộc sống mưu sinh.",
                    docAnhTuClasspath("static/images/movies/P006.jpg"),
                    List.of(
                            new TheLoai("TL10", "Gia đình", "Phim gia đình"),
                            new TheLoai("TL06", "Chính kịch", "Phim tâm lý chính kịch")),
                    List.of("Thanh Hiền", "Trương Minh Cường", "Đinh Y Nhung", "Quách Ngọc Tuyên"),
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
                    batDau1.plusMinutes(140),
                    new BigDecimal("85000"),
                    phong,
                    TrangThaiSuatChieu.SAP_CHIEU,
                    phim1
            );

            SuatChieu suat2 = new SuatChieu(
                    "SC002",
                    batDau2,
                    batDau2.plusMinutes(135),
                    new BigDecimal("90000"),
                    phong,
                    TrangThaiSuatChieu.SAP_CHIEU,
                    phim2
            );

            // Lưu qua SuatChieuService để áp dụng
            // các quy tắc nghiệp vụ đã có.
            suatChieuService.themSuatChieu(suat1);
            suatChieuService.themSuatChieu(suat2);
            LocalDateTime batDau3 = batDau1.withHour(14);             // PC002, 14:00 - 16:30
            LocalDateTime batDau4 = batDau1;                          // PC002, 19:00 - 21:30
            LocalDateTime batDau5 = batDau2.plusDays(1).withHour(14); // PC001, 14:00 - 15:40

            suatChieuService.themSuatChieu(new SuatChieu("SC003", batDau3,
                    batDau3.plusMinutes(150), new BigDecimal("80000"),
                    phong2, TrangThaiSuatChieu.SAP_CHIEU, phim3));
            suatChieuService.themSuatChieu(new SuatChieu("SC004", batDau4,
                    batDau4.plusMinutes(150), new BigDecimal("100000"),
                    phong2, TrangThaiSuatChieu.SAP_CHIEU, phim4));
            suatChieuService.themSuatChieu(new SuatChieu("SC005", batDau5,
                    batDau5.plusMinutes(100), new BigDecimal("75000"),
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
