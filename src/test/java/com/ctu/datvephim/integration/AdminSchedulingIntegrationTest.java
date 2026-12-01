package com.ctu.datvephim.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MvcResult;

import com.ctu.datvephim.testutil.AdminApiTestBase;

import tools.jackson.databind.JsonNode;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@DisplayName("Quản lý và đặt vé đồng thời – E31, E32, E33, E40, E41, E42")
class AdminSchedulingIntegrationTest extends AdminApiTestBase {

    private static int ma(MvcResult r) {
        return r.getResponse().getStatus();
    }

    @Test
    @Timeout(60)
    @DisplayName("E32: hai yêu cầu tạo suất trùng lịch cùng lúc -> đúng 1 cái 201, 1 cái 409 SCHEDULE_CONFLICT")
    void e32_haiYeuCauTrungLich() throws Exception {
        String token = tokenQuanLy();
        String maPhong = ma("PC");
        String maPhim = ma("P");
        taoPhim(maPhim, true);
        taoPhongCoGhe(token, maPhong, 1);
        var batDau = gioChieu(4);

        List<Callable<MvcResult>> viec = List.of(
                () -> taoSuat(token, "SCA-" + maPhong, maPhim, maPhong, batDau, 85000).andReturn(),
                () -> taoSuat(token, "SCB-" + maPhong, maPhim, maPhong, batDau, 85000).andReturn());

        List<MvcResult> kq = chayDongThoi(viec);

        List<Integer> maTrangThai = kq.stream().map(AdminSchedulingIntegrationTest::ma).sorted().toList();
        assertEquals(List.of(201, 409), maTrangThai);

        MvcResult thua = kq.stream().filter(r -> ma(r) == 409).findFirst().orElseThrow();
        assertEquals("SCHEDULE_CONFLICT", json(thua).get("error").asString());

        // Trạng thái cuối: phòng chỉ có đúng 1 suất.
        JsonNode ds = json(guiGet("/api/admin/showtimes", token));
        int dem = 0;
        for (JsonNode n : ds) {
            if (maPhong.equals(n.get("maPhongChieu").asString())) dem++;
        }
        assertEquals(1, dem);
    }

    @Test
    @Timeout(60)
    @DisplayName("E33: hai khách đặt cùng một ghế qua REST -> 1 cái 201, 1 cái 409 SEAT_UNAVAILABLE")
    void e33_haiKhachCungMotGhe() throws Exception {
        String tokenQl = tokenQuanLy();
        String maSuat = taoBoiCanh(tokenQl, ma("PC"), 2, 85000);
        String khachA = tokenKhachHang();
        String khachB = tokenKhachHang();

        List<MvcResult> kq = chayDongThoi(List.of(
                () -> datVe(khachA, maSuat, "G1"),
                () -> datVe(khachB, maSuat, "G1")));

        assertEquals(List.of(201, 409), kq.stream().map(AdminSchedulingIntegrationTest::ma).sorted().toList());

        MvcResult thua = kq.stream().filter(r -> ma(r) == 409).findFirst().orElseThrow();
        assertEquals("SEAT_UNAVAILABLE", json(thua).get("error").asString());

        // Ghế tranh chấp phải là DA_DAT, ghế còn lại vẫn TRONG.
        JsonNode soDo = json(guiGet("/api/showtimes/" + maSuat + "/seats", khachA));
        for (JsonNode ghe : soDo) {
            String trangThai = ghe.get("trangThai").asString();
            assertEquals("G1".equals(ghe.get("maGhe").asString()) ? "DA_DAT" : "TRONG", trangThai);
        }
    }
    
    @RepeatedTest(5)
    @Timeout(60)
    @DisplayName("E31: quản lý thay đổi thời gian suất chiếu đồng thời với khách đặt vé")
    void e31_doiLichDongThoiDatVe() throws Exception {

        String tokenQl = tokenQuanLy();

        String maSuat = taoBoiCanh(
                tokenQl, ma("PC"), 2, 85000
        );

        String tokenKh = tokenKhachHang();

        // Ghi nhận thời gian trước khi hai request bắt đầu.
        LocalDateTime thoiGianCu = LocalDateTime.parse(
                json(guiGet(
                        "/api/admin/showtimes/" + maSuat,
                        tokenQl
                ))
                .get("thoiGianBatDau")
                .asString()
        );

        // Sử dụng cùng một mốc thời gian để tạo giờ bắt đầu và giờ kết thúc mới.
        LocalDateTime thoiGianMoi = gioChieu(8);

        LocalDateTime thoiGianKetThucMoi =
                thoiGianMoi.plusMinutes(150);

        List<MvcResult> ketQua = chayDongThoi(List.of(

                // Luồng quản lý thay đổi lịch chiếu.
                () -> guiPut(
                        "/api/admin/showtimes/" + maSuat + "/time",
                        tokenQl,
                        Map.of(
                            "thoiGianBatDau",
                            thoiGianMoi.toString(),

                            "thoiGianKetThuc",
                            thoiGianKetThucMoi.toString()
                        )
                ).andReturn(),

                // Luồng khách hàng đặt vé trong lúc quản lý thay đổi lịch.
                () -> datVe(tokenKh, maSuat, "G1")
        ));

        int trangThaiCapNhat = ma(ketQua.get(0));

        int trangThaiDatVe = ma(ketQua.get(1));

        assertTrue(
                trangThaiCapNhat == 200
                        || trangThaiCapNhat == 409,

                "Kết quả cập nhật lịch không hợp lệ: "
                        + trangThaiCapNhat
        );

        // Việc thay đổi lịch không được làm hỏng luồng đặt vé.
        assertEquals(201, trangThaiDatVe);

        if (trangThaiCapNhat == 409) {

            assertEquals(
                    "ADMIN_OPERATION_NOT_ALLOWED",
                    json(ketQua.get(0))
                            .get("error")
                            .asString()
            );
        }

        // Chuyển thời gian phản hồi thành LocalDateTime để so sánh giá trị thay vì định dạng chuỗi.
        LocalDateTime thoiGianCuoi = LocalDateTime.parse(
                json(guiGet(
                        "/api/admin/showtimes/" + maSuat,
                        tokenQl
                ))
                .get("thoiGianBatDau")
                .asString()
        );

        // Dữ liệu cuối cùng phải khớp với một trình tự thực thi hợp lệ.
        assertEquals(
                trangThaiCapNhat == 200
                        ? thoiGianMoi
                        : thoiGianCu,

                thoiGianCuoi,

                "Thời gian suất chiếu không nhất quán "
                        + "sau khi hai request cạnh tranh."
        );

        // Xác nhận giá vé được tính chính xác
        // theo dữ liệu suất chiếu.
        assertEquals(
                0,
                json(ketQua.get(1))
                        .get("tongTien")
                        .decimalValue()
                        .compareTo(new BigDecimal("85000"))
        );
    }

