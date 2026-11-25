package com.ctu.datvephim.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.ValidationException;
import com.ctu.datvephim.exception.handler.GlobalExceptionHandler;
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TrangThaiPhongChieu;
import com.ctu.datvephim.pattern.strategy.SapXepSuatChieuStrategy;
import com.ctu.datvephim.service.SuatChieuService;
import com.ctu.datvephim.testutil.CatalogTestFixture;

@WebMvcTest(MovieShowtimeController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class MovieShowtimeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SuatChieuService service;

    private SuatChieu sc001;
    private SuatChieu sc002;

    @BeforeEach
    void setUp() {
        Phim p1 = CatalogTestFixture.taoPhim("P001", "Avatar", true);
        PhongChieu pc1 = new PhongChieu("PC01", "Phòng 1", TrangThaiPhongChieu.HOAT_DONG);
        LocalDateTime moc = LocalDateTime.now();
        sc001 = CatalogTestFixture.taoSuat("SC001", p1, pc1, moc.plusDays(2), "80000");
        sc002 = CatalogTestFixture.taoSuat("SC002", p1, pc1, moc.plusDays(3), "60000");
    }

    private void giaLapTheoPhim() throws EntityNotFoundException, ValidationException {

        when(service.laySuatChieuCoTheDatVeTheoPhim(eq("P001"), any(SapXepSuatChieuStrategy.class))).thenAnswer(inv -> {
                SapXepSuatChieuStrategy strategy = inv.getArgument(1);
                return strategy.sapXep(List.of(sc001, sc002));
            });
    }

    @Test
    void p01_laySuatChieuTheoPhimThanhCong() throws Exception {
        giaLapTheoPhim();
        mockMvc.perform(get("/api/movies/P001/showtimes"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].maSuatChieu").value("SC001"))
            .andExpect(jsonPath("$[1].maSuatChieu").value("SC002"));
    }

    @Test
    void p02_sapXepTheoGia() throws Exception {
        giaLapTheoPhim();
        mockMvc.perform(get("/api/movies/P001/showtimes").param("sort", "price"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].maSuatChieu").value("SC002"))
            .andExpect(jsonPath("$[1].maSuatChieu").value("SC001"));
    }

    @Test
    void p03_sortSaiTra400() throws Exception {
        mockMvc.perform(get("/api/movies/P001/showtimes").param("sort", "abc"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));
    }

    @Test
    void p04_phimKhongTonTaiTra404() throws Exception {
        when(service.laySuatChieuCoTheDatVeTheoPhim(eq("P999"), any(SapXepSuatChieuStrategy.class)))
            .thenThrow(new EntityNotFoundException("Không tìm thấy phim P999"));
        mockMvc.perform(get("/api/movies/P999/showtimes"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error").value("NOT_FOUND"));
    }

    @Test
    void p05_phimHopLeKhongCoSuatTraMangRong() throws Exception {
        when(service.laySuatChieuCoTheDatVeTheoPhim(eq("P001"), any(SapXepSuatChieuStrategy.class))).thenReturn(List.of());
        mockMvc.perform(get("/api/movies/P001/showtimes")).andExpect(status().isOk()).andExpect(content().json("[]"));
    }
}
