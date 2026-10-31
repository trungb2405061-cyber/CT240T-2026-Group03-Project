package com.ctu.datvephim.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.ctu.datvephim.exception.BookingNotAllowedException;
import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.model.DanhGiaPhim;
import com.ctu.datvephim.model.KhachHang;
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.util.ValidationUtils;

/**
 * Xử lý nghiệp vụ gửi, cập nhật và tra cứu đánh giá phim.
 *
 * Lớp đồng thời tính điểm trung bình và số lượng đánh giá, sau đó cập nhật thống kê tương ứng trong đối tượng Phim.
 */
public class DanhGiaService {
    private final IGenericRepository<DanhGiaPhim, String> danhGiaRepository;
    private final IGenericRepository<Phim, String> phimRepository;

    /**
     * Khởi tạo DanhGiaService.
     *
     * Tiền điều kiện:
     * - Repository đánh giá và Repository phim không được null.
     *
     * Hậu điều kiện:
     * - Dịch vụ được liên kết với hai Repository được cung cấp.
     *
     * @param danhGiaRepository Repository quản lý đánh giá
     * @param phimRepository Repository quản lý phim
     * @throws NullPointerException nếu một Repository là null
     */
    public DanhGiaService(IGenericRepository<DanhGiaPhim, String> danhGiaRepository, IGenericRepository<Phim, String> phimRepository) {
        this.danhGiaRepository = Objects.requireNonNull(danhGiaRepository, "Repository đánh giá không được null!");
        this.phimRepository = Objects.requireNonNull(phimRepository, "Repository phim không được null!");
    }

    /**
     * 1. Gửi đánh giá mới cho một phim.
     *
     * Quy tắc hiện tại: mỗi khách hàng chỉ được đánh giá một lần cho mỗi phim.
     *
     * Tiền điều kiện:
     * - Khách hàng không được null và tài khoản đang hoạt động.
     * - Phim phải tồn tại.
     * - Điểm đánh giá nằm trong khoảng từ 1 đến 5.
     * - Khách hàng chưa đánh giá phim này.
     *
     * Hậu điều kiện:
     * - Nếu thành công, đánh giá mới được lưu vào Repository.
     * - Điểm trung bình và số lượng đánh giá của phim được cập nhật.
     *
     * @param khachHang khách hàng gửi đánh giá
     * @param maPhim mã phim được đánh giá
     * @param diem điểm đánh giá từ 1 đến 5
     * @param noiDung nội dung nhận xét, có thể để trống
     * @return đánh giá vừa tạo
     * @throws EntityNotFoundException nếu không tìm thấy phim
     * @throws DuplicateKeyException nếu khách hàng đã đánh giá phim
     * @throws BookingNotAllowedException nếu tài khoản không hoạt động
     * @throws IllegalArgumentException nếu dữ liệu đầu vào không hợp lệ
     */
    public synchronized DanhGiaPhim guiDanhGia(KhachHang khachHang, String maPhim, int diem, String noiDung) 
    			throws EntityNotFoundException, DuplicateKeyException, BookingNotAllowedException {
        Objects.requireNonNull(khachHang, "Khách hàng không được null!");
        if (!khachHang.isTaiKhoanHoatDong()) 
            throw new BookingNotAllowedException("Tài khoản khách hàng không hoạt động!");        
        String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maPhim, "Mã phim");
        Phim phim = phimRepository.findById(maHopLe).orElseThrow(() -> new EntityNotFoundException("Không tìm thấy phim: " + maHopLe));

        // Kiểm tra khách hàng đã đánh giá phim này hay chưa.
        List<? extends DanhGiaPhim> danhGiaTrung = danhGiaRepository.findAllBy(
        		danhGia -> danhGia.getPhim() != null && danhGia.getKhachHang() != null && maHopLe.equals(danhGia.getPhim().getMaPhim()) && khachHang.getId().equals(danhGia.getKhachHang().getId()));
        if (!danhGiaTrung.isEmpty()) 
            throw new DuplicateKeyException("Khách hàng đã đánh giá phim này!");
        
        // Model kiểm tra điểm hợp lệ và chuẩn hóa nội dung.
        DanhGiaPhim danhGiaMoi = new DanhGiaPhim(UUID.randomUUID().toString(), khachHang, phim, diem, noiDung, LocalDateTime.now());
        danhGiaRepository.save(danhGiaMoi.getMaDanhGia(), danhGiaMoi);

