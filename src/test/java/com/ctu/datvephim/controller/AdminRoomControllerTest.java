package com.ctu.datvephim.controller;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;

import com.ctu.datvephim.testutil.AdminApiTestBase;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@DisplayName("AdminRoomController – E01..E06, E29")
class AdminRoomControllerTest extends AdminApiTestBase {

    @Test
    @DisplayName("E01: xem danh sách phòng -> 200")
    void e01_xemDanhSachPhong() throws Exception {
        String token = tokenQuanLy();
        guiGet("/api/admin/rooms", token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @DisplayName("E02: thêm phòng hợp lệ -> 201, HOAT_DONG, 0 ghế")
    void e02_themPhongHopLe() throws Exception {
        String token = tokenQuanLy();
        guiPost("/api/admin/rooms", token, Map.of("maPhongChieu", ma("PC"), "tenPhongChieu", "Phong A"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.trangThai").value("HOAT_DONG"))
                .andExpect(jsonPath("$.soLuongGhe").value(0));
    }

    @Test
    @DisplayName("E03: thêm phòng trùng mã -> 409 DUPLICATE_RESOURCE")
    void e03_themPhongTrungMa() throws Exception {
        String token = tokenQuanLy();
        String maPhong = ma("PC");
        guiPost("/api/admin/rooms", token, Map.of("maPhongChieu", maPhong, "tenPhongChieu", "Phong A"))
                .andExpect(status().isCreated());
        guiPost("/api/admin/rooms", token, Map.of("maPhongChieu", maPhong, "tenPhongChieu", "Phong B"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("DUPLICATE_RESOURCE"));
    }

    @Test
    @DisplayName("E02/E04: tên rỗng -> 400; cập nhật tên hợp lệ -> 200")
    void e04_capNhatTenPhong() throws Exception {
        String token = tokenQuanLy();
        String maPhong = ma("PC");
        guiPost("/api/admin/rooms", token, Map.of("maPhongChieu", maPhong, "tenPhongChieu", "Phong A"))
                .andExpect(status().isCreated());

        guiPut("/api/admin/rooms/" + maPhong, token, Map.of("tenPhongChieu", "  "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));

        guiPut("/api/admin/rooms/" + maPhong, token, Map.of("tenPhongChieu", "Phong VIP"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tenPhongChieu").value("Phong VIP"));
    }

    @Test
    @DisplayName("E05: bảo trì phòng không bị ràng buộc -> 200; trạng thái sai -> 400")
    void e05_baoTriPhong() throws Exception {
        String token = tokenQuanLy();
        String maPhong = ma("PC");
        guiPost("/api/admin/rooms", token, Map.of("maPhongChieu", maPhong, "tenPhongChieu", "Phong A"))
                .andExpect(status().isCreated());

        guiPut("/api/admin/rooms/" + maPhong + "/status", token, Map.of("trangThai", "BAO_TRI"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trangThai").value("BAO_TRI"));

        guiPut("/api/admin/rooms/" + maPhong + "/status", token, Map.of("trangThai", "KHONG_CO"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("E06: ngừng phòng còn suất chiếu cản trở -> 409 ADMIN_OPERATION_NOT_ALLOWED")
    void e06_ngungPhongConSuatChieu() throws Exception {
        String token = tokenQuanLy();
        String maPhong = ma("PC");
        taoBoiCanh(token, maPhong, 2, 85000);

        guiPut("/api/admin/rooms/" + maPhong + "/status", token, Map.of("trangThai", "NGUNG_HOAT_DONG"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ADMIN_OPERATION_NOT_ALLOWED"));

        // Trạng thái phòng không bị đổi.
        guiGet("/api/admin/rooms/" + maPhong, token)
                .andExpect(jsonPath("$.trangThai").value("HOAT_DONG"));
    }

    @Test
    @DisplayName("E29: khách hàng gọi API quản lý phòng -> 403")
    void e29_khachHangBiTuChoi() throws Exception {
        String tokenKh = tokenKhachHang();
        guiGet("/api/admin/rooms", tokenKh).andExpect(status().isForbidden());
        guiPost("/api/admin/rooms", tokenKh, Map.of("maPhongChieu", ma("PC"), "tenPhongChieu", "X"))
                .andExpect(status().isForbidden());
    }
}