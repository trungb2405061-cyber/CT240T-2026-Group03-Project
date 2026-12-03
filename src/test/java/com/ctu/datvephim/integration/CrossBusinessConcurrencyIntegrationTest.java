package com.ctu.datvephim.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MvcResult;

import com.ctu.datvephim.concurrent.BackgroundNotificationService;
import com.ctu.datvephim.concurrent.NotificationServiceState;
import com.ctu.datvephim.concurrent.NotificationTask;
import com.ctu.datvephim.concurrent.NotificationType;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TrangThaiSuatChieu;
import com.ctu.datvephim.model.VeXemPhim;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.service.MovieService;
import com.ctu.datvephim.testutil.AdminApiTestBase;

import tools.jackson.databind.JsonNode;

/**
 * Kiểm thử đồng thời liên nghiệp vụ toàn hệ thống qua REST API và Service thực tế (K29..K38).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("cross-concurrency-test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(60)
@DisplayName("Cross-Business Concurrency Integration Tests (K29..K38)")
class CrossBusinessConcurrencyIntegrationTest extends AdminApiTestBase {

    @Autowired
    private MovieService movieService;

    @Autowired
    private BackgroundNotificationService backgroundNotificationService;

    @Autowired
    @Qualifier("suatChieuRepository")
    private IGenericRepository<SuatChieu, String> suatRepo;

    @Autowired
    @Qualifier("veRepository")
    private IGenericRepository<VeXemPhim, String> veRepo;

    private long demVeHieuLuc(String maSuat, String maGhe) {
        return veRepo.findAllBy(v -> v.kiemTraVeDaDat()
                && maSuat.equals(v.getSuatChieu().getMaSuatChieu())
                && (maGhe == null || maGhe.equals(v.getGhe().getMaGhe()))).size();
    }

    @Test
    @DisplayName("K29 & K30: Tranh chấp 1 ghế (một 201, một 409) và đặt ngược thứ tự [G1,G2] vs [G2,G1] không deadlock")
    void k29_k30_tranhChapGheVaNguocThuTuQuaRestApi() throws Exception {
        String manager = tokenQuanLy();
        String kh1 = tokenKhachHang();
        String kh2 = tokenKhachHang();

        // K29: Hai khách cùng đặt G1
        String maSuat29 = taoBoiCanh(manager, ma("PC29-"), 2, 80000);
        List<Integer> k29Statuses = chayDongThoi(List.of(
                () -> datVe(kh1, maSuat29, "G1").getResponse().getStatus(),
                () -> datVe(kh2, maSuat29, "G1").getResponse().getStatus()));

        assertEquals(1, k29Statuses.stream().filter(s -> s == 201).count());
        assertEquals(1, k29Statuses.stream().filter(s -> s == 409).count());
        assertEquals(1, demVeHieuLuc(maSuat29, "G1"));

        // K30: Hai khách đặt [G1, G2] và [G2, G1]
        String maSuat30 = taoBoiCanh(manager, ma("PC30-"), 2, 80000);
        List<Integer> k30Statuses = chayDongThoi(List.of(
                () -> datVe(kh1, maSuat30, "G1", "G2").getResponse().getStatus(),
                () -> datVe(kh2, maSuat30, "G2", "G1").getResponse().getStatus()));

        assertEquals(1, k30Statuses.stream().filter(s -> s == 201).count());
        assertEquals(1, k30Statuses.stream().filter(s -> s == 409).count());
        assertEquals(1, demVeHieuLuc(maSuat30, "G1"));
        assertEquals(1, demVeHieuLuc(maSuat30, "G2"));
    }

    @Test
    @DisplayName("K31: Quản lý hủy suất chiếu đồng thời khách hàng đặt vé không tạo vé hiệu lực trên suất đã hủy")
    void k31_huySuatChieuDongThoiDatVe() throws Exception {
        String manager = tokenQuanLy();
        String kh = tokenKhachHang();

        for (int round = 0; round < 5; round++) {
            String maSuat = taoBoiCanh(manager, ma("PC31-"), 2, 85000);
            List<Integer> statuses = chayDongThoi(List.of(
                    () -> guiPost("/api/admin/showtimes/" + maSuat + "/cancel", manager, null)
                            .andReturn().getResponse().getStatus(),
                    () -> datVe(kh, maSuat, "G1").getResponse().getStatus()));

            assertFalse(statuses.get(0) == 200 && statuses.get(1) == 201,
                    "Không được vừa hủy suất chiếu thành công vừa tạo vé mới thành công");

            SuatChieu suat = suatRepo.findById(maSuat).orElseThrow();
            if (suat.getTrangThai() == TrangThaiSuatChieu.DA_HUY) {
                assertEquals(0, demVeHieuLuc(maSuat, null));
            }
            if (demVeHieuLuc(maSuat, null) > 0) {
                assertEquals(TrangThaiSuatChieu.SAP_CHIEU, suat.getTrangThai());
            }
        }
    }

    @Test
    @DisplayName("K32: Quản lý đổi phòng hoặc đổi giá đồng thời khách hàng đặt vé giữ nhất quán phòng và giá vé")
    void k32_doiPhongVaDoiGiaDongThoiDatVe() throws Exception {
        String manager = tokenQuanLy();
        String kh = tokenKhachHang();

        for (int round = 0; round < 5; round++) {
            String maPhongCu = ma("PC32A-");
            String maPhongMoi = ma("PC32B-");
            String maSuat = taoBoiCanh(manager, maPhongCu, 2, 80000);
            taoPhongCoGhe(manager, maPhongMoi, 2);

            List<Integer> statuses = chayDongThoi(List.of(
                    () -> guiPut("/api/admin/showtimes/" + maSuat + "/room", manager,
                            Map.of("maPhongChieu", maPhongMoi)).andReturn().getResponse().getStatus(),
                    () -> guiPut("/api/admin/showtimes/" + maSuat + "/price", manager,
                            Map.of("giaVeCoBan", 105000)).andReturn().getResponse().getStatus(),
                    () -> datVe(kh, maSuat, "G1").getResponse().getStatus()));

            assertEquals(201, statuses.get(2), "Đặt vé phải thành công trước hoặc sau khi đổi phòng/giá");
            SuatChieu suatSau = suatRepo.findById(maSuat).orElseThrow();
            VeXemPhim ve = veRepo.findAllBy(v -> maSuat.equals(v.getSuatChieu().getMaSuatChieu()))
                    .stream().findFirst().orElseThrow();

            assertEquals(suatSau.getPhongChieu().getMaPhongChieu(),
                    ve.getGhe().getPhongChieu().getMaPhongChieu());
            assertEquals(0, suatSau.getGiaVe().compareTo(ve.getGiaVe()));
        }
    }

    @Test
    @DisplayName("K33 & K34: Hai quản lý tạo lịch trùng (một 201, một 409) và ngừng phim đồng thời tạo suất chiếu")
    void k33_k34_haiQuanLyTaoLichTrungVaNgungPhimDongThoiTaoSuat() throws Exception {
        String manager1 = tokenQuanLy();
        String manager2 = tokenQuanLy();

        // K33: Hai quản lý tạo lịch trùng phòng & giờ
        for (int round = 0; round < 4; round++) {
            String maPhim = ma("P33-");
            String maPhong = ma("PC33-");
            taoPhim(maPhim, true);
            taoPhongCoGhe(manager1, maPhong, 2);
            LocalDateTime gio = gioChieu(5 + round);

            List<Integer> statuses = chayDongThoi(List.of(
                    () -> taoSuat(manager1, ma("SC33A-"), maPhim, maPhong, gio, 80000)
                            .andReturn().getResponse().getStatus(),
                    () -> taoSuat(manager2, ma("SC33B-"), maPhim, maPhong, gio, 85000)
                            .andReturn().getResponse().getStatus()));

            assertEquals(1, statuses.stream().filter(s -> s == 201).count());
            assertEquals(1, statuses.stream().filter(s -> s == 409).count());
        }

        // K34: Ngừng kinh doanh phim đồng thời tạo suất chiếu
        for (int round = 0; round < 4; round++) {
            String maPhim = ma("P34-");
            String maPhong = ma("PC34-");
            String maSuat = ma("SC34-");
            taoPhim(maPhim, true);
            taoPhongCoGhe(manager1, maPhong, 2);
            LocalDateTime gio = gioChieu(10 + round);

            List<Integer> statuses = chayDongThoi(List.of(
                    () -> guiPost("/api/admin/movies/" + maPhim + "/deactivate", manager1, null)
                            .andReturn().getResponse().getStatus(),
                    () -> taoSuat(manager2, maSuat, maPhim, maPhong, gio, 80000)
                            .andReturn().getResponse().getStatus()));

            assertFalse(statuses.get(0) == 200 && statuses.get(1) == 201);
            boolean dangKinhDoanh = movieService.timPhimTheoMa(maPhim).isDangKinhDoanh();
            if (!dangKinhDoanh) {
                assertFalse(suatRepo.existsById(maSuat));
            }
        }
    }

    @Test
    @DisplayName("K35: Đăng nhập mật khẩu cũ đồng thời với đổi mật khẩu qua REST API không để lại token cũ còn hiệu lực")
    void k35_dangNhapDongThoiDoiMatKhauQuaRestApi() throws Exception {
        for (int round = 0; round < 5; round++) {
            String email = "k35." + ma("U").toLowerCase() + "@example.com";
            String oldPass = "OldPass123!";
            String newPass = "NewPass456!";

            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "hoTen", "Khach K35",
                                    "email", email,
                                    "matKhau", oldPass,
                                    "soDienThoai", soDienThoai(),
                                    "ngaySinh", "2002-01-01",
                                    "diaChi", "Can Tho",
                                    "gioiTinh", "Nam"))))
                    .andExpect(status().isCreated());

            String initialToken = json(mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("email", email, "matKhau", oldPass))))
                    .andExpect(status().isOk())).get("accessToken").asString();

            List<MvcResult> results = chayDongThoi(List.of(
                    () -> mockMvc.perform(post("/api/auth/login")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(objectMapper.writeValueAsString(
                                            Map.of("email", email, "matKhau", oldPass))))
                            .andReturn(),
                    () -> guiPut("/api/users/me/password", initialToken,
                            Map.of("matKhauCu", oldPass, "matKhauMoi", newPass)).andReturn()));

            MvcResult loginRes = results.get(0);
            MvcResult changePassRes = results.get(1);
            assertEquals(204, changePassRes.getResponse().getStatus());

            // Token ban đầu chắc chắn bị vô hiệu hóa
            guiGet("/api/users/me", initialToken).andExpect(status().isUnauthorized());

            // Nếu luồng login kịp trả 200 trước khi đổi mật khẩu, token đó cũng phải bị vô hiệu hóa sau khi đổi mật khẩu
            if (loginRes.getResponse().getStatus() == 200) {
                String concurrentOldToken = json(loginRes).get("accessToken").asString();
                guiGet("/api/users/me", concurrentOldToken).andExpect(status().isUnauthorized());
            } else {
                assertEquals(401, loginRes.getResponse().getStatus());
            }

            // Đăng nhập bằng mật khẩu mới thành công và dùng được bình thường
            String newToken = json(mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("email", email, "matKhau", newPass))))
                    .andExpect(status().isOk())).get("accessToken").asString();
            guiGet("/api/users/me", newToken).andExpect(status().isOk());
        }
    }

    @Test
    @DisplayName("K36: Đọc chi tiết và lịch sử hóa đơn qua REST API trong lúc hủy đơn luôn nhận BookingResponse nhất quán")
    void k36_docHoaDonTrongLucHuy_snapshotNhatQuan() throws Exception {
        String manager = tokenQuanLy();
        String kh = tokenKhachHang();
        String maSuat = taoBoiCanh(manager, ma("PC36-"), 2, 90000);

        MvcResult created = datVe(kh, maSuat, "G1", "G2");
        assertEquals(201, created.getResponse().getStatus());
        String maDon = json(created).get("maDon").asString();

        AtomicBoolean cancelling = new AtomicBoolean(true);

        Callable<Void> canceller = () -> {
            try {
                guiPost("/api/bookings/" + maDon + "/cancel", kh, null).andExpect(status().isOk());
            } finally {
                cancelling.set(false);
            }
            return null;
        };

        Callable<Void> detailReader = () -> {
            int checks = 0;
            while (cancelling.get() || checks < 8) {
                JsonNode order = json(guiGet("/api/bookings/" + maDon, kh).andExpect(status().isOk()));
                assertBookingSnapshotConsistent(order, 180000);
                checks++;
            }
            return null;
        };

        Callable<Void> historyReader = () -> {
            int checks = 0;
            while (cancelling.get() || checks < 8) {
                JsonNode history = json(guiGet("/api/bookings/me", kh).andExpect(status().isOk()));
                for (int i = 0; i < history.size(); i++) {
                    if (maDon.equals(history.get(i).get("maDon").asString())) {
                        assertBookingSnapshotConsistent(history.get(i), 180000);
                    }
                }
                checks++;
            }
            return null;
        };

        chayDongThoi(List.of(canceller, detailReader, historyReader));
    }

    @Test
    @DisplayName("K37 & K38: Đặt/hủy vé đồng thời với Worker thông báo đang chạy và nhiều Producer gửi lúc shutdown")
    void k37_k38_datHuyVeDongThoiThongBaoVaNhieuProducerLucShutdown() throws Exception {
        // K37: Nhiều khách đặt & hủy đồng thời qua REST API với BackgroundNotificationService thật đang RUNNING
        assertEquals(NotificationServiceState.RUNNING, backgroundNotificationService.getTrangThai());

        String manager = tokenQuanLy();
        String maSuat = taoBoiCanh(manager, ma("PC37-"), 6, 80000);
        List<Callable<Boolean>> bookingTasks = new ArrayList<>();
        for (int i = 1; i <= 6; i++) {
            final String maGhe = "G" + i;
            final String tokenKh = tokenKhachHang();
            final boolean huySauKhiDat = (i % 2 == 0);
            bookingTasks.add(() -> {
                MvcResult created = datVe(tokenKh, maSuat, maGhe);
                assertEquals(201, created.getResponse().getStatus());
                if (huySauKhiDat) {
                    String maDon = json(created).get("maDon").asString();
                    guiPost("/api/bookings/" + maDon + "/cancel", tokenKh, null).andExpect(status().isOk());
                }
                return true;
            });
        }

        List<Boolean> k37Results = chayDongThoi(bookingTasks);
        assertTrue(k37Results.stream().allMatch(Boolean::booleanValue));
        assertEquals(3, demVeHieuLuc(maSuat, null), "6 ghế đặt và 3 đơn hủy thì còn đúng 3 vé hiệu lực");
        assertEquals(NotificationServiceState.RUNNING, backgroundNotificationService.getTrangThai());

        // K38: 6 Producer gửi tác vụ đồng thời đúng lúc dongLai() chạy trên dịch vụ thông báo riêng
        BackgroundNotificationService isolatedService = new BackgroundNotificationService(
                task -> { }, 2, 32, Duration.ofMillis(200), Duration.ofSeconds(3));
        isolatedService.khoiDong();

        List<Callable<String>> k38Tasks = new ArrayList<>();
        for (int p = 1; p <= 6; p++) {
            final int id = p;
            k38Tasks.add(() -> {
                for (int j = 1; j <= 10; j++) {
                    try {
                        isolatedService.guiThongBao(new NotificationTask(
                                "K38-" + id + "-" + j,
                                NotificationType.DAT_VE_THANH_CONG,
                                "HD-" + id + "-" + j,
                                "p" + id + "@example.com",
                                "Thong bao K38"));
                    } catch (IllegalStateException expectedAfterShutdown) {
                        break;
                    }
                }
                return "PRODUCER_DONE";
            });
        }
        k38Tasks.add(() -> {
            isolatedService.dongLai();
            return "SHUTDOWN_DONE";
        });

        List<String> k38Outcomes = chayDongThoi(k38Tasks);
        assertTrue(k38Outcomes.contains("SHUTDOWN_DONE"));
        assertEquals(0, isolatedService.demSoTacVuDangCho());
        assertEquals(NotificationServiceState.TERMINATED, isolatedService.getTrangThai());
    }

    private static void assertBookingSnapshotConsistent(JsonNode order, int expectedFullTotal) {
        String trangThai = order.get("trangThai").asString();
        BigDecimal tongTien = order.get("tongTien").decimalValue();
        JsonNode tickets = order.get("danhSachVe");
        assertEquals(2, tickets.size());

        if ("CHUA_THANH_TOAN".equals(trangThai)) {
            assertEquals(0, BigDecimal.valueOf(expectedFullTotal).compareTo(tongTien));
            assertEquals("DA_DAT", tickets.get(0).get("trangThai").asString());
            assertEquals("DA_DAT", tickets.get(1).get("trangThai").asString());
        } else {
            assertEquals("DA_HUY", trangThai);
            assertEquals(0, BigDecimal.ZERO.compareTo(tongTien));
            assertEquals("DA_HUY", tickets.get(0).get("trangThai").asString());
            assertEquals("DA_HUY", tickets.get(1).get("trangThai").asString());
        }
    }
}
