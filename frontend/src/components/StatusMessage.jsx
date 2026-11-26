/**
 * Component hiển thị trạng thái dùng chung: loading, empty, error, success, info.
 */
export default function StatusMessage({
  type = 'info',
  message,
}) {
  const defaultMessages = {
    loading: 'Đang tải dữ liệu...',
    empty: 'Không có dữ liệu để hiển thị.',
    error: 'Đã xảy ra lỗi. Vui lòng thử lại.',
    success: 'Thao tác thành công.',
    info: 'Thông báo hệ thống.',
  }

  return (
    <div
      className={`status-message status-${type}`}
      role={type === 'error' ? 'alert' : 'status'}
    >
      {type === 'loading' && (
        <span
          className="loading-spinner"
          aria-hidden="true"
        />
      )}

      <span>
        {message ?? defaultMessages[type] ?? defaultMessages.info}
      </span>
    </div>
  )
}
