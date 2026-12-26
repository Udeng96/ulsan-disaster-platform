// 배수펌프장 탭과 선택별 요약 표시.
import { Fragment, memo } from 'react'
import { SubTabs } from '@/shared/ui'
import { pumpSummary } from './data'
import { useStationViews } from './live'
import { pickStation, pump, PUMP_TABS, type PumpTab } from './state'

const title = 'font-sans text-[18px] leading-5 font-medium text-slope-label'
const value = 'font-sans text-[18px] leading-5 font-extrabold text-white'

/** 선택된 시설의 요약 정보. 공개본에는 운영 제원을 포함하지 않는다. */
type Item = [label: string, value: string]
const SITE_NOTICE: Partial<Record<PumpTab, Item[]>> = {} // 실제 시설명·주소·설비 제원 제외

/** 선택된 시설이 없으면 전체 요약 표시. */
function NoticeBar({ station }: { station: PumpTab | null }) {
  const views = useStationViews()
  const s = pumpSummary(views.map((v) => v.row))
  return (
    <div className="flex h-[72px] w-[1888px] items-center justify-between rounded-xl border-2 border-neutral-450 bg-neutral-700 py-2.5 pr-5 pl-6">
      {station ? (
        <div className="flex items-center gap-3">
          {(SITE_NOTICE[station] ?? []).map(([k, v], i) => (
            <Fragment key={i}>
              {k && <span className={title}>{i ? `· ${k}` : k}</span>}
              <span className={value}>{v}</span>
            </Fragment>
          ))}
        </div>
      ) : (
        <div className="flex items-center gap-3">
          <span className={title}>배수펌프장</span>
          <span className={value}>{s.stations}개소</span>
          <span className={title}>· 배수펌프</span>
          <span className={value}>
            {s.pumps}기(원동기 {s.engines} · 전동기 {s.motors})
          </span>
          <span className={title}>· 총 토출량</span>
          <span className={value}>{s.discharge.toLocaleString()} ㎥/min</span>
        </div>
      )}
    </div>
  )
}

/** 같은 탭을 다시 누르면 풂. 탭을 누르면 늘 '지도' 보기로 (pickStation) */
const onTab = (id: PumpTab) => pump.set((s) => pickStation(s, id))

/** 화면 전환 애니메이션. */
export const PumpHeader = memo(function PumpHeader({ closing = false, swap = false }: { closing?: boolean; swap?: boolean }) {
  const station = pump.use((s) => s.station)
  return (
    <div className={`h-[168px] shrink-0 overflow-hidden ${closing ? 'animate-slope-close' : swap ? '' : 'animate-slope-open'}`}>
      <div className={`flex flex-col items-center gap-3 pb-3 ${closing ? 'animate-slope-out' : 'animate-admin-in'}`}>
        <SubTabs tabs={PUMP_TABS} active={station ?? ('' as PumpTab)} onChange={onTab} className="w-[1888px]" tabClassName="pt-3 pb-2" even />
        <NoticeBar station={station} />
      </div>
    </div>
  )
})