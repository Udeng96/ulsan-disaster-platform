// 공유플랫폼 레이어 시설 — 화면을 열 때 레이어별로 한 번에 받아 둔다.
//   목록 줄 숫자·지도 점(LayerFacilities)·면과 선(PlatformShapes)이 같이 읽는다.
//   다시 받기는 레이어 수집 주기(periodMin)마다, 너무 잦지 않게 5분보다 짧게는 안 받는다.
import { useEffect } from 'react'
import { createStore } from '@/shared/store'
import { ApiError } from '@/shared/api/request'
import { fetchLayerFeatures, type LayerFeature, type LayerMeta } from './api'
import { layers as layerList } from './colors'

const MIN_RELOAD_MIN = 5
/** 시간 초과·통신 끊김이면 다음 주기(보통 하루)까지 비워 두지 않고 이만큼 뒤 다시 받는다 */
const RETRY_MS = 30_000
// setInterval 지연의 정수 범위를 넘는 요청 주기를 제한한다.
const MAX_DELAY_MS = 2 ** 31 - 1
const reloadMs = (periodMin: number | null | undefined) => Math.min(Math.max(periodMin ?? 1440, MIN_RELOAD_MIN) * 60_000, MAX_DELAY_MS)

/** code → 시설 목록 (아직 안 받았으면 키 없음) */
export const platform = createStore<{ byCode: Readonly<Record<string, readonly LayerFeature[]>> }>({ byCode: {} })

export const isPlatform = (l: Pick<LayerMeta, 'sourceType'>) => l.sourceType === 'SAFETYDATA'
/** 면·선 레이어 — 목록 아이콘이 사각 테두리 (가이드 '면 레이어는 사각 테두리') */
export const isShape = (l: Pick<LayerMeta, 'geomType'>) => l.geomType === 'polygon' || l.geomType === 'line'

/** BigDecimal 이 문자열로 올 수도 있어 숫자로 */
const num = (v: unknown) => (v == null || v === '' ? null : Number.isFinite(Number(v)) ? Number(v) : null)

async function load(code: string) {
  try {
    const rows = await fetchLayerFeatures(code)
    const list = rows.map((r) => ({ ...r, lat: num(r.lat), lng: num(r.lng) }))
    platform.set((s) => ({ byCode: { ...s.byCode, [code]: list } }))
  } catch (err) {
    console.warn(`[platform] ${code} 불러오기 실패`, err)
    if (err instanceof ApiError && err.kind !== 'http' && !platform.get().byCode[code]) setTimeout(() => void load(code), RETRY_MS)
  }
}

/** 대시보드에 한 번 (LayerSync 안) — 레이어 목록이 오면 공유플랫폼 레이어를 다 받고, 주기마다 다시 */
export function usePlatformSync() {
  const list = layerList.use()
  useEffect(() => {
    const targets = list.filter(isPlatform)
    const have = platform.get().byCode
    for (const l of targets) if (!have[l.code]) void load(l.code)
    const timers = targets.map((l) => setInterval(() => void load(l.code), reloadMs(l.periodMin)))
    return () => timers.forEach(clearInterval)
  }, [list])
}
