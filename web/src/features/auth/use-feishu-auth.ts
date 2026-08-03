import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { authApi } from '@/api/client'
import type { FeishuLoginRequest, User } from '@/api/types'
import { clearSessionScopedQueries } from '@/features/notification/notification-session'

export function useFeishuQrConfig() {
  return useQuery({
    queryKey: ['auth', 'feishu', 'qr-config'],
    queryFn: authApi.fetchFeishuQrConfig,
    staleTime: 0,
    retry: false,
  })
}

export function useFeishuLogin() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (request: FeishuLoginRequest) => authApi.feishuLogin(request),
    onSuccess: (user) => {
      clearSessionScopedQueries(queryClient)
      queryClient.setQueryData<User | null>(['auth', 'me'], user)
    },
  })
}
