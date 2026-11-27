package com.ctu.datvephim.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.boot.test.context.SpringBootTest;

import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import org.springframework.test.web.servlet.MockMvc;

/**
 * Kiểm tra Spring Security cho tài nguyên tĩnh và REST API sau khi tích hợp frontend.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Static Resource & Security Test")
class StaticResourceSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("Cho phép tải index.html khi chưa đăng nhập")
    void choPhepTaiIndexHtml() throws Exception {

        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Cho phép tải trang HTML khi chưa đăng nhập")
    void choPhepTaiTrangHtml() throws Exception {

        mockMvc.perform(get("/pages/movies.html"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Cho phép tải tài nguyên CSS")
    void choPhepTaiCss() throws Exception {

        mockMvc.perform(get("/css/global.css"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Cho phép tải tài nguyên JavaScript")
    void choPhepTaiJavaScript() throws Exception {

        mockMvc.perform(get("/js/api/httpClient.js"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("API phim vẫn cho phép truy cập công khai")
    void apiPhimVanCongKhai() throws Exception {

        mockMvc.perform(get("/api/movies"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("API hồ sơ vẫn yêu cầu xác thực")
    void apiHoSoVanDuocBaoVe() throws Exception {

        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(
                    jsonPath("$.error")
                        .value("UNAUTHENTICATED")
                );
    }

    @Test
    @DisplayName("API lịch sử đặt vé vẫn yêu cầu xác thực")
    void apiLichSuVanDuocBaoVe() throws Exception {

        mockMvc.perform(get("/api/bookings/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(
                    jsonPath("$.error")
                        .value("UNAUTHENTICATED")
                );
    }
    
    @Test
    @DisplayName("Cho phép tải các trang tài khoản và khung trang quản lý đơn")
    void choPhepTaiCacTrangTaiKhoan() throws Exception {

        String[] paths = {

            "/pages/login.html",

            "/pages/register.html",

            "/pages/profile.html",

            "/pages/change-password.html",

            "/pages/bookings.html",

            "/pages/booking-detail.html"
        };

        for (String path : paths) {

            mockMvc.perform(get(path))
                    .andExpect(status().isOk());
        }
    }


    @Test
    @DisplayName("Cho phép tải CSS và JavaScript xác thực của Bước IV")
    void choPhepTaiTaiNguyenXacThuc() throws Exception {

        String[] paths = {

            "/css/account.css",

            "/js/auth/authSession.js",

            "/js/auth/auth.js",

            "/js/auth/authGuard.js",

            "/js/utils/accountUtils.js",

            "/js/components/layout.js",

            "/js/pages/login.js",

            "/js/pages/register.js",

            "/js/pages/profile.js",

            "/js/pages/change-password.js"
        };

        for (String path : paths) 
            mockMvc.perform(get(path)) .andExpect(status().isOk());   
    }
}