package com.ctu.datvephim.concurrent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Cung cấp các khóa dùng chung để đồng bộ nghiệp vụ trên từng cặp suất chiếu và ghế.
 *
 * Sử dụng StripedLockManager với 256 khóa cố định.
 * Cùng một cặp mã suất chiếu và mã ghế luôn được ánh xạ đến cùng một stripe trong phạm vi JVM.
 *
 * Nhiều cặp định danh có thể dùng chung một stripe.
 * Khi xử lý nhiều ghế, các khóa được loại trùng và sắp xếp theo chỉ số stripe để thống nhất thứ tự chiếm khóa.
 *
 * Bên gọi chịu trách nhiệm chiếm khóa và giải phóng khóa theo quy ước của nghiệp vụ đặt vé.
 */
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

    /**
     * Lấy danh sách khóa tương ứng với các ghế của một suất chiếu.
     *
     * Các khóa trùng được loại bỏ và kết quả được sắp xếp theo chỉ số stripe tăng dần. Phương thức không chiếm khóa.
     *
     * @param maSuatChieu mã suất chiếu
     * @param danhSachMaGhe danh sách mã ghế
     * @return danh sách khóa duy nhất theo thứ tự stripe
     * @throws NullPointerException nếu dữ liệu định danh được sử dụng là null
     */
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