package com.ctu.datvephim.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.ScheduleConflictException;
import com.ctu.datvephim.exception.ValidationException;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TrangThaiPhongChieu;
import com.ctu.datvephim.model.TrangThaiSuatChieu;
import com.ctu.datvephim.model.VeXemPhim;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.util.ValidationUtils;

/**
 * Xử lý nghiệp vụ quản lý suất chiếu trong hệ thống đặt vé xem phim.
 *
 * Lớp chịu trách nhiệm thêm, tìm kiếm, cập nhật lịch chiếu, giá vé, phòng chiếu và trạng thái suất chiếu.
 * Các thao tác thay đổi lịch được kiểm tra để tránh trùng lịch và giữ tính nhất quán với các vé đã được đặt.
 */
public class SuatChieuService { 
    private final IGenericRepository<SuatChieu, String> suatChieuRepository;
    private final IGenericRepository<VeXemPhim, String> veRepository;

    /**
     * Khởi tạo SuatChieuService.
     *
     * Tiền điều kiện:
     * - Repository suất chiếu và Repository vé không được null.
     *
     * Hậu điều kiện:
     * - Dịch vụ được liên kết với hai Repository được cung cấp.
     *
     * @param suatChieuRepository Repository quản lý suất chiếu
     * @param veRepository Repository quản lý vé xem phim
     * @throws NullPointerException nếu một Repository là null
     */
    public SuatChieuService(IGenericRepository<SuatChieu, String> suatChieuRepository, IGenericRepository<VeXemPhim, String> veRepository) {
        this.suatChieuRepository = Objects.requireNonNull(suatChieuRepository, "Repository suất chiếu không được null!");
        this.veRepository = Objects.requireNonNull(veRepository, "Repository vé không được null!");
    }

    /**
     * 1. Thêm suất chiếu mới.
     *
     * Tiền điều kiện:
     * - Đối tượng suất chiếu không được null.
     * - Mã suất chiếu hợp lệ và chưa tồn tại.
     * - Phim đang kinh doanh và phòng chiếu đang hoạt động.
     * - Suất chiếu mới có trạng thái SAP_CHIEU.
     * - Thời gian bắt đầu ở tương lai, thời gian kết thúc hợp lệ và đủ dài để chiếu hết phim.
     * - Phòng chiếu không có suất khác bị trùng lịch.
     *
     * Hậu điều kiện:
     * - Nếu thành công, suất chiếu được lưu vào Repository.
     *
     * @param suatChieu suất chiếu cần thêm
     * @throws ValidationException nếu dữ liệu hoặc trạng thái không hợp lệ
     * @throws DuplicateKeyException nếu mã suất chiếu đã tồn tại
     * @throws ScheduleConflictException nếu phòng bị trùng lịch
     * @throws IllegalArgumentException nếu mã suất chiếu không hợp lệ
     */
    public void themSuatChieu(SuatChieu suatChieu) throws ValidationException, DuplicateKeyException, ScheduleConflictException {
        if (suatChieu == null) 
            throw new ValidationException("Thông tin suất chiếu không được null!");        
        String maSuat = kiemTraChuoiHopLe(suatChieu.getMaSuatChieu(), "Mã suất chiếu");
        if (suatChieuRepository.existsById(maSuat)) 
            throw new DuplicateKeyException("Mã suất chiếu " + maSuat + " đã tồn tại!");        
        if (suatChieu.getPhongChieu() == null) 
            throw new ValidationException("Suất chiếu chưa có phòng chiếu!");       
        if (suatChieu.getPhim() == null) 
            throw new ValidationException("Suất chiếu chưa có thông tin phim!");       
        if (suatChieu.getPhongChieu().getTrangThai() != TrangThaiPhongChieu.HOAT_DONG) 
            throw new ValidationException("Phòng chiếu " + suatChieu.getPhongChieu().getMaPhongChieu() + " hiện không hoạt động!");        
        if (!suatChieu.getPhim().isDangKinhDoanh()) 
            throw new ValidationException("Phim " + suatChieu.getPhim().getMaPhim() + " đã ngừng kinh doanh!");        
        if (suatChieu.getTrangThai() != TrangThaiSuatChieu.SAP_CHIEU) 
            throw new ValidationException("Suất chiếu mới phải ở trạng thái SAP_CHIEU!");       
        LocalDateTime batDau = suatChieu.getThoiGianBatDau();
        LocalDateTime ketThuc = suatChieu.getThoiGianKetThuc();
        kiemTraThoiGianTuongLai(batDau);
        kiemTraThoiLuongPhim(suatChieu, batDau, ketThuc);
        kiemTraTrungLich(suatChieu.getPhongChieu(), batDau, ketThuc, maSuat);
        suatChieuRepository.save(maSuat, suatChieu);
    }

