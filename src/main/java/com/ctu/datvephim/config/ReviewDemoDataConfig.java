package com.ctu.datvephim.config;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.logging.Logger;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;

import com.ctu.datvephim.model.*;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.service.AuthService;
import com.ctu.datvephim.service.MovieService;

/**
 * Dữ liệu lịch sử độc lập, chỉ dùng khi bật cả dev và review-demo.
 */
@Configuration
@Profile("dev & review-demo")
public class ReviewDemoDataConfig {

    private static final Logger LOGGER =
            Logger.getLogger(
                    ReviewDemoDataConfig.class.getName());

    public static final String DEMO_EMAIL =
            "review.demo@example.com";

    public static final String DEMO_MOVIE_ID =
            "P-REVIEW-DEMO";

    @Bean
    public CommandLineRunner napDuLieuDemoDanhGia(

            AuthService authService,
            MovieService movieService,
            Environment env,

            @Qualifier("phongChieuRepository")
            IGenericRepository<PhongChieu, String> phongRepo,

            @Qualifier("suatChieuRepository")
            IGenericRepository<SuatChieu, String> suatRepo,

            @Qualifier("veRepository")
            IGenericRepository<VeXemPhim, String> veRepo,

            @Qualifier("hoaDonRepository")
            IGenericRepository<HoaDon, String> hoaDonRepo) {

        return args -> {

            // 1. Đọc mật khẩu từ biến môi trường.

            String password = env.getProperty(
                    "CT240_DEMO_REVIEW_PASSWORD");

            if (password == null || password.isBlank()) {

                LOGGER.info(
                    "[REVIEW-DEMO] Chưa cấu hình "
                    + "CT240_DEMO_REVIEW_PASSWORD; "
                    + "bỏ qua nạp dữ liệu.");

                return;
            }

            if (password.length() < 8) {
                throw new IllegalStateException(
                    "CT240_DEMO_REVIEW_PASSWORD "
                    + "phải có ít nhất 8 ký tự.");
            }

            // 2. Tạo khách hàng demo.

            KhachHang khach = authService.dangKy(
                    "KH-REVIEW-DEMO",
                    password,
                    "Khách hàng đánh giá demo",
                    DEMO_EMAIL,
                    "0900000002",
                    LocalDate.of(2000, 1, 1),
                    "Cần Thơ",
                    null);

            // 3. Tạo phim phục vụ demo đánh giá.

            Phim phim = new Phim(
                    DEMO_MOVIE_ID,
                    "Nhà Gia Tiên",
                    LocalDate.of(2025, 2, 21),
                    117,
                    "Huỳnh Lập",
                    "Việt Nam",
                    "Mỹ Tiên, nhà sáng tạo nội dung trẻ trở về căn nhà cổ của gia tộc và bất ngờ gặp lại linh hồn anh trai Gia Minh, cùng nhau tháo gỡ bí mật và gìn giữ tình thân.",
                    DemoDataConfig.docAnhTuClasspath("static/images/movies/P-REVIEW-DEMO.jpg"),
                    List.of(
                            new TheLoai("TL10", "Gia đình", "Phim gia đình"),
                            new TheLoai("TL11", "Hài - Tâm linh", "Phim hài tâm linh")),
                    List.of("Huỳnh Lập", "Phương Mỹ Chi", "NSƯT Hạnh Thúy", "NSƯT Huỳnh Đông"),
                    true);

            movieService.themPhim(phim);

            // 4. Tạo phòng và ghế.

            PhongChieu phong = new PhongChieu(
                    "PC-REVIEW-DEMO",
                    "Phòng lịch sử demo",
                    TrangThaiPhongChieu.HOAT_DONG);

            Ghe ghe = new Ghe(
                    "G-REVIEW-01",
                    "A1",
                    LoaiGhe.GHE_THUONG,
                    phong,
                    BigDecimal.ZERO);

            phong.themGhe(ghe);

            phongRepo.save(
                    phong.getMaPhongChieu(),
                    phong);

            // 5. Tạo suất chiếu đã kết thúc.

            LocalDateTime batDau =
                    LocalDateTime.now()
                            .minusDays(2)
                            .withNano(0);

            LocalDateTime lucDat =
                    batDau.minusDays(1);

            BigDecimal gia =
                    BigDecimal.valueOf(80000);

            SuatChieu suat = new SuatChieu(
                    "SC-REVIEW-DEMO",
                    batDau,
                    batDau.plusMinutes(135),
                    gia,
                    phong,
                    TrangThaiSuatChieu.DA_KET_THUC,
                    phim);

            // Chỉ thực hiện lưu trực tiếp trong quá trình khởi tạo fixture lịch sử.

            suatRepo.save(
                    suat.getMaSuatChieu(),
                    suat);

            // 6. Tạo vé hợp lệ.

            VeXemPhim ve = new VeXemPhim(
                    "VE-REVIEW-DEMO",
                    suat,
                    ghe,
                    lucDat,
                    khach,
                    gia);

            // 7. Tạo hóa đơn lịch sử tương ứng.

            HoaDon don = new HoaDon(
                    "HD-REVIEW-DEMO",
                    lucDat,
                    khach,
                    TrangThaiHoaDon.DA_THANH_TOAN);

            don.themVe(ve);

            veRepo.save(
                    ve.getMaVe(),
                    ve);

            hoaDonRepo.save(
                    don.getMaHoaDon(),
                    don);

            // 8. Thông báo kết quả.
            // Không ghi mật khẩu ra Console.

            LOGGER.info(
                    "[REVIEW-DEMO] Đã nạp khách hàng "
                    + DEMO_EMAIL
                    + ", phim "
                    + DEMO_MOVIE_ID);
        };
    }
}