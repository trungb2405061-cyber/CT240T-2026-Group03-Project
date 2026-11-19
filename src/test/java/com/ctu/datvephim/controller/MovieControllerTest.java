package com.ctu.datvephim.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.TheLoai;
import com.ctu.datvephim.service.MovieService;

@WebMvcTest(MovieController.class)
class MovieControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MovieService movieService;

    @Test
    @DisplayName("TC01: Gui GET /api/movies tra ve HTTP 200")
    void tc01_getMovies_returnsHttp200() throws Exception {
        when(movieService.layPhimDangKinhDoanh()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/movies"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));

        verify(movieService).layPhimDangKinhDoanh();
    }

    @Test
    @DisplayName("TC02: Service tra ve danh sach phim -> JSON dung so luong va du lieu")
    void tc02_getMovies_returnsMovieListJson() throws Exception {
    	
    	TheLoai theLoaiTamLy = new TheLoai("TL01", "Tâm lý", "Phim tâm lý");

    	TheLoai theLoaiLichSu = new TheLoai("TL02", "Lịch sử", "Phim lịch sử");

        Phim phim1 = new Phim(
                "P01",
                "Mai",
                LocalDate.of(2024, 2, 10),
                131,
                "Trấn Thành",
                "Việt Nam",
                "Phim tâm lý tình cảm",
                null,
                List.of(theLoaiTamLy),
                List.of("Phương Anh Đào", "Tuấn Trần"),
                true
        );
        phim1.capNhatThongKeDanhGia(4.5, 120);

        Phim phim2 = new Phim(
                "P02",
                "Đào, Phở và Piano",
                LocalDate.of(2024, 2, 10),
                100,
                "Phi Tiến Sơn",
                "Việt Nam",
                "Bối cảnh Hà Nội 1946",
                null,
                List.of(theLoaiLichSu),
                List.of("Doãn Quốc Đam", "Cao Thị Thùy Linh"),
                true
        );

        when(movieService.layPhimDangKinhDoanh()).thenReturn(List.of(phim1, phim2));

        mockMvc.perform(get("/api/movies"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].maPhim").value("P01"))
                .andExpect(jsonPath("$[0].tenPhim").value("Mai"))
                .andExpect(jsonPath("$[0].ngayPhatHanh").value("2024-02-10"))
                .andExpect(jsonPath("$[0].thoiLuong").value(131))
                .andExpect(jsonPath("$[0].tenDaoDien").value("Trấn Thành"))
                .andExpect(jsonPath("$[0].quocGia").value("Việt Nam"))
                .andExpect(jsonPath("$[0].moTa").value("Phim tâm lý tình cảm"))
                .andExpect(jsonPath("$[0].xepHang").value(4.5))
                .andExpect(jsonPath("$[0].soLuongDanhGia").value(120))
                .andExpect(jsonPath("$[0].theLoai[0]").value("Tâm lý"))
                .andExpect(jsonPath("$[0].dienVien[0]").value("Phương Anh Đào"))
                .andExpect(jsonPath("$[0].dienVien[1]").value("Tuấn Trần"))
                .andExpect(jsonPath("$[0].dangKinhDoanh").doesNotExist())
                .andExpect(jsonPath("$[1].maPhim").value("P02"))
                .andExpect(jsonPath("$[1].tenPhim").value("Đào, Phở và Piano"))
                .andExpect(jsonPath("$[1].thoiLuong").value(100))
                .andExpect(jsonPath("$[1].theLoai[0]").value("Lịch sử"));

        verify(movieService).layPhimDangKinhDoanh();
    }

    @Test
    @DisplayName("TC03: Service tra ve danh sach rong -> HTTP 200 va noi dung []")
    void tc03_getMovies_whenEmpty_returnsEmptyJsonArray() throws Exception {
        when(movieService.layPhimDangKinhDoanh()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/movies"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("[]"));

        verify(movieService).layPhimDangKinhDoanh();
    }
}