    /**
     * 2. Tìm suất chiếu theo mã.
     *
     * Tiền điều kiện:
     * - Mã suất chiếu không được null hoặc để trống.
     *
     * Hậu điều kiện:
     * - Trả về suất chiếu tương ứng nếu tìm thấy.
     * - Không thay đổi dữ liệu trong Repository.
     *
     * @param maSuatChieu mã suất chiếu cần tìm
     * @return suất chiếu tìm được
     * @throws ValidationException nếu mã suất chiếu không hợp lệ
     * @throws EntityNotFoundException nếu không tìm thấy suất chiếu
     */
    public SuatChieu timSuatChieuTheoMa(String maSuatChieu) throws EntityNotFoundException, ValidationException {
        String maHopLe = kiemTraChuoiHopLe(maSuatChieu, "Mã suất chiếu");
        return suatChieuRepository.findById(maHopLe).orElseThrow(() -> new EntityNotFoundException("Không tìm thấy suất chiếu có mã: " + maHopLe));
    }

    /**
     * 3. Lấy tất cả suất chiếu.
     *
     * Tiền điều kiện:
     * - Repository đã được khởi tạo hợp lệ.
     *
     * Hậu điều kiện:
     * - Trả về danh sách tất cả suất chiếu, có thể rỗng.
     *
     * @return danh sách tất cả suất chiếu
     */
    public List<SuatChieu> layTatCaSuatChieu() {
        return Collections.unmodifiableList(new ArrayList<>(suatChieuRepository.findAll()));
    }

    /**
     * 4. Lấy các suất chiếu đang ở trạng thái SAP_CHIEU và có thời gian bắt đầu trong tương lai.
     *
     * Tiền điều kiện:
     * - Repository đã được khởi tạo hợp lệ.
     *
     * Hậu điều kiện:
     * - Trả về danh sách phù hợp, không thay đổi dữ liệu gốc.
     *
     * @return danh sách suất chiếu sắp diễn ra
     */
    public List<SuatChieu> laySuatChieuSapChieu() {
        LocalDateTime hienTai = LocalDateTime.now();
        List<? extends SuatChieu> ketQua = suatChieuRepository.findAllBy(
        		suat -> suat.getTrangThai() == TrangThaiSuatChieu.SAP_CHIEU && suat.getThoiGianBatDau() != null && suat.getThoiGianBatDau().isAfter(hienTai));
        return Collections.unmodifiableList(new ArrayList<>(ketQua));
    }

    /**
     * 5. Lấy các suất chiếu thuộc một phim.
     *
     * Tiền điều kiện:
     * - Mã phim không được null hoặc để trống.
     *
     * Hậu điều kiện:
     * - Trả về các suất chiếu có mã phim tương ứng.
     * - Nếu không có kết quả, trả về danh sách rỗng.
     *
     * @param maPhim mã phim cần tra cứu
     * @return danh sách suất chiếu của phim
     * @throws ValidationException nếu mã phim không hợp lệ
     */
    public List<SuatChieu> laySuatChieuTheoPhim(String maPhim) throws ValidationException {
        String maHopLe = kiemTraChuoiHopLe(maPhim, "Mã phim");
        List<? extends SuatChieu> ketQua = suatChieuRepository.findAllBy(suat -> suat.getPhim() != null && maHopLe.equals(suat.getPhim().getMaPhim()));
        return Collections.unmodifiableList(new ArrayList<>(ketQua));
    }

    /**
     * 6. Lấy các suất chiếu thuộc một phòng chiếu.
     *
     * Tiền điều kiện:
     * - Mã phòng chiếu không được null hoặc để trống.
     *
     * Hậu điều kiện:
     * - Trả về các suất chiếu có mã phòng tương ứng.
     * - Nếu không có kết quả, trả về danh sách rỗng.
     *
     * @param maPhongChieu mã phòng chiếu cần tra cứu
     * @return danh sách suất chiếu của phòng
     * @throws ValidationException nếu mã phòng không hợp lệ
     */
    public List<SuatChieu> laySuatChieuTheoPhong(String maPhongChieu) throws ValidationException {
        String maHopLe = kiemTraChuoiHopLe(maPhongChieu, "Mã phòng chiếu");
        List<? extends SuatChieu> ketQua = suatChieuRepository.findAllBy(
        		suat -> suat.getPhongChieu() != null && maHopLe.equals(suat.getPhongChieu().getMaPhongChieu()));
        return Collections.unmodifiableList(
                new ArrayList<>(ketQua));
    }

