package com.ctu.datvephim.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.ValidationException;
import com.ctu.datvephim.model.Ghe;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.TrangThaiPhongChieu;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.util.ValidationUtils;

/**
 * Xử lý các nghiệp vụ quản lý phòng chiếu và danh sách ghế.
 *
 * Lớp sử dụng Repository để lưu trữ, tìm kiếm, cập nhật thông tin phòng chiếu trong hệ thống đặt vé xem phim.
 */
public class PhongChieuService {

    private final IGenericRepository<PhongChieu, String> phongChieuRepository;

    /**
     * Khởi tạo PhongChieuService.
     *
     * Tiền điều kiện:
     * - Repository phòng chiếu không được null.
     *
     * Hậu điều kiện:
     * - Dịch vụ được khởi tạo và liên kết với Repository.
     *
     * @param phongChieuRepository Repository quản lý phòng chiếu
     * @throws NullPointerException nếu Repository là null
     */
    public PhongChieuService(IGenericRepository<PhongChieu, String> phongChieuRepository) {
        this.phongChieuRepository = Objects.requireNonNull(phongChieuRepository, "Repository phòng chiếu không được null!");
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
     *
     * Hậu điều kiện:
     * - Trạng thái phòng được cập nhật theo giá trị mới.
     *
     * @param maPhongChieu mã phòng cần cập nhật
     * @param trangThai trạng thái mới
     * @throws ValidationException nếu trạng thái là null
     * @throws IllegalArgumentException nếu mã phòng không hợp lệ
     * @throws EntityNotFoundException nếu không tìm thấy phòng
     */
    public void capNhatTrangThai(String maPhongChieu, TrangThaiPhongChieu trangThai) throws ValidationException, EntityNotFoundException {
        if (trangThai == null) 
            throw new ValidationException("Trạng thái phòng chiếu không được null!");       
        PhongChieu phong = timPhongChieuTheoMa(maPhongChieu);
        phong.capNhatTrangThai(trangThai);
        phongChieuRepository.update(phong.getMaPhongChieu(), phong);
    }

    /**
     * 7. Ngừng hoạt động phòng chiếu mà không xóa dữ liệu.
     *
     * Tiền điều kiện:
     * - Mã phòng hợp lệ và tồn tại.
     *
     * Hậu điều kiện:
     * - Trạng thái phòng chuyển thành NGUNG_HOAT_DONG.
     * - Dữ liệu phòng vẫn được lưu trong Repository.
     *
     * @param maPhongChieu mã phòng cần ngừng hoạt động
     * @throws ValidationException nếu dữ liệu cập nhật không hợp lệ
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
     * - Phòng chiếu phải tồn tại.
     * - Ghế không được null và phải thuộc đúng phòng.
     * - Mã ghế chưa tồn tại trong danh sách ghế của phòng.
     *
     * Hậu điều kiện:
     * - Nếu thành công, ghế được thêm vào danh sách của phòng.
     *
     * @param maPhongChieu mã phòng nhận ghế
     * @param ghe ghế cần thêm
     * @throws ValidationException nếu ghế không hợp lệ, không thuộc phòng hoặc mã ghế bị trùng
     * @throws IllegalArgumentException nếu mã phòng không hợp lệ
     * @throws EntityNotFoundException nếu không tìm thấy phòng
     */
    public void themGhe(String maPhongChieu, Ghe ghe) throws ValidationException, EntityNotFoundException {
        if (ghe == null) 
            throw new ValidationException("Thông tin ghế không được null!");        
        PhongChieu phong = timPhongChieuTheoMa(maPhongChieu);
        if (ghe.getPhongChieu() == null || !phong.equals(ghe.getPhongChieu())) 
            throw new ValidationException("Ghế không thuộc phòng chiếu được chỉ định!");
        
        try {
            phong.themGhe(ghe);
        } catch (IllegalArgumentException e) {
            throw new ValidationException(e.getMessage());
        }
        phongChieuRepository.update(phong.getMaPhongChieu(), phong);
    }

    /**
     * 9. Lấy danh sách ghế thuộc một phòng chiếu.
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
     * 10. Đếm tổng số phòng chiếu trong Repository.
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
}
