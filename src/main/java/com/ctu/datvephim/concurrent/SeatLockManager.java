package com.ctu.datvephim.concurrent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;

/** Cung cấp khóa stripe cho từng cặp suất chiếu và ghế. */
public final class SeatLockManager {
    private static final int SO_LUONG_STRIPE = 256;
    private static final StripedLockManager LOCK_MANAGER = new StripedLockManager(SO_LUONG_STRIPE);

    private SeatLockManager() {
        // Không cho phép tạo đối tượng.
    }

    private static String taoKhoa(String maSuatChieu, String maGhe) {
        Objects.requireNonNull(maSuatChieu, "Mã suất chiếu không được null!");
        Objects.requireNonNull(maGhe, "Mã ghế không được null!");
        return maSuatChieu.length() + ":" + maSuatChieu + ":" + maGhe.length() + ":" + maGhe;
    }

    public static ReentrantLock layKhoa(String maSuatChieu, String maGhe) {
        return LOCK_MANAGER.layKhoa(taoKhoa(maSuatChieu, maGhe));
    }

    /** Trả về các khóa ghế đã loại trùng và sắp theo chỉ số stripe tăng dần. */
    public static List<ReentrantLock> layDanhSachKhoaTheoStripe(String maSuatChieu, Collection<String> danhSachMaGhe) {
        Objects.requireNonNull(danhSachMaGhe, "Danh sách mã ghế không được null!");
        List<String> danhSachKhoa = new ArrayList<>();
        for (String maGhe : danhSachMaGhe) danhSachKhoa.add(taoKhoa(maSuatChieu, maGhe));
        return LOCK_MANAGER.layDanhSachKhoaTheoThuTu(danhSachKhoa);
    }

    /** Phục vụ kiểm thử thứ tự stripe khi chiếm nhiều khóa. */
    public static List<Integer> layDanhSachChiSoStripe(String maSuatChieu, Collection<String> danhSachMaGhe) {
        Objects.requireNonNull(danhSachMaGhe, "Danh sách mã ghế không được null!");
        List<String> danhSachKhoa = new ArrayList<>();
        for (String maGhe : danhSachMaGhe) danhSachKhoa.add(taoKhoa(maSuatChieu, maGhe));
        return LOCK_MANAGER.layDanhSachChiSoStripe(danhSachKhoa);
    }

    /** Phục vụ kiểm thử giới hạn số lượng khóa. */
    public static int getSoLuongKhoa() {
        return LOCK_MANAGER.getSoLuongStripe();
    }
}