package com.ctu.datvephim.integration;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MvcResult;

import com.ctu.datvephim.model.Ghe;
import com.ctu.datvephim.model.KhachHang;
import com.ctu.datvephim.model.LoaiGhe;
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TheLoai;
import com.ctu.datvephim.model.TrangThaiPhongChieu;
import com.ctu.datvephim.model.TrangThaiSuatChieu;
import com.ctu.datvephim.model.VeXemPhim;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.security.SessionTokenService;
import com.ctu.datvephim.service.MovieService;
import com.ctu.datvephim.testutil.AdminApiTestBase;

import tools.jackson.databind.JsonNode;

/**
 * Kiểm thử tích hợp và xử lý đồng thời nghiệp vụ quản lý phim (Bước V – Đợt 2: D05..D15, D24..D27).
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@DisplayName("Admin Movie Integration & Concurrency Tests (D05..D15, D24..D27)")
class AdminMovieIntegrationTest extends AdminApiTestBase {

    @Autowired
    private MovieService movieService;

    @Autowired
    private SessionTokenService sessionTokenService;

    @Autowired
    @Qualifier("phongChieuRepository")
    private IGenericRepository<PhongChieu, String> phongRepo;

    @Autowired
    @Qualifier("suatChieuRepository")
    private IGenericRepository<SuatChieu, String> suatRepo;

    @Autowired
    @Qualifier("veRepository")
    private IGenericRepository<VeXemPhim, String> veRepo;

    private static Map<String, Object> taoCreateBody(String maPhim, String tenPhim, int thoiLuong) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("maPhim", maPhim);
        body.put("tenPhim", tenPhim);
        body.put("ngayPhatHanh", "2026-01-15");
        body.put("thoiLuong", thoiLuong);
        body.put("tenDaoDien", "Nguyen Van A");
        body.put("quocGia", "Viet Nam");
        body.put("moTa", "Mo ta phim " + maPhim);
        body.put("theLoai", List.of(Map.of("maTheLoai", "TL01", "tenTheLoai", "Phieu luu", "moTa", "")));
        body.put("dienVien", List.of("Dien vien A", "Dien vien B"));
        return body;
    }

    private static Map<String, Object> taoUpdateBody(
            String tenPhim,
            int thoiLuong,
            String tenDaoDien,
            String quocGia,
            String moTa) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("tenPhim", tenPhim);
        body.put("ngayPhatHanh", "2026-02-20");
        body.put("thoiLuong", thoiLuong);
        body.put("tenDaoDien", tenDaoDien);
        body.put("quocGia", quocGia);
        body.put("moTa", moTa);
        body.put("theLoai", List.of(Map.of("maTheLoai", "TL02", "tenTheLoai", "Hanh dong", "moTa", "Kich tinh")));
        body.put("dienVien", List.of("Dien vien Cap Nhat"));
        return body;
    }

    private String taoKhachHangCoVeDaXem(Phim phim, String suffix) throws Exception {
        KhachHang kh = authService.dangKy(
                "KH-" + suffix,
                "MatKhau123!",
                "Khach " + suffix,
                "kh.rv." + suffix + "@example.com",
                soDienThoai(),
                LocalDate.of(2002, 4, 10),
                "Can Tho",
                "Nam");

        PhongChieu phong = new PhongChieu("PC-" + suffix, "Phong " + suffix, TrangThaiPhongChieu.HOAT_DONG);
        Ghe ghe = new Ghe("G1-" + suffix, "A1", LoaiGhe.GHE_THUONG, phong, BigDecimal.ZERO);
        phong.themGhe(ghe);
        phongRepo.save(phong.getMaPhongChieu(), phong);

        LocalDateTime batDau = LocalDateTime.now().minusDays(2).withSecond(0).withNano(0);
        SuatChieu sc = new SuatChieu(
                "SC-END-" + suffix,
                batDau,
                batDau.plusMinutes(phim.getThoiLuong()),
                BigDecimal.valueOf(80000),
                phong,
                TrangThaiSuatChieu.DA_KET_THUC,
                phim);
        suatRepo.save(sc.getMaSuatChieu(), sc);

        VeXemPhim ve = new VeXemPhim(
                "VE-" + suffix,
                sc,
                ghe,
                batDau.minusDays(1),
                kh,
                BigDecimal.valueOf(80000));
        veRepo.save(ve.getMaVe(), ve);

        return sessionTokenService.taoToken(kh);
    }

    @Test
    @DisplayName("Phục vụ tài nguyên tĩnh trang quản lý phim và phân quyền 401/403 toàn bộ endpoint /api/admin/movies")
    void phanQuyenVaTaiNguyenTinhQuanLyPhim() throws Exception {
        mockMvc.perform(get("/pages/admin/movies.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-auth-required")))
                .andExpect(content().string(containsString("data-private")))
                .andExpect(content().string(containsString("/js/pages/admin/movies.js")));

        for (String asset : List.of(
                "/css/admin-movies.css",
                "/js/api/adminMovieApi.js",
                "/js/pages/admin/movies.js")) {
            mockMvc.perform(get(asset)).andExpect(status().isOk());
        }

        // Chưa đăng nhập -> 401
        mockMvc.perform(post("/api/admin/movies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(taoCreateBody(ma("P"), "Phim", 100))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));

        // Khách hàng -> 403 trên tất cả 6 endpoint
        String tokenKh = tokenKhachHang();
        String maPhim = ma("P");
        guiGet("/api/admin/movies", tokenKh).andExpect(status().isForbidden());
        guiGet("/api/admin/movies/" + maPhim, tokenKh).andExpect(status().isForbidden());
        guiPost("/api/admin/movies", tokenKh, taoCreateBody(maPhim, "Phim", 100)).andExpect(status().isForbidden());
        guiPut("/api/admin/movies/" + maPhim, tokenKh, taoUpdateBody("Phim", 100, "D", "VN", ""))
                .andExpect(status().isForbidden());
        guiPost("/api/admin/movies/" + maPhim + "/deactivate", tokenKh, null).andExpect(status().isForbidden());
        guiPost("/api/admin/movies/" + maPhim + "/activate", tokenKh, null).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("D05, D06, D07, D08: Xem toàn bộ phim, thêm mới (201 + xuất hiện công khai), trùng mã (409), sai dữ liệu (400)")
    void d05DenD08_danhSachVaThemPhim() throws Exception {
        String tokenQl = tokenQuanLy();
        String maPhimActive = ma("PA");
        String maPhimInactive = ma("PI");

        // D06: Thêm phim hợp lệ -> 201 và xuất hiện ở API công khai
        guiPost("/api/admin/movies", tokenQl, taoCreateBody(maPhimActive, "Hanh Trinh " + maPhimActive, 120))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.maPhim").value(maPhimActive))
                .andExpect(jsonPath("$.dangKinhDoanh").value(true));

        mockMvc.perform(get("/api/movies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].maPhim", hasItem(maPhimActive)));

        // D07: Thêm trùng mã -> 409 DUPLICATE_RESOURCE
        guiPost("/api/admin/movies", tokenQl, taoCreateBody(maPhimActive, "Trung Ma", 110))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("DUPLICATE_RESOURCE"));

        // D08: Sai dữ liệu -> 400 INVALID_PARAMETER
        guiPost("/api/admin/movies", tokenQl, taoCreateBody(ma("PB"), " ", 100))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));

        guiPost("/api/admin/movies", tokenQl, taoCreateBody(ma("PC"), "Thoi luong am", -10))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));

        // D05: Tạo thêm phim ngừng kinh doanh -> quản lý thấy cả 2, khách hàng không thấy phim ngừng
        taoPhim(maPhimInactive, false);
        guiGet("/api/admin/movies", tokenQl)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].maPhim", hasItem(maPhimActive)))
                .andExpect(jsonPath("$[*].maPhim", hasItem(maPhimInactive)));

        mockMvc.perform(get("/api/movies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].maPhim", not(hasItem(maPhimInactive))));
    }

    @Test
    @DisplayName("D09, D10, D11: Cập nhật giữ hình ảnh & tham chiếu, chặn đổi thời lượng và chặn ngừng kinh doanh khi còn lịch chiếu")
    void d09DenD11_capNhatVaRangBuocSuatChieu() throws Exception {
        String tokenQl = tokenQuanLy();
        String maPhim = ma("P");
        String maPhong = ma("PC");
        byte[] hinhAnhGoc = new org.springframework.core.io.ClassPathResource("static/images/movies/P001.jpg")
                .getInputStream().readAllBytes();

        Phim phimGoc = new Phim(
                maPhim,
                "Phim Goc " + maPhim,
                LocalDate.of(2026, 1, 10),
                120,
                "Dao Dien Goc",
                "Viet Nam",
                "Mo ta goc",
                hinhAnhGoc,
                List.of(new TheLoai("TL01", "Tam ly", "")),
                List.of("Dien vien Goc"),
                true);
        phimRepo.save(maPhim, phimGoc);

        taoPhongCoGhe(tokenQl, maPhong, 2);
        String maSuat = ma("SC");
        taoSuat(tokenQl, maSuat, maPhim, maPhong, gioChieu(4), 90000)
                .andExpect(status().isCreated());

        // D09: Cập nhật thông tin KHÔNG đổi thời lượng -> 200, giữ nguyên hinhAnh & cùng instance trong SuatChieu
        guiPut("/api/admin/movies/" + maPhim, tokenQl,
                taoUpdateBody("Phim Da Cap Nhat " + maPhim, 120, "Dao Dien Moi", "Han Quoc", "Mo ta moi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tenPhim").value("Phim Da Cap Nhat " + maPhim))
                .andExpect(jsonPath("$.tenDaoDien").value("Dao Dien Moi"))
                .andExpect(jsonPath("$.thoiLuong").value(120));

        Phim phimSauCapNhat = movieService.timPhimTheoMa(maPhim);
        SuatChieu suatTrongRepo = suatRepo.findById(maSuat).orElseThrow();
        assertSame(phimGoc, phimSauCapNhat);
        assertSame(phimSauCapNhat, suatTrongRepo.getPhim());
        assertArrayEquals(hinhAnhGoc, phimSauCapNhat.getHinhAnh());

        // D10: Thay đổi thời lượng khi còn suất chiếu SAP_CHIEU trong tương lai -> 409 ADMIN_OPERATION_NOT_ALLOWED
        guiPut("/api/admin/movies/" + maPhim, tokenQl,
                taoUpdateBody("Phim Doi Thoi Luong", 145, "Dao Dien Moi", "Han Quoc", "Mo ta moi"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ADMIN_OPERATION_NOT_ALLOWED"));
        assertEquals(120, movieService.timPhimTheoMa(maPhim).getThoiLuong());

        // D11: Ngừng kinh doanh khi còn suất chiếu cản trở -> 409 ADMIN_OPERATION_NOT_ALLOWED
        guiPost("/api/admin/movies/" + maPhim + "/deactivate", tokenQl, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ADMIN_OPERATION_NOT_ALLOWED"));
        assertTrue(movieService.timPhimTheoMa(maPhim).isDangKinhDoanh());
    }

    @Test
    @DisplayName("D12, D13, D14: Ngừng kinh doanh thành công -> ẩn khỏi khách hàng; mở lại -> xuất hiện trở lại")
    void d12DenD14_ngungVaMoLaiKinhDoanhDongBoCongKhai() throws Exception {
        String tokenQl = tokenQuanLy();
        String maPhim = ma("P");
        String tuKhoaDuyNhat = "ChienBinh" + maPhim;

        guiPost("/api/admin/movies", tokenQl, taoCreateBody(maPhim, tuKhoaDuyNhat, 115))
                .andExpect(status().isCreated());

        // D12: Ngừng kinh doanh phim đủ điều kiện -> 200, không xóa khỏi admin
        guiPost("/api/admin/movies/" + maPhim + "/deactivate", tokenQl, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dangKinhDoanh").value(false));

        guiGet("/api/admin/movies/" + maPhim, tokenQl)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dangKinhDoanh").value(false));

        // D13: Khách hàng không thấy trong danh sách, tìm kiếm hoặc chi tiết công khai
        mockMvc.perform(get("/api/movies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].maPhim", not(hasItem(maPhim))));

        mockMvc.perform(get("/api/movies").param("keyword", tuKhoaDuyNhat))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/movies/" + maPhim))
                .andExpect(status().isNotFound());

        // D14: Mở lại kinh doanh -> 200 và xuất hiện lại trên API công khai
        guiPost("/api/admin/movies/" + maPhim + "/activate", tokenQl, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dangKinhDoanh").value(true));

        mockMvc.perform(get("/api/movies").param("keyword", tuKhoaDuyNhat))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].maPhim", hasItem(maPhim)));

        mockMvc.perform(get("/api/movies/" + maPhim))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maPhim").value(maPhim));

        // Mở lại lần nữa khi đã đang kinh doanh -> 409 ADMIN_OPERATION_NOT_ALLOWED
        guiPost("/api/admin/movies/" + maPhim + "/activate", tokenQl, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ADMIN_OPERATION_NOT_ALLOWED"));
    }

    @Test
    @DisplayName("D15: Chỉnh sửa phim đã có đánh giá không làm mất xepHang và soLuongDanhGia")
    void d15_chinhSuaPhimDaCoDanhGia_baoToanThongKe() throws Exception {
        String tokenQl = tokenQuanLy();
        String maPhim = ma("P");
        guiPost("/api/admin/movies", tokenQl, taoCreateBody(maPhim, "Phim Co Danh Gia", 110))
                .andExpect(status().isCreated());

        Phim phim = movieService.timPhimTheoMa(maPhim);
        String tokenKh1 = taoKhachHangCoVeDaXem(phim, "1-" + maPhim);
        String tokenKh2 = taoKhachHangCoVeDaXem(phim, "2-" + maPhim);

        guiPost("/api/movies/" + maPhim + "/reviews", tokenKh1, Map.of("diem", 5, "noiDung", "Rat hay"))
                .andExpect(status().isCreated());
        guiPost("/api/movies/" + maPhim + "/reviews", tokenKh2, Map.of("diem", 4, "noiDung", "Tot"))
                .andExpect(status().isCreated());

        // Quản lý chỉnh sửa phim
        guiPut("/api/admin/movies/" + maPhim, tokenQl,
                taoUpdateBody("Phim Da Sua Ten", 110, "Dao Dien Moi", "Viet Nam", "Mo ta sau sua"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tenPhim").value("Phim Da Sua Ten"))
                .andExpect(jsonPath("$.xepHang").value(4.5))
                .andExpect(jsonPath("$.soLuongDanhGia").value(2));

        // API công khai cũng bảo toàn thống kê đánh giá
        mockMvc.perform(get("/api/movies/" + maPhim))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tenPhim").value("Phim Da Sua Ten"))
                .andExpect(jsonPath("$.xepHang").value(4.5))
                .andExpect(jsonPath("$.soLuongDanhGia").value(2));
    }

    @Test
    @DisplayName("D24: Ngừng kinh doanh phim đồng thời với tạo suất chiếu không tạo dữ liệu sai điều kiện")
    void d24_dongThoiNgungKinhDoanhVaTaoSuatChieu() throws Exception {
        String tokenQl = tokenQuanLy();

        for (int round = 0; round < 6; round++) {
            final int soNgayNua = 5 + round;
            String maPhim = ma("P24");
            String maPhong = ma("PC24");
            String maSuat = ma("SC24");

            guiPost("/api/admin/movies", tokenQl, taoCreateBody(maPhim, "Phim D24 " + round, 100))
                    .andExpect(status().isCreated());
            taoPhongCoGhe(tokenQl, maPhong, 2);

            List<Integer> statuses = chayDongThoi(List.of(
                    () -> guiPost("/api/admin/movies/" + maPhim + "/deactivate", tokenQl, null)
                            .andReturn().getResponse().getStatus(),
                    () -> taoSuat(tokenQl, maSuat, maPhim, maPhong, gioChieu(soNgayNua), 85000)
                            .andReturn().getResponse().getStatus()));

            int deactivateStatus = statuses.get(0);
            int createShowtimeStatus = statuses.get(1);

            // Không bao giờ cả hai cùng thành công
            assertFalse(deactivateStatus == 200 && createShowtimeStatus == 201,
                    "Không được phép vừa ngừng kinh doanh thành công vừa tạo suất chiếu mới thành công!");

            boolean dangKinhDoanh = movieService.timPhimTheoMa(maPhim).isDangKinhDoanh();
            boolean coSuatChieu = suatRepo.existsById(maSuat);

            if (!dangKinhDoanh) {
                assertFalse(coSuatChieu, "Phim đã ngừng kinh doanh không được tồn tại suất chiếu tương lai mới tạo");
            }
            if (coSuatChieu) {
                assertTrue(dangKinhDoanh, "Phim đã có suất chiếu tương lai phải đang kinh doanh");
            }
        }
    }

    @Test
    @DisplayName("D25: Đổi thời lượng phim đồng thời với tạo suất chiếu không tạo suất chiếu ngắn hơn thời lượng phim")
    void d25_dongThoiDoiThoiLuongVaTaoSuatChieu() throws Exception {
        String tokenQl = tokenQuanLy();

        for (int round = 0; round < 6; round++) {
            String maPhim = ma("P25");
            String maPhong = ma("PC25");
            String maSuat = ma("SC25");

            // Phim ban đầu 100 phút; suất chiếu dài 120 phút (hợp lệ với 100p nhưng KHÔNG hợp lệ nếu phim tăng lên 180p)
            guiPost("/api/admin/movies", tokenQl, taoCreateBody(maPhim, "Phim D25 " + round, 100))
                    .andExpect(status().isCreated());
            taoPhongCoGhe(tokenQl, maPhong, 2);

            LocalDateTime batDau = gioChieu(6 + round);
            Map<String, Object> showtimeBody = Map.of(
                    "maSuatChieu", maSuat,
                    "maPhim", maPhim,
                    "maPhongChieu", maPhong,
                    "thoiGianBatDau", batDau.toString(),
                    "thoiGianKetThuc", batDau.plusMinutes(120).toString(),
                    "giaVeCoBan", 90000);

            List<Integer> statuses = chayDongThoi(List.of(
                    () -> guiPut("/api/admin/movies/" + maPhim, tokenQl,
                            taoUpdateBody("Phim D25 Updated", 180, "Dao Dien", "VN", "Mo ta"))
                            .andReturn().getResponse().getStatus(),
                    () -> guiPost("/api/admin/showtimes", tokenQl, showtimeBody)
                            .andReturn().getResponse().getStatus()));

            int updateDurationStatus = statuses.get(0);
            int createShowtimeStatus = statuses.get(1);

            assertFalse(updateDurationStatus == 200 && createShowtimeStatus == 201,
                    "Không được phép vừa tăng thời lượng lên 180p vừa tạo suất chiếu dài 120p!");

            if (suatRepo.existsById(maSuat)) {
                assertTrue(movieService.timPhimTheoMa(maPhim).getThoiLuong() <= 120,
                        "Suất chiếu 120p đã tạo thì thời lượng phim không được vượt quá 120p");
            }
        }
    }

    @Test
    @DisplayName("D26: Cập nhật phim đồng thời với nhiều luồng gửi đánh giá không làm mất thống kê")
    void d26_dongThoiCapNhatPhimVaGuiDanhGia() throws Exception {
        String tokenQl = tokenQuanLy();
        String maPhim = ma("P26");
        guiPost("/api/admin/movies", tokenQl, taoCreateBody(maPhim, "Phim D26 Goc", 115))
                .andExpect(status().isCreated());

        Phim phim = movieService.timPhimTheoMa(maPhim);
        int soKhach = 4;
        List<String> reviewTokens = new ArrayList<>();
        int[] scores = { 5, 4, 3, 4 }; // tổng 16, trung bình 4.0
        for (int i = 0; i < soKhach; i++) {
            reviewTokens.add(taoKhachHangCoVeDaXem(phim, "D26-" + i + "-" + UUID.randomUUID().toString().substring(0, 6)));
        }

        List<Callable<Integer>> tasks = new ArrayList<>();
        for (int i = 0; i < soKhach; i++) {
            final String tokenKh = reviewTokens.get(i);
            final int diem = scores[i];
            tasks.add(() -> guiPost("/api/movies/" + maPhim + "/reviews", tokenKh,
                    Map.of("diem", diem, "noiDung", "Nhan xet " + diem))
                    .andReturn().getResponse().getStatus());
        }
        for (int i = 1; i <= 4; i++) {
            final int version = i;
            tasks.add(() -> guiPut("/api/admin/movies/" + maPhim, tokenQl,
                    taoUpdateBody("Phim D26 V" + version, 115, "Dao Dien " + version, "Viet Nam", "Mo ta " + version))
                    .andReturn().getResponse().getStatus());
        }

        List<Integer> results = chayDongThoi(tasks);
        long createdReviews = results.subList(0, soKhach).stream().filter(s -> s == 201).count();
        long updatedMovies = results.subList(soKhach, results.size()).stream().filter(s -> s == 200).count();

        assertEquals(soKhach, createdReviews);
        assertEquals(4, updatedMovies);

        JsonNode finalAdminDto = json(guiGet("/api/admin/movies/" + maPhim, tokenQl).andExpect(status().isOk()));
        assertEquals(soKhach, finalAdminDto.get("soLuongDanhGia").asInt());
        assertEquals(4.0, finalAdminDto.get("xepHang").asDouble(), 0.001);
        assertTrue(finalAdminDto.get("tenPhim").asString().startsWith("Phim D26 V"));
    }

    @Test
    @DisplayName("D27: Đọc thông tin phim trong quá trình cập nhật luôn nhận được DTO nhất quán (không torn read)")
    void d27_docThongTinPhimTrongQuaTrinhCapNhat_dtoNhatQuan() throws Exception {
        String tokenQl = tokenQuanLy();
        String maPhim = ma("P27");
        guiPost("/api/admin/movies", tokenQl, taoCreateBody(maPhim, "PhienBan-0", 100))
                .andExpect(status().isCreated());
        guiPut("/api/admin/movies/" + maPhim, tokenQl,
                taoUpdateBody("PhienBan-0", 100, "DaoDien-0", "QuocGia-0", "MoTa-0"))
                .andExpect(status().isOk());

        AtomicBoolean writing = new AtomicBoolean(true);

        Callable<Void> writer = () -> {
            try {
                for (int k = 1; k <= 15; k++) {
                    guiPut("/api/admin/movies/" + maPhim, tokenQl,
                            taoUpdateBody("PhienBan-" + k, 100 + k, "DaoDien-" + k, "QuocGia-" + k, "MoTa-" + k))
                            .andExpect(status().isOk());
                }
            } finally {
                writing.set(false);
            }
            return null;
        };

        Callable<Void> adminReader = () -> {
            int checks = 0;
            while (writing.get() || checks < 10) {
                MvcResult res = guiGet("/api/admin/movies/" + maPhim, tokenQl)
                        .andExpect(status().isOk())
                        .andReturn();
                JsonNode node = json(res);
                String ten = node.get("tenPhim").asString();
                int version = Integer.parseInt(ten.substring("PhienBan-".length()));
                assertEquals("DaoDien-" + version, node.get("tenDaoDien").asString());
                assertEquals("QuocGia-" + version, node.get("quocGia").asString());
                assertEquals("MoTa-" + version, node.get("moTa").asString());
                assertEquals(100 + version, node.get("thoiLuong").asInt());
                checks++;
            }
            return null;
        };

        Callable<Void> publicReader = () -> {
            int checks = 0;
            while (writing.get() || checks < 10) {
                MvcResult res = mockMvc.perform(get("/api/movies/" + maPhim))
                        .andExpect(status().isOk())
                        .andReturn();
                JsonNode node = json(res);
                String ten = node.get("tenPhim").asString();
                int version = Integer.parseInt(ten.substring("PhienBan-".length()));
                assertEquals("DaoDien-" + version, node.get("tenDaoDien").asString());
                assertEquals("QuocGia-" + version, node.get("quocGia").asString());
                assertEquals("MoTa-" + version, node.get("moTa").asString());
                assertEquals(100 + version, node.get("thoiLuong").asInt());
                checks++;
            }
            return null;
        };

        chayDongThoi(List.of(writer, adminReader, publicReader));
    }
}
