package com.ctu.datvephim.concurrent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StripedLockManagerTest {
    @Test
    @DisplayName("Cùng định danh nghiệp vụ luôn nhận cùng một stripe")
    void cungKhoaNghiepVuNhanCungStripe() {
        StripedLockManager manager = new StripedLockManager(16);
        assertSame(manager.layKhoa("SC01:G01"), manager.layKhoa("SC01:G01"));
        assertEquals(manager.layChiSoStripe("SC01:G01"), manager.layChiSoStripe("SC01:G01"));
    }

    @Test
    @DisplayName("Số lượng khóa ghế không tăng theo số định danh")
    void soLuongKhoaGheDuocGioiHan() {
        Set<ReentrantLock> cacKhoa = new HashSet<>();
        for (int i = 0; i < 10000; i++) cacKhoa.add(SeatLockManager.layKhoa("SC" + i, "G" + i));
        assertEquals(256, SeatLockManager.getSoLuongKhoa());
        assertTrue(cacKhoa.size() <= SeatLockManager.getSoLuongKhoa());
    }

    @Test
    @DisplayName("Nhiều ghế cùng stripe chỉ tạo một khóa cần chiếm")
    void loaiBoStripeTrungNhau() {
        List<String> maGhe = new ArrayList<>();
        for (int i = 0; i < 1000; i++) maGhe.add("G" + i);
        List<Integer> chiSo = SeatLockManager.layDanhSachChiSoStripe("SC01", maGhe);
        assertEquals(chiSo.stream().distinct().sorted().toList(), chiSo);
        assertTrue(chiSo.size() <= 256);
        assertEquals(chiSo.size(), SeatLockManager.layDanhSachKhoaTheoStripe("SC01", maGhe).size());
    }

    @Test
    @DisplayName("Hai danh sách ghế ngược thứ tự vẫn lấy khóa cùng thứ tự stripe")
    void thuTuDanhSachGheKhongLamThayDoiThuTuKhoa() {
        List<String> gheThuan = new ArrayList<>(List.of("G01", "G02", "G03", "G04", "G05"));
        List<String> gheNguoc = new ArrayList<>(gheThuan);
        Collections.reverse(gheNguoc);
        assertEquals(SeatLockManager.layDanhSachChiSoStripe("SC01", gheThuan), SeatLockManager.layDanhSachChiSoStripe("SC01", gheNguoc));
    }
}