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

public class PhongChieuService {
	private final IGenericRepository<PhongChieu, String> phongChieuRepository;

	public PhongChieuService(IGenericRepository<PhongChieu, String> phongChieuRepository) {
		this.phongChieuRepository = Objects.requireNonNull(phongChieuRepository, "Repository phòng chiếu không được null!");
	}

	// 1. Thêm phòng chiếu mới
	public void themPhongChieu(PhongChieu phongChieu) throws ValidationException, DuplicateKeyException {
		if(phongChieu == null)
			throw new ValidationException("Thông tin phòng chiếu không được null!");
		String maPhong = ValidationUtils.kiemTraChuoiBatBuoc(phongChieu.getMaPhongChieu(), "Mã phòng chiếu");
		if(phongChieuRepository.existsById(maPhong))
			throw new DuplicateKeyException("Mã phòng chiếu " + maPhong + " đã tồn tại!");
		phongChieuRepository.save(maPhong, phongChieu);
	}

	// 2. Tìm phòng chiếu theo mã
	public PhongChieu timPhongChieuTheoMa(String maPhongChieu) throws EntityNotFoundException {
		String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maPhongChieu, "Mã phòng chiếu");
		return phongChieuRepository.findById(maHopLe).orElseThrow(() -> new EntityNotFoundException("Không tìm thấy phòng chiếu có mã: " + maHopLe));
	}

	// 3. Lấy tất cả phòng chiếu
	public List<PhongChieu> layTatCaPhongChieu() {
		return Collections.unmodifiableList(new ArrayList<>(phongChieuRepository.findAll()));
	}

	// 4. Lấy các phòng chiếu đang hoạt động
	public List<PhongChieu> layPhongChieuHoatDong() {
		List<PhongChieu> ketQua = new ArrayList<>();
		for(PhongChieu phong : phongChieuRepository.findAll())
			if(phong.kiemTraPhongHoatDong())
				ketQua.add(phong);
		return Collections.unmodifiableList(ketQua);
	}

	// 5. Cập nhật tên phòng chiếu
	public void capNhatTenPhongChieu(String maPhongChieu, String tenMoi) throws EntityNotFoundException {
		PhongChieu phong = timPhongChieuTheoMa(maPhongChieu);
		phong.capNhatThongTin(tenMoi);
		phongChieuRepository.update(phong.getMaPhongChieu(), phong);
	}

	// 6. Cập nhật trạng thái phòng chiếu (hoạt động / bảo trì / ngừng hoạt động)
	public void capNhatTrangThai(String maPhongChieu, TrangThaiPhongChieu trangThai) throws ValidationException, EntityNotFoundException {
		if(trangThai == null)
			throw new ValidationException("Trạng thái phòng chiếu không được null!");
		PhongChieu phong = timPhongChieuTheoMa(maPhongChieu);
		phong.capNhatTrangThai(trangThai);
		phongChieuRepository.update(phong.getMaPhongChieu(), phong);
	}

	// 7. Ngừng hoạt động phòng chiếu nhưng không xóa dữ liệu
	public void ngungHoatDong(String maPhongChieu) throws ValidationException, EntityNotFoundException {
		capNhatTrangThai(maPhongChieu, TrangThaiPhongChieu.NGUNG_HOAT_DONG);
	}

	// 8. Thêm ghế vào phòng chiếu
	public void themGhe(String maPhongChieu, Ghe ghe) throws ValidationException, EntityNotFoundException {
		if(ghe == null)
			throw new ValidationException("Thông tin ghế không được null!");
		PhongChieu phong = timPhongChieuTheoMa(maPhongChieu);
		
		try {
			phong.themGhe(ghe); // báo lỗi nếu ghế không thuộc phòng hoặc trùng mã ghế
		} catch(IllegalArgumentException e) {
			throw new ValidationException(e.getMessage());
		}
		phongChieuRepository.update(phong.getMaPhongChieu(), phong);
	}

	// 9. Lấy danh sách ghế của phòng chiếu
	public List<Ghe> layDanhSachGhe(String maPhongChieu) throws EntityNotFoundException {
		return timPhongChieuTheoMa(maPhongChieu).getDanhSachGhe();
	}

	// 10. Đếm tổng số phòng chiếu
	public long demSoLuongPhongChieu() {
		return phongChieuRepository.count();
	}
}
