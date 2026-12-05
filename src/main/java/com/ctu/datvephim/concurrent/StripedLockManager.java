package com.ctu.datvephim.concurrent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Quản lý một tập khóa có kích thước cố định bằng kỹ thuật Striped Locking.
 *
 * Mỗi định danh nghiệp vụ được ánh xạ đến một chỉ số stripe.
 * Các định danh khác nhau có thể sử dụng chung một khóa.
 * Điều này giúp giới hạn số lượng đối tượng khóa trong bộ nhớ.
 *
 * Các khóa được tạo dưới dạng ReentrantLock công bằng.
 * Khi cần giữ nhiều khóa, bên gọi phải loại bỏ các stripe trùng, chiếm khóa theo chỉ số tăng dần và giải phóng theo thứ tự ngược lại.
 *
 * Lớp chỉ cung cấp và sắp xếp các đối tượng khóa.
 * Trách nhiệm chiếm và giải phóng khóa thuộc về bên gọi.
 */
public final class StripedLockManager {
    private final ReentrantLock[] stripes;

    /**
     * Khởi tạo tập khóa stripe với số lượng cố định.
     *
     * @param soLuongStripe số lượng khóa cần tạo
     * @throws IllegalArgumentException nếu số lượng stripe không lớn hơn 0
     */
    public StripedLockManager(int soLuongStripe) {
        if (soLuongStripe <= 0) throw new IllegalArgumentException("Số lượng stripe phải lớn hơn 0!");
        stripes = new ReentrantLock[soLuongStripe];
        for (int i = 0; i < soLuongStripe; i++) stripes[i] = new ReentrantLock(true);
    }

    /**
     * Ánh xạ một định danh nghiệp vụ đến chỉ số stripe.
     *
     * Sử dụng hashCode và floorMod để chỉ số luôn nằm trong phạm vi tập khóa đã khởi tạo.
     *
     * @param khoaNghiepVu định danh nghiệp vụ cần ánh xạ
     * @return chỉ số stripe tương ứng
     * @throws NullPointerException nếu định danh là null
     */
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

    /**
     * Lấy danh sách khóa duy nhất theo chỉ số stripe tăng dần.
     *
     * Thống nhất thứ tự khóa giữa các luồng giúp phòng tránh vòng chờ khi nhiều nghiệp vụ cần giữ cùng một nhóm khóa.
     * Phương thức không trực tiếp chiếm các khóa được trả về.
     *
     * @param danhSachKhoa danh sách định danh nghiệp vụ
     * @return danh sách khóa đã loại trùng và sắp xếp
     * @throws NullPointerException nếu danh sách hoặc định danh là null
     */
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