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
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TrangThaiPhongChieu;
import com.ctu.datvephim.model.TrangThaiSuatChieu;
import com.ctu.datvephim.model.VeXemPhim;
import com.ctu.datvephim.pattern.strategy.SapXepSuatChieuStrategy;
import com.ctu.datvephim.pattern.strategy.SapXepTheoThoiGian;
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
    private final IGenericRepository<PhongChieu, String> phongChieuRepository;
    private final IGenericRepository<Phim, String> phimRepository;

    /**
     * Khởi tạo SuatChieuService.
     *
     * Tiền điều kiện:
     * - Repository suất chiếu, Repository vé, Repository phòng chiếu và Repository phim không được null.
     *
     * Hậu điều kiện:
     * - Dịch vụ được liên kết với bốn Repository được cung cấp.
     *
     * @param suatChieuRepository Repository quản lý suất chiếu
     * @param veRepository Repository quản lý vé xem phim
     * @param phongChieuRepository Repository quản lý phòng chiếu, dùng để xác nhận phòng có tồn tại trong hệ thống
     * @param phimRepository Repository quản lý phim, dùng để xác nhận phim có tồn tại trong hệ thống
     * @throws NullPointerException nếu một Repository là null
     */
    public SuatChieuService(IGenericRepository<SuatChieu, String> suatChieuRepository, IGenericRepository<VeXemPhim, String> veRepository,
            IGenericRepository<PhongChieu, String> phongChieuRepository, IGenericRepository<Phim, String> phimRepository) {
        this.suatChieuRepository = Objects.requireNonNull(suatChieuRepository, "Repository suất chiếu không được null!");
        this.veRepository = Objects.requireNonNull(veRepository, "Repository vé không được null!");
        this.phongChieuRepository = Objects.requireNonNull(phongChieuRepository, "Repository phòng chiếu không được null!");
        this.phimRepository = Objects.requireNonNull(phimRepository, "Repository phim không được null!");
    }

    /**
     * 1. Thêm suất chiếu mới.
     *
     * Tiền điều kiện:
     * - Đối tượng suất chiếu không được null.
     * - Mã suất chiếu hợp lệ và chưa tồn tại.
     * - Phim và phòng chiếu phải thực sự tồn tại trong Repository (tìm theo mã).
     * - Phim (bản lưu trong Repository) đang kinh doanh và phòng chiếu (bản lưu trong Repository) đang hoạt động.
     * - Suất chiếu mới có trạng thái SAP_CHIEU.
     * - Thời gian bắt đầu ở tương lai, thời gian kết thúc hợp lệ và đủ dài để chiếu hết phim.
     * - Phòng chiếu không có suất khác bị trùng lịch.
     *
     * Hậu điều kiện:
     * - Nếu thành công, suất chiếu được lưu vào Repository và liên kết với đúng đối tượng phim, phòng chiếu lấy từ Repository
     *   (không dùng đối tượng do bên ngoài truyền vào).
     * - Nếu bị từ chối, đối tượng suất chiếu truyền vào không bị thay đổi.
     *
     * @param suatChieu suất chiếu cần thêm
     * @throws ValidationException nếu dữ liệu hoặc trạng thái không hợp lệ, hoặc phim/phòng chiếu không tồn tại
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
        PhongChieu phong = layPhongTuRepository(suatChieu.getPhongChieu());
        Phim phim = layPhimTuRepository(suatChieu.getPhim());
        if (phong.getTrangThai() != TrangThaiPhongChieu.HOAT_DONG) 
            throw new ValidationException("Phòng chiếu " + phong.getMaPhongChieu() + " hiện không hoạt động!");        
        if (!phim.isDangKinhDoanh()) 
            throw new ValidationException("Phim " + phim.getMaPhim() + " đã ngừng kinh doanh!");        
        if (suatChieu.getTrangThai() != TrangThaiSuatChieu.SAP_CHIEU) 
            throw new ValidationException("Suất chiếu mới phải ở trạng thái SAP_CHIEU!");       
        LocalDateTime batDau = suatChieu.getThoiGianBatDau();
        LocalDateTime ketThuc = suatChieu.getThoiGianKetThuc();
        kiemTraThoiGianTuongLai(batDau);
        kiemTraThoiLuongPhim(phim, batDau, ketThuc);
        kiemTraTrungLich(phong, batDau, ketThuc, maSuat);
        suatChieu.capNhatPhongChieu(phong);
        suatChieu.capNhatPhim(phim);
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
     * 2b. Tìm chi tiết suất chiếu công khai còn có thể đặt vé theo mã.
     *
     * Khác với timSuatChieuTheoMa(), phương thức này áp dụng cùng quy tắc kiểm tra
     * điều kiện đặt vé công khai như laySuatChieuCoTheDatVe().
     *
     * Tiền điều kiện:
     * - Mã suất chiếu không được null hoặc để trống.
     *
     * Hậu điều kiện:
     * - Trả về suất chiếu tương ứng nếu tồn tại và còn đủ điều kiện đặt vé.
     * - Không thay đổi dữ liệu trong Repository.
     *
     * @param maSuatChieu mã suất chiếu cần tìm
     * @return suất chiếu công khai có thể đặt vé
     * @throws ValidationException nếu mã suất chiếu không hợp lệ
     * @throws EntityNotFoundException nếu không tìm thấy suất chiếu hoặc suất chiếu không còn điều kiện đặt vé
     */
    public SuatChieu timSuatChieuCoTheDatVeTheoMa(String maSuatChieu)
            throws EntityNotFoundException, ValidationException {
        SuatChieu suat = timSuatChieuTheoMa(maSuatChieu);
        if (!laSuatChieuCoTheDatVe(suat, LocalDateTime.now())) {
            throw new EntityNotFoundException(
                    "Suất chiếu " + suat.getMaSuatChieu() + " không còn điều kiện đặt vé");
        }
        return suat;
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
     * 5. Lấy các suất chiếu khách hàng có thể đặt vé.
     *
     * Khác với laySuatChieuSapChieu(), phương thức này còn kiểm tra phim và phòng chiếu của từng suất.
     * Phương thức giữ nguyên hành vi cũ: mặc định sắp xếp theo thời gian bắt đầu tăng dần,
     * bằng cách gọi bản overload với SapXepTheoThoiGian (Strategy Pattern).
     *
     * Tiền điều kiện:
     * - Repository đã được khởi tạo hợp lệ.
     *
     * Hậu điều kiện:
     * - Chỉ trả về suất chiếu thỏa mãn tất cả: trạng thái SAP_CHIEU; thời gian bắt đầu sau thời điểm hiện tại;
     *   phim khác null và đang kinh doanh; phòng chiếu khác null và đang hoạt động.
     * - Danh sách được sắp xếp theo thời gian bắt đầu tăng dần và là danh sách chỉ đọc.
     * - Không thay đổi dữ liệu gốc.
     *
     * @return danh sách suất chiếu có thể đặt vé
     */
    public List<SuatChieu> laySuatChieuCoTheDatVe() {
        return laySuatChieuCoTheDatVe(new SapXepTheoThoiGian());
    }

    /**
     * 5b. Lấy các suất chiếu khách hàng có thể đặt vé, sắp xếp theo chiến lược được chọn (Strategy Pattern).
     *
     * Điều kiện lọc giống hệt laySuatChieuCoTheDatVe() không tham số; chỉ phần thuật toán sắp xếp
     * được giao cho strategy.
     *
     * Quy trình:
     * - Lọc các suất chiếu đáp ứng điều kiện đặt vé.
     * - Truyền bản sao chỉ đọc của danh sách hợp lệ cho strategy.
     * - Nhận danh sách đã sắp xếp và trả về dưới dạng danh sách chỉ đọc.
     *
     * Tiền điều kiện:
     * - strategy không null.
     *
     * Hậu điều kiện:
     * - Chỉ trả về suất chiếu thỏa mãn tất cả: trạng thái SAP_CHIEU; thời gian bắt đầu sau thời điểm hiện tại;
     *   phim khác null và đang kinh doanh; phòng chiếu khác null và đang hoạt động.
     * - Thứ tự kết quả do strategy quyết định; kết quả là danh sách chỉ đọc.
     * - Không sắp xếp trực tiếp danh sách do Repository quản lý và không thay đổi dữ liệu gốc.
     *
     * @param strategy chiến lược sắp xếp (ví dụ SapXepTheoThoiGian, SapXepTheoGiaVe)
     * @return danh sách suất chiếu có thể đặt vé đã sắp xếp
     * @throws NullPointerException nếu strategy là null, hoặc strategy trả về null
     */
    public List<SuatChieu> laySuatChieuCoTheDatVe(SapXepSuatChieuStrategy strategy) {
        Objects.requireNonNull(strategy, "Strategy sắp xếp không được null!");
        List<SuatChieu> hopLe = Collections.unmodifiableList(layDanhSachCoTheDatVe());
        List<SuatChieu> daSapXep = Objects.requireNonNull(strategy.sapXep(hopLe), "Strategy sắp xếp trả về null!");
        return Collections.unmodifiableList(new ArrayList<>(daSapXep));
    }

    /**
     * 5c. Lấy các suất chiếu khách hàng có thể đặt vé của một phim đang kinh doanh,
     * mặc định sắp xếp theo thời gian bắt đầu tăng dần.
     *
     * Tiền điều kiện:
     * - Mã phim hợp lệ, tồn tại trong Repository và đang kinh doanh.
     *
     * Hậu điều kiện:
     * - Chỉ trả về các suất chiếu có thể đặt vé thuộc đúng phim được yêu cầu.
     * - Danh sách kết quả được sắp xếp theo thời gian bắt đầu tăng dần và là danh sách chỉ đọc.
     * - Không thay đổi dữ liệu trong Repository.
     *
     * @param maPhim mã phim cần tra cứu
     * @return danh sách suất chiếu có thể đặt vé của phim, có thể rỗng
     * @throws ValidationException nếu mã phim không hợp lệ
     * @throws EntityNotFoundException nếu phim không tồn tại hoặc đã ngừng kinh doanh
     */
    public List<SuatChieu> laySuatChieuCoTheDatVeTheoPhim(String maPhim)
            throws EntityNotFoundException, ValidationException {
        return laySuatChieuCoTheDatVeTheoPhim(maPhim, new SapXepTheoThoiGian());
    }

    /**
     * 5d. Lấy các suất chiếu khách hàng có thể đặt vé của một phim đang kinh doanh,
     * sắp xếp theo chiến lược được chọn (Strategy Pattern).
     *
     * Tái sử dụng cùng bộ quy tắc lọc của laySuatChieuCoTheDatVe() và chỉ giữ lại
     * các suất chiếu thuộc đúng phim yêu cầu.
     *
     * Tiền điều kiện:
     * - strategy không null.
     * - maPhim không null hoặc để trống.
     * - Phim tồn tại trong Repository và đang kinh doanh.
     *
     * Hậu điều kiện:
     * - Chỉ trả về các suất chiếu có thể đặt vé thuộc đúng phim được yêu cầu.
     * - Trả về danh sách rỗng nếu phim hợp lệ nhưng chưa có suất chiếu phù hợp.
     * - Thứ tự kết quả do strategy quyết định; kết quả là danh sách chỉ đọc.
     * - Không thay đổi dữ liệu gốc trong Repository.
     *
     * @param maPhim mã phim cần tra cứu
     * @param strategy chiến lược sắp xếp (ví dụ SapXepTheoThoiGian, SapXepTheoGiaVe)
     * @return danh sách suất chiếu có thể đặt vé của phim đã sắp xếp
     * @throws NullPointerException nếu strategy là null hoặc strategy trả về null
     * @throws ValidationException nếu mã phim không hợp lệ
     * @throws EntityNotFoundException nếu phim không tồn tại hoặc đã ngừng kinh doanh
     */
    public List<SuatChieu> laySuatChieuCoTheDatVeTheoPhim(String maPhim, SapXepSuatChieuStrategy strategy)
            throws EntityNotFoundException, ValidationException {
        Objects.requireNonNull(strategy, "Strategy sắp xếp không được null!");
        String maHopLe = kiemTraChuoiHopLe(maPhim, "Mã phim");
        Phim phim = phimRepository.findById(maHopLe)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy phim có mã: " + maHopLe));
        if (!phim.isDangKinhDoanh()) {
            throw new EntityNotFoundException("Không tìm thấy phim đang kinh doanh có mã: " + maHopLe);
        }
        List<SuatChieu> hopLeTheoPhim = new ArrayList<>();
        for (SuatChieu suat : layDanhSachCoTheDatVe()) {
            if (maHopLe.equals(suat.getPhim().getMaPhim())) {
                hopLeTheoPhim.add(suat);
            }
        }
        List<SuatChieu> daSapXep = Objects.requireNonNull(
                strategy.sapXep(Collections.unmodifiableList(hopLeTheoPhim)),
                "Strategy sắp xếp trả về null!");
        return Collections.unmodifiableList(new ArrayList<>(daSapXep));
    }

    /**
     * 6. Lấy các suất chiếu thuộc một phim.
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
     * 7. Lấy các suất chiếu thuộc một phòng chiếu.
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
     * 8. Cập nhật thời gian của một suất chiếu.
     *
     * Tiền điều kiện:
     * - Suất chiếu tồn tại, đang ở trạng thái SAP_CHIEU và chưa đến giờ bắt đầu.
     * - Thời gian bắt đầu mới ở tương lai.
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
        kiemTraThoiLuongPhim(suat.getPhim(), batDau, ketThuc);
        kiemTraTrungLich(suat.getPhongChieu(), batDau, ketThuc, suat.getMaSuatChieu());
        suat.capNhatThoiGian(batDau, ketThuc);
        suatChieuRepository.update(suat.getMaSuatChieu(), suat);
    }

    /**
     * 9. Cập nhật giá vé cơ bản của suất chiếu.
     *
     * Tiền điều kiện:
     * - Suất chiếu tồn tại, đang ở trạng thái SAP_CHIEU và chưa đến giờ bắt đầu.
     * - Suất chiếu chưa có vé đang được đặt (để mọi khách của cùng một suất chiếu có cùng chính sách giá).
     * - Giá mới phải lớn hơn 0.
     *
     * Hậu điều kiện:
     * - Giá vé cơ bản của suất chiếu được cập nhật.
     *
     * @param maSuatChieu mã suất chiếu
     * @param giaMoi giá vé cơ bản mới
     * @throws ValidationException nếu giá mới không hợp lệ, suất chiếu không được phép sửa hoặc đã có vé được đặt
     * @throws EntityNotFoundException nếu không tìm thấy suất chiếu
     */
    public void capNhatGiaVeCoBan(String maSuatChieu, BigDecimal giaMoi) throws EntityNotFoundException, ValidationException {
        SuatChieu suat = timSuatChieuTheoMa(maSuatChieu);
        kiemTraChoPhepSua(suat);
        kiemTraChuaCoVeDat(suat);
        try {
            suat.capNhatGiaVeCoBan(giaMoi);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new ValidationException(e.getMessage());
        }
        suatChieuRepository.update(suat.getMaSuatChieu(), suat);
    }

    /**
     * 10. Đổi phòng chiếu của một suất chiếu.
     *
     * Tiền điều kiện:
     * - Suất chiếu tồn tại, đang ở trạng thái SAP_CHIEU và chưa đến giờ bắt đầu.
     * - Phòng mới không null và thực sự tồn tại trong Repository phòng chiếu (tìm theo mã).
     * - Phòng mới (bản lưu trong Repository) đang hoạt động.
     * - Phòng mới không bị trùng lịch.
     * - Suất chiếu chưa có vé đang được đặt.
     *
     * Hậu điều kiện:
     * - Phòng chiếu được thay đổi nếu các điều kiện đều hợp lệ.
     * - Suất chiếu được liên kết với đối tượng phòng lấy từ Repository, không phải đối tượng truyền vào.
     *
     * @param maSuatChieu mã suất chiếu cần đổi phòng
     * @param phongMoi phòng chiếu mới
     * @throws ValidationException nếu phòng không hợp lệ, không tồn tại hoặc suất chiếu không thể thay đổi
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
        PhongChieu phongTrongRepo = layPhongTuRepository(phongMoi);
        if (phongTrongRepo.getTrangThai() != TrangThaiPhongChieu.HOAT_DONG) 
            throw new ValidationException("Phòng chiếu " + phongTrongRepo.getMaPhongChieu() + " hiện không hoạt động!");      
        kiemTraTrungLich(phongTrongRepo, suat.getThoiGianBatDau(), suat.getThoiGianKetThuc(), suat.getMaSuatChieu());
        suat.capNhatPhongChieu(phongTrongRepo);
        suatChieuRepository.update(suat.getMaSuatChieu(), suat);
    }

    /**
     * 11. Hủy suất chiếu mà không xóa dữ liệu.
     *
     * Tiền điều kiện:
     * - Suất chiếu tồn tại, đang ở trạng thái SAP_CHIEU và chưa đến giờ bắt đầu.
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
     * 12. Cập nhật trạng thái suất chiếu theo trình tự thông thường: SAP_CHIEU -> DANG_CHIEU -> DA_KET_THUC.
     *
     * Hủy suất chiếu phải được thực hiện bằng huySuatChieu(); không cho quay ngược hoặc nhảy bước trạng thái.
     *
     * Tiền điều kiện:
     * - Mã suất chiếu hợp lệ và tồn tại.
     * - Trạng thái mới không null và không phải DA_HUY.
     * - Trạng thái mới là bước chuyển tiếp hợp lệ.
     * - SAP_CHIEU -> DANG_CHIEU chỉ khi thời điểm hiện tại đã đạt hoặc vượt giờ bắt đầu.
     * - DANG_CHIEU -> DA_KET_THUC chỉ khi thời điểm hiện tại đã đạt hoặc vượt giờ kết thúc.
     *
     * Hậu điều kiện:
     * - Trạng thái suất chiếu được cập nhật nếu hợp lệ; nếu bị từ chối, trạng thái không thay đổi.
     *
     * @param maSuatChieu mã suất chiếu
     * @param trangThai trạng thái mới
     * @throws ValidationException nếu trạng thái chuyển đổi không hợp lệ hoặc chưa đến thời điểm chuyển
     * @throws EntityNotFoundException nếu không tìm thấy suất chiếu
     */
    public void capNhatTrangThai(String maSuatChieu, TrangThaiSuatChieu trangThai) throws ValidationException, EntityNotFoundException {
        if (trangThai == null) 
            throw new ValidationException("Trạng thái suất chiếu không được null!");        
        SuatChieu suat = timSuatChieuTheoMa(maSuatChieu);
        TrangThaiSuatChieu hienTai = suat.getTrangThai();
        LocalDateTime bayGio = LocalDateTime.now();
        if (trangThai == TrangThaiSuatChieu.DA_HUY) 
            throw new ValidationException("Không thể hủy suất chiếu bằng phương thức này, hãy dùng huySuatChieu()!");
        if (hienTai == TrangThaiSuatChieu.SAP_CHIEU && trangThai == TrangThaiSuatChieu.DANG_CHIEU) {
            if (suat.getThoiGianBatDau() == null || bayGio.isBefore(suat.getThoiGianBatDau())) 
                throw new ValidationException("Chưa đến giờ bắt đầu suất chiếu, không thể chuyển sang DANG_CHIEU!");
        } else if (hienTai == TrangThaiSuatChieu.DANG_CHIEU && trangThai == TrangThaiSuatChieu.DA_KET_THUC) {
            if (suat.getThoiGianKetThuc() == null || bayGio.isBefore(suat.getThoiGianKetThuc())) 
                throw new ValidationException("Chưa đến giờ kết thúc suất chiếu, không thể chuyển sang DA_KET_THUC!");
        } else {
            throw new ValidationException("Chuyển trạng thái suất chiếu không hợp lệ!");
        }
        suat.capNhatTrangThai(trangThai);
        suatChieuRepository.update(suat.getMaSuatChieu(), suat);
    }

    /**
     * 13. Đếm tổng số suất chiếu hiện có.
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
    private void kiemTraThoiLuongPhim(Phim phim, LocalDateTime batDau, LocalDateTime ketThuc) throws ValidationException {
        if (phim == null) 
            throw new ValidationException("Suất chiếu chưa có thông tin phim!");        
        if (batDau == null || ketThuc == null) 
            throw new ValidationException("Thời gian bắt đầu và kết thúc không được null!");        
        if (!ketThuc.isAfter(batDau)) 
            throw new ValidationException("Thời gian kết thúc phải sau thời gian bắt đầu!");        
        int thoiLuongPhim = phim.getThoiLuong();
        if (thoiLuongPhim <= 0) 
            throw new ValidationException("Thời lượng phim phải lớn hơn 0!");       
        Duration thoiLuongSuat = Duration.between(batDau, ketThuc);
        Duration thoiLuongCan = Duration.ofMinutes(thoiLuongPhim);
        if (thoiLuongSuat.compareTo(thoiLuongCan) < 0) 
            throw new ValidationException("Thời gian suất chiếu ngắn hơn thời lượng phim!");      
    }

    /**
     * Kiểm tra một suất chiếu có thỏa đầy đủ điều kiện công khai để khách hàng đặt vé hay không.
     * Điều kiện: khác null, trạng thái SAP_CHIEU, giờ bắt đầu ở tương lai,
     * phim đang kinh doanh và phòng chiếu đang hoạt động.
     */
    private boolean laSuatChieuCoTheDatVe(SuatChieu suat, LocalDateTime hienTai) {
        return suat != null
                && suat.getTrangThai() == TrangThaiSuatChieu.SAP_CHIEU
                && suat.getThoiGianBatDau() != null && suat.getThoiGianBatDau().isAfter(hienTai)
                && suat.getPhim() != null && suat.getPhim().isDangKinhDoanh()
                && suat.getPhongChieu() != null && suat.getPhongChieu().getTrangThai() == TrangThaiPhongChieu.HOAT_DONG;
    }

    /**
     * Lọc các suất chiếu khách hàng được phép đặt vé (chưa sắp xếp). Dùng chung cho mọi cách sắp xếp.
     * Điều kiện: SAP_CHIEU, giờ bắt đầu ở tương lai, phim đang kinh doanh, phòng đang hoạt động.
     * Trả về danh sách mới, không phải danh sách do Repository quản lý.
     */
    private List<SuatChieu> layDanhSachCoTheDatVe() {
        LocalDateTime hienTai = LocalDateTime.now();
        List<? extends SuatChieu> ketQua = suatChieuRepository.findAllBy(
                suat -> laSuatChieuCoTheDatVe(suat, hienTai));
        return new ArrayList<>(ketQua);
    }

    /**
     * Chỉ cho phép sửa (đổi giờ, đổi phòng, đổi giá) hoặc hủy suất chiếu khi đồng thời:
     * - trạng thái hiện tại là SAP_CHIEU;
     * - thời gian bắt đầu vẫn ở tương lai (tránh trường hợp suất đã quá giờ nhưng trạng thái chưa kịp cập nhật).
     */
    private void kiemTraChoPhepSua(SuatChieu suat) throws ValidationException {
        if (suat.getTrangThai() != TrangThaiSuatChieu.SAP_CHIEU) {
            throw new ValidationException("Chỉ được thay đổi suất chiếu ở trạng thái sắp chiếu!");
        }
        if (suat.getThoiGianBatDau() == null || !suat.getThoiGianBatDau().isAfter(LocalDateTime.now())) {
            throw new ValidationException("Suất chiếu đã đến giờ bắt đầu, không thể thay đổi hoặc hủy!");
        }
    }

    /**
     * Lấy phòng chiếu thực sự đang lưu trong Repository theo mã của phòng được truyền vào.
     * Từ chối nếu phòng không tồn tại trong hệ thống.
     */
    private PhongChieu layPhongTuRepository(PhongChieu phong) throws ValidationException {
        String maPhong = kiemTraChuoiHopLe(phong.getMaPhongChieu(), "Mã phòng chiếu");
        return phongChieuRepository.findById(maPhong)
                .orElseThrow(() -> new ValidationException("Phòng chiếu " + maPhong + " không tồn tại trong hệ thống!"));
    }

    /**
     * Lấy phim thực sự đang lưu trong Repository theo mã của phim được truyền vào.
     * Từ chối nếu phim không tồn tại trong hệ thống.
     */
    private Phim layPhimTuRepository(Phim phim) throws ValidationException {
        String maPhim = kiemTraChuoiHopLe(phim.getMaPhim(), "Mã phim");
        return phimRepository.findById(maPhim)
                .orElseThrow(() -> new ValidationException("Phim " + maPhim + " không tồn tại trong hệ thống!"));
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
