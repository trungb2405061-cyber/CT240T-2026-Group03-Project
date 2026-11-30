package com.ctu.datvephim.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import com.ctu.datvephim.testutil.AdminApiTestBase;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;

import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TrangThaiSuatChieu;
import com.ctu.datvephim.repository.IGenericRepository;
import java.time.format.DateTimeFormatter;
import tools.jackson.databind.JsonNode;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@DisplayName("AdminShowtimeController – E15..E28")
class AdminShowtimeControllerTest extends AdminApiTestBase {
    @Autowired
    @Qualifier("suatChieuRepository")
    private IGenericRepository<SuatChieu, String> suatChieuRepository;

    @Test
    @DisplayName("E15: tạo suất chiếu hợp lệ -> 201, SAP_CHIEU")
    void e15_taoSuatHopLe() throws Exception {
        String token = tokenQuanLy();
        String maPhong = ma("PC");
        String maPhim = ma("P");
        taoPhim(maPhim, true);
        taoPhongCoGhe(token, maPhong, 1);

        taoSuat(token, ma("SC"), maPhim, maPhong, gioChieu(3), 85000)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.trangThai").value("SAP_CHIEU"));
    }

    @Test
    @DisplayName("E16: tạo suất trùng lịch cùng phòng -> 409 SCHEDULE_CONFLICT")
    void e16_trungLich() throws Exception {
        String token = tokenQuanLy();
        String maPhong = ma("PC");
        taoBoiCanh(token, maPhong, 1, 85000);   // đã có 1 suất lúc gioChieu(3)

        String maPhim = ma("P");
        taoPhim(maPhim, true);
        taoSuat(token, ma("SC"), maPhim, maPhong, gioChieu(3).plusMinutes(30), 85000)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("SCHEDULE_CONFLICT"));
    }

    @Test
    @DisplayName("E17: thời gian chiếu ngắn hơn thời lượng phim -> bị từ chối (400)")
    void e17_ngonHonThoiLuongPhim() throws Exception {
        String token = tokenQuanLy();
        String maPhong = ma("PC");
        String maPhim = ma("P");
        taoPhim(maPhim, true);
        taoPhongCoGhe(token, maPhong, 1);

        var batDau = gioChieu(3);
        guiPost("/api/admin/showtimes", token, Map.of(
                "maSuatChieu", ma("SC"), "maPhim", maPhim, "maPhongChieu", maPhong,
                "thoiGianBatDau", batDau.toString(),
                "thoiGianKetThuc", batDau.plusMinutes(60).toString(),   // phim 120 phút
                "giaVeCoBan", 85000))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("E18: tạo suất trong quá khứ -> 400")
    void e18_quaKhu() throws Exception {
        String token = tokenQuanLy();
        String maPhong = ma("PC");
        String maPhim = ma("P");
        taoPhim(maPhim, true);
        taoPhongCoGhe(token, maPhong, 1);

        taoSuat(token, ma("SC"), maPhim, maPhong, gioChieu(-1), 85000)
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("E19: tạo suất chiếu cho phim ngừng kinh doanh -> 409 ADMIN_OPERATION_NOT_ALLOWED")
    void e19_phimNgungKinhDoanh() throws Exception {
        String token = tokenQuanLy();
        String maPhong = ma("PC");
        String maPhim = ma("P");

        taoPhim(maPhim, false);
        taoPhongCoGhe(token, maPhong, 1);

        taoSuat(token, ma("SC"), maPhim, maPhong, gioChieu(3), 85000)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ADMIN_OPERATION_NOT_ALLOWED"));
    }

    @Test
    @DisplayName("E20: tạo suất chiếu tại phòng không hoạt động -> 409 ADMIN_OPERATION_NOT_ALLOWED")
    void e20_phongKhongHoatDong() throws Exception {
        String token = tokenQuanLy();
        String maPhong = ma("PC");
        String maPhim = ma("P");

        taoPhim(maPhim, true);
        taoPhongCoGhe(token, maPhong, 1);

        guiPut("/api/admin/rooms/" + maPhong + "/status", token, Map.of("trangThai", "BAO_TRI"))
                .andExpect(status().isOk());

        taoSuat(token, ma("SC"), maPhim, maPhong, gioChieu(3), 85000)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ADMIN_OPERATION_NOT_ALLOWED"));
    }

    @Test
    @DisplayName("E21: sửa giá hợp lệ -> 200")
    void e21_suaGia() throws Exception {
        String token = tokenQuanLy();
        String maSuat = taoBoiCanh(token, ma("PC"), 1, 85000);

        var kq = json(guiPut("/api/admin/showtimes/" + maSuat + "/price", token,
                Map.of("giaVeCoBan", 90000)).andExpect(status().isOk()));
        assertEquals(0, kq.get("giaVeCoBan").decimalValue().compareTo(new BigDecimal("90000")));
    }
    @Test
    @DisplayName("E21: sửa thời gian suất chiếu hợp lệ -> 200")
    void e21_suaThoiGianHopLe() throws Exception {
        String token = tokenQuanLy();
        String maSuat = taoBoiCanh(token, ma("PC"), 1, 85000);

        LocalDateTime batDauMoi = gioChieu(6);
        LocalDateTime ketThucMoi = batDauMoi.plusMinutes(150);

        DateTimeFormatter dinhDangThoiGian = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

        guiPut("/api/admin/showtimes/" + maSuat + "/time", token, Map.of(
                "thoiGianBatDau", batDauMoi.toString(),
                "thoiGianKetThuc", ketThucMoi.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.thoiGianBatDau").value(batDauMoi.format(dinhDangThoiGian)))
                .andExpect(jsonPath("$.thoiGianKetThuc").value(ketThucMoi.format(dinhDangThoiGian)));
    }
    @Test
    @DisplayName("E21: đổi phòng chiếu sang phòng hợp lệ -> 200")
    void e21_doiPhongHopLe() throws Exception {
        String token = tokenQuanLy();
        String maSuat = taoBoiCanh(token, ma("PC"), 1, 85000);
        String maPhongMoi = ma("PC");

        taoPhongCoGhe(token, maPhongMoi, 1);

        guiPut("/api/admin/showtimes/" + maSuat + "/room", token,
                Map.of("maPhongChieu", maPhongMoi))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maPhongChieu").value(maPhongMoi));
    }

    @Test
    @DisplayName("E22 + E24: suất đã có vé -> không được sửa giá, thời gian, phòng hoặc hủy")
    void e22_e24_suatDaCoVe() throws Exception {
        String token = tokenQuanLy();
        String maSuat = taoBoiCanh(token, ma("PC"), 2, 85000);
        String maPhongMoi = ma("PC");

        taoPhongCoGhe(token, maPhongMoi, 1);

        assertEquals(201, datVe(tokenKhachHang(), maSuat, "G1").getResponse().getStatus());

        LocalDateTime batDauMoi = gioChieu(7);

        // Không được sửa thời gian khi suất chiếu đã có vé.
        guiPut("/api/admin/showtimes/" + maSuat + "/time", token, Map.of(
                "thoiGianBatDau", batDauMoi.toString(),
                "thoiGianKetThuc", batDauMoi.plusMinutes(150).toString()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ADMIN_OPERATION_NOT_ALLOWED"));

        // Không được sửa giá khi suất chiếu đã có vé.
        guiPut("/api/admin/showtimes/" + maSuat + "/price", token,
                Map.of("giaVeCoBan", 90000))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ADMIN_OPERATION_NOT_ALLOWED"));

        // Không được đổi phòng khi suất chiếu đã có vé.
        guiPut("/api/admin/showtimes/" + maSuat + "/room", token,
                Map.of("maPhongChieu", maPhongMoi))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ADMIN_OPERATION_NOT_ALLOWED"));

        // Không được hủy suất chiếu khi đã có vé.
        guiPost("/api/admin/showtimes/" + maSuat + "/cancel", token, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ADMIN_OPERATION_NOT_ALLOWED"));
    }

    @Test
    @DisplayName("E23: hủy suất hợp lệ -> 200 DA_HUY; vẫn còn trong danh sách quản lý")
    void e23_huySuatHopLe() throws Exception {
        String token = tokenQuanLy();
        String maSuat = taoBoiCanh(token, ma("PC"), 1, 85000);

        guiPost("/api/admin/showtimes/" + maSuat + "/cancel", token, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trangThai").value("DA_HUY"));

        guiGet("/api/admin/showtimes/" + maSuat, token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trangThai").value("DA_HUY"));
    }

    @Test
    @DisplayName("E25: chuyển DANG_CHIEU trước giờ bắt đầu -> 409")
    void e25_dangChieuTruocGio() throws Exception {
        String token = tokenQuanLy();
        String maSuat = taoBoiCanh(token, ma("PC"), 1, 85000);

        guiPut("/api/admin/showtimes/" + maSuat + "/status", token, Map.of("trangThai", "DANG_CHIEU"))
                .andExpect(status().isConflict());
    }
    @Test
    @DisplayName("E26: chuyển SAP_CHIEU sang DANG_CHIEU đúng thời điểm -> thành công")
    void e26_chuyenDangChieuDungThoiDiem() throws Exception {
        String token = tokenQuanLy();
        String maSuat = taoBoiCanh(token, ma("PC"), 1, 85000);

        // Chuẩn bị fixture: đã đến giờ bắt đầu nhưng chưa đến giờ kết thúc.
        LocalDateTime moc = LocalDateTime.now().withNano(0);
        SuatChieu suat = suatChieuRepository.findById(maSuat).orElseThrow();

        suat.capNhatThoiGian(moc.minusMinutes(1), moc.plusMinutes(149));
        suatChieuRepository.update(maSuat, suat);

        guiPut("/api/admin/showtimes/" + maSuat + "/status", token,
                Map.of("trangThai", "DANG_CHIEU"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trangThai").value("DANG_CHIEU"));
    }
    @Test
    @DisplayName("E27: chuyển DA_KET_THUC trước giờ kết thúc -> 409")
    void e27_ketThucTruocThoiDiem() throws Exception {
        String token = tokenQuanLy();
        String maSuat = taoBoiCanh(token, ma("PC"), 1, 85000);

        // Chuẩn bị fixture: suất đang chiếu nhưng vẫn còn thời gian mới kết thúc.
        LocalDateTime moc = LocalDateTime.now().withNano(0);
        SuatChieu suat = suatChieuRepository.findById(maSuat).orElseThrow();

        suat.capNhatThoiGian(moc.minusMinutes(60), moc.plusMinutes(60));
        suat.capNhatTrangThai(TrangThaiSuatChieu.DANG_CHIEU);
        suatChieuRepository.update(maSuat, suat);

        guiPut("/api/admin/showtimes/" + maSuat + "/status", token,
                Map.of("trangThai", "DA_KET_THUC"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ADMIN_OPERATION_NOT_ALLOWED"));

        // Xác nhận trạng thái không bị thay đổi khi request bị từ chối.
        guiGet("/api/admin/showtimes/" + maSuat, token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trangThai").value("DANG_CHIEU"));
    }

    @Test
    @DisplayName("E28: sai trình tự (SAP_CHIEU -> DA_KET_THUC) -> 409; dùng status để hủy -> 400")
    void e28_saiTrinhTu() throws Exception {
        String token = tokenQuanLy();
        String maSuat = taoBoiCanh(token, ma("PC"), 1, 85000);

        guiPut("/api/admin/showtimes/" + maSuat + "/status", token, Map.of("trangThai", "DA_KET_THUC"))
                .andExpect(status().isConflict());

        guiPut("/api/admin/showtimes/" + maSuat + "/status", token, Map.of("trangThai", "DA_HUY"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("E29: khách hàng gọi API quản lý suất chiếu -> 403")
    void e29_khachHangBiTuChoi() throws Exception {
        String tokenKh = tokenKhachHang();
        guiGet("/api/admin/showtimes", tokenKh).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("E30: suất mới tạo xuất hiện trong danh sách suất chiếu khách hàng")
    void e30_suatMoiHienThiChoKhach() throws Exception {
        String tokenQl = tokenQuanLy();
        String tokenKh = tokenKhachHang();

        String maSuat = taoBoiCanh(tokenQl, ma("PC"), 2, 85000);

        // Khách hàng phải nhìn thấy suất chiếu mới trong danh sách công khai.
        JsonNode danhSachSuat = json(guiGet("/api/showtimes/available", tokenKh)
                .andExpect(status().isOk()));

        boolean timThay = false;
        for (JsonNode suat : danhSachSuat) {
            if (maSuat.equals(suat.get("maSuatChieu").asString())) {
                timThay = true;
                break;
            }
        }

        assertTrue(timThay, "Suất chiếu mới chưa xuất hiện trong danh sách khách hàng.");

        // Khách hàng tiếp tục truy cập được sơ đồ ghế của suất chiếu.
        guiGet("/api/showtimes/" + maSuat + "/seats", tokenKh)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }
}