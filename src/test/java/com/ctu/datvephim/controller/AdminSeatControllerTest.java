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
@DisplayName("AdminSeatController – E07..E14")
class AdminSeatControllerTest extends AdminApiTestBase {

    private String phongTrong(String token) throws Exception {
        String maPhong = ma("PC");
        guiPost("/api/admin/rooms", token, Map.of("maPhongChieu", maPhong, "tenPhongChieu", "Phong A"))
                .andExpect(status().isCreated());
        return maPhong;
    }

    @Test
    @DisplayName("E07: thêm ghế hợp lệ -> 201")
    void e07_themGheHopLe() throws Exception {
        String token = tokenQuanLy();
        String maPhong = phongTrong(token);
        themGhe(token, maPhong, "G07", 20000)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.maGhe").value("G07"))
                .andExpect(jsonPath("$.maPhongChieu").value(maPhong));
    }

    @Test
    @DisplayName("E08: thêm ghế trùng mã trong phòng -> 409")
    void e08_themGheTrungMa() throws Exception {
        String token = tokenQuanLy();
        String maPhong = phongTrong(token);
        themGhe(token, maPhong, "G01", 0).andExpect(status().isCreated());
        themGhe(token, maPhong, "G01", 0).andExpect(status().isConflict());
    }

    @Test
    @DisplayName("E09: phụ phí âm -> 400")
    void e09_phuPhiAm() throws Exception {
        String token = tokenQuanLy();
        String maPhong = phongTrong(token);
        themGhe(token, maPhong, "G01", -1).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("E10: thêm ghế khi phòng còn suất chiếu cản trở -> 409")
    void e10_themGheKhiConSuatChieu() throws Exception {
        String token = tokenQuanLy();
        String maPhong = ma("PC");
        taoBoiCanh(token, maPhong, 1, 85000);
        themGhe(token, maPhong, "G99", 0)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ADMIN_OPERATION_NOT_ALLOWED"));
    }

    @Test
    @DisplayName("E11: cập nhật ghế chưa phát sinh vé -> 200")
    void e11_capNhatGheChuaCoVe() throws Exception {
        String token = tokenQuanLy();
        String maPhong = phongTrong(token);
        themGhe(token, maPhong, "G01", 0).andExpect(status().isCreated());

        guiPut("/api/admin/rooms/" + maPhong + "/seats/G01", token,
                Map.of("loaiGhe", "GHE_VIP", "phuPhi", 30000))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.loaiGhe").value("GHE_VIP"));
    }

    @Test
    @DisplayName("E12 + E14: ghế đã phát sinh vé -> sửa và xóa đều bị 409")
    void e12_e14_gheDaPhatSinhVe() throws Exception {
        String token = tokenQuanLy();
        String maPhong = ma("PC");
        String maSuat = taoBoiCanh(token, maPhong, 2, 85000);
        String tokenKh = tokenKhachHang();
        datVe(tokenKh, maSuat, "G1");

        guiPut("/api/admin/rooms/" + maPhong + "/seats/G1", token,
                Map.of("loaiGhe", "GHE_VIP", "phuPhi", 10000))
                .andExpect(status().isConflict());

        guiDelete("/api/admin/rooms/" + maPhong + "/seats/G1", token)
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("E13: xóa ghế hợp lệ -> 204")
    void e13_xoaGheHopLe() throws Exception {
        String token = tokenQuanLy();
        String maPhong = phongTrong(token);
        themGhe(token, maPhong, "G01", 0).andExpect(status().isCreated());

        guiDelete("/api/admin/rooms/" + maPhong + "/seats/G01", token)
                .andExpect(status().isNoContent());

        guiGet("/api/admin/rooms/" + maPhong + "/seats", token)
                .andExpect(jsonPath("$.length()").value(0));
    }
}