    /**
     * 7. Cập nhật thời gian của một suất chiếu.
     *
     * Tiền điều kiện:
     * - Suất chiếu tồn tại và đang ở trạng thái SAP_CHIEU.
     * - Thời gian bắt đầu ở tương lai.
     * - Thời gian kết thúc sau thời gian bắt đầu và đủ để chiếu phim.
     * - Phòng chiếu không bị trùng lịch.
     * - Suất chiếu chưa có vé đang được đặt.
     *
     * Hậu điều kiện:
     * - Thời gian bắt đầu và kết thúc được cập nhật nếu hợp lệ.
     *
     * @param maSuatChieu mã suất chiếu cần cập nhật
     * @param batDau thời gian bắt đầu mới
     * @param ketThuc thời gian kết thúc mới
     * @throws ValidationException nếu dữ liệu hoặc trạng thái không hợp lệ
     * @throws EntityNotFoundException nếu không tìm thấy suất chiếu
     * @throws ScheduleConflictException nếu lịch bị trùng
     */
    public void capNhatThoiGian(String maSuatChieu, LocalDateTime batDau, LocalDateTime ketThuc) 
    		throws EntityNotFoundException, ValidationException, ScheduleConflictException {
        SuatChieu suat = timSuatChieuTheoMa(maSuatChieu);
        kiemTraChoPhepSua(suat);
        kiemTraChuaCoVeDat(suat);
        kiemTraThoiGianTuongLai(batDau);
        kiemTraThoiLuongPhim(suat, batDau, ketThuc);
        kiemTraTrungLich(suat.getPhongChieu(), batDau, ketThuc, suat.getMaSuatChieu());
        suat.capNhatThoiGian(batDau, ketThuc);
        suatChieuRepository.update(suat.getMaSuatChieu(), suat);
    }

    /**
     * 8. Cập nhật giá vé cơ bản của suất chiếu.
     *
     * Tiền điều kiện:
     * - Suất chiếu tồn tại và đang ở trạng thái SAP_CHIEU.
     * - Giá mới phải lớn hơn 0.
     *
     * Hậu điều kiện:
     * - Giá vé cơ bản của suất chiếu được cập nhật.
     * - Giá đã lưu trong các vé được tạo trước đó không bị thay đổi.
     *
     * @param maSuatChieu mã suất chiếu
     * @param giaMoi giá vé cơ bản mới
     * @throws ValidationException nếu giá mới không hợp lệ
     * @throws EntityNotFoundException nếu không tìm thấy suất chiếu
     */
    public void capNhatGiaVeCoBan(String maSuatChieu, BigDecimal giaMoi) throws EntityNotFoundException, ValidationException {
        SuatChieu suat = timSuatChieuTheoMa(maSuatChieu);
        kiemTraChoPhepSua(suat);
        try {
            suat.capNhatGiaVeCoBan(giaMoi);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new ValidationException(e.getMessage());
        }
        suatChieuRepository.update(suat.getMaSuatChieu(), suat);
    }

    /**
     * 9. Đổi phòng chiếu của một suất chiếu.
     *
     * Tiền điều kiện:
     * - Suất chiếu tồn tại và đang ở trạng thái SAP_CHIEU.
     * - Phòng mới không null và đang hoạt động.
     * - Phòng mới không bị trùng lịch.
     * - Suất chiếu chưa có vé đang được đặt.
     *
     * Hậu điều kiện:
     * - Phòng chiếu được thay đổi nếu các điều kiện đều hợp lệ.
     *
     * @param maSuatChieu mã suất chiếu cần đổi phòng
     * @param phongMoi phòng chiếu mới
     * @throws ValidationException nếu phòng không hợp lệ hoặc suất chiếu không thể thay đổi
     * @throws EntityNotFoundException nếu không tìm thấy suất chiếu
     * @throws ScheduleConflictException nếu phòng mới bị trùng lịch
     */
    public void doiPhongChieu(String maSuatChieu, PhongChieu phongMoi) 
    		throws EntityNotFoundException, ValidationException, ScheduleConflictException {
        if (phongMoi == null) 
            throw new ValidationException("Phòng chiếu không được null!");      
        SuatChieu suat = timSuatChieuTheoMa(maSuatChieu);
        kiemTraChoPhepSua(suat);
        kiemTraChuaCoVeDat(suat);
        if (phongMoi.getTrangThai() != TrangThaiPhongChieu.HOAT_DONG) 
            throw new ValidationException("Phòng chiếu " + phongMoi.getMaPhongChieu() + " hiện không hoạt động!");      
        kiemTraTrungLich(phongMoi, suat.getThoiGianBatDau(), suat.getThoiGianKetThuc(), suat.getMaSuatChieu());
        suat.capNhatPhongChieu(phongMoi);
        suatChieuRepository.update(suat.getMaSuatChieu(), suat);
    }

