import { useState } from 'react'

import { httpClient } from '../api/httpClient'
import StatusMessage from './StatusMessage'

/**
 * Component kiểm tra nền tảng kết nối REST API.
 *
 * Chỉ phục vụ kiểm tra trong giai đoạn phát triển.
 * Có thể loại bỏ khi giao diện thật hoàn thành.
 */
export default function ApiConnectionCheck() {
  const [loading, setLoading] = useState(false)
  const [result, setResult] = useState(null)

  /**
   * Kiểm tra API phim công khai.
   */
  async function checkPublicApi() {
    setLoading(true)
    setResult(null)

    try {
      const movies = await httpClient.get('/movies')

      if (!Array.isArray(movies)) {
        setResult({
          type: 'error',
          message: 'API phim không trả về một danh sách.',
        })

        return
      }

      setResult({
        type: 'success',
        message:
          `Kết nối thành công! Backend trả về ${movies.length} phim.`,
      })
    } catch (error) {
      setResult({
        type: 'error',
        message:
          error.message || 'Không thể kết nối backend.',
      })
    } finally {
      setLoading(false)
    }
  }

  /**
   * Kiểm tra API bảo vệ khi không có token.
   */
  async function checkProtectedApi() {
    setLoading(true)
    setResult(null)

    try {
      await httpClient.get('/users/me')

      setResult({
        type: 'error',
        message:
          'Không có token nhưng API vẫn cho phép truy cập.',
      })
    } catch (error) {
      if (
        error.status === 401 &&
        error.error === 'UNAUTHENTICATED'
      ) {
        setResult({
          type: 'success',
          message:
            'Kiểm tra thành công: HTTP 401 - UNAUTHENTICATED.',
        })
      } else {
        setResult({
          type: 'error',
          message:
            error.message || 'Lỗi kiểm tra xác thực.',
        })
      }
    } finally {
      setLoading(false)
    }
  }

  return (
    <section className="connection-panel">

      <h2>Kiểm tra kết nối backend</h2>

      <p className="muted-text">
        Công cụ kiểm tra nền tảng React - Đợt 1.
      </p>

      <div className="button-group">

        <button
          type="button"
          className="btn btn-primary"
          onClick={checkPublicApi}
          disabled={loading}
        >
          Kiểm tra API công khai
        </button>

        <button
          type="button"
          className="btn btn-secondary"
          onClick={checkProtectedApi}
          disabled={loading}
        >
          Kiểm tra API bảo vệ
        </button>

      </div>

      {loading && (
        <StatusMessage type="loading" />
      )}

      {result && (
        <StatusMessage
          type={result.type}
          message={result.message}
        />
      )}

    </section>
  )
}
