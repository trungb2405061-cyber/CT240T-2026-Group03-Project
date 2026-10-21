package com.ctu.datvephim.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryRepository<T, ID> implements IGenericRepository<T, ID> {
	// Nơi lưu trữ dữ liệu trong bộ nhớ
	private final ConcurrentHashMap<ID, T> data = new ConcurrentHashMap<>();
	
	// Kiểm tra tham số
	private void kiemTraId(ID id) {
		if(id == null)
			throw new IllegalArgumentException("Ma dinh dang khong duoc null!");
	}
	
	private void kiemTraEntity(T entity) {
		if(entity == null)
			throw new IllegalArgumentException("Doi tuong can luu khong duoc null!");
	}
	
	// Triển khai Interface IGenericRepository
	
	// 1. Thêm đối tượng mới
	@Override
	public void save(ID id, T entity) {
		kiemTraId(id);
		kiemTraEntity(entity);
		T ketQua = data.putIfAbsent(id, entity);
		if(ketQua != null)
			throw new DuplicateKeyException("Ma dinh danh da ton tai: " + id);
	}
	
	// 2. Cập nhật đối tượng đã tồn tại
	@Override
	public void update(ID id, T entity) {
		kiemTraId(id);
		kiemTraEntity(entity);
		T doiTuongCu = data.replace(id, entity);
		if(doiTuongCu == null)
			throw new EntityNotFoundException("Khong tim thay doi tuong de cap nhat: " + id);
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
}
