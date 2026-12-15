import type { Strategy } from '../types'
import { strategyNames } from '../strategyMetadata'

export function StrategyLabel({ strategy }: { strategy: Strategy }) {
  return (
    <span className="inline-flex border border-white/10 bg-white/[0.035] px-2.5 py-1 font-mono text-[10px] uppercase tracking-[0.08em] text-[#aab8b0]">
      {strategyNames[strategy]}
    </span>
  )
}
