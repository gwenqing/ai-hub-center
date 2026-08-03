import { useQuery } from '@tanstack/react-query'
import type { PortalStats } from '@/api/types'
import { enterpriseApi } from '@/api/client'

async function getPortalStats(): Promise<PortalStats> {
  return enterpriseApi.getStats()
}

export function usePortalStats(enabled = true) {
  return useQuery({
    queryKey: ['enterprise', 'stats'] as const,
    queryFn: getPortalStats,
    enabled,
    staleTime: 60 * 1000, // 1 分钟缓存，统计数据可接受轻微延迟
  })
}
