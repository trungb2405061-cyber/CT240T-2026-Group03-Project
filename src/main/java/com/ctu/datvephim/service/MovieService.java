package com.ctu.datvephim.service;

import java.time.LocalDateTime;

import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TrangThaiSuatChieu;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import com.ctu.datvephim.concurrent.BookingOperationCoordinator;
import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.ValidationException;
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.util.MovieImageValidator;
import com.ctu.datvephim.util.ValidationUtils;

/**
 * Xử lý các nghiệp vụ quản lý phim trong hệ thống đặt vé xem phim.
 *
 * Lớp này kết hợp đối tượng Phim với IGenericRepository để thực hiện
 * các chức năng thêm, tìm kiếm, cập nhật và ngừng kinh doanh phim.
 */
public class MovieService {
	private final IGenericRepository<Phim, String> phimRepository;
	private final IGenericRepository<SuatChieu, String> suatChieuRepository;
	private final BookingOperationCoordinator coordinator;

	/**
	 * Khởi tạo MovieService với Repository phim và suất chiếu.
	 *
	 * Tiền điều kiện:
	 * - Hai Repository phải khác null.
	 *
	 * Hậu điều kiện:
	 * - MovieService được liên kết với hai Repository.
	 *
	 * @param phimRepository Repository quản lý phim
	 * @param suatChieuRepository Repository quản lý suất chiếu
	 * @throws NullPointerException nếu một trong hai Repository là null
	 */
	public MovieService(
	        IGenericRepository<Phim, String> phimRepository,
	        IGenericRepository<SuatChieu, String> suatChieuRepository) {
	    this(phimRepository, suatChieuRepository, new BookingOperationCoordinator());
	}

