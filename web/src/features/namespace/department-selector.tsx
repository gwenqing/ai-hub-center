import { useMemo, useState } from 'react'
import { Check, Search } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import type { DepartmentTreeNode } from '@/api/types'
import { useDepartmentTree } from '@/shared/hooks/use-namespace-queries'
import { cn } from '@/shared/lib/utils'
import { Input } from '@/shared/ui/input'

interface DepartmentSelectorProps {
  value?: string
  onChange: (deptId: string | undefined) => void
  enabled?: boolean
}

interface FlatDepartment extends DepartmentTreeNode {
  depth: number
  breadcrumb: string
}

function flattenDepartments(nodes: DepartmentTreeNode[], parents: string[] = [], depth = 0): FlatDepartment[] {
  return nodes.flatMap((node) => {
    const names = [...parents, node.deptName]
    return [
      { ...node, depth, breadcrumb: names.join(' / ') },
      ...flattenDepartments(node.children ?? [], names, depth + 1),
    ]
  })
}

/** Searchable, hierarchy-aware selector backed by inoai's department tree. */
export function DepartmentSelector({ value, onChange, enabled = true }: DepartmentSelectorProps) {
  const { t } = useTranslation()
  const [search, setSearch] = useState('')
  const { data = [], isLoading, error } = useDepartmentTree(enabled)
  const departments = useMemo(() => flattenDepartments(data), [data])
  const normalizedSearch = search.trim().toLocaleLowerCase()
  const visibleDepartments = normalizedSearch
    ? departments.filter((department) =>
        department.breadcrumb.toLocaleLowerCase().includes(normalizedSearch)
        || department.deptId.toLocaleLowerCase().includes(normalizedSearch))
    : departments

  return (
    <div className="space-y-2">
      <div className="relative">
        <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-muted-foreground" />
        <Input
          value={search}
          onChange={(event) => setSearch(event.target.value)}
          placeholder={t('departmentSelector.searchPlaceholder')}
          className="pl-9"
          disabled={!enabled || isLoading}
        />
      </div>
      <div className="max-h-52 overflow-y-auto rounded-md border p-1" role="listbox" aria-label={t('departmentSelector.label')}>
        <button
          type="button"
          role="option"
          aria-selected={!value}
          className={cn('flex w-full items-center justify-between rounded px-3 py-2 text-left text-sm hover:bg-secondary', !value && 'bg-secondary')}
          onClick={() => onChange(undefined)}
        >
          {t('departmentSelector.none')}
          {!value ? <Check className="h-4 w-4" /> : null}
        </button>
        {isLoading ? <p className="px-3 py-3 text-sm text-muted-foreground">{t('departmentSelector.loading')}</p> : null}
        {error ? <p className="px-3 py-3 text-sm text-red-600">{t('departmentSelector.loadFailed')}</p> : null}
        {!isLoading && !error && visibleDepartments.map((department) => (
          <button
            key={department.deptId}
            type="button"
            role="option"
            aria-selected={value === department.deptId}
            className={cn('flex w-full items-center justify-between rounded px-3 py-2 text-left text-sm hover:bg-secondary', value === department.deptId && 'bg-secondary')}
            style={{ paddingLeft: `${0.75 + department.depth * 1.1}rem` }}
            title={department.breadcrumb}
            onClick={() => onChange(department.deptId)}
          >
            <span className="truncate">{department.deptName}</span>
            {value === department.deptId ? <Check className="h-4 w-4 shrink-0" /> : null}
          </button>
        ))}
        {!isLoading && !error && visibleDepartments.length === 0 ? (
          <p className="px-3 py-3 text-sm text-muted-foreground">{t('departmentSelector.empty')}</p>
        ) : null}
      </div>
    </div>
  )
}
