package com.ctu.datvephim.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.ValidationException;
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.util.ValidationUtils;

/**
 * Xử lý các nghiệp vụ quản lý phim trong hệ thống đặt vé xem phim.
 *
 * Lớp này kết hợp đối tượng Phim với IGenericRepository để thực hiện
 * các chức năng thêm, tìm kiếm, cập nhật và ngừng kinh doanh phim.
 */
public class MovieService {
	private final IGenericRepository<Phim, String> phimRepository;
	
	/**
     * Khởi tạo MovieService.
     *
     * Tiền điều kiện:
     * - Repository phim phải khác null.
     *
     * Hậu điều kiện:
     * - MovieService được khởi tạo và liên kết với Repository đã cung cấp.
     *
     * @param phimRepository Repository dùng để quản lý dữ liệu phim
     * @throws NullPointerException nếu Repository là null
     */
	public MovieService(IGenericRepository<Phim, String> phimRepository) {
		this.phimRepository = Objects.requireNonNull(phimRepository, "Repository phim không được null!");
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
     * @param phim đối tượng phim cần thêm
     * @throws ValidationException nếu đối tượng phim là null
     * @throws IllegalArgumentException nếu mã phim không hợp lệ
     * @throws DuplicateKeyException nếu mã phim đã tồn tại
     */
	public void themPhim(Phim phim) throws ValidationException, DuplicateKeyException {
		if(phim == null)
			throw new ValidationException("Thông tin phim không được null!");
		String maPhim = ValidationUtils.kiemTraChuoiBatBuoc(phim.getMaPhim(), "Mã phim");
		if(phimRepository.existsById(maPhim))
			throw new DuplicateKeyException("Mã phim " + maPhim + " đã tồn tại!");
		phimRepository.save(maPhim, phim);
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
		return phimRepository.findById(maHopLe).orElseThrow(() -> new EntityNotFoundException("Không tìm thấy phim có mã: " + maHopLe));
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
		return Collections.unmodifiableList(new ArrayList<>(phimRepository.findAll()));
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
		List<? extends Phim> ketQua = phimRepository.findAllBy(phim -> phim.isDangKinhDoanh());
		return Collections.unmodifiableList(new ArrayList<>(ketQua));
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
		List<? extends Phim> ketQua = phimRepository.findAllBy(phim -> {
				String tenPhim = phim.getTenPhim();
				return tenPhim != null && tenPhim.toLowerCase(Locale.ROOT).contains(tuKhoaHopLe);
			});
		return Collections.unmodifiableList(new ArrayList<>(ketQua));
	}
	
	/**
     * 6. Cập nhật thông tin của một phim đã tồn tại.
     *
     * Tiền điều kiện:
     * - Đối tượng phim không được null.
     * - Mã phim phải hợp lệ và tồn tại trong Repository.
     *
     * Hậu điều kiện:
     * - Nếu thành công, dữ liệu tại mã phim tương ứng được cập nhật.
     * - Mã phim được dùng làm khóa xác định phim cần cập nhật.
     *
     * @param phim đối tượng phim chứa thông tin cần cập nhật
     * @throws ValidationException nếu đối tượng phim là null
     * @throws IllegalArgumentException nếu mã phim không hợp lệ
     * @throws EntityNotFoundException nếu mã phim không tồn tại
     */
	public void capNhatPhim(Phim phim) throws ValidationException, EntityNotFoundException {
		if(phim == null)
			throw new ValidationException("Thông tin phim không được null!");
		String maPhim = ValidationUtils.kiemTraChuoiBatBuoc(phim.getMaPhim(), "Mã phim");
		// Repository.update sẽ báo lõi nếu mã phim không tồn tại
		phimRepository.update(maPhim, phim);
	}
	
	/**
     * 7. Ngừng kinh doanh phim nhưng không xóa dữ liệu khỏi Repository.
     *
     * Tiền điều kiện:
     * - Mã phim phải hợp lệ.
     * - Phim tương ứng phải tồn tại trong Repository.
     *
     * Hậu điều kiện:
     * - Phim được chuyển sang trạng thái ngừng kinh doanh.
     * - Dữ liệu phim vẫn được giữ lại trong Repository.
     *
     * @param maPhim mã phim cần ngừng kinh doanh
     * @throws IllegalArgumentException nếu mã phim không hợp lệ
     * @throws EntityNotFoundException nếu không tìm thấy phim
     */
	public void ngungKinhDoanh(String maPhim) throws EntityNotFoundException {
		Phim phim = timPhimTheoMa(maPhim);
		phim.ngungKinhDoanh();
		phimRepository.update(phim.getMaPhim(), phim);
	}
	
	/**
     * 8. Đếm tổng số phim hiện có trong Repository.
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
        return phimRepository.count();
    }
}
