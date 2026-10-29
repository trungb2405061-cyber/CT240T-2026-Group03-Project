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

/**
 * Triển khai IGenericRepository để lưu trữ và quản lý đối tượng trong bộ nhớ.
 *
 * Lớp sử dụng ConcurrentHashMap để lưu trữ dữ liệu theo cặp mã định danh và đối tượng tương ứng. 
 * Các thao tác trên cấu trúc dữ liệu được hỗ trợ đồng thời từ nhiều luồng.
 *
 * Các mã định danh và đối tượng được lưu không được phép null.
 * Thứ tự của các đối tượng trong danh sách kết quả không được đảm bảo.
 *
 * Lưu ý: Tính an toàn luồng của cấu trúc dữ liệu không đồng nghĩa với việc một chuỗi gồm nhiều thao tác Repository được thực hiện như một giao dịch nguyên tử.
 *
 * @param <T> kiểu đối tượng được lưu trữ
 * @param <ID> kiểu dữ liệu của mã định danh đối tượng
 */
public class InMemoryRepository<T, ID> implements IGenericRepository<T, ID> {
	// Nơi lưu trữ dữ liệu trong bộ nhớ
	private final ConcurrentHashMap<ID, T> data = new ConcurrentHashMap<>();
	
	/**
     * Kiểm tra mã định danh có hợp lệ hay không.
     *
     * @param id mã định danh cần kiểm tra
     * @throws IllegalArgumentException nếu mã định danh là null
     */
	private void kiemTraId(ID id) {
		if(id == null)
			throw new IllegalArgumentException("Mã định danh không được null!");
	}
	
	/**
     * Kiểm tra đối tượng có hợp lệ hay không.
     *
     * @param entity đối tượng cần kiểm tra
     * @throws IllegalArgumentException nếu đối tượng là null
     */
	private void kiemTraEntity(T entity) {
		if(entity == null)
			throw new IllegalArgumentException("Đối tượng cần lưu không được null!");
	}
	
	// ==================== Triển khai Interface IGenericRepository ====================
	
	/**
	 * {@inheritDoc}
	 */
	@Override
	public void save(ID id, T entity) throws DuplicateKeyException {
		kiemTraId(id);
		kiemTraEntity(entity);
		T ketQua = data.putIfAbsent(id, entity);
		if(ketQua != null)
			throw new DuplicateKeyException("Mã định danh đã tồn tại: " + id);
	}
	
	/**
	 * {@inheritDoc}
	 */
	@Override
	public void update(ID id, T entity) throws EntityNotFoundException {
		kiemTraId(id);
		kiemTraEntity(entity);
		T doiTuongCu = data.replace(id, entity);
		if(doiTuongCu == null)
			throw new EntityNotFoundException("Không tìm thấy đối tượng để cập nhật: " + id);
	}
	
	/**
	 * {@inheritDoc}
	 */
	@Override
	public Optional<T> findById(ID id) {
		kiemTraId(id);
		return Optional.ofNullable(data.get(id));
	}
	
	/**
	 * {@inheritDoc}
	 */
	@Override
	public List<T> findAll() {
		return new ArrayList<>(data.values());
	}
	
	/**
	 * {@inheritDoc}
	 */
	@Override
	public boolean existsById(ID id) {
		kiemTraId(id);
		return data.containsKey(id);
	}
	
	/**
	 * {@inheritDoc}
	 */
	@Override
	public boolean deleteById(ID id) {
		kiemTraId(id);
		return data.remove(id) != null;
	}
	
	/**
	 * {@inheritDoc}
	 */
	@Override
	public long count() {
		return data.mappingCount();
	}
	
	/**
	 * {@inheritDoc}
	 */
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
