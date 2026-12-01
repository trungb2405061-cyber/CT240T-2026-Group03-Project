package com.ctu.datvephim.controller;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.handler.GlobalExceptionHandler;
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.TheLoai;
import com.ctu.datvephim.service.MovieService;

@WebMvcTest(AdminMovieController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
@DisplayName("AdminMovieController – MVC Slice & Validation Tests")
class AdminMovieControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MovieService movieService;

    private static Phim taoPhimMau(String ma, String ten, boolean dangKinhDoanh, byte[] hinhAnh) {
        Phim phim = new Phim(
                ma,
                ten,
                LocalDate.of(2026, 1, 15),
                120,
                "Nguyen Van A",
                "Viet Nam",
                "Mo ta phim",
                hinhAnh,
                List.of(new TheLoai("TL01", "Hanh dong", "Phim hanh dong")),
                List.of("Dien vien A", "Dien vien B"),
                dangKinhDoanh);
        phim.capNhatThongKeDanhGia(4.5, 10);
        return phim;
    }

    @Test
    @DisplayName("D05: GET /api/admin/movies gọi layTatCaPhim() và trả cả phim ngừng kinh doanh")
    void d05_layTatCaPhim_traCaDangVaNgungKinhDoanh() throws Exception {
        Phim p1 = taoPhimMau("P001", "Phim Dang Chieu", true, null);
        Phim p2 = taoPhimMau("P002", "Phim Da Ngung", false, null);
        when(movieService.layTatCaPhim()).thenReturn(List.of(p1, p2));

        mockMvc.perform(get("/api/admin/movies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].maPhim").value("P001"))
                .andExpect(jsonPath("$[0].dangKinhDoanh").value(true))
                .andExpect(jsonPath("$[0].theLoai[0].maTheLoai").value("TL01"))
                .andExpect(jsonPath("$[0].theLoai[0].tenTheLoai").value("Hanh dong"))
                .andExpect(jsonPath("$[0].xepHang").value(4.5))
                .andExpect(jsonPath("$[0].soLuongDanhGia").value(10))
                .andExpect(jsonPath("$[1].maPhim").value("P002"))
                .andExpect(jsonPath("$[1].dangKinhDoanh").value(false));

        verify(movieService).layTatCaPhim();
    }

    @Test
    @DisplayName("GET /api/admin/movies/{maPhim} trả 200 cho phim ngừng kinh doanh và 404 khi không tồn tại")
    void layChiTietPhim_tonTaiVaKhongTonTai() throws Exception {
        Phim phimNgung = taoPhimMau("P002", "Phim Da Ngung", false, null);
        when(movieService.timPhimTheoMa("P002")).thenReturn(phimNgung);
        when(movieService.timPhimTheoMa("P999")).thenThrow(new EntityNotFoundException("Không tìm thấy phim"));

        mockMvc.perform(get("/api/admin/movies/P002"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maPhim").value("P002"))
                .andExpect(jsonPath("$.dangKinhDoanh").value(false));

        mockMvc.perform(get("/api/admin/movies/P999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));
    }

    @Test
    @DisplayName("D06: POST /api/admin/movies hợp lệ -> HTTP 201 và dangKinhDoanh=true")
    void d06_themPhimHopLe_tra201() throws Exception {
        String body = """
                {
                  "maPhim": "P003",
                  "tenPhim": "Hanh Trinh Moi",
                  "ngayPhatHanh": "2026-01-15",
                  "thoiLuong": 120,
                  "tenDaoDien": "Nguyen Van A",
                  "quocGia": "Viet Nam",
                  "moTa": "Mot bo phim phieu luu.",
                  "theLoai": [
                    { "maTheLoai": "TL03", "tenTheLoai": "Phieu luu", "moTa": "" }
                  ],
                  "dienVien": ["Dien vien A", "Dien vien B"]
                }
                """;

        mockMvc.perform(post("/api/admin/movies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.maPhim").value("P003"))
                .andExpect(jsonPath("$.tenPhim").value("Hanh Trinh Moi"))
                .andExpect(jsonPath("$.thoiLuong").value(120))
                .andExpect(jsonPath("$.dangKinhDoanh").value(true))
                .andExpect(jsonPath("$.xepHang").value(0.0))
                .andExpect(jsonPath("$.soLuongDanhGia").value(0))
                .andExpect(jsonPath("$.theLoai[0].maTheLoai").value("TL03"))
                .andExpect(jsonPath("$.dienVien.length()").value(2));

        ArgumentCaptor<Phim> captor = ArgumentCaptor.forClass(Phim.class);
        verify(movieService).themPhim(captor.capture());
        assertEquals("P003", captor.getValue().getMaPhim());
        assertTrue(captor.getValue().isDangKinhDoanh());
    }

    @Test
    @DisplayName("D07: POST /api/admin/movies trùng mã -> HTTP 409 DUPLICATE_RESOURCE")
    void d07_themPhimTrungMa_tra409() throws Exception {
        doThrow(new DuplicateKeyException("Mã phim P003 đã tồn tại!"))
                .when(movieService).themPhim(any(Phim.class));

        String body = """
                {
                  "maPhim": "P003",
                  "tenPhim": "Phim Trung",
                  "ngayPhatHanh": "2026-01-15",
                  "thoiLuong": 110,
                  "tenDaoDien": "Dao dien",
                  "quocGia": "Viet Nam",
                  "moTa": "",
                  "theLoai": [],
                  "dienVien": []
                }
                """;

        mockMvc.perform(post("/api/admin/movies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("DUPLICATE_RESOURCE"));
    }

    @Test
    @DisplayName("D08: POST /api/admin/movies sai dữ liệu -> HTTP 400 INVALID_PARAMETER")
    void d08_themPhimSaiDuLieu_tra400() throws Exception {
        // Thời lượng <= 0
        mockMvc.perform(post("/api/admin/movies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "maPhim": "P004",
                                  "tenPhim": "Phim Loi",
                                  "ngayPhatHanh": "2026-01-15",
                                  "thoiLuong": 0,
                                  "tenDaoDien": "Dao dien",
                                  "quocGia": "Viet Nam"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));

        // Thể loại thiếu tên
        mockMvc.perform(post("/api/admin/movies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "maPhim": "P004",
                                  "tenPhim": "Phim Loi",
                                  "ngayPhatHanh": "2026-01-15",
                                  "thoiLuong": 100,
                                  "tenDaoDien": "Dao dien",
                                  "quocGia": "Viet Nam",
                                  "theLoai": [{"maTheLoai": "TL01", "tenTheLoai": "  "}]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));

        // Diễn viên chứa phần tử rỗng
        mockMvc.perform(post("/api/admin/movies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "maPhim": "P004",
                                  "tenPhim": "Phim Loi",
                                  "ngayPhatHanh": "2026-01-15",
                                  "thoiLuong": 100,
                                  "tenDaoDien": "Dao dien",
                                  "quocGia": "Viet Nam",
                                  "dienVien": ["Dien vien A", " "]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));

        verifyNoInteractions(movieService);
    }

    @Test
    @DisplayName("D09: PUT /api/admin/movies/{maPhim} giữ nguyên hinhAnh hiện có và trả HTTP 200")
    void d09_capNhatPhimGiuNguyenHinhAnh_tra200() throws Exception {
        byte[] posterCu = new byte[] { 10, 20, 30, 40 };
        Phim hienTai = taoPhimMau("P001", "Ten Cu", true, posterCu);
        Phim sauCapNhat = taoPhimMau("P001", "Ten Moi", true, posterCu);
        when(movieService.timPhimTheoMa("P001")).thenReturn(hienTai, sauCapNhat);

        String body = """
                {
                  "tenPhim": "Ten Moi",
                  "ngayPhatHanh": "2026-02-20",
                  "thoiLuong": 125,
                  "tenDaoDien": "Dao Dien Moi",
                  "quocGia": "Nhat Ban",
                  "moTa": "Mo ta moi",
                  "theLoai": [{"maTheLoai": "TL02", "tenTheLoai": "Tam ly", "moTa": ""}],
                  "dienVien": ["Dien vien X"]
                }
                """;

        mockMvc.perform(put("/api/admin/movies/P001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maPhim").value("P001"))
                .andExpect(jsonPath("$.tenPhim").value("Ten Moi"));

        ArgumentCaptor<Phim> captor = ArgumentCaptor.forClass(Phim.class);
        verify(movieService).capNhatPhim(captor.capture());
        assertArrayEquals(posterCu, captor.getValue().getHinhAnh());
    }

    @Test
    @DisplayName("D10 & D11 & D14: IllegalStateException từ MovieService ánh xạ sang 409 ADMIN_OPERATION_NOT_ALLOWED")
    void loiNghiepVuService_anhXa409AdminOperationNotAllowed() throws Exception {
        Phim hienTai = taoPhimMau("P001", "Phim", true, null);
        when(movieService.timPhimTheoMa("P001")).thenReturn(hienTai);
        doThrow(new IllegalStateException("Không thể thay đổi thời lượng phim"))
                .when(movieService).capNhatPhim(any(Phim.class));
        doThrow(new IllegalStateException("Không thể ngừng kinh doanh phim"))
                .when(movieService).ngungKinhDoanh("P001");
        doThrow(new IllegalStateException("Phim đã đang kinh doanh"))
                .when(movieService).moKinhDoanh("P001");

        String updateBody = """
                {
                  "tenPhim": "Phim",
                  "ngayPhatHanh": "2026-01-15",
                  "thoiLuong": 150,
                  "tenDaoDien": "Nguyen Van A",
                  "quocGia": "Viet Nam"
                }
                """;

        mockMvc.perform(put("/api/admin/movies/P001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ADMIN_OPERATION_NOT_ALLOWED"));

        mockMvc.perform(post("/api/admin/movies/P001/deactivate"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ADMIN_OPERATION_NOT_ALLOWED"));

        mockMvc.perform(post("/api/admin/movies/P001/activate"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ADMIN_OPERATION_NOT_ALLOWED"));
    }
}
