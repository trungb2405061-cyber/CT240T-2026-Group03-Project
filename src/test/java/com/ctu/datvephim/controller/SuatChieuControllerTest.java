package com.ctu.datvephim.controller;

import static org.mockito.ArgumentMatchers.any;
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
import com.ctu.datvephim.exception.handler.GlobalExceptionHandler;
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TrangThaiPhongChieu;
import com.ctu.datvephim.pattern.strategy.SapXepSuatChieuStrategy;
import com.ctu.datvephim.service.SuatChieuService;
import com.ctu.datvephim.testutil.CatalogTestFixture;

@WebMvcTest(SuatChieuController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class SuatChieuControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SuatChieuService service;

    private SuatChieu sc001;
    private SuatChieu sc002;
    private SuatChieu sc003;

    @BeforeEach
    void setUp() {
        Phim p1 = CatalogTestFixture.taoPhim("P001", "Avatar", true);
        Phim p2 = CatalogTestFixture.taoPhim("P002", "Avengers", true);

        PhongChieu pc1 = new PhongChieu("PC01", "Phòng 1", TrangThaiPhongChieu.HOAT_DONG);
        LocalDateTime moc = LocalDateTime.now();

        sc001 = CatalogTestFixture.taoSuat("SC001", p1, pc1, moc.plusDays(2), "80000");
        sc002 = CatalogTestFixture.taoSuat("SC002", p1, pc1, moc.plusDays(3), "60000");
        sc003 = CatalogTestFixture.taoSuat("SC003", p2, pc1, moc.plusDays(1), "70000");
    }

    private void giaLapDanhSachSuatChieu() {
        when(service.laySuatChieuCoTheDatVe(any(SapXepSuatChieuStrategy.class))).thenAnswer(inv -> {
                SapXepSuatChieuStrategy strategy = inv.getArgument(0);
                return strategy.sapXep(List.of(sc001, sc002, sc003));
            });
    }

    @Test
    void s01_danhSachMacDinhTheoThoiGian() throws Exception {
        giaLapDanhSachSuatChieu();
        mockMvc.perform(get("/api/showtimes/available"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(3))
            .andExpect(jsonPath("$[0].maSuatChieu").value("SC003"))
            .andExpect(jsonPath("$[1].maSuatChieu").value("SC001"))
            .andExpect(jsonPath("$[2].maSuatChieu").value("SC002"));
    }

    @Test
    void s02_sapXepTheoGiaTangDan() throws Exception {
        giaLapDanhSachSuatChieu();
        mockMvc.perform(get("/api/showtimes/available").param("sort", "price"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].maSuatChieu").value("SC002"))
            .andExpect(jsonPath("$[1].maSuatChieu").value("SC003"))
            .andExpect(jsonPath("$[2].maSuatChieu").value("SC001"));
    }

    @Test
    void s03_sortKhongHopLeTra400() throws Exception {
        mockMvc.perform(get("/api/showtimes/available").param("sort", "abc"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));
    }

    @Test
    void s04_sortRongTra400() throws Exception {
        mockMvc.perform(get("/api/showtimes/available").param("sort", "")).andExpect(status().isBadRequest());
    }

    @Test
    void s05_sortKhongPhanBietHoaThuong() throws Exception {
        giaLapDanhSachSuatChieu();
        mockMvc.perform(get("/api/showtimes/available").param("sort", " PRICE "))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].maSuatChieu").value("SC002"));
    }

    @Test
    void s06_danhSachRongTra200() throws Exception {
        when(service.laySuatChieuCoTheDatVe(any(SapXepSuatChieuStrategy.class))).thenReturn(List.of());
        mockMvc.perform(get("/api/showtimes/available")).andExpect(status().isOk()).andExpect(content().json("[]"));
    }

    @Test
    void s07_chiTietSuatChieuThanhCong() throws Exception {
        when(service.timSuatChieuCoTheDatVeTheoMa("SC001")).thenReturn(sc001);
        mockMvc.perform(get("/api/showtimes/SC001"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.maSuatChieu").value("SC001"))
            .andExpect(jsonPath("$.maPhim").value("P001"))
            .andExpect(jsonPath("$.maPhongChieu").value("PC01"))
            .andExpect(jsonPath("$.giaVeCoBan").value(80000))
            .andExpect(jsonPath("$.trangThai").value("SAP_CHIEU"));
    }

    @Test
    void s08_chiTietSuatKhongHopLeTra404() throws Exception {
        when(service.timSuatChieuCoTheDatVeTheoMa("SC004")).thenThrow(new EntityNotFoundException("Suất chiếu không còn điều kiện đặt vé"));
        mockMvc.perform(get("/api/showtimes/SC004"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error").value("NOT_FOUND"));
    }
}
