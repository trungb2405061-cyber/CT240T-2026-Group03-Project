package com.ctu.datvephim.controller;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.ctu.datvephim.exception.BookingNotAllowedException;
import com.ctu.datvephim.exception.SeatUnavailableException;
import com.ctu.datvephim.exception.handler.GlobalExceptionHandler;
import com.ctu.datvephim.model.Ghe;
import com.ctu.datvephim.model.HoaDon;
import com.ctu.datvephim.model.KhachHang;
import com.ctu.datvephim.model.LoaiGhe;
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TrangThaiHoaDon;
import com.ctu.datvephim.model.TrangThaiPhongChieu;
import com.ctu.datvephim.model.TrangThaiSuatChieu;
import com.ctu.datvephim.model.TrangThaiTaiKhoan;
import com.ctu.datvephim.model.VeXemPhim;
import com.ctu.datvephim.security.CurrentUserService;
import com.ctu.datvephim.service.BookingService;

/**
 * Kiểm thử API tạo đơn đặt vé.
 */
@WebMvcTest(BookingController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class BookingControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private BookingService bookingService;
    @MockitoBean
    private CurrentUserService currentUserService;
    private KhachHang khachHang;
    private SuatChieu suatChieu;
    private Ghe gheThuong;
    private Ghe gheVip;

    @BeforeEach
    void setUp() {
        khachHang = new KhachHang(
                "KH001",
                "hash",
                TrangThaiTaiKhoan.HOAT_DONG,
                "Nguyen Van A",
                "a@example.com",
                "0912345678",
                LocalDate.of(2000, 1, 1),
                "Can Tho",
                "Nam");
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

        PhongChieu phong = new PhongChieu(
                "PC01",
                "Phòng 1",
                TrangThaiPhongChieu.HOAT_DONG
        );
        gheThuong = new Ghe(
                "G01",
                "A1",
                LoaiGhe.GHE_THUONG,
                phong,
                BigDecimal.ZERO
        );
        gheVip = new Ghe(
                "G02",
                "A2",
                LoaiGhe.GHE_VIP,
                phong,
                new BigDecimal("20000")
        );
        phong.themGhe(gheThuong);
        phong.themGhe(gheVip);
        suatChieu = new SuatChieu(
                "SC001",
                LocalDateTime.now().plusDays(2),
                LocalDateTime.now().plusDays(2).plusHours(2),
                new BigDecimal("80000"),
                phong,
                TrangThaiSuatChieu.SAP_CHIEU,
                phim
        );
        when(currentUserService.layKhachHangHienTai()).thenReturn(khachHang);
    }

    @Test
    @DisplayName("B07: Đặt một ghế thành công")
    void b07_datMotGheThanhCong() throws Exception {

        HoaDon hoaDon = taoHoaDon("HD001", gheThuong);
        when(bookingService.taoDonDatVe(eq(khachHang),eq("SC001"),anyList())).thenReturn(hoaDon);
        mockMvc.perform( post("/api/bookings").contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "maSuatChieu": "SC001",
                                      "danhSachMaGhe": ["G01"]
                                    }
                                    """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.maDon").value("HD001"))
                .andExpect(jsonPath("$.maSuatChieu").value("SC001"))
                .andExpect(jsonPath("$.maKhachHang").value("KH001"))
                .andExpect(jsonPath("$.trangThai").value("CHUA_THANH_TOAN"))
                .andExpect(jsonPath("$.danhSachVe.length()").value(1))
                .andExpect(jsonPath("$.danhSachVe[0].maGhe").value("G01"));
        verify(bookingService).taoDonDatVe(eq(khachHang),eq("SC001"),eq(List.of("G01")));
    }

    @Test
    @DisplayName("B08: Đặt nhiều ghế thành công")
    void b08_datNhieuGheThanhCong() throws Exception {
        HoaDon hoaDon = taoHoaDon("HD002",gheThuong,gheVip);

        when(bookingService.taoDonDatVe(eq(khachHang),eq("SC001"),anyList())).thenReturn(hoaDon);

        mockMvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "maSuatChieu": "SC001",
                                      "danhSachMaGhe": ["G01", "G02"]
                                    }
                                    """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.danhSachVe.length()").value(2));
    }

    @Test
    @DisplayName("B09: Danh sách ghế rỗng trả HTTP 400")
    void b09_danhSachGheRongTra400() throws Exception {
        mockMvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "maSuatChieu": "SC001",
                                      "danhSachMaGhe": []
                                    }
                                    """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));

        // Dữ liệu sai nên không được gọi Service.
        verifyNoInteractions(
                bookingService,
                currentUserService);
    }

    @Test
    @DisplayName("B10: Mã ghế bị trùng trả HTTP 400")
    void b10_maGheTrungTra400() throws Exception {
        mockMvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "maSuatChieu": "SC001",
                                      "danhSachMaGhe": ["G01", " G01 "]
                                    }
                                    """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));
        verifyNoInteractions(bookingService,currentUserService);
    }

    @Test
    @DisplayName("B11: Ghế đã đặt trả HTTP 409")
    void b11_gheDaDatTra409() throws Exception {
        when(bookingService.taoDonDatVe(eq(khachHang),eq("SC001"),anyList())).thenThrow(
                new SeatUnavailableException("Ghế G01 đã được đặt"));
        mockMvc.perform(post("/api/bookings") .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "maSuatChieu": "SC001",
                                      "danhSachMaGhe": ["G01"]
                                    }
                                    """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("SEAT_UNAVAILABLE"));
    }

    @Test
    @DisplayName("B12: Tổng tiền tính cả phụ phí ghế")
    void b12_tongTienTinhCaPhuPhi() throws Exception {

        HoaDon hoaDon = taoHoaDon("HD003",gheThuong,gheVip);

        when(bookingService.taoDonDatVe(eq(khachHang),eq("SC001"),anyList())).thenReturn(hoaDon);

        mockMvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "maSuatChieu": "SC001",
                                      "danhSachMaGhe": ["G01", "G02"]
                                    }
                                    """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.danhSachVe[0].giaVe").value(80000))
                .andExpect(jsonPath("$.danhSachVe[1].giaVe").value(100000))
                .andExpect(jsonPath("$.tongTien").value(180000));
    }

    @Test
    @DisplayName("Mã suất chiếu rỗng trả HTTP 400")
    void maSuatChieuRongTra400() throws Exception {
        mockMvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "maSuatChieu": "  ",
                                      "danhSachMaGhe": ["G01"]
                                    }
                                    """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));

        verify(bookingService, never()).taoDonDatVe(eq(khachHang),eq(""),anyList());
    }

    @Test
    @DisplayName("Suất chiếu không đủ điều kiện đặt vé trả HTTP 409")
    void bookingNotAllowedTra409() throws Exception {

        when(bookingService.taoDonDatVe(eq(khachHang),eq("SC001"),anyList())).thenThrow(
                new BookingNotAllowedException("Suất chiếu không còn cho phép đặt vé")
        );

        mockMvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "maSuatChieu": "SC001",
                                      "danhSachMaGhe": ["G01"]
                                    }
                                    """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("BOOKING_NOT_ALLOWED"));
    }

    /**
     * Tạo hóa đơn giả lập để kiểm thử Response DTO.
     *
     * @param maHoaDon mã hóa đơn
     * @param danhSachGhe danh sách ghế
     * @return hóa đơn kiểm thử
     */
    private HoaDon taoHoaDon(
            String maHoaDon,
            Ghe... danhSachGhe) {
        HoaDon hoaDon = new HoaDon( maHoaDon, LocalDateTime.now(),khachHang,TrangThaiHoaDon.CHUA_THANH_TOAN);

        int dem = 1;
        for (Ghe ghe : danhSachGhe) {
            BigDecimal giaVe =suatChieu.getGiaVe().add(ghe.getPhuPhi());

            VeXemPhim ve = new VeXemPhim("VE" + dem++,suatChieu, ghe,LocalDateTime.now(),khachHang,giaVe);
            hoaDon.themVe(ve);
        }
        return hoaDon;
    }
}