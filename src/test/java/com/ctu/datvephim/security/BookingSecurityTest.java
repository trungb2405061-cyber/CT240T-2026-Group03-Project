package com.ctu.datvephim.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.ctu.datvephim.model.NguoiDung;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.service.AuthService;

/**
 * Kiểm thử quyền truy cập API đặt vé.
 */
@SpringBootTest
@AutoConfigureMockMvc
class BookingSecurityTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private AuthService authService;
    @Autowired
    private SessionTokenService sessionTokenService;
    @Autowired
    @Qualifier("nguoiDungRepository")
    private IGenericRepository<NguoiDung, String> nguoiDungRepository;
    // Lưu mã tài khoản quản lý do bài test tạo ra.
    private String maTaiKhoanQuanLy;

    /**
     * Dọn dẹp dữ liệu do chính bài kiểm thử tạo ra.
     *
     * Không xóa toàn bộ tài khoản trong Repository,
     * tránh ảnh hưởng đến dữ liệu của các bài kiểm thử khác.
     */
    @AfterEach
    void donDepTaiKhoanKiemThu() {
        if (maTaiKhoanQuanLy != null) {
            // Thu hồi tất cả token của tài khoản kiểm thử.
            sessionTokenService.thuHoiTatCaTokenCuaTaiKhoan(maTaiKhoanQuanLy);
            // Chỉ xóa tài khoản do bài kiểm thử này tạo ra.
            nguoiDungRepository.deleteById( maTaiKhoanQuanLy);
        }
    }

    /**
     * B05: Người chưa đăng nhập không được phép đặt vé.
     *
     * @throws Exception nếu request HTTP gặp lỗi
     */
    @Test
    @DisplayName("B05: Không đăng nhập không thể đặt vé")
    void b05_khongDangNhapTra401() throws Exception {
        mockMvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));
    }

    /**
     * B06: Người quản lý đã đăng nhập nhưng không được phép đặt vé.
     *
     * @throws Exception nếu request HTTP gặp lỗi
     */
    @Test
    @DisplayName("B06: Tài khoản quản lý không thể đặt vé")
    void b06_quanLyDatVeTra403() throws Exception {

        // 1. Sinh mã ngẫu nhiên để tránh trùng tài khoản
        // với dữ liệu của những bài kiểm thử khác.
        String maNgauNhien =UUID.randomUUID().toString().replace("-", "");
        String maTaiKhoan = "QL-BOOKING-" + maNgauNhien;
        String email ="quanly.booking." + maNgauNhien + "@example.com";

        // 2. Tạo tài khoản quản lý thông qua AuthService.
        NguoiDung quanLy = authService.taoQuanLy(maTaiKhoan,"MatKhau123!","Quan Ly",email,"0912345678",
                LocalDate.of(1990, 1, 1),"Can Tho","Nam");

        // Lưu mã tài khoản để @AfterEach dọn dẹp.
        maTaiKhoanQuanLy = quanLy.getId();

        // 3. Tạo Bearer Token hợp lệ cho quản lý.
        String token = sessionTokenService.taoToken(quanLy);

        // 4. Gửi request đặt vé bằng token của quản lý.
        mockMvc.perform(post("/api/bookings").header(HttpHeaders.AUTHORIZATION,"Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                // 5. Quản lý không có quyền đặt vé.
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));
    }
}