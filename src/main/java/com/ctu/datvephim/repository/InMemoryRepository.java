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
 * Triển khai {@link IGenericRepository} để lưu trữ đối tượng trong bộ nhớ thông qua {@link ConcurrentHashMap}.
 *
 * Các thao tác lưu, cập nhật và xóa trên từng mã định danh sử dụng các phương thức đồng thời của ConcurrentHashMap.
 *
 * Các quy tắc lưu trữ:
 * - Không chấp nhận mã định danh hoặc đối tượng null.
 * - Không bảo đảm thứ tự duyệt các đối tượng.
 * - Lưu tham chiếu đối tượng, không tự động sao chép sâu.
 * - Dữ liệu không được lưu bền vững khi ứng dụng dừng.
 *
 * Các truy vấn nhiều phần tử không tạo ra snapshot nguyên tử của toàn bộ Repository khi có thao tác ghi đồng thời.
 * Tính an toàn luồng của Collection không bảo đảm tính nguyên tử cho một nghiệp vụ gồm nhiều thao tác lưu trữ.
 *
 * Tầng Service chịu trách nhiệm phối hợp khóa, kiểm tra ràng buộc, snapshot và rollback cho các nghiệp vụ phức tạp.
 *
 * @param <T> kiểu đối tượng được lưu trữ
 * @param <ID> kiểu mã định danh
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
	 *
	 * Trả về một ArrayList mới chứa các tham chiếu đối tượng.
	 * Việc thay đổi cấu trúc danh sách không làm thay đổi Repository, nhưng các đối tượng trong danh sách vẫn có thể thay đổi.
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
	 *
	 * Sử dụng mappingCount của ConcurrentHashMap. Kết quả có thể là giá trị ước lượng nếu có cập nhật đồng thời.
	 */
	@Override
	public long count() {
		return data.mappingCount();
	}
	
	/**
	 * {@inheritDoc}
	 *
	 * Danh sách kết quả không cho phép thêm, xóa hoặc thay thế phần tử. Các đối tượng trong danh sách không được sao chép sâu.
	 *
	 * Điều kiện lọc được áp dụng trên các giá trị quan sát được trong quá trình duyệt ConcurrentHashMap.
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
