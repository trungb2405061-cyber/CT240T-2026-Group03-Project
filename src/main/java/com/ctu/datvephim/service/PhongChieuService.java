package com.ctu.datvephim.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.ValidationException;
import com.ctu.datvephim.model.Ghe;
import com.ctu.datvephim.model.LoaiGhe;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TrangThaiPhongChieu;
import com.ctu.datvephim.model.TrangThaiSuatChieu;
import com.ctu.datvephim.model.VeXemPhim;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.util.ValidationUtils;

/**
 * Xử lý các nghiệp vụ quản lý phòng chiếu và danh sách ghế.
 *
 * Lớp sử dụng Repository để lưu trữ, tìm kiếm, cập nhật thông tin phòng chiếu trong hệ thống đặt vé xem phim.
 * Các thao tác làm thay đổi trạng thái phòng hoặc sơ đồ ghế được kiểm tra với suất chiếu và vé liên quan
 * để không ảnh hưởng đến lịch chiếu và khách hàng đã đặt vé.
 */
public class PhongChieuService {

    private final IGenericRepository<PhongChieu, String> phongChieuRepository;
    private final IGenericRepository<SuatChieu, String> suatChieuRepository;
    private final IGenericRepository<VeXemPhim, String> veRepository;

    /**
     * Khởi tạo PhongChieuService.
     *
     * Tiền điều kiện:
     * - Repository phòng chiếu, Repository suất chiếu và Repository vé không được null.
     *
     * Hậu điều kiện:
     * - Dịch vụ được khởi tạo và liên kết với ba Repository được cung cấp.
     *
     * @param phongChieuRepository Repository quản lý phòng chiếu
     * @param suatChieuRepository Repository quản lý suất chiếu, dùng để kiểm tra lịch chiếu của phòng
     * @param veRepository Repository quản lý vé xem phim, dùng để kiểm tra ghế đã phát sinh vé
     * @throws NullPointerException nếu một Repository là null
     */
    public PhongChieuService(IGenericRepository<PhongChieu, String> phongChieuRepository,
            IGenericRepository<SuatChieu, String> suatChieuRepository,
            IGenericRepository<VeXemPhim, String> veRepository) {
        this.phongChieuRepository = Objects.requireNonNull(phongChieuRepository, "Repository phòng chiếu không được null!");
        this.suatChieuRepository = Objects.requireNonNull(suatChieuRepository, "Repository suất chiếu không được null!");
        this.veRepository = Objects.requireNonNull(veRepository, "Repository vé không được null!");
    }

    /**
     * 1. Thêm phòng chiếu mới.
     *
     * Tiền điều kiện:
     * - Đối tượng phòng chiếu không được null.
     * - Mã phòng phải hợp lệ và chưa tồn tại.
     *
     * Hậu điều kiện:
     * - Nếu thành công, phòng chiếu được lưu vào Repository.
     *
     * @param phongChieu phòng chiếu cần thêm
     * @throws ValidationException nếu đối tượng phòng là null
     * @throws IllegalArgumentException nếu mã phòng không hợp lệ
     * @throws DuplicateKeyException nếu mã phòng đã tồn tại
     */
    public void themPhongChieu(PhongChieu phongChieu) throws ValidationException, DuplicateKeyException {
        if (phongChieu == null) 
            throw new ValidationException("Thông tin phòng chiếu không được null!");       
        String maPhong = ValidationUtils.kiemTraChuoiBatBuoc(phongChieu.getMaPhongChieu(), "Mã phòng chiếu");
        if (phongChieuRepository.existsById(maPhong)) 
            throw new DuplicateKeyException("Mã phòng chiếu " + maPhong + " đã tồn tại!");        
        phongChieuRepository.save(maPhong, phongChieu);
    }

