package com.ctu.datvephim.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.ctu.datvephim.exception.BookingNotAllowedException;
import com.ctu.datvephim.exception.ReviewNotAllowedException;
import com.ctu.datvephim.exception.ReviewOwnershipException;
import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.model.DanhGiaPhim;
import com.ctu.datvephim.model.KhachHang;
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TrangThaiSuatChieu;
import com.ctu.datvephim.model.TrangThaiVe;
import com.ctu.datvephim.model.VeXemPhim;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.util.ValidationUtils;

/**
 * Xử lý nghiệp vụ gửi, cập nhật và tra cứu đánh giá phim.
 *
 * Mỗi khách hàng chỉ được đánh giá một lần cho mỗi phim và chỉ được đánh giá sau khi đã có vé hợp lệ xem phim đó. Vé hợp lệ phải thuộc khách hàng,
 * thuộc một suất chiếu của phim cần đánh giá, chưa bị hủy và suất chiếu đã kết thúc.
 * 
 * Lớp đồng thời tính điểm trung bình và số lượng đánh giá, sau đó cập nhật thống kê tương ứng trong đối tượng Phim.
 */
public class DanhGiaService {
    private final IGenericRepository<DanhGiaPhim, String> danhGiaRepository;
    private final IGenericRepository<Phim, String> phimRepository;
    private final IGenericRepository<VeXemPhim, String> veRepository;
    
    /**
     * Khởi tạo DanhGiaService.
     *
     * Tiền điều kiện:
     * - Repository đánh giá, Repository phim và Repository vé không được null.
     *
     * Hậu điều kiện:
     * - Dịch vụ được liên kết với ba Repository được cung cấp.
     *
     * @param danhGiaRepository Repository quản lý đánh giá phim
     * @param phimRepository Repository quản lý phim và thống kê đánh giá
     * @param veRepository Repository quản lý vé xem phim, dùng để xác thực điều kiện đánh giá
     * @throws NullPointerException nếu một trong ba Repository là null
     */
    public DanhGiaService(IGenericRepository<DanhGiaPhim, String> danhGiaRepository,
            IGenericRepository<Phim, String> phimRepository,
            IGenericRepository<VeXemPhim, String> veRepository) {
        this.danhGiaRepository = Objects.requireNonNull(danhGiaRepository, "Repository đánh giá không được null!");
        this.phimRepository = Objects.requireNonNull(phimRepository, "Repository phim không được null!");
        this.veRepository = Objects.requireNonNull(veRepository, "Repository vé không được null!");
    }

    /**
     * 1. Gửi đánh giá mới cho một phim.
     *
     * Quy tắc nghiệp vụ: mỗi khách hàng chỉ được đánh giá một lần cho mỗi phim. Khách hàng phải sở hữu ít nhất một vé chưa bị hủy thuộc suất chiếu của phim đó;
     * suất chiếu phải có trạng thái {@code DA_KET_THUC} và thời điểm kết thúc không được nằm trong tương lai.
     *
     * Tiền điều kiện:
     * - Khách hàng không được null và tài khoản đang hoạt động.
     * - Phim phải tồn tại.
     * - Điểm đánh giá nằm trong khoảng từ 1 đến 5.
     * - Khách hàng chưa đánh giá phim này.
     * - Khách hàng có vé hợp lệ để đánh giá phim.
     *
     * Hậu điều kiện:
     * - Nếu thành công, đánh giá mới được lưu vào Repository.
     * - Điểm trung bình và số lượng đánh giá của phim được cập nhật.
     * - Nếu cập nhật thống kê thất bại, đánh giá vừa tạo được xóa bù.
     *
     * @param khachHang khách hàng gửi đánh giá
     * @param maPhim mã phim được đánh giá
     * @param diem điểm đánh giá từ 1 đến 5
     * @param noiDung nội dung nhận xét, có thể để trống
     * @return đánh giá vừa tạo
     * @throws EntityNotFoundException nếu không tìm thấy phim
     * @throws DuplicateKeyException nếu khách hàng đã đánh giá phim
     * @throws ReviewNotAllowedException nếu tài khoản không hoạt động
     * @throws IllegalArgumentException nếu dữ liệu đầu vào không hợp lệ
     * @throws NullPointerException nếu khách hàng là null
     */
    public synchronized DanhGiaPhim guiDanhGia(KhachHang khachHang, String maPhim, int diem, String noiDung) 
    			throws EntityNotFoundException, DuplicateKeyException, BookingNotAllowedException {
        Objects.requireNonNull(khachHang, "Khách hàng không được null!");
        if (!khachHang.isTaiKhoanHoatDong()) 
            throw new ReviewNotAllowedException("Tài khoản khách hàng không hoạt động!");   
        
        String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maPhim, "Mã phim");
        Phim phim = phimRepository.findById(maHopLe).orElseThrow(() -> new EntityNotFoundException("Không tìm thấy phim: " + maHopLe));