    /**
     * 10. Hủy suất chiếu mà không xóa dữ liệu.
     *
     * Tiền điều kiện:
     * - Suất chiếu tồn tại và đang ở trạng thái SAP_CHIEU.
     * - Suất chiếu chưa có vé đang được đặt.
     *
     * Hậu điều kiện:
     * - Trạng thái suất chiếu chuyển thành DA_HUY.
     * - Thông tin suất chiếu vẫn được lưu trong Repository.
     *
     * @param maSuatChieu mã suất chiếu cần hủy
     * @throws EntityNotFoundException nếu không tìm thấy suất chiếu
     * @throws ValidationException nếu không được phép hủy
     */
    public void huySuatChieu(String maSuatChieu) throws EntityNotFoundException, ValidationException {
        SuatChieu suat = timSuatChieuTheoMa(maSuatChieu);
        kiemTraChoPhepSua(suat);
        kiemTraChuaCoVeDat(suat);
        suat.capNhatTrangThai(TrangThaiSuatChieu.DA_HUY);
        suatChieuRepository.update(suat.getMaSuatChieu(), suat);
    }

    /**
     * 11. Cập nhật trạng thái suất chiếu theo trình tự thông thường: SAP_CHIEU -> DANG_CHIEU -> DA_KET_THUC.
     *
     * Hủy suất chiếu phải được thực hiện bằng huySuatChieu().
     *
     * Tiền điều kiện:
     * - Mã suất chiếu hợp lệ và tồn tại.
     * - Trạng thái mới không null.
     * - Trạng thái mới là bước chuyển tiếp hợp lệ.
     *
     * Hậu điều kiện:
     * - Trạng thái suất chiếu được cập nhật nếu hợp lệ.
     *
     * @param maSuatChieu mã suất chiếu
     * @param trangThai trạng thái mới
     * @throws ValidationException nếu trạng thái chuyển đổi không hợp lệ
     * @throws EntityNotFoundException nếu không tìm thấy suất chiếu
     */
    public void capNhatTrangThai(String maSuatChieu, TrangThaiSuatChieu trangThai) throws ValidationException, EntityNotFoundException {
        if (trangThai == null) 
            throw new ValidationException("Trạng thái suất chiếu không được null!");        
        SuatChieu suat = timSuatChieuTheoMa(maSuatChieu);
        TrangThaiSuatChieu hienTai = suat.getTrangThai();
        boolean chuyenHopLe = (hienTai == TrangThaiSuatChieu.SAP_CHIEU && trangThai == TrangThaiSuatChieu.DANG_CHIEU) || (hienTai == TrangThaiSuatChieu.DANG_CHIEU && trangThai == TrangThaiSuatChieu.DA_KET_THUC);
        if (!chuyenHopLe) 
            throw new ValidationException("Chuyển trạng thái suất chiếu không hợp lệ!");        
        suat.capNhatTrangThai(trangThai);
        suatChieuRepository.update(suat.getMaSuatChieu(), suat);
    }

    /**
     * 12. Đếm tổng số suất chiếu hiện có.
     *
     * Tiền điều kiện:
     * - Repository đã được khởi tạo hợp lệ.
     *
     * Hậu điều kiện:
     * - Trả về tổng số suất chiếu, bao gồm cả suất đã hủy.
     *
     * @return tổng số suất chiếu
     */
    public long demSoLuongSuatChieu() {
        return suatChieuRepository.count();
    }

    // ==================== CÁC PHƯƠNG THỨC HỖ TRỢ ====================

    /**
     * Kiểm tra chuỗi bắt buộc và chuyển lỗi đầu vào thành ValidationException của tầng nghiệp vụ.
     */
    private static String kiemTraChuoiHopLe(String giaTri, String tenThuocTinh) throws ValidationException {
        try {
            return ValidationUtils.kiemTraChuoiBatBuoc(giaTri, tenThuocTinh);
        } catch (IllegalArgumentException e) {
            throw new ValidationException(e.getMessage());
        }
    }