    /**
     * 2. Tìm phòng chiếu theo mã.
     *
     * Tiền điều kiện:
     * - Mã phòng không được null hoặc để trống.
     *
     * Hậu điều kiện:
     * - Trả về phòng tương ứng nếu tìm thấy.
     * - Không thay đổi dữ liệu phòng chiếu.
     *
     * @param maPhongChieu mã phòng cần tìm
     * @return phòng chiếu tìm được
     * @throws IllegalArgumentException nếu mã phòng không hợp lệ
     * @throws EntityNotFoundException nếu không tìm thấy phòng
     */
    public PhongChieu timPhongChieuTheoMa(String maPhongChieu) throws EntityNotFoundException {
        String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maPhongChieu, "Mã phòng chiếu");
        return phongChieuRepository.findById(maHopLe).orElseThrow(() -> new EntityNotFoundException("Không tìm thấy phòng chiếu có mã: " + maHopLe));
    }

    /**
     * 3. Lấy toàn bộ phòng chiếu.
     *
     * Tiền điều kiện:
     * - Repository đã được khởi tạo hợp lệ.
     *
     * Hậu điều kiện:
     * - Trả về danh sách tất cả phòng chiếu, có thể rỗng.
     * - Không cho phép thêm hoặc xóa phần tử trực tiếp từ danh sách kết quả.
     *
     * @return danh sách tất cả phòng chiếu
     */
    public List<PhongChieu> layTatCaPhongChieu() {
        return Collections.unmodifiableList(new ArrayList<>(phongChieuRepository.findAll()));
    }

    /**
     * 4. Lấy các phòng chiếu đang hoạt động.
     *
     * Tiền điều kiện:
     * - Repository đã được khởi tạo hợp lệ.
     *
     * Hậu điều kiện:
     * - Chỉ trả về các phòng có trạng thái đang hoạt động.
     *
     * @return danh sách phòng chiếu đang hoạt động, có thể rỗng
     */
    public List<PhongChieu> layPhongChieuHoatDong() {
        List<? extends PhongChieu> ketQua = phongChieuRepository.findAllBy(PhongChieu::kiemTraPhongHoatDong);
        return Collections.unmodifiableList(new ArrayList<>(ketQua));
    }

    /**
     * 5. Cập nhật tên phòng chiếu.
     *
     * Tiền điều kiện:
     * - Mã phòng phải hợp lệ và tồn tại.
     * - Tên mới không được null hoặc để trống.
     *
     * Hậu điều kiện:
     * - Tên phòng được cập nhật.
     * - Loại phòng hiện tại được giữ nguyên.
     *
     * @param maPhongChieu mã phòng cần cập nhật
     * @param tenMoi tên phòng mới
     * @throws ValidationException nếu tên mới không hợp lệ
     * @throws IllegalArgumentException nếu mã phòng không hợp lệ
     * @throws EntityNotFoundException nếu không tìm thấy phòng
     */
    public void capNhatTenPhongChieu(String maPhongChieu, String tenMoi) throws ValidationException, EntityNotFoundException {
        String tenHopLe;
        try {
            tenHopLe = ValidationUtils.kiemTraChuoiBatBuoc(tenMoi, "Tên phòng chiếu");
        } catch (IllegalArgumentException e) {
            throw new ValidationException(e.getMessage());
        }
        PhongChieu phong = timPhongChieuTheoMa(maPhongChieu);
        phong.capNhatThongTin(tenHopLe);
        phongChieuRepository.update(phong.getMaPhongChieu(), phong);
    }

    /**
     * 6. Cập nhật trạng thái phòng chiếu.
     *
     * Tiền điều kiện:
     * - Mã phòng hợp lệ và tồn tại.
     * - Trạng thái mới không được null.
     * - Nếu trạng thái mới là BAO_TRI hoặc NGUNG_HOAT_DONG: phòng không có suất chiếu nào ở trạng thái
     *   SAP_CHIEU hoặc DANG_CHIEU mà thời gian kết thúc vẫn chưa qua (kể cả khi chưa có khách đặt vé).
     * - Chuyển về HOAT_DONG luôn được phép.
     *
     * Hậu điều kiện:
     * - Trạng thái phòng được cập nhật theo giá trị mới.
     * - Nếu bị từ chối, trạng thái phòng không thay đổi.
     *
     * @param maPhongChieu mã phòng cần cập nhật
     * @param trangThai trạng thái mới
     * @throws ValidationException nếu trạng thái là null hoặc phòng còn suất chiếu cần sử dụng
     * @throws IllegalArgumentException nếu mã phòng không hợp lệ
     * @throws EntityNotFoundException nếu không tìm thấy phòng
     */
    public void capNhatTrangThai(String maPhongChieu, TrangThaiPhongChieu trangThai) throws ValidationException, EntityNotFoundException {
        if (trangThai == null) 
            throw new ValidationException("Trạng thái phòng chiếu không được null!");       
        PhongChieu phong = timPhongChieuTheoMa(maPhongChieu);
        boolean ngungSuDung = trangThai == TrangThaiPhongChieu.BAO_TRI || trangThai == TrangThaiPhongChieu.NGUNG_HOAT_DONG;
        if (ngungSuDung && coSuatChieuConHoatDong(phong))
            throw new ValidationException("Phòng chiếu " + phong.getMaPhongChieu()
                    + " còn suất chiếu sắp diễn ra hoặc đang diễn ra, không thể chuyển sang trạng thái " + trangThai + "!");
        phong.capNhatTrangThai(trangThai);
        phongChieuRepository.update(phong.getMaPhongChieu(), phong);
    }

    /**
     * 7. Ngừng hoạt động phòng chiếu mà không xóa dữ liệu.
     *
     * Tiền điều kiện:
     * - Mã phòng hợp lệ và tồn tại.
     * - Phòng không còn suất chiếu sắp diễn ra hoặc đang diễn ra (xem capNhatTrangThai()).
     *
     * Hậu điều kiện:
     * - Trạng thái phòng chuyển thành NGUNG_HOAT_DONG.
     * - Dữ liệu phòng vẫn được lưu trong Repository.
     *
     * @param maPhongChieu mã phòng cần ngừng hoạt động
     * @throws ValidationException nếu phòng còn suất chiếu cần sử dụng
     * @throws IllegalArgumentException nếu mã phòng không hợp lệ
     * @throws EntityNotFoundException nếu không tìm thấy phòng
     */
    public void ngungHoatDong(String maPhongChieu) throws ValidationException, EntityNotFoundException {
        capNhatTrangThai(maPhongChieu,TrangThaiPhongChieu.NGUNG_HOAT_DONG);
    }

    /**
     * 8. Thêm ghế vật lý vào phòng chiếu.
     *
     * Tiền điều kiện:
     * - Phòng chiếu phải tồn tại và đang HOAT_DONG.
     * - Ghế không được null và phải thuộc đúng phòng.
     * - Mã ghế chưa tồn tại trong danh sách ghế của phòng.
     * - Phòng không có suất chiếu sắp diễn ra hoặc đang diễn ra (không đổi sơ đồ ghế khi khách đang chọn và đặt vé).
     *
     * Hậu điều kiện:
     * - Nếu thành công, ghế được thêm vào danh sách của phòng và Repository phòng chiếu được cập nhật.
     *
     * @param maPhongChieu mã phòng nhận ghế
     * @param ghe ghế cần thêm
     * @throws ValidationException nếu ghế không hợp lệ, không thuộc phòng, mã ghế bị trùng, phòng không hoạt động
     *         hoặc phòng còn suất chiếu cần sử dụng
     * @throws IllegalArgumentException nếu mã phòng không hợp lệ
     * @throws EntityNotFoundException nếu không tìm thấy phòng
     */
    public void themGhe(String maPhongChieu, Ghe ghe) throws ValidationException, EntityNotFoundException {
        if (ghe == null) 
            throw new ValidationException("Thông tin ghế không được null!");        
        PhongChieu phong = timPhongChieuTheoMa(maPhongChieu);
        if (ghe.getPhongChieu() == null || !phong.equals(ghe.getPhongChieu())) 
            throw new ValidationException("Ghế không thuộc phòng chiếu được chỉ định!");
        if (!phong.kiemTraPhongHoatDong())
            throw new ValidationException("Chỉ được thêm ghế vào phòng chiếu đang hoạt động!");
        kiemTraKhongConSuatChieuHoatDong(phong);
        try {
            phong.themGhe(ghe);
        } catch (IllegalArgumentException e) {
            throw new ValidationException(e.getMessage());
        }
        phongChieuRepository.update(phong.getMaPhongChieu(), phong);
    }

    /**
     * 9. Xóa ghế khỏi phòng chiếu.
     *
     * Tiền điều kiện:
     * - Mã phòng và mã ghế hợp lệ; phòng và ghế đều tồn tại.
     * - Ghế chưa từng phát sinh vé (kể cả vé đã hủy, để không làm mất thông tin lịch sử).
     * - Phòng không có suất chiếu sắp diễn ra hoặc đang diễn ra.
     *
     * Hậu điều kiện:
     * - Nếu thành công, ghế bị loại khỏi danh sách ghế của phòng và Repository phòng chiếu được cập nhật.
     * - Nếu bị từ chối, sơ đồ ghế không thay đổi.
     *
     * @param maPhongChieu mã phòng chứa ghế
     * @param maGhe mã ghế cần xóa
     * @throws ValidationException nếu mã ghế không hợp lệ, ghế đã có vé hoặc phòng còn suất chiếu cần sử dụng
     * @throws IllegalArgumentException nếu mã phòng không hợp lệ
     * @throws EntityNotFoundException nếu không tìm thấy phòng hoặc ghế
     */
    public void xoaGhe(String maPhongChieu, String maGhe) throws ValidationException, EntityNotFoundException {
        String maGheHopLe = kiemTraMaGhe(maGhe);
        PhongChieu phong = timPhongChieuTheoMa(maPhongChieu);
        timGheTrongPhong(phong, maGheHopLe);
        kiemTraGheChuaPhatSinhVe(phong, maGheHopLe);
        kiemTraKhongConSuatChieuHoatDong(phong);
        phong.xoaGhe(maGheHopLe);
        phongChieuRepository.update(phong.getMaPhongChieu(), phong);
    }

    /**
     * 10. Cập nhật loại ghế và phụ phí của một ghế trong phòng chiếu.
     *
     * Tiền điều kiện:
     * - Mã phòng và mã ghế hợp lệ; phòng và ghế đều tồn tại.
     * - Phòng đang HOAT_DONG.
     * - Loại ghế mới khác null; phụ phí mới khác null và không nhỏ hơn 0.
     * - Ghế chưa từng phát sinh vé (vé tham chiếu trực tiếp đến ghế nên sửa ghế sẽ làm đổi thông tin vé cũ).
     *
     * Hậu điều kiện:
     * - Nếu thành công, loại ghế và phụ phí được cập nhật cùng lúc và Repository phòng chiếu được cập nhật.
     * - Nếu bị từ chối, ghế không thay đổi.
     *
     * @param maPhongChieu mã phòng chứa ghế
     * @param maGhe mã ghế cần cập nhật
     * @param loaiGheMoi loại ghế mới
     * @param phuPhiMoi phụ phí mới
     * @throws ValidationException nếu dữ liệu không hợp lệ, phòng không hoạt động hoặc ghế đã có vé
     * @throws IllegalArgumentException nếu mã phòng không hợp lệ
     * @throws EntityNotFoundException nếu không tìm thấy phòng hoặc ghế
     */
    public void capNhatThongTinGhe(String maPhongChieu, String maGhe, LoaiGhe loaiGheMoi, BigDecimal phuPhiMoi)
            throws ValidationException, EntityNotFoundException {
        String maGheHopLe = kiemTraMaGhe(maGhe);
        if (loaiGheMoi == null)
            throw new ValidationException("Loại ghế không được null!");
        if (phuPhiMoi == null)
            throw new ValidationException("Phụ phí không được null!");
        if (phuPhiMoi.compareTo(BigDecimal.ZERO) < 0)
            throw new ValidationException("Phụ phí không được nhỏ hơn 0!");
        PhongChieu phong = timPhongChieuTheoMa(maPhongChieu);
        if (!phong.kiemTraPhongHoatDong())
            throw new ValidationException("Chỉ được cập nhật ghế của phòng chiếu đang hoạt động!");
        Ghe ghe = timGheTrongPhong(phong, maGheHopLe);
        kiemTraGheChuaPhatSinhVe(phong, maGheHopLe);
        ghe.capNhatPhuPhi(phuPhiMoi);
        ghe.capNhatLoaiGhe(loaiGheMoi);
        phongChieuRepository.update(phong.getMaPhongChieu(), phong);
    }

    /**
     * 11. Lấy danh sách ghế thuộc một phòng chiếu.
     *
     * Tiền điều kiện:
     * - Mã phòng phải hợp lệ và tồn tại.
     *
     * Hậu điều kiện:
     * - Trả về danh sách ghế của phòng, có thể rỗng.
     *
     * @param maPhongChieu mã phòng cần tra cứu ghế
     * @return danh sách ghế của phòng
     * @throws IllegalArgumentException nếu mã phòng không hợp lệ
     * @throws EntityNotFoundException nếu không tìm thấy phòng
     */
    public List<Ghe> layDanhSachGhe(String maPhongChieu) throws EntityNotFoundException {
        PhongChieu phong = timPhongChieuTheoMa(maPhongChieu);
        return Collections.unmodifiableList(new ArrayList<>(phong.getDanhSachGhe()));
    }

    /**
     * 12. Đếm tổng số phòng chiếu trong Repository.
     *
     * Tiền điều kiện:
     * - Repository đã được khởi tạo hợp lệ.
     *
     * Hậu điều kiện:
     * - Trả về tổng số phòng, bao gồm phòng bảo trì và phòng đã ngừng hoạt động.
     *
     * @return tổng số phòng chiếu
     */
    public long demSoLuongPhongChieu() {
        return phongChieuRepository.count();
    }

    // ==================== CÁC PHƯƠNG THỨC HỖ TRỢ ====================

    /**
     * Kiểm tra mã ghế bắt buộc và chuyển lỗi đầu vào thành ValidationException của tầng nghiệp vụ.
     */
    private static String kiemTraMaGhe(String maGhe) throws ValidationException {
        try {
            return ValidationUtils.kiemTraChuoiBatBuoc(maGhe, "Mã ghế");
        } catch (IllegalArgumentException e) {
            throw new ValidationException(e.getMessage());
        }
    }

    /**
     * Tìm ghế theo mã trong danh sách ghế của phòng.
     */
    private static Ghe timGheTrongPhong(PhongChieu phong, String maGhe) throws EntityNotFoundException {
        return phong.getDanhSachGhe().stream()
                .filter(ghe -> maGhe.equals(ghe.getMaGhe()))
                .findFirst()
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy ghế " + maGhe + " trong phòng chiếu " + phong.getMaPhongChieu()));
    }

    /**
     * Phòng được xem là còn cần sử dụng khi có suất chiếu SAP_CHIEU hoặc DANG_CHIEU
     * mà thời gian kết thúc vẫn chưa qua. Suất đã bị hủy hoặc đã kết thúc không được tính.
     * Không phụ thuộc việc suất chiếu đã có người đặt vé hay chưa.
     */
    private boolean coSuatChieuConHoatDong(PhongChieu phong) {
        LocalDateTime hienTai = LocalDateTime.now();
        List<? extends SuatChieu> cacSuat = suatChieuRepository.findAllBy(suat -> suat != null
                && suat.getPhongChieu() != null
                && phong.getMaPhongChieu().equals(suat.getPhongChieu().getMaPhongChieu())
                && (suat.getTrangThai() == TrangThaiSuatChieu.SAP_CHIEU || suat.getTrangThai() == TrangThaiSuatChieu.DANG_CHIEU)
                && suat.getThoiGianKetThuc() != null
                && suat.getThoiGianKetThuc().isAfter(hienTai));
        return !cacSuat.isEmpty();
    }

    /**
     * Không cho thay đổi sơ đồ ghế khi phòng còn suất chiếu sắp diễn ra hoặc đang diễn ra.
     */
    private void kiemTraKhongConSuatChieuHoatDong(PhongChieu phong) throws ValidationException {
        if (coSuatChieuConHoatDong(phong))
            throw new ValidationException("Phòng chiếu " + phong.getMaPhongChieu()
                    + " còn suất chiếu sắp diễn ra hoặc đang diễn ra, không thể thay đổi sơ đồ ghế!");
    }

    /**
     * Không cho xóa hoặc sửa ghế đã phát sinh vé (bất kể vé còn hiệu lực hay đã hủy),
     * vì vé tham chiếu trực tiếp đến đối tượng ghế.
     */
    private void kiemTraGheChuaPhatSinhVe(PhongChieu phong, String maGhe) throws ValidationException {
        List<? extends VeXemPhim> cacVe = veRepository.findAllBy(ve -> ve != null
                && ve.getGhe() != null
                && maGhe.equals(ve.getGhe().getMaGhe())
                && ve.getGhe().getPhongChieu() != null
                && phong.getMaPhongChieu().equals(ve.getGhe().getPhongChieu().getMaPhongChieu()));
        if (!cacVe.isEmpty())
            throw new ValidationException("Ghế " + maGhe + " đã phát sinh vé, không thể thay đổi!");
    }
}
