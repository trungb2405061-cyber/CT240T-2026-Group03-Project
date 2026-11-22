package com.ctu.datvephim.integration;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.testutil.CatalogTestFixture;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class CatalogApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    @Qualifier("phimRepository")
    private IGenericRepository<Phim, String> phimRepo;

    @Autowired
    @Qualifier("phongChieuRepository")
    private IGenericRepository<PhongChieu, String> phongRepo;

    @Autowired
    @Qualifier("suatChieuRepository")
    private IGenericRepository<SuatChieu, String> suatRepo;

    @BeforeEach
    void setUp() throws Exception {
        CatalogTestFixture.reset(phimRepo, phongRepo, suatRepo);
        CatalogTestFixture.napDuLieu(phimRepo, phongRepo, suatRepo);
    }

    @Test
    void i01_layDanhSachPhimDangKinhDoanh() throws Exception {
        mockMvc.perform(get("/api/movies")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void i02_timKiemPhimKhongCongKhaiPhimNgung() throws Exception {
        mockMvc.perform(get("/api/movies").param("keyword", "AVATAR"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].maPhim").value("P001"));
    }

    @Test
    void i03_chiTietPhimKhongCongKhaiTra404() throws Exception {
        mockMvc.perform(get("/api/movies/P003"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error").value("NOT_FOUND"));
        mockMvc.perform(get("/api/movies/P999")).andExpect(status().isNotFound());
    }

    @Test
    void i04_suatChieuTheoThoiGian() throws Exception {
        mockMvc.perform(get("/api/showtimes/available"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(3))
            .andExpect(jsonPath("$[0].maSuatChieu").value("SC003"))
            .andExpect(jsonPath("$[1].maSuatChieu").value("SC001"))
            .andExpect(jsonPath("$[2].maSuatChieu").value("SC002"));
    }

    @Test
    void i05_suatChieuTheoGia() throws Exception {
        mockMvc.perform(get("/api/showtimes/available").param("sort", "price"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].maSuatChieu").value("SC002"))
            .andExpect(jsonPath("$[1].maSuatChieu").value("SC003"))
            .andExpect(jsonPath("$[2].maSuatChieu").value("SC001"));
    }

    @Test
    void i06_laySuatChieuTheoMotPhim() throws Exception {
        mockMvc.perform(get("/api/movies/P001/showtimes").param("sort", "price"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].maSuatChieu").value("SC002"))
            .andExpect(jsonPath("$[1].maSuatChieu").value("SC001"));
    }

    @Test
    void i07_chiTietSuatHopLeVaKhongHopLe() throws Exception {
        mockMvc.perform(get("/api/showtimes/SC001"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.maSuatChieu").value("SC001"))
            .andExpect(jsonPath("$.maPhim").value("P001"));
        mockMvc.perform(get("/api/showtimes/SC004")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/showtimes/SC005")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/showtimes/SC006")).andExpect(status().isNotFound());
    }

    @Test
    void i08_thamSoKhongHopLeTra400() throws Exception {
        mockMvc.perform(get("/api/movies").param("keyword", ""))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));
        mockMvc.perform(get("/api/showtimes/available").param("sort", "abc"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void i09_kiemTraRepositoryDungChung() throws Exception {
        Phim phim = phimRepo.findById("P001").orElseThrow();
        SuatChieu suat = suatRepo.findById("SC001").orElseThrow();
        assertSame(phim, suat.getPhim());
        mockMvc.perform(get("/api/movies/P001"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.tenPhim").value("Avatar"));
        mockMvc.perform(get("/api/showtimes/SC001"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.tenPhim").value("Avatar"));
    }
}
