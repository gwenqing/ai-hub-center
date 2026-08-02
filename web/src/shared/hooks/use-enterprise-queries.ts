import { useQuery } from '@tanstack/react-query'
import type { CategoryDimension, PortalStats } from '@/api/types'
import { enterpriseApi } from '@/api/client'

async function listCategories(): Promise<CategoryDimension[]> {
  return enterpriseApi.listCategories()
}

async function getPortalStats(): Promise<PortalStats> {
  return enterpriseApi.getStats()
}

export function useEnterpriseCategories(enabled = true) {
  return useQuery({
    queryKey: ['enterprise', 'categories'] as const,
    queryFn: listCategories,
    enabled,
    staleTime: 5 * 60 * 1000, // 5 分钟缓存，分类数据变化缓慢
  })
}

export function usePortalStats(enabled = true) {
  return useQuery({
    queryKey: ['enterprise', 'stats'] as const,
    queryFn: getPortalStats,
    enabled,
    staleTime: 60 * 1000, // 1 分钟缓存，统计数据可接受轻微延迟
  })
}
