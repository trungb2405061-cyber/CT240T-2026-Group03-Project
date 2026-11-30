package com.ctu.datvephim.integration;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.ctu.datvephim.model.*;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.security.SessionTokenService;
import com.ctu.datvephim.service.AuthService;
import com.ctu.datvephim.service.MovieService;
import tools.jackson.databind.ObjectMapper;

/** Kiểm thử REST API thật qua MockMvc, dùng Security, Service và Repository thật. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("review-api-test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class MovieReviewIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper mapper;
    @Autowired private AuthService auth;
    @Autowired private SessionTokenService tokens;
    @Autowired private MovieService movies;
    @Autowired @Qualifier("phimRepository") private IGenericRepository<Phim, String> phimRepo;
    @Autowired @Qualifier("phongChieuRepository") private IGenericRepository<PhongChieu, String> phongRepo;
    @Autowired @Qualifier("suatChieuRepository") private IGenericRepository<SuatChieu, String> suatRepo;
    @Autowired @Qualifier("veRepository") private IGenericRepository<VeXemPhim, String> veRepo;
    @Autowired @Qualifier("danhGiaRepository") private IGenericRepository<DanhGiaPhim, String> reviewRepo;

    private String suffix, url, aToken, bToken, managerToken;
    private Phim phim;
    private PhongChieu phong;
    private Ghe gheA, gheB;
    private KhachHang a, b;
    private VeXemPhim veA;

    @BeforeEach
    void setUp() throws Exception {
        suffix = UUID.randomUUID().toString().substring(0, 8);
        phim = newMovie("P-" + suffix, "Phim kiểm thử");
        phimRepo.save(phim.getMaPhim(), phim);
        url = "/api/movies/" + phim.getMaPhim() + "/reviews";
        phong = new PhongChieu("PC-" + suffix, "Phòng test", TrangThaiPhongChieu.HOAT_DONG);
        gheA = new Ghe("GA-" + suffix, "A1", LoaiGhe.GHE_THUONG, phong, BigDecimal.ZERO);
        gheB = new Ghe("GB-" + suffix, "A2", LoaiGhe.GHE_THUONG, phong, BigDecimal.ZERO);
        phong.themGhe(gheA);
        phong.themGhe(gheB);
        phongRepo.save(phong.getMaPhongChieu(), phong);
        a = customer("A");
        b = customer("B");
        QuanLy manager = auth.taoQuanLy("QL-" + suffix, "Test12345!", "Quản lý test",
                "ql." + suffix + "@example.com", "0901234569", LocalDate.of(1995, 1, 1), "CT", null);
        aToken = tokens.taoToken(a);
        bToken = tokens.taoToken(b);
        managerToken = tokens.taoToken(manager);
        veA = ticket(a, phim, gheA, "A", LocalDateTime.now().minusDays(2), TrangThaiSuatChieu.DA_KET_THUC);
    }

    private KhachHang customer(String code) throws Exception {
        return auth.dangKy("KH-" + code + "-" + suffix, "Test12345!", "Khách " + code,
                code.toLowerCase() + "." + suffix + "@example.com", "0901234567",
                LocalDate.of(2000, 1, 1), "CT", null);
    }

    private Phim newMovie(String id, String name) {
        return new Phim(id, name, LocalDate.of(2025, 1, 1), 120, "Đạo diễn", "VN", "",
                null, List.of(), List.of(), true);
    }

    private VeXemPhim ticket(KhachHang kh, Phim p, Ghe ghe, String code, LocalDateTime start,
            TrangThaiSuatChieu status) throws Exception {
        BigDecimal price = BigDecimal.valueOf(80000);
        SuatChieu sc = new SuatChieu("SC-" + code + "-" + suffix, start, start.plusHours(2), price, phong, status, p);
        suatRepo.save(sc.getMaSuatChieu(), sc);
        VeXemPhim ve = new VeXemPhim("VE-" + code + "-" + suffix, sc, ghe, start.minusDays(1), kh, price);
        veRepo.save(ve.getMaVe(), ve);
        return ve;
    }

    private String body(int score) { return "{\"diem\":" + score + ",\"noiDung\":\"Hay\"}"; }
    private String bearer(String token) { return "Bearer " + token; }
    private ResultActions create(String token, int score) throws Exception {
        return mvc.perform(post(url).header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(body(score)));
    }
    private String createId(String token, int score) throws Exception {
        String json = create(token, score).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(json).get("maDanhGia").asString();
    }
    private ResultActions update(String token, String id, int score) throws Exception {
        return mvc.perform(put("/api/reviews/" + id).header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(body(score)));
    }
    private ResultActions remove(String token, String id) throws Exception {
        return mvc.perform(delete("/api/reviews/" + id).header(HttpHeaders.AUTHORIZATION, bearer(token)));
    }
    private void stats(double mean, int count) throws Exception {
        mvc.perform(get("/api/movies/" + phim.getMaPhim())).andExpect(status().isOk())
                .andExpect(jsonPath("$.xepHang").value(mean))
                .andExpect(jsonPath("$.soLuongDanhGia").value(count));
        assertEquals(mean, phim.getXepHang(), 1e-9);
        assertEquals(count, phim.getSoLuongDanhGia());
        assertEquals(count, reviewRepo.findAllBy(r -> r.getPhim().getMaPhim().equals(phim.getMaPhim())).size());
    }

    @Test void F01_F02_F03_publicEmptyAndMissingMovie() throws Exception {
        mvc.perform(get(url)).andExpect(status().isOk()).andExpect(content().json("[]"))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("no-store")));
        mvc.perform(get("/api/movies/MISSING-" + suffix + "/reviews")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));
        movies.ngungKinhDoanh(phim.getMaPhim());
        mvc.perform(get(url)).andExpect(status().isNotFound());
        create(aToken, 5).andExpect(status().isNotFound());
    }

    @Test void F04_F05_F19_F24_roleAndToken() throws Exception {
        mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body(5)))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));
        create(managerToken, 5).andExpect(status().isForbidden()).andExpect(jsonPath("$.error").value("FORBIDDEN"));
        String id = createId(aToken, 5);
        update(managerToken, id, 1).andExpect(status().isForbidden());
        remove(managerToken, id).andExpect(status().isForbidden());
        mvc.perform(put("/api/reviews/" + id).contentType(MediaType.APPLICATION_JSON).content(body(1)))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/reviews/" + id)).andExpect(status().isUnauthorized());
        tokens.thuHoiToken(aToken);
        create(aToken, 5).andExpect(status().isUnauthorized());
        update(aToken, id, 1).andExpect(status().isUnauthorized());
        remove(aToken, id).andExpect(status().isUnauthorized());
        // Token sai/hết hạn trên GET công khai chỉ cho phép đọc như khách vãng lai.
        mvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, bearer(aToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].cuaToi").value(false));
        stats(5, 1);
    }

    @Test void F06_noTicket() throws Exception {
        create(bToken, 4).andExpect(status().isConflict()).andExpect(jsonPath("$.error").value("REVIEW_NOT_ALLOWED"));
        stats(0, 0);
    }
    @Test void F07_ticketForAnotherMovie() throws Exception {
        Phim other = newMovie("OTHER-" + suffix, "Khác");
        phimRepo.save(other.getMaPhim(), other);
        ticket(b, other, gheB, "OTHER", LocalDateTime.now().minusDays(3), TrangThaiSuatChieu.DA_KET_THUC);
        create(bToken, 5).andExpect(status().isConflict()).andExpect(jsonPath("$.error").value("REVIEW_NOT_ALLOWED"));
        stats(0, 0);
    }
    @Test void F08_cancelledTicket() throws Exception {
        veA.huyVe();
        create(aToken, 5).andExpect(status().isConflict()).andExpect(jsonPath("$.error").value("REVIEW_NOT_ALLOWED"));
        stats(0, 0);
    }
    @Test void F09_showtimeNotFinishedOrFutureEnd() throws Exception {
        ticket(b, phim, gheB, "FUTURE", LocalDateTime.now().plusDays(1), TrangThaiSuatChieu.SAP_CHIEU);
        create(bToken, 5).andExpect(status().isConflict()).andExpect(jsonPath("$.error").value("REVIEW_NOT_ALLOWED"));
        // Fixture cố ý có trạng thái sai so với thời gian, Service vẫn phải từ chối.
        ticket(b, phim, gheB, "BADTIME", LocalDateTime.now().plusDays(3), TrangThaiSuatChieu.DA_KET_THUC);
        create(bToken, 5).andExpect(status().isConflict()).andExpect(jsonPath("$.error").value("REVIEW_NOT_ALLOWED"));
        stats(0, 0);
    }
    @Test void F10_F11_F25_createDuplicateAndPrivacy() throws Exception {
        create(aToken, 5).andExpect(status().isCreated())
                .andExpect(jsonPath("$.maDanhGia").isNotEmpty()).andExpect(jsonPath("$.cuaToi").value(true))
                .andExpect(jsonPath("$.diem").value(5)).andExpect(jsonPath("$.maPhim").value(phim.getMaPhim()));
        create(aToken, 3).andExpect(status().isConflict()).andExpect(jsonPath("$.error").value("DUPLICATE_RESOURCE"));
        mvc.perform(get(url)).andExpect(status().isOk()).andExpect(jsonPath("$[0].cuaToi").value(false))
                .andExpect(jsonPath("$[0].email").doesNotExist()).andExpect(jsonPath("$[0].soDienThoai").doesNotExist())
                .andExpect(jsonPath("$[0].matKhauHash").doesNotExist()).andExpect(jsonPath("$[0].khachHang").doesNotExist())
                .andExpect(jsonPath("$[0].maKhachHang").doesNotExist()).andExpect(jsonPath("$[0].diaChi").doesNotExist())
                .andExpect(jsonPath("$[0].ngaySinh").doesNotExist());
        mvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, bearer(aToken)))
                .andExpect(jsonPath("$[0].cuaToi").value(true));
        mvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, bearer(bToken)))
                .andExpect(jsonPath("$[0].cuaToi").value(false));
        mvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, bearer(managerToken)))
                .andExpect(jsonPath("$[0].cuaToi").value(false));
        stats(5, 1);
    }
    @Test void F12_invalidJson() throws Exception {
        for (String invalid : List.of("{\"diem\":0}", "{\"diem\":6}", "{\"diem\":3.5}", "{\"diem\":\"5\"}",
                "{\"diem\":null}", "{}", "{\"diem\":true}", "{\"diem\":5,\"noiDung\":123}", "{")) {
            mvc.perform(post(url).header(HttpHeaders.AUTHORIZATION, bearer(aToken))
                    .contentType(MediaType.APPLICATION_JSON).content(invalid))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));
        }
        stats(0, 0);
        String id = createId(aToken, 5);
        update(aToken, id, 0).andExpect(status().isBadRequest());
        stats(5, 1);
    }
    @Test void F13_F14_F15_F16_F17_F18_ownershipAndStatistics() throws Exception {
        String id = createId(aToken, 5);
        update(bToken, id, 1).andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("NOT_FOUND"));
        remove(bToken, id).andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("NOT_FOUND"));
        stats(5, 1);
        ticket(b, phim, gheB, "B", LocalDateTime.now().minusDays(3), TrangThaiSuatChieu.DA_KET_THUC);
        String idB = createId(bToken, 3);
        stats(4, 2);
        update(bToken, idB, 1).andExpect(status().isNoContent()).andExpect(content().string(""));
        stats(3, 2);
        remove(aToken, id).andExpect(status().isNoContent()).andExpect(content().string(""));
        stats(1, 1);
        remove(bToken, idB).andExpect(status().isNoContent());
        stats(0, 0);
        remove(bToken, idB).andExpect(status().isNotFound());
        update(bToken, idB, 5).andExpect(status().isNotFound());
        mvc.perform(get(url)).andExpect(content().json("[]"));
    }
    @Test void F23_htmlContentPreservedAsTextData() throws Exception {
        String html = "<img src=x onerror=alert(1)>";
        mvc.perform(post(url).header(HttpHeaders.AUTHORIZATION, bearer(aToken)).contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(java.util.Map.of("diem", 5, "noiDung", html))))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.noiDung").value(html));
        // Việc trình duyệt không thực thi HTML cần kiểm tra thêm bằng tay.
        mvc.perform(get(url)).andExpect(jsonPath("$[0].noiDung").value(html));
    }

    /** Hai tác vụ cùng sẵn sàng, cùng được mở cổng; Future timeout để phát hiện chờ vô hạn. */
    private <T> List<T> race(Callable<T> first, Callable<T> second) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2, task -> {
            Thread thread = new Thread(task, "review-race-test");
            thread.setDaemon(true);
            return thread;
        });
        CountDownLatch ready = new CountDownLatch(2), start = new CountDownLatch(1);
        try {
            Callable<T> wrapFirst = () -> { ready.countDown(); if (!start.await(10, TimeUnit.SECONDS)) throw new TimeoutException(); return first.call(); };
            Callable<T> wrapSecond = () -> { ready.countDown(); if (!start.await(10, TimeUnit.SECONDS)) throw new TimeoutException(); return second.call(); };
            Future<T> f = pool.submit(wrapFirst), g = pool.submit(wrapSecond);
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();
            return List.of(f.get(15, TimeUnit.SECONDS), g.get(15, TimeUnit.SECONDS));
        } finally {
            start.countDown();
            pool.shutdownNow();
            assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS), "Worker test chưa kết thúc");
        }
    }
    @Test void F21_F28_concurrentDifferentCustomers() throws Exception {
        ticket(b, phim, gheB, "B", LocalDateTime.now().minusDays(3), TrangThaiSuatChieu.DA_KET_THUC);
        List<String> ids = race(() -> createId(aToken, 5), () -> createId(bToken, 3));
        stats(4, 2);
        race(() -> update(aToken, ids.get(0), 1).andExpect(status().isNoContent()).andReturn().getResponse().getStatus(),
                () -> update(bToken, ids.get(1), 3).andExpect(status().isNoContent()).andReturn().getResponse().getStatus());
        stats(2, 2);
    }
    @Test void F22_concurrentSameCustomer() throws Exception {
        List<Integer> statuses = race(this::createOrDuplicate, this::createOrDuplicate);
        assertEquals(List.of(201, 409), statuses.stream().sorted().toList());
        stats(5, 1);
    }
    private int createOrDuplicate() throws Exception {
        var response = create(aToken, 5).andReturn().getResponse();
        int status = response.getStatus();
        if (status == 409) assertEquals("DUPLICATE_RESOURCE", mapper.readTree(response.getContentAsString()).get("error").asString());
        return status;
    }
    @Test void F26_updateMovieAndReview() throws Exception {
        Phim change = newMovie(phim.getMaPhim(), "Tên phim mới");
        race(() -> { movies.capNhatPhim(change); return 200; },
                () -> create(aToken, 5).andExpect(status().isCreated()).andReturn().getResponse().getStatus());
        assertEquals("Tên phim mới", phim.getTenPhim());
        assertSame(phim, phimRepo.findById(phim.getMaPhim()).orElseThrow());
        stats(5, 1);
    }
    @Test void F27_readStatisticsDuringCreateAndDelete() throws Exception {
        // Mỗi response phải quan sát một trong hai trạng thái hợp lệ: (0,0) hoặc (5,1).
        for (int i = 0; i < 5; i++) {
            List<String> result = race(() -> createId(aToken, 5), this::readAndCheckStats);
            race(() -> { update(aToken, result.get(0), 3).andExpect(status().isNoContent()); return "updated"; },
                    () -> readAndCheckStats(5, 1, 3, 1));
            stats(3, 1);
            race(() -> { remove(aToken, result.get(0)).andExpect(status().isNoContent()); return "deleted"; },
                    () -> readAndCheckStats(3, 1, 0, 0));
            stats(0, 0);
        }
    }
    private String readAndCheckStats() throws Exception {
        return readAndCheckStats(0, 0, 5, 1);
    }
    private String readAndCheckStats(double meanA, int countA, double meanB, int countB) throws Exception {
        var json = mapper.readTree(mvc.perform(get("/api/movies/" + phim.getMaPhim()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        double score = json.get("xepHang").asDouble();
        int count = json.get("soLuongDanhGia").asInt();
        assertTrue((count == countA && score == meanA) || (count == countB && score == meanB));
        return "read";
    }
    @Test void F30_readDuringMovieDeactivation() throws Exception {
        createId(aToken, 5);
        List<Integer> values = race(() -> { movies.ngungKinhDoanh(phim.getMaPhim()); return 200; },
                () -> mvc.perform(get(url)).andReturn().getResponse().getStatus());
        assertTrue(values.get(1) == 200 || values.get(1) == 404);
        mvc.perform(get(url)).andExpect(status().isNotFound());
        assertEquals(1, phim.getSoLuongDanhGia());
    }
}
