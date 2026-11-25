package com.ctu.datvephim.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.ctu.datvephim.exception.BookingNotAllowedException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.handler.GlobalExceptionHandler;
import com.ctu.datvephim.model.Ghe;
import com.ctu.datvephim.model.LoaiGhe;
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TrangThaiPhongChieu;
import com.ctu.datvephim.model.TrangThaiSuatChieu;
import com.ctu.datvephim.service.BookingService;
import com.ctu.datvephim.service.SuatChieuService;

/**
 * Kiểm thử API xem trạng thái ghế.
 */
@WebMvcTest(ShowtimeSeatController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class ShowtimeSeatControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private SuatChieuService suatChieuService;
    @MockitoBean
    private BookingService bookingService;
    private SuatChieu suatChieu;
    private Ghe gheThuong;
    private Ghe gheVip;
    @BeforeEach
    void setUp() {
        Phim phim = new Phim(
                "P001",
                "Phim kiểm thử",
                LocalDate.of(2025, 1, 1),
                120,
                "Đạo diễn",
                "Việt Nam",
                "Mô tả",
                null,
                List.of(),
                List.of(),
                true);
        PhongChieu phong = new PhongChieu("PC01","Phòng 1", TrangThaiPhongChieu.HOAT_DONG);

        gheThuong = new Ghe("G01","A1",LoaiGhe.GHE_THUONG,phong,BigDecimal.ZERO);
        gheVip = new Ghe("G02","A2",LoaiGhe.GHE_VIP,phong,new BigDecimal("20000"));
        phong.themGhe(gheThuong);
        phong.themGhe(gheVip);
        suatChieu = new SuatChieu(
                "SC001",
                LocalDateTime.now().plusDays(2),
                LocalDateTime.now().plusDays(2).plusHours(2),
                new BigDecimal("80000"),
                phong,
                TrangThaiSuatChieu.SAP_CHIEU,
                phim);
    }
    @Test
    @DisplayName("B01: Lấy danh sách ghế thành công")
    void b01_layDanhSachGheThanhCong() throws Exception {
        when(suatChieuService.timSuatChieuTheoMa("SC001")).thenReturn(suatChieu);
        when(bookingService.layDanhSachGheConTrong("SC001")).thenReturn(List.of(gheThuong));

        mockMvc.perform(get("/api/showtimes/SC001/seats")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));

        verify(suatChieuService).timSuatChieuTheoMa("SC001");
        verify(bookingService).layDanhSachGheConTrong("SC001");
    }

    @Test
    @DisplayName("B02: Ghế trống hiển thị đúng")
    void b02_gheTrongHienThiDung() throws Exception {

        when(suatChieuService.timSuatChieuTheoMa("SC001")).thenReturn(suatChieu);

        when(bookingService.layDanhSachGheConTrong("SC001")).thenReturn(List.of(gheThuong, gheVip));

        mockMvc.perform(get("/api/showtimes/SC001/seats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].maGhe").value("G01"))
                .andExpect(jsonPath("$[0].soGhe").value("A1"))
                .andExpect(jsonPath("$[0].loaiGhe").value("GHE_THUONG"))
                .andExpect(jsonPath("$[0].giaVeDuKien").value(80000))
                .andExpect(jsonPath("$[0].trangThai").value("TRONG"))
                .andExpect(jsonPath("$[1].giaVeDuKien").value(100000))
                .andExpect(jsonPath("$[1].trangThai").value("TRONG"));
    }

    @Test
    @DisplayName("B03: Ghế đã đặt hiển thị đúng")
    void b03_gheDaDatHienThiDung() throws Exception {

        when(suatChieuService.timSuatChieuTheoMa("SC001")).thenReturn(suatChieu);

        // Chỉ G01 còn trống, G02 được xem là đã đặt.
        when(bookingService.layDanhSachGheConTrong("SC001")).thenReturn(List.of(gheThuong));

        mockMvc.perform(get("/api/showtimes/SC001/seats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[1].maGhe").value("G02"))
                .andExpect(jsonPath("$[1].trangThai").value("DA_DAT"));
    }

    @Test
    @DisplayName("B04: Suất chiếu không tồn tại trả HTTP 404")
    void b04_suatChieuKhongTonTaiTra404() throws Exception {

        when(suatChieuService.timSuatChieuTheoMa("SC999")).thenThrow(
                        new EntityNotFoundException("Không tìm thấy suất chiếu SC999"));

        mockMvc.perform(get("/api/showtimes/SC999/seats"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));
    }

    @Test
    @DisplayName("Suất chiếu không đủ điều kiện đặt vé trả HTTP 409")
    void suatChieuKhongDuDieuKienTra409() throws Exception {

        when(suatChieuService.timSuatChieuTheoMa("SC001")).thenReturn(suatChieu);

        when(bookingService.layDanhSachGheConTrong("SC001"))
                .thenThrow(new BookingNotAllowedException("Suất chiếu không còn điều kiện đặt vé"));

        mockMvc.perform(get("/api/showtimes/SC001/seats"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("BOOKING_NOT_ALLOWED"));
    }
}