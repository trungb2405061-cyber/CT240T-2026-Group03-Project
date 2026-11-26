import {
  createContext,
  useContext,
} from 'react'

/**
 * Context chứa trạng thái xác thực dùng chung.
 */
export const AuthContext = createContext(null)

/**
 * Custom hook truy cập AuthContext.
 */
export function useAuth() {
  const context = useContext(AuthContext)

  if (context === null) {
    throw new Error(
      'useAuth phải được sử dụng bên trong AuthProvider.',
    )
  }

  return context
}