        // Khách hàng phải thực sự có vé hợp lệ của chính phim đang được đánh giá.
        kiemTraKhachHangDuDieuKienDanhGia(khachHang, maHopLe); 
        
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
        } catch (EntityNotFoundException | RuntimeException loiGoc) {
            try {
            		boolean daXoa = danhGiaRepository.deleteById(danhGiaMoi.getMaDanhGia());
            		if(!daXoa)
            			loiGoc.addSuppressed(new IllegalStateException("Không thể hoàn tác: đánh giá vừa tạo không còn trong Repository!"));
            } catch (RuntimeException loiHoanTac) {
                if (loiHoanTac != loiGoc) 
                    loiGoc.addSuppressed(loiHoanTac);      
            }
            throw loiGoc;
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
     * - Nếu cập nhật Repository đánh giá hoặc thống kê phim thất bại, dữ liệu đánh giá và thống kê cũ được khôi phục trong phạm vi các Repository hỗ trợ thao tác tương ứng.
     *
     * @param maDanhGia mã đánh giá cần sửa
     * @param khachHang khách hàng yêu cầu cập nhật
     * @param diem điểm đánh giá mới
     * @param noiDung nội dung đánh giá mới
     * @throws EntityNotFoundException nếu không tìm thấy đánh giá
     * @throws ReviewNotAllowedException nếu tài khoản không hoạt động hoặc khách hàng không có quyền sửa
     * @throws IllegalArgumentException nếu dữ liệu đầu vào không hợp lệ
     * @throws NullPointerException nếu khách hàng là null hoặc đánh giá không liên kết với phim
     */

public synchronized void capNhatDanhGia(
        String maDanhGia,
        KhachHang khachHang,
        int diem,
        String noiDung)
        throws EntityNotFoundException, BookingNotAllowedException {

    Objects.requireNonNull(khachHang, "Khách hàng không được null!");

    if (!khachHang.isTaiKhoanHoatDong()) 
        throw new ReviewNotAllowedException("Tài khoản khách hàng không hoạt động!");

    String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(
            maDanhGia, "Mã đánh giá");

    DanhGiaPhim danhGia = danhGiaRepository.findById(maHopLe)
            .orElseThrow(() -> new EntityNotFoundException(
                    "Không tìm thấy đánh giá: " + maHopLe));

    if (danhGia.getKhachHang() == null || !danhGia.getKhachHang().getId().equals(khachHang.getId())) 
        throw new ReviewOwnershipException("Khách hàng không có quyền sửa đánh giá này!");
    

    Phim phim = Objects.requireNonNull(
            danhGia.getPhim(),
            "Đánh giá không được thiếu thông tin phim!");

    // Lưu trạng thái cũ để hoàn tác nếu Repository gặp lỗi.
    int diemCu = danhGia.getDiem();
    String noiDungCu = danhGia.getNoiDung();

    // Model kiểm tra đầu vào trước khi thay đổi dữ liệu.
    // Điểm không hợp lệ sẽ bị từ chối ngay tại đây,
    // không thực hiện cập nhật hoặc rollback Repository.
    danhGia.capNhatDanhGia(diem, noiDung);

    try {
        // Lưu đánh giá đã cập nhật.
        danhGiaRepository.update(maHopLe, danhGia);

        // Tính lại điểm trung bình của phim.
        capNhatThongKePhim(phim);

    } catch (EntityNotFoundException | RuntimeException loiGoc) {

        // Khôi phục trạng thái đánh giá ban đầu.
        try {
            danhGia.capNhatDanhGia(diemCu, noiDungCu);
            danhGiaRepository.update(maHopLe, danhGia);

        } catch (EntityNotFoundException | RuntimeException loiHoanTac) {

            // Không thể thêm chính exception vào suppressed
            // của nó vì sẽ gây Self-suppression not permitted.
            if (loiHoanTac != loiGoc) {
                loiGoc.addSuppressed(loiHoanTac);
            }
        }

        // Giữ lại ngoại lệ gốc để bên gọi biết nguyên nhân.
        throw loiGoc;
    }
}


    /**
     * 3. Xóa đánh giá do chính khách hàng sở hữu và cập nhật lại thống kê phim.
     *
     * Tiền điều kiện:
     * - Khách hàng không null và tài khoản đang hoạt động.
     * - Đánh giá phải tồn tại.
     * - Đánh giá phải thuộc về khách hàng đang yêu cầu xóa.
     *
     * Hậu điều kiện:
     * - Đánh giá được xóa khỏi Repository.
     * - Điểm trung bình và số lượng đánh giá của phim được tính lại.
     * - Nếu cập nhật thống kê thất bại, đánh giá đã xóa được lưu lại để hoàn tác.
     *
     * @param maDanhGia mã đánh giá cần xóa
     * @param khachHang khách hàng yêu cầu xóa
     * @throws EntityNotFoundException nếu không tìm thấy đánh giá hoặc không thể cập nhật thống kê phim
     * @throws ReviewNotAllowedException nếu tài khoản không hoạt động hoặc khách hàng không sở hữu đánh giá
     * @throws NullPointerException nếu khách hàng là null hoặc đánh giá không liên kết với phim
     * @throws IllegalArgumentException nếu mã đánh giá không hợp lệ
     */
    public synchronized void xoaDanhGia(String maDanhGia, KhachHang khachHang) throws EntityNotFoundException, BookingNotAllowedException {
        Objects.requireNonNull(khachHang, "Khách hàng không được null!");
        if (!khachHang.isTaiKhoanHoatDong()) 
            throw new ReviewNotAllowedException("Tài khoản khách hàng không hoạt động!");       

        String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maDanhGia, "Mã đánh giá");
        DanhGiaPhim danhGia = danhGiaRepository.findById(maHopLe).orElseThrow(() -> new EntityNotFoundException("Không tìm thấy đánh giá: " + maHopLe));

        if (danhGia.getKhachHang() == null || !danhGia.getKhachHang().getId().equals(khachHang.getId())) 
            throw new ReviewOwnershipException("Khách hàng không có quyền xóa đánh giá này!");        
        
        Phim phim = Objects.requireNonNull(danhGia.getPhim(), "Đánh giá không được thiếu thông tin phim!");
        boolean daXoa = danhGiaRepository.deleteById(maHopLe);
        if (!daXoa) 
            throw new EntityNotFoundException("Không tìm thấy đánh giá để xóa: " + maHopLe);       
        
        try {
            capNhatThongKePhim(phim);
        } catch (EntityNotFoundException | RuntimeException loiGoc) {
            // Nếu thống kê không cập nhật được, khôi phục đánh giá đã xóa.
            try {
                danhGiaRepository.save(maHopLe, danhGia);
            } catch (DuplicateKeyException | RuntimeException loiHoanTac) {
                if (loiHoanTac != loiGoc) 
                    loiGoc.addSuppressed(loiHoanTac);              
            }
            throw loiGoc;
        }
    }
    
    /**
     * 4. Lấy danh sách đánh giá của một phim, mới nhất trước.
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
     * 5. Tính điểm trung bình của một phim.
     *
     * Tiền điều kiện:
     * - Mã phim phải hợp lệ và phim phải tồn tại.
     *
     * Hậu điều kiện:
     * - Trả về trung bình cộng điểm của các đánh giá hiện có.
     * - Nếu chưa có đánh giá, trả về {@code 0.0}.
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
        for (DanhGiaPhim danhGia : danhSach) 
            tongDiem += danhGia.getDiem();       
        return (double) tongDiem / danhSach.size();
    }

    /**
     * 6. Tính toán và cập nhật điểm trung bình cùng số lượng đánh giá trong đối tượng Phim.
     *
     * Phương thức sử dụng một lần truy vấn danh sách đánh giá để tính cả điểm trung bình và số lượng đánh giá. Nếu việc cập nhật phim trong Repository thất bại, thống kê cũ trên đối tượng {@code Phim} 
     * được khôi phục trước khi ngoại lệ được ném lại cho phương thức gọi.
     *
     * @param phim phim cần cập nhật thống kê
     * @throws EntityNotFoundException nếu phim không còn tồn tại trong Repository
     * @throws NullPointerException nếu phim là null
     * @throws RuntimeException nếu truy vấn hoặc cập nhật Repository gặp lỗi
     */
    private void capNhatThongKePhim(Phim phim) throws EntityNotFoundException {
        Objects.requireNonNull(phim, "Phim không được null!");
        List<? extends DanhGiaPhim> danhSach = danhGiaRepository.findAllBy(danhGia -> danhGia.getPhim() != null && phim.getMaPhim().equals(danhGia.getPhim().getMaPhim()));
        long tongDiem = 0;
        for (DanhGiaPhim danhGia : danhSach) 
            tongDiem += danhGia.getDiem();        
        double diemTrungBinh = danhSach.isEmpty() ? 0.0 : (double) tongDiem / danhSach.size();

        // Lưu snapshot để khôi phục nếu Repository phim không cập nhật được.
        double xepHangCu = phim.getXepHang();
        int soLuongDanhGiaCu = phim.getSoLuongDanhGia();
        try {
            phim.capNhatThongKeDanhGia(diemTrungBinh, danhSach.size());
            phimRepository.update(phim.getMaPhim(), phim);
        } catch (EntityNotFoundException | RuntimeException loiGoc) {
            phim.capNhatThongKeDanhGia(xepHangCu, soLuongDanhGiaCu);
            throw loiGoc;
        }
    }
    
    /**
     * 7. Kiểm tra khách hàng có đủ điều kiện đánh giá một phim hay không.
     *
     * Cần tìm được ít nhất một vé thỏa mãn đồng thời các điều kiện:
     * - Vé thuộc khách hàng đang gửi đánh giá.
     * - Suất chiếu của vé chiếu đúng phim đang được đánh giá.
     * - Vé có trạng thái {@code DA_DAT}, tức chưa bị hủy.
     * - Suất chiếu có trạng thái {@code DA_KET_THUC}.
     * - Thời điểm kết thúc suất chiếu đã đến hoặc đã qua.
     * 
     * @param khachHang khách hàng cần kiểm tra
     * @param maPhim mã phim cần đánh giá
     * @throws ReviewNotAllowedException nếu không tìm thấy vé đáp ứng đầy đủ điều kiện
     */
    private void kiemTraKhachHangDuDieuKienDanhGia(KhachHang khachHang, String maPhim) throws BookingNotAllowedException {
        LocalDateTime thoiDiemHienTai = LocalDateTime.now();

        boolean coVeHopLe = !veRepository.findAllBy(ve -> {
            if (ve == null || ve.getKhachHang() == null || ve.getSuatChieu() == null || ve.getSuatChieu().getPhim() == null || ve.getSuatChieu().getThoiGianKetThuc() == null) 
                return false;

            SuatChieu suatChieu = ve.getSuatChieu();
            return khachHang.getId().equals(ve.getKhachHang().getId()) && maPhim.equals(suatChieu.getPhim().getMaPhim()) && ve.getTrangThai() == TrangThaiVe.DA_DAT
                    && suatChieu.getTrangThai() == TrangThaiSuatChieu.DA_KET_THUC && !suatChieu.getThoiGianKetThuc().isAfter(thoiDiemHienTai);
        }).isEmpty();

        if (!coVeHopLe) 
            throw new ReviewNotAllowedException("Khách hàng phải có vé chưa bị hủy của phim và suất chiếu đã kết thúc mới được đánh giá!");
    }
}
