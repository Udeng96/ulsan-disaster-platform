import { memo, useEffect, useState } from 'react'

type Report = {
  state: 'UNCHECKED' | 'AVAILABLE' | 'UNAVAILABLE'
  changedAt: string | null
  checkedAt: string | null
}
const enabled = import.meta.env.VITE_PORTFOLIO_COLLECTOR_HEALTH === 'true'

function isReport(value: unknown): value is Report {
  if (typeof value !== 'object' || value === null) return false
  const item = value as Record<string, unknown>
  const validTime = (v: unknown) => v === null || (typeof v === 'string' && Number.isFinite(Date.parse(v)))
  return ['UNCHECKED', 'AVAILABLE', 'UNAVAILABLE'].includes(String(item.state))
    && validTime(item.changedAt) && validTime(item.checkedAt)
}

export const CollectorHealthBadge = memo(function CollectorHealthBadge() {
  const [report, setReport] = useState<Report | null>(null)
  const [failed, setFailed] = useState(false)
  useEffect(() => {
    if (!enabled) return
    let stopped = false
    let timer: ReturnType<typeof setTimeout> | undefined
    let active: AbortController | undefined
    async function refresh() {
      const controller = new AbortController()
      active = controller
      const timeout = setTimeout(() => controller.abort(), 4000)
      try {
        const response = await fetch('/owl/collector-health', { signal: controller.signal, cache: 'no-store' })
        if (!response.ok) throw new Error('Health unavailable')
        const data: unknown = await response.json()
        if (!isReport(data)) throw new Error('Invalid health response')
        if (!stopped) { setReport(data); setFailed(false) }
      } catch {
        if (!stopped) setFailed(true)
      } finally {
        clearTimeout(timeout)
        if (!stopped) timer = setTimeout(refresh, 10000)
      }
    }
    void refresh()
    return () => {
      stopped = true
      active?.abort()
      if (timer !== undefined) clearTimeout(timer)
    }
  }, [])
  if (!enabled) return null
  const label = failed ? '상태 조회 실패' : report?.state === 'AVAILABLE' ? '연결 정상'
    : report?.state === 'UNAVAILABLE' ? '연결 실패' : '점검 대기'
  const checked = report?.checkedAt ? new Date(report.checkedAt).toLocaleTimeString('ko-KR') : '-'
  const changed = report?.changedAt ? new Date(report.changedAt).toLocaleTimeString('ko-KR') : '-'
  return <span className="text-b5 whitespace-nowrap text-neutral-200" role="status"
    title={`최근 점검: ${checked} / 상태 변경: ${changed}`}>이벤트 수집 · {label}</span>
})