    /**
     * Kiểm tra thời điểm bắt đầu phải nằm trong tương lai.
     */
    private void kiemTraThoiGianTuongLai(LocalDateTime batDau) throws ValidationException {
        if (batDau == null) 
            throw new ValidationException("Thời gian bắt đầu không được null!");        
        if (!batDau.isAfter(LocalDateTime.now())) 
            throw new ValidationException("Thời gian bắt đầu phải ở tương lai!");
        
    }

    /**
     * Kiểm tra khoảng thời gian đủ dài để chiếu hết phim.
     */
    private void kiemTraThoiLuongPhim(SuatChieu suat, LocalDateTime batDau, LocalDateTime ketThuc) throws ValidationException {
        if (suat.getPhim() == null) 
            throw new ValidationException("Suất chiếu chưa có thông tin phim!");        
        if (batDau == null || ketThuc == null) 
            throw new ValidationException("Thời gian bắt đầu và kết thúc không được null!");        
        if (!ketThuc.isAfter(batDau)) 
            throw new ValidationException("Thời gian kết thúc phải sau thời gian bắt đầu!");        
        int thoiLuongPhim = suat.getPhim().getThoiLuong();
        if (thoiLuongPhim <= 0) 
            throw new ValidationException("Thời lượng phim phải lớn hơn 0!");       
        Duration thoiLuongSuat = Duration.between(batDau, ketThuc);
        Duration thoiLuongCan = Duration.ofMinutes(thoiLuongPhim);
        if (thoiLuongSuat.compareTo(thoiLuongCan) < 0) 
            throw new ValidationException("Thời gian suất chiếu ngắn hơn thời lượng phim!");      
    }

    /**
     * Chỉ cho phép sửa hoặc hủy suất chiếu ở trạng thái SAP_CHIEU.
     */
    private void kiemTraChoPhepSua(SuatChieu suat) throws ValidationException {
        if (suat.getTrangThai() != TrangThaiSuatChieu.SAP_CHIEU) {
            throw new ValidationException("Chỉ được thay đổi suất chiếu ở trạng thái sắp chiếu!");
        }
    }

    /**
     * Không cho đổi thời gian, đổi phòng hoặc hủy suất chiếu
     * khi còn vé đang được đặt.
     */
    private void kiemTraChuaCoVeDat(SuatChieu suat) throws ValidationException {
        List<? extends VeXemPhim> veDaDat = veRepository.findAllBy(
        		ve -> ve.getSuatChieu() != null && suat.getMaSuatChieu().equals(ve.getSuatChieu().getMaSuatChieu()) && ve.kiemTraVeDaDat());
        if (!veDaDat.isEmpty()) 
            throw new ValidationException("Suất chiếu đã có vé được đặt. " + "Cần xử lý các vé liên quan trước khi thay đổi lịch.");      
    }

    /**
     * Kiểm tra lịch chiếu của phòng có giao nhau với suất khác hay không.
     * Hai khoảng thời gian giao nhau khi: batDauMoi < ketThucCu và batDauCu < ketThucMoi.
     *
     * Bỏ qua suất đang chỉnh sửa và suất đã bị hủy.
     */
    private void kiemTraTrungLich(PhongChieu phong, LocalDateTime batDau, LocalDateTime ketThuc, String boQuaMaSuat) throws ScheduleConflictException {
        List<? extends SuatChieu> cacSuatTrung = suatChieuRepository.findAllBy(khac -> khac != null 
        		&& khac.getPhongChieu() != null && khac.getThoiGianBatDau() != null && khac.getThoiGianKetThuc() != null
            && khac.getTrangThai() != TrangThaiSuatChieu.DA_HUY && !khac.getMaSuatChieu().equals(boQuaMaSuat)
            && khac.getPhongChieu().equals(phong) && batDau.isBefore(khac.getThoiGianKetThuc()) && khac.getThoiGianBatDau().isBefore(ketThuc));
        if (!cacSuatTrung.isEmpty()) {
            SuatChieu khac = cacSuatTrung.get(0);
            throw new ScheduleConflictException("Phòng " + phong.getMaPhongChieu() + " đã có suất chiếu " + khac.getMaSuatChieu() + " trùng khung giờ " + khac.getThoiGianBatDau() + " - " + khac.getThoiGianKetThuc());
        }
    }
}
