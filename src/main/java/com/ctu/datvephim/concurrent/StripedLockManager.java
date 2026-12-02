package com.ctu.datvephim.concurrent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.locks.ReentrantLock;

/** Quản lý một tập khóa có số lượng cố định bằng kỹ thuật Striped Locking. */
public final class StripedLockManager {
    private final ReentrantLock[] stripes;

    public StripedLockManager(int soLuongStripe) {
        if (soLuongStripe <= 0) throw new IllegalArgumentException("Số lượng stripe phải lớn hơn 0!");
        stripes = new ReentrantLock[soLuongStripe];
        for (int i = 0; i < soLuongStripe; i++) stripes[i] = new ReentrantLock(true);
    }

    /** Ánh xạ một khóa nghiệp vụ sang chỉ số stripe ổn định. */
    public int layChiSoStripe(String khoaNghiepVu) {
        Objects.requireNonNull(khoaNghiepVu, "Khóa nghiệp vụ không được null!");
        return Math.floorMod(khoaNghiepVu.hashCode(), stripes.length);
    }

    /** Lấy khóa tương ứng với một định danh nghiệp vụ. */
    public ReentrantLock layKhoa(String khoaNghiepVu) {
        return stripes[layChiSoStripe(khoaNghiepVu)];
    }

    /** Lấy các chỉ số stripe duy nhất theo thứ tự tăng dần. */
    public List<Integer> layDanhSachChiSoStripe(Collection<String> danhSachKhoa) {
        Objects.requireNonNull(danhSachKhoa, "Danh sách khóa không được null!");
        Set<Integer> chiSoStripe = new TreeSet<>();
        for (String khoa : danhSachKhoa) chiSoStripe.add(layChiSoStripe(khoa));
        return List.copyOf(chiSoStripe);
    }

    /** Lấy các đối tượng khóa duy nhất theo thứ tự stripe tăng dần. */
    public List<ReentrantLock> layDanhSachKhoaTheoThuTu(Collection<String> danhSachKhoa) {
        List<ReentrantLock> ketQua = new ArrayList<>();
        for (int chiSo : layDanhSachChiSoStripe(danhSachKhoa)) ketQua.add(stripes[chiSo]);
        return List.copyOf(ketQua);
    }

    /** Trả về số lượng khóa cố định đang được quản lý. */
    public int getSoLuongStripe() {
        return stripes.length;
    }
}