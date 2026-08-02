import { cn } from '@/shared/lib/utils'
import type { NamespaceType } from '@/api/types'

interface NamespaceBadgeProps {
  type: NamespaceType
  name: string
  className?: string
}

export function NamespaceBadge({ type, name, className }: NamespaceBadgeProps) {
  return (
    <span
      className={cn(
        'inline-flex items-center rounded-full px-3 py-1 text-xs font-medium border transition-colors',
        type === 'GLOBAL'
          ? 'bg-emerald-500/10 text-emerald-400 border-emerald-500/20 hover:bg-emerald-500/15'
          : type === 'PROJECT'
            ? 'bg-blue-500/10 text-blue-400 border-blue-500/20 hover:bg-blue-500/15'
            : type === 'PERSONAL'
              ? 'bg-purple-500/10 text-purple-400 border-purple-500/20 hover:bg-purple-500/15'
              : 'bg-accent/10 text-accent border-accent/20 hover:bg-accent/15',
        className
      )}
    >
      {name}
    </span>
  )
}
