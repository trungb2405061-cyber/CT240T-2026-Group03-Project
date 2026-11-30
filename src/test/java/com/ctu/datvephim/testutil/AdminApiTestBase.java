package com.ctu.datvephim.testutil;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.service.AuthService;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Lớp dùng chung cho các test REST API quản lý (Bước V – Thành viên 2).
 * Mỗi test tự sinh mã ngẫu nhiên để không đụng dữ liệu của test khác.
 */
public abstract class AdminApiTestBase {

    @Autowired protected MockMvc mockMvc;
    @Autowired protected ObjectMapper objectMapper;
    @Autowired protected AuthService authService;

    @Autowired
    @Qualifier("phimRepository")
    protected IGenericRepository<Phim, String> phimRepo;

    // ---------- Dữ liệu ngẫu nhiên ----------

    protected static String ma(String tienTo) {
        return tienTo + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    protected static String soDienThoai() {
        return "09" + String.format("%08d", ThreadLocalRandom.current().nextInt(100_000_000));
    }

    /** Một mốc giờ chắc chắn ở tương lai. */
    protected static LocalDateTime gioChieu(int soNgayNua) {
        return LocalDateTime.now().plusDays(soNgayNua).withSecond(0).withNano(0);
    }

    // ---------- Tài khoản ----------

    protected String tokenQuanLy() throws Exception {
        String s = UUID.randomUUID().toString().substring(0, 8);
        String email = "ql." + s + "@example.com";
        authService.taoQuanLy("QL-" + s, "QuanLy123!", "Quan Ly Test", email,
                soDienThoai(), LocalDate.of(1995, 1, 1), "Can Tho", "Nam");
        return dangNhap(email, "QuanLy123!");
    }

    protected String tokenKhachHang() throws Exception {
        String email = "kh." + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        Map<String, Object> body = Map.of(
                "hoTen", "Khach Hang Test",
                "email", email,
                "matKhau", "MatKhau123!",
                "soDienThoai", soDienThoai(),
                "ngaySinh", "2004-05-15",
                "diaChi", "Can Tho",
                "gioiTinh", "Nam");
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated());
        return dangNhap(email, "MatKhau123!");
    }

    private String dangNhap(String email, String matKhau) throws Exception {
        MvcResult r = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "matKhau", matKhau))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).get("accessToken").asString();
    }

    // ---------- Gọi API ----------

    protected ResultActions guiGet(String url, String token) throws Exception {
        return mockMvc.perform(get(url).header(AUTHORIZATION, "Bearer " + token));
    }

    protected ResultActions guiPost(String url, String token, Object body) throws Exception {
        return mockMvc.perform(post(url).header(AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body == null ? Map.of() : body)));
    }

    protected ResultActions guiPut(String url, String token, Object body) throws Exception {
        return mockMvc.perform(put(url).header(AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)));
    }

    protected ResultActions guiDelete(String url, String token) throws Exception {
        return mockMvc.perform(delete(url).header(AUTHORIZATION, "Bearer " + token));
    }

    protected JsonNode json(ResultActions ra) throws Exception {
        return json(ra.andReturn());
    }

    protected JsonNode json(MvcResult r) throws Exception {
        return objectMapper.readTree(r.getResponse().getContentAsString());
    }

    // ---------- Dữ liệu nghiệp vụ ----------

    /** Phim 120 phút. Lưu thẳng vào Repository dùng chung (giống CatalogTestFixture). */
    protected void taoPhim(String maPhim, boolean dangKinhDoanh) throws Exception {
        phimRepo.save(maPhim, CatalogTestFixture.taoPhim(maPhim, "Phim " + maPhim, dangKinhDoanh));
    }

    protected ResultActions themGhe(String token, String maPhong, String maGhe, int phuPhi) throws Exception {
        return guiPost("/api/admin/rooms/" + maPhong + "/seats", token,
                Map.of("maGhe", maGhe, "soGhe", maGhe, "loaiGhe", "GHE_THUONG", "phuPhi", phuPhi));
    }

    /** Tạo phòng HOAT_DONG và thêm soGhe ghế G1..Gn (phụ phí 0). */
    protected void taoPhongCoGhe(String token, String maPhong, int soGhe) throws Exception {
        guiPost("/api/admin/rooms", token,
                Map.of("maPhongChieu", maPhong, "tenPhongChieu", "Phong " + maPhong))
                .andExpect(status().isCreated());
        for (int i = 1; i <= soGhe; i++) {
            themGhe(token, maPhong, "G" + i, 0).andExpect(status().isCreated());
        }
    }

    /** Suất chiếu kéo dài 150 phút (phim mẫu 120 phút). */
    protected ResultActions taoSuat(String token, String maSuat, String maPhim, String maPhong,
                                    LocalDateTime batDau, int giaVe) throws Exception {
        return guiPost("/api/admin/showtimes", token, Map.of(
                "maSuatChieu", maSuat,
                "maPhim", maPhim,
                "maPhongChieu", maPhong,
                "thoiGianBatDau", batDau.toString(),
                "thoiGianKetThuc", batDau.plusMinutes(150).toString(),
                "giaVeCoBan", giaVe));
    }

    protected MvcResult datVe(String tokenKhach, String maSuat, String... maGhe) throws Exception {
        return guiPost("/api/bookings", tokenKhach,
                Map.of("maSuatChieu", maSuat, "danhSachMaGhe", List.of(maGhe))).andReturn();
    }

    /**
     * Tạo sẵn: phim, phòng có soGhe ghế, suất chiếu SAP_CHIEU. Trả về mã suất chiếu.
     */
    protected String taoBoiCanh(String tokenQl, String maPhong, int soGhe, int giaVe) throws Exception {
        String maPhim = ma("P");
        taoPhim(maPhim, true);
        taoPhongCoGhe(tokenQl, maPhong, soGhe);
        String maSuat = ma("SC");
        taoSuat(tokenQl, maSuat, maPhim, maPhong, gioChieu(3), giaVe).andExpect(status().isCreated());
        return maSuat;
    }

    // ---------- Chạy đồng thời ----------

    /**
     * Cho nhiều việc "xuất phát cùng lúc" bằng CountDownLatch, có timeout để không treo vô hạn.
     */
    protected <T> List<T> chayDongThoi(List<Callable<T>> cacViec) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(cacViec.size());
        CountDownLatch sanSang = new CountDownLatch(cacViec.size());
        CountDownLatch xuatPhat = new CountDownLatch(1);
        try {
            List<Future<T>> cacKetQua = new ArrayList<>();
            for (Callable<T> viec : cacViec) {
                cacKetQua.add(pool.submit(() -> {
                    sanSang.countDown();
                    xuatPhat.await();
                    return viec.call();
                }));
            }
            assertTrue(sanSang.await(5, TimeUnit.SECONDS), "Các luồng không sẵn sàng kịp");
            xuatPhat.countDown();

            List<T> ketQua = new ArrayList<>();
            for (Future<T> f : cacKetQua) {
                ketQua.add(f.get(20, TimeUnit.SECONDS));
            }
            return ketQua;
        } finally {
            pool.shutdownNow();
        }
    }
}