    @RepeatedTest(5)
    @Timeout(60)
    @DisplayName("E41: quản lý hủy suất cùng lúc khách đặt vé -> không tạo vé cho suất đã hủy")
    void e41_huySuatDongThoiDatVe() throws Exception {
        String tokenQl = tokenQuanLy();
        String maSuat = taoBoiCanh(tokenQl, ma("PC"), 2, 85000);
        String khach = tokenKhachHang();

        List<MvcResult> kq = chayDongThoi(List.of(
                () -> guiPost("/api/admin/showtimes/" + maSuat + "/cancel", tokenQl, null).andReturn(),
                () -> datVe(khach, maSuat, "G1")));

        boolean huyThanhCong = ma(kq.get(0)) == 200;
        boolean datVeThanhCong = ma(kq.get(1)) == 201;

        // Không bao giờ được vừa hủy được suất, vừa có vé hợp lệ.
        assertTrue(huyThanhCong ^ datVeThanhCong,
                "Phải có đúng một bên thành công. Hủy=" + ma(kq.get(0)) + ", đặt vé=" + ma(kq.get(1)));

        String trangThai = json(guiGet("/api/admin/showtimes/" + maSuat, tokenQl)).get("trangThai").asString();
        assertEquals(huyThanhCong ? "DA_HUY" : "SAP_CHIEU", trangThai);
    }

    @RepeatedTest(5)
    @Timeout(60)
    @DisplayName("E42: sửa giá cùng lúc đặt vé -> giá vé khớp một trình tự thực thi hợp lệ")
    void e42_suaGiaDongThoiDatVe() throws Exception {
        String tokenQl = tokenQuanLy();
        String maSuat = taoBoiCanh(tokenQl, ma("PC"), 2, 85000);
        String khach = tokenKhachHang();

        List<MvcResult> kq = chayDongThoi(List.of(
                () -> guiPut("/api/admin/showtimes/" + maSuat + "/price", tokenQl, Map.of("giaVeCoBan", 90000)).andReturn(),
                () -> datVe(khach, maSuat, "G1")));

        int trangThaiSuaGia = ma(kq.get(0));
        assertEquals(201, ma(kq.get(1)), "Đặt vé luôn thành công vì không ai tranh ghế");
        assertTrue(trangThaiSuaGia == 200 || trangThaiSuaGia == 409, "Sửa giá chỉ được 200 hoặc 409");

        // Sửa giá thành công => đặt vé xảy ra SAU => giá mới. Sửa giá bị từ chối => đặt vé xảy ra TRƯỚC => giá cũ.
        BigDecimal giaMong = new BigDecimal(trangThaiSuaGia == 200 ? "90000" : "85000");
        BigDecimal tongTien = json(kq.get(1)).get("tongTien").decimalValue();
        assertEquals(0, tongTien.compareTo(giaMong), "tongTien=" + tongTien + ", mong đợi " + giaMong);
    }

    @Test
    @Timeout(60)
    @DisplayName("E40: đọc danh sách ghế trong lúc quản lý thêm ghế -> không lỗi, dữ liệu cuối đúng")
    void e40_docGheKhiDangThemGhe() throws Exception {
        String token = tokenQuanLy();
        String maPhong = ma("PC");
        guiPost("/api/admin/rooms", token, Map.of("maPhongChieu", maPhong, "tenPhongChieu", "Phong A"))
                .andExpect(status().isCreated());

        int soGheThem = 15;

        Callable<Integer> nguoiGhi = () -> {
            int loi = 0;
            for (int i = 1; i <= soGheThem; i++) {
                if (themGhe(token, maPhong, "G" + i, 0).andReturn().getResponse().getStatus() != 201) loi++;
            }
            return loi;
        };

        Callable<Integer> nguoiDoc = () -> {
            int loi = 0;
            for (int i = 0; i < 40; i++) {
                MvcResult r = guiGet("/api/admin/rooms/" + maPhong + "/seats", token).andReturn();
                if (r.getResponse().getStatus() != 200) loi++;
            }
            return loi;
        };

        List<Integer> soLoi = chayDongThoi(new ArrayList<>(List.of(nguoiGhi, nguoiDoc)));
        assertEquals(List.of(0, 0), soLoi);

        JsonNode dsGhe = json(guiGet("/api/admin/rooms/" + maPhong + "/seats", token));
        assertEquals(soGheThem, dsGhe.size());
    }
}