	/**
	 * Khởi tạo MovieService với thành phần điều phối xử lý đồng thời dùng chung.
	 *
	 * @param phimRepository Repository quản lý phim
	 * @param suatChieuRepository Repository quản lý suất chiếu
	 * @param coordinator thành phần điều phối khóa đọc/ghi dùng chung
	 * @throws NullPointerException nếu một trong các tham số là null
	 */
	public MovieService(
	        IGenericRepository<Phim, String> phimRepository,
	        IGenericRepository<SuatChieu, String> suatChieuRepository,
	        BookingOperationCoordinator coordinator) {
	    this.phimRepository = Objects.requireNonNull(phimRepository, "Repository phim không được null!");
	    this.suatChieuRepository = Objects.requireNonNull(suatChieuRepository, "Repository suất chiếu không được null!");
	    this.coordinator = Objects.requireNonNull(coordinator, "BookingOperationCoordinator không được null!");
	}
	/**
     * 1. Thêm phim mới vào hệ thống.
     *
     * Tiền điều kiện:
     * - Đối tượng phim không được null.
     * - Mã phim phải hợp lệ và chưa tồn tại trong Repository.
     *
     * Hậu điều kiện:
     * - Nếu thành công, phim được lưu vào Repository theo mã phim.
     * - Nếu mã phim đã tồn tại, dữ liệu không được thêm lần nữa.
     * 
     * Dữ liệu ảnh bìa được kiểm tra trước khi lưu phim.
	 * Ảnh bìa là dữ liệu tùy chọn nhưng phải đáp ứng các quy định về định dạng và kích thước nếu được cung cấp.
	 *
     * @param phim đối tượng phim cần thêm
     * @throws ValidationException nếu đối tượng phim là null
     * @throws IllegalArgumentException nếu mã phim không hợp lệ
     * @throws DuplicateKeyException nếu mã phim đã tồn tại
     */
	public void themPhim(Phim phim) throws ValidationException, DuplicateKeyException {
		if(phim == null)
			throw new ValidationException("Thông tin phim không được null!");
		String maPhim = ValidationUtils.kiemTraChuoiBatBuoc(phim.getMaPhim(), "Mã phim");
		MovieImageValidator.kiemTraHinhAnh(phim.getHinhAnh());
		try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaGhi()) {
			if(phimRepository.existsById(maPhim))
				throw new DuplicateKeyException("Mã phim " + maPhim + " đã tồn tại!");
			phimRepository.save(maPhim, phim);
		}
	}
	
	/**
     * 2. Tìm phim theo mã định danh.
     *
     * Tiền điều kiện:
     * - Mã phim phải khác null và không được để trống.
     *
     * Hậu điều kiện:
     * - Nếu tìm thấy, trả về phim tương ứng với mã đã cung cấp.
     * - Không thay đổi dữ liệu trong Repository.
     *
     * @param maPhim mã phim cần tìm
     * @return đối tượng phim tìm được
     * @throws IllegalArgumentException nếu mã phim không hợp lệ
     * @throws EntityNotFoundException nếu không tìm thấy phim
     */
	public Phim timPhimTheoMa(String maPhim) throws EntityNotFoundException {
		String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maPhim, "Mã phim");
		try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaDoc()) {
			return phimRepository.findById(maHopLe).orElseThrow(() -> new EntityNotFoundException("Không tìm thấy phim có mã: " + maHopLe));
		}
	}
	
	/**
     * 3. Lấy toàn bộ phim hiện có trong Repository.
     *
     * Tiền điều kiện:
     * - Repository đã được khởi tạo hợp lệ.
     *
     * Hậu điều kiện:
     * - Trả về danh sách chứa toàn bộ phim hiện có.
     * - Danh sách trả về không thể được thêm hoặc xóa phần tử trực tiếp.
     *
     * @return danh sách tất cả phim, có thể rỗng
     */
	public List<Phim> layTatCaPhim() {
		try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaDoc()) {
			return Collections.unmodifiableList(new ArrayList<>(phimRepository.findAll()));
		}
	}
	
	/**
     * 4. Lấy danh sách phim đang được kinh doanh.
     *
     * Tiền điều kiện:
     * - Repository đã được khởi tạo hợp lệ.
     *
     * Hậu điều kiện:
     * - Chỉ trả về các phim có trạng thái đang kinh doanh.
     * - Không thay đổi dữ liệu phim trong Repository.
     *
     * @return danh sách phim đang kinh doanh, có thể rỗng
     */
	public List<Phim> layPhimDangKinhDoanh() {
		try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaDoc()) {
			List<? extends Phim> ketQua = phimRepository.findAllBy(phim -> phim.isDangKinhDoanh());
			return Collections.unmodifiableList(new ArrayList<>(ketQua));
		}
	}
	
	/**
     * 5. Tìm phim theo một phần tên phim, không phân biệt chữ hoa và chữ thường.
     *
     * Tiền điều kiện:
     * - Từ khóa không được null, rỗng hoặc chỉ chứa khoảng trắng.
     *
     * Hậu điều kiện:
     * - Trả về các phim có tên chứa từ khóa đã chuẩn hóa.
     * - Trả về danh sách rỗng nếu không tìm thấy phim phù hợp.
     * - Không thay đổi dữ liệu phim trong Repository.
     *
     * @param tuKhoa từ khóa cần tìm
     * @return danh sách phim phù hợp, có thể rỗng
     * @throws IllegalArgumentException nếu từ khóa không hợp lệ
     */
	public List<Phim> timPhimTheoTen(String tuKhoa) {
		String tuKhoaHopLe = ValidationUtils.kiemTraChuoiBatBuoc(tuKhoa, "Từ khóa tìm phim").toLowerCase(Locale.ROOT);
		try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaDoc()) {
			List<? extends Phim> ketQua = phimRepository.findAllBy(phim -> {
					String tenPhim = phim.getTenPhim();
					return tenPhim != null && tenPhim.toLowerCase(Locale.ROOT).contains(tuKhoaHopLe);
				});
			return Collections.unmodifiableList(new ArrayList<>(ketQua));
		}
	}

	/**
	 * 6. Tìm kiếm phim đang kinh doanh theo một phần tên phim.
	 *
	 * Tiền điều kiện:
	 * - Từ khóa không được null, rỗng hoặc chỉ chứa khoảng trắng.
	 *
	 * Hậu điều kiện:
	 * - Chỉ trả về phim đang kinh doanh.
	 * - Tên phim phải chứa từ khóa tìm kiếm.
	 * - Không phân biệt chữ hoa và chữ thường.
	 * - Trả về danh sách rỗng nếu không tìm thấy.
	 * - Danh sách trả về không thể thêm hoặc xóa phần tử.
	 *
	 * @param tuKhoa từ khóa tìm kiếm phim
	 * @return danh sách phim đang kinh doanh phù hợp với từ khóa
	 * @throws IllegalArgumentException nếu từ khóa không hợp lệ
	 */
	public List<Phim> timPhimDangKinhDoanhTheoTen(String tuKhoa) {
	    // Bước 1: Kiểm tra và chuẩn hóa từ khóa
	    String tuKhoaHopLe = ValidationUtils.kiemTraChuoiBatBuoc(tuKhoa, "Từ khóa tìm phim").toLowerCase(Locale.ROOT);
	    try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaDoc()) {
	        // Bước 2: Tìm phim thỏa mãn cả hai điều kiện
	        List<? extends Phim> ketQua = phimRepository.findAllBy(phim -> {
	            // Chỉ tìm phim đang kinh doanh
	            if (!phim.isDangKinhDoanh()) {
	                return false;
	            }
	            // Lấy tên phim
	            String tenPhim = phim.getTenPhim();
	            // Kiểm tra tên phim có chứa từ khóa không
	            return tenPhim != null&& tenPhim.toLowerCase(Locale.ROOT).contains(tuKhoaHopLe);
	        });
	        // Bước 3: Trả về danh sách chỉ đọc
	        return Collections.unmodifiableList(new ArrayList<>(ketQua));
	    }
	}

	/**
	 * 7. Cập nhật thông tin quản lý của một phim đã tồn tại.
	 *
	 * Kiểm tra thông tin và dữ liệu ảnh bìa trước khi cập nhật.
	 * Thao tác thay đổi phim được thực hiện trong phạm vi Write Lock của Coordinator.
	 *
	 * Không cho phép thay đổi thời lượng nếu phim còn suất chiếu sắp diễn ra hoặc đang diễn ra cần được bảo vệ.
	 *
	 * Giữ nguyên mã phim, trạng thái kinh doanh và thống kê đánh giá. 
	 * Cập nhật trực tiếp đối tượng phim hiện hành để bảo toàn các tham chiếu nghiệp vụ đang sử dụng.
	 *
	 * Nếu không cung cấp ảnh mới, giữ lại ảnh hiện tại.
	 * Nếu cung cấp ảnh hợp lệ, thay thế bằng dữ liệu ảnh mới.
	 *
	 * @param phim đối tượng chứa thông tin cập nhật
	 * @throws ValidationException nếu thông tin hoặc ảnh bìa không hợp lệ
	 * @throws EntityNotFoundException nếu phim không tồn tại
	 * @throws IllegalArgumentException nếu mã phim không hợp lệ
	 * @throws IllegalStateException nếu thay đổi thời lượng vi phạm ràng buộc suất chiếu
	 */
	public void capNhatPhim(Phim phim)
	        throws ValidationException, EntityNotFoundException {
	    // Bước 1: Kiểm tra đối tượng phim
	    if (phim == null) {
	        throw new ValidationException("Thông tin phim không được null!");
	    }
	    // Bước 2: Kiểm tra mã phim và ảnh bìa (trước khi chiếm khóa ghi)
	    String maPhim = ValidationUtils.kiemTraChuoiBatBuoc(phim.getMaPhim(), "Mã phim");
	    byte[] hinhAnhMoi = phim.getHinhAnh();
	    MovieImageValidator.kiemTraHinhAnh(hinhAnhMoi);
	    try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaGhi()) {
	        // Bước 3: Tìm phim hiện tại trong Repository
	        Phim phimHienTai = timPhimTheoMa(maPhim);
	        // Bước 4: Kiểm tra thời lượng có thay đổi không
	        if (phimHienTai.getThoiLuong() != phim.getThoiLuong()) {
	            LocalDateTime hienTai = LocalDateTime.now();
	            // Tìm suất chiếu cản trở việc thay đổi thời lượng
	            boolean conSuatChieu = !suatChieuRepository.findAllBy(
	                    suat -> {
	                        if (suat == null || suat.getPhim() == null) {
	                            return false;
	                        }
	                        // Chỉ xét suất chiếu thuộc phim đang cập nhật
	                        if (!maPhim.equals(suat.getPhim().getMaPhim())) {
	                            return false;
	                        }
	                        TrangThaiSuatChieu trangThai = suat.getTrangThai();
	                        // Suất chiếu đang diễn ra
	                        if (trangThai == TrangThaiSuatChieu.DANG_CHIEU) {
	                            return true;
	                        }
	                        // Suất chiếu sắp diễn ra trong tương lai
	                        return trangThai == TrangThaiSuatChieu.SAP_CHIEU
	                                && suat.getThoiGianBatDau() != null
	                                && suat.getThoiGianBatDau().isAfter(hienTai);
	                    }).isEmpty();

	            // Bước 5: Từ chối thay đổi thời lượng nếu có lịch chiếu
	            if (conSuatChieu) {
	                throw new IllegalStateException(
	                        "Không thể thay đổi thời lượng phim vì "
	                        + "vẫn còn suất chiếu sắp diễn ra "
	                        + "hoặc đang diễn ra!");
	            }
	        }
	        // Bước 6: Cập nhật các thông tin quản lý được phép thay đổi
	        // Nếu không truyền ảnh mới (null), giữ nguyên ảnh hiện có trong vùng đồng bộ.
	        byte[] hinhAnhCapNhat = hinhAnhMoi != null ? hinhAnhMoi : phimHienTai.getHinhAnh();
	        phimHienTai.capNhatThongTin(
	                phim.getTenPhim(),
	                phim.getNgayPhatHanh(),
	                phim.getThoiLuong(),
	                phim.getTenDaoDien(),
	                phim.getQuocGia(),
	                phim.getMoTa(),
	                hinhAnhCapNhat,
	                phim.getTheLoai(),
	                phim.getDienVien()
	        );
	        // Bước 7: Lưu đối tượng phim hiện tại vào Repository
	        phimRepository.update(maPhim, phimHienTai);
	    }
	}

	
	/**
	 * 8. Ngừng kinh doanh phim khi không còn suất chiếu sắp diễn ra trong tương lai hoặc đang diễn ra.
	 *
	 * Tiền điều kiện:
	 * - Mã phim hợp lệ.
	 * - Phim tồn tại trong Repository.
	 * - Không có suất chiếu SAP_CHIEU trong tương lai
	 *   hoặc suất chiếu DANG_CHIEU thuộc phim.
	 *
	 * Hậu điều kiện:
	 * - Nếu hợp lệ, phim được chuyển sang ngừng kinh doanh.
	 * - Nếu không hợp lệ, trạng thái phim không thay đổi.
	 * - Phim không bị xóa khỏi Repository.
	 *
	 * @param maPhim mã phim cần ngừng kinh doanh
	 * @throws IllegalArgumentException nếu mã phim không hợp lệ
	 * @throws EntityNotFoundException nếu không tìm thấy phim
	 * @throws IllegalStateException nếu còn suất chiếu cản trở
	 */
	public void ngungKinhDoanh(String maPhim)
	        throws EntityNotFoundException {
	    try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaGhi()) {
	        // Bước 1: Tìm phim cần ngừng kinh doanh
	        Phim phim = timPhimTheoMa(maPhim);
	        // Bước 2: Lấy thời điểm hiện tại
	        LocalDateTime hienTai = LocalDateTime.now();
	        // Bước 3: Kiểm tra các suất chiếu thuộc phim
	        boolean conSuatChieu = !suatChieuRepository.findAllBy(suat -> {
	            if (suat == null || suat.getPhim() == null) {
	                return false;
	            }
	            // Kiểm tra suất chiếu thuộc phim cần ngừng kinh doanh
	            if (!phim.getMaPhim().equals(suat.getPhim().getMaPhim())) {
	                return false;
	            }
	            TrangThaiSuatChieu trangThai = suat.getTrangThai();
	            // Suất chiếu đang diễn ra
	            if (trangThai == TrangThaiSuatChieu.DANG_CHIEU) {
	                return true;
	            }
	            // Suất chiếu sắp chiếu và thời gian bắt đầu ở tương lai
	            return trangThai == TrangThaiSuatChieu.SAP_CHIEU
	                    && suat.getThoiGianBatDau() != null
	                    && suat.getThoiGianBatDau().isAfter(hienTai);

	        }).isEmpty();
	        // Bước 4: Từ chối nếu còn suất chiếu cản trở
	        if (conSuatChieu) {
	            throw new IllegalStateException(
	                    "Không thể ngừng kinh doanh phim vì vẫn còn "
	                    + "suất chiếu sắp diễn ra hoặc đang diễn ra!");
	        }
	        // Bước 5: Ngừng kinh doanh phim
	        phim.ngungKinhDoanh();
	        // Bước 6: Cập nhật Repository, không xóa phim
	        phimRepository.update(phim.getMaPhim(), phim);
	    }
	}

	/**
	 * 9. Mở lại kinh doanh một phim đã ngừng kinh doanh.
	 *
	 * Tiền điều kiện:
	 * - Mã phim hợp lệ.
	 * - Phim tồn tại trong Repository.
	 * - Phim đang ở trạng thái ngừng kinh doanh.
	 *
	 * Hậu điều kiện:
	 * - Phim được chuyển sang trạng thái đang kinh doanh.
	 * - Giữ nguyên mã phim, thông tin và thống kê đánh giá.
	 * - Cập nhật lại phim trong Repository.
	 *
	 * @param maPhim mã phim cần mở lại kinh doanh
	 * @throws EntityNotFoundException nếu không tìm thấy phim
	 * @throws IllegalStateException nếu phim đã đang kinh doanh
	 */
	public void moKinhDoanh(String maPhim)
	        throws EntityNotFoundException {
	    try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaGhi()) {
	        // Bước 1: Tìm phim theo mã
	        Phim phim = timPhimTheoMa(maPhim);
	        // Bước 2: Kiểm tra trạng thái kinh doanh hiện tại
	        if (phim.isDangKinhDoanh()) {
	            throw new IllegalStateException("Phim đã đang kinh doanh, không cần mở lại!");
	        }
	        // Bước 3: Mở lại kinh doanh phim
	        phim.moKinhDoanh();
	        // Bước 4: Cập nhật phim trong Repository
	        phimRepository.update(phim.getMaPhim(), phim);
	    }
	}
	
	/**
     * 10. Đếm tổng số phim hiện có trong Repository.
     *
     * Tiền điều kiện:
     * - Repository đã được khởi tạo hợp lệ.
     *
     * Hậu điều kiện:
     * - Trả về tổng số phim được lưu trong Repository,
     *   bao gồm cả phim đã ngừng kinh doanh.
     *
     * @return tổng số phim
     */
	public long demSoLuongPhim() {
        try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaDoc()) {
            return phimRepository.count();
        }
    }
	/**
	 * 11. Tìm phim đang kinh doanh theo mã định danh, dùng cho API công khai.
	 *
	 * Khác với timPhimTheoMa(), phương thức này không trả về phim đã ngừng
	 * kinh doanh để khách hàng không xem được phim không còn công khai.
	 * Phương thức timPhimTheoMa() được giữ nguyên cho các nghiệp vụ quản lý nội bộ.
	 *
	 * Tiền điều kiện:
	 * - Repository đã được khởi tạo hợp lệ.
	 *
	 * Hậu điều kiện:
	 * - Nếu phim tồn tại và đang kinh doanh, trả về phim tương ứng.
	 * - Phim không tồn tại, phim đã ngừng kinh doanh, mã phim null, rỗng
	 *   hoặc chỉ chứa khoảng trắng đều bị từ chối bằng EntityNotFoundException.
	 * - Không thay đổi dữ liệu trong Repository.
	 *
	 * @param maPhim mã phim cần tra cứu
	 * @return phim đang kinh doanh có mã tương ứng
	 * @throws EntityNotFoundException nếu không tìm thấy phim công khai có mã đã cho
	 */
	public Phim timPhimDangKinhDoanhTheoMa(String maPhim)
	        throws EntityNotFoundException {
	    // Bước 1: Mã không có nội dung thì chắc chắn không có phim tương ứng
	    if (maPhim == null || maPhim.isBlank()) {
	        throw new EntityNotFoundException("Không tìm thấy phim: mã phim không được để trống");
	    }
	    try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaDoc()) {
	        // Bước 2: Tìm phim theo mã (tái sử dụng nghiệp vụ có sẵn)
	        Phim phim = timPhimTheoMa(maPhim);
	        // Bước 3: Phim ngừng kinh doanh không được công khai
	        if (!phim.isDangKinhDoanh()) {
	            throw new EntityNotFoundException("Không tìm thấy phim có mã: " + maPhim.trim());
	        }
	        // Bước 4: Trả về phim hợp lệ, không thay đổi dữ liệu
	        return phim;
	    }
	}
}