        // Nếu cập nhật thống kê thất bại, thử xóa đánh giá vừa lưu.
        try {
            capNhatThongKePhim(phim);
        } catch (EntityNotFoundException | RuntimeException e) {
            danhGiaRepository.deleteById(danhGiaMoi.getMaDanhGia());
            throw e;
        }
        return danhGiaMoi;
    }

    /**
     * 2. Cập nhật điểm và nội dung của đánh giá do khách hàng sở hữu.
     *
     * Tiền điều kiện:
     * - Khách hàng không null và tài khoản đang hoạt động.
     * - Đánh giá phải tồn tại.
     * - Đánh giá phải thuộc về khách hàng đang yêu cầu sửa.
     * - Điểm mới nằm trong khoảng từ 1 đến 5.
     *
     * Hậu điều kiện:
     * - Điểm và nội dung đánh giá được cập nhật.
     * - Thống kê của phim được tính toán lại.
     *
     * @param maDanhGia mã đánh giá cần sửa
     * @param khachHang khách hàng yêu cầu cập nhật
     * @param diem điểm đánh giá mới
     * @param noiDung nội dung đánh giá mới
     * @throws EntityNotFoundException nếu không tìm thấy đánh giá
     * @throws BookingNotAllowedException nếu tài khoản không hoạt động hoặc khách hàng không có quyền sửa
     * @throws IllegalArgumentException nếu dữ liệu đầu vào không hợp lệ
     */
    public synchronized void capNhatDanhGia(String maDanhGia, KhachHang khachHang, int diem, String noiDung)
            throws EntityNotFoundException, BookingNotAllowedException {
        Objects.requireNonNull(khachHang, "Khách hàng không được null!");
        if (!khachHang.isTaiKhoanHoatDong()) 
            throw new BookingNotAllowedException("Tài khoản khách hàng không hoạt động!");   
        
        String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maDanhGia, "Mã đánh giá");
        DanhGiaPhim danhGia = danhGiaRepository.findById(maHopLe).orElseThrow(() -> new EntityNotFoundException("Không tìm thấy đánh giá: " + maHopLe));      
        if (danhGia.getKhachHang() == null|| !danhGia.getKhachHang().getId().equals(khachHang.getId())) 
            throw new BookingNotAllowedException("Khách hàng không có quyền sửa đánh giá này!");        

        // Model tự kiểm tra điểm và chuẩn hóa nội dung.
        danhGia.capNhatDanhGia(diem, noiDung);
        danhGiaRepository.update(maHopLe, danhGia);
        capNhatThongKePhim(danhGia.getPhim());
    }

    /**
     * 3. Lấy danh sách đánh giá của một phim, mới nhất trước.
     *
     * Tiền điều kiện:
     * - Mã phim không được null hoặc để trống.
     * - Phim phải tồn tại.
     *
     * Hậu điều kiện:
     * - Trả về các đánh giá thuộc phim đó.
     * - Danh sách được sắp xếp theo ngày đánh giá giảm dần.
     * - Danh sách kết quả không thể được thêm hoặc xóa phần tử trực tiếp.
     *
     * @param maPhim mã phim cần lấy đánh giá
     * @return danh sách đánh giá, có thể rỗng
     * @throws EntityNotFoundException nếu không tìm thấy phim
     * @throws IllegalArgumentException nếu mã phim không hợp lệ
     */
    public List<DanhGiaPhim> layDanhGiaTheoPhim(String maPhim) throws EntityNotFoundException {
        String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maPhim, "Mã phim");
        phimRepository.findById(maHopLe).orElseThrow(() -> new EntityNotFoundException("Không tìm thấy phim: " + maHopLe));
        
        List<? extends DanhGiaPhim> danhSach = danhGiaRepository.findAllBy(danhGia -> danhGia.getPhim() != null && maHopLe.equals(danhGia.getPhim().getMaPhim()));
        List<DanhGiaPhim> ketQua = new ArrayList<>(danhSach);

        ketQua.sort((a, b) -> b.getNgayDanhGia().compareTo(a.getNgayDanhGia()));
        return Collections.unmodifiableList(ketQua);
    }

    /**
     * 4. Tính điểm trung bình của một phim.
     *
     * Tiền điều kiện:
     * - Mã phim phải hợp lệ và phim phải tồn tại.
     *
     * Hậu điều kiện:
     * - Trả về trung bình cộng điểm của các đánh giá hiện có.
     * - Nếu chưa có đánh giá, trả về 0.0.
     *
     * @param maPhim mã phim cần tính điểm
     * @return điểm trung bình hoặc 0.0 nếu chưa có đánh giá
     * @throws EntityNotFoundException nếu không tìm thấy phim
     * @throws IllegalArgumentException nếu mã phim không hợp lệ
     */
    public double tinhDiemTrungBinh(String maPhim) throws EntityNotFoundException {
        List<DanhGiaPhim> danhSach = layDanhGiaTheoPhim(maPhim);
        if (danhSach.isEmpty()) 
            return 0.0;        
        long tongDiem = 0;
        for (DanhGiaPhim danhGia : danhSach) {
            tongDiem += danhGia.getDiem();
        }
        return (double) tongDiem / danhSach.size();
    }

    /**
     * 5. Tính toán và cập nhật điểm trung bình cùng số lượng đánh giá trong đối tượng Phim.
     *
     * Phương thức sử dụng một lần truy vấn danh sách đánh giá để tính cả điểm trung bình và số lượng đánh giá.
     *
     * @param phim phim cần cập nhật thống kê
     * @throws EntityNotFoundException nếu phim không còn tồn tại
     */
    private void capNhatThongKePhim(Phim phim) throws EntityNotFoundException {
        List<? extends DanhGiaPhim> danhSach = danhGiaRepository.findAllBy(danhGia -> danhGia.getPhim() != null && phim.getMaPhim().equals(danhGia.getPhim().getMaPhim()));
        long tongDiem = 0;
        for (DanhGiaPhim danhGia : danhSach) 
            tongDiem += danhGia.getDiem();       
        double diemTrungBinh = (danhSach.isEmpty() ? 0.0 : (double) tongDiem / danhSach.size());
        phim.capNhatThongKeDanhGia(diemTrungBinh, danhSach.size());
        phimRepository.update(phim.getMaPhim(), phim);
    }
}
