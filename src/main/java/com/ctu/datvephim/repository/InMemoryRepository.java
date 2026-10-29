package com.ctu.datvephim.repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;

public class InMemoryRepository<T, ID> implements IGenericRepository<T, ID> {
	// Nơi lưu trữ dữ liệu trong bộ nhớ
	private final ConcurrentHashMap<ID, T> data = new ConcurrentHashMap<>();
	
	// Kiểm tra tham số
	private void kiemTraId(ID id) {
		if(id == null)
			throw new IllegalArgumentException("Mã định danh không được null!");
	}
	
	private void kiemTraEntity(T entity) {
		if(entity == null)
			throw new IllegalArgumentException("Đối tượng cần lưu không được null!");
	}
	
	// Triển khai Interface IGenericRepository
	
	// 1. Thêm đối tượng mới
	@Override
	public void save(ID id, T entity) throws DuplicateKeyException {
		kiemTraId(id);
		kiemTraEntity(entity);
		T ketQua = data.putIfAbsent(id, entity);
		if(ketQua != null)
			throw new DuplicateKeyException("Mã định danh đã tồn tại: " + id);
	}
	
	// 2. Cập nhật đối tượng đã tồn tại
	@Override
	public void update(ID id, T entity) throws EntityNotFoundException {
		kiemTraId(id);
		kiemTraEntity(entity);
		T doiTuongCu = data.replace(id, entity);
		if(doiTuongCu == null)
			throw new EntityNotFoundException("Không tìm thấy đối tượng để cập nhật: " + id);
	}
	
	// 3. Tìm đối tượng theo ID
	@Override
	public Optional<T> findById(ID id) {
		kiemTraId(id);
		return Optional.ofNullable(data.get(id));
	}
	
	// 4. Lấy danh sách tất cả đối tượng
	@Override
	public List<T> findAll() {
		return new ArrayList<>(data.values());
	}
	
	// 5. Kiểm tra ID có tồn tại hay không
	@Override
	public boolean existsById(ID id) {
		kiemTraId(id);
		return data.containsKey(id);
	}
	
	// 6. Xóa đối tượng theo ID
	@Override
	public boolean deleteById(ID id) {
		kiemTraId(id);
		return data.remove(id) != null;
	}
	
	// 7. Đếm số đối tượng đang được lưu
	@Override
	public long count() {
		return data.mappingCount();
	}
	
	// 8. Truy vấn hàng loạt đối tượng theo điều kiện
	@Override
	public List<T> findAllBy(Predicate<? super T> dieuKien) {
		Objects.requireNonNull(dieuKien, "Điều kiện tìm kiếm không được null!");
		List<T> ketQua = new ArrayList<>();
		for(T entity : data.values())
			if(dieuKien.test(entity))
				ketQua.add(entity);
		return Collections.unmodifiableList(ketQua);
	}
}
