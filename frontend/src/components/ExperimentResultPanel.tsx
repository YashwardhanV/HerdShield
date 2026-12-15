import { Activity, Clock3, Database, GitMerge, ShieldCheck, TriangleAlert } from 'lucide-react'
import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import type { ExperimentResult } from '../types'
import { MetricCard } from './MetricCard'
import { StrategyLabel } from './StrategyLabel'

export function ExperimentResultPanel({ result }: { result: ExperimentResult }) {
  const distribution = Object.entries(result.expirationDistribution).map(([bucket, count]) => ({
    bucket: `${bucket}ms`,
    count,
  }))

  return (
    <section className="space-y-5" aria-live="polite">
      <div className="flex flex-col gap-3 border-b border-white/8 pb-5 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <p className="font-mono text-[10px] uppercase tracking-[0.2em] text-[#b7f34a]">Measured result</p>
          <h2 className="mt-2 text-xl font-semibold text-white">Experiment complete</h2>
        </div>
        <div className="flex items-center gap-2">
          <StrategyLabel strategy={result.strategy} />
          <span className="font-mono text-[10px] text-[#62746a]">{result.experimentId.slice(0, 8)}</span>
        </div>
      </div>

      <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
        <MetricCard label="Origin loads" value={result.originLoads} detail={`${result.totalRequests} client requests`} icon={Database} tone="amber" />
        <MetricCard label="Coalesced" value={result.coalescedRequests} detail="Reused an in-flight future" icon={GitMerge} />
        <MetricCard label="p95 latency" value={`${result.p95Ms.toFixed(1)} ms`} detail={`p50 ${result.p50Ms.toFixed(1)} · p99 ${result.p99Ms.toFixed(1)}`} icon={Clock3} tone="blue" />
        <MetricCard label="Errors" value={result.errors} detail={`${result.notFoundResponses} expected not-found`} icon={result.errors ? TriangleAlert : ShieldCheck} tone={result.errors ? 'red' : 'lime'} />
      </div>

      <div className="grid gap-4 xl:grid-cols-[1.25fr_0.75fr]">
        <div className="panel p-5 sm:p-6">
          <div className="flex items-start justify-between">
            <div>
              <h3 className="text-sm font-semibold text-white">Expiration distribution</h3>
              <p className="mt-1 text-xs text-[#6f8177]">Entries per {result.expirationBucketMs} ms bucket</p>
            </div>
            <Activity className="h-4 w-4 text-[#b7f34a]" />
          </div>
          <div className="mt-5 h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={distribution} margin={{ top: 5, right: 5, left: -22, bottom: 0 }}>
                <CartesianGrid stroke="#ffffff0b" vertical={false} />
                <XAxis dataKey="bucket" stroke="#62746a" tickLine={false} axisLine={false} fontSize={10} />
                <YAxis allowDecimals={false} stroke="#62746a" tickLine={false} axisLine={false} fontSize={10} />
                <Tooltip contentStyle={{ background: '#0c1714', border: '1px solid #ffffff18', fontSize: 12 }} cursor={{ fill: '#ffffff08' }} />
                <Bar dataKey="count" fill="#b7f34a" radius={[2, 2, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="panel p-5 sm:p-6">
          <h3 className="text-sm font-semibold text-white">Run facts</h3>
          <dl className="mt-5 divide-y divide-white/7 text-xs">
            <Fact label="Cache hits / misses" value={`${result.cacheHits} / ${result.cacheMisses}`} />
            <Fact label="Stale responses" value={String(result.staleResponses)} />
            <Fact label="Background refreshes" value={String(result.backgroundRefreshes)} />
            <Fact label="Negative-cache hits" value={String(result.negativeCacheHits)} />
            <Fact label="Peak origin bucket" value={String(result.peakOriginLoadsPerBucket)} />
            <Fact label="Peak origin queries/sec" value={String(result.peakOriginQueriesPerSecond)} />
            <Fact label="Wall-clock duration" value={`${result.wallClockMs} ms`} />
          </dl>
        </div>
      </div>
    </section>
  )
}

function Fact({ label, value }: { label: string; value: string }) {
  return (
    <div className="flex items-center justify-between gap-4 py-3.5">
      <dt className="text-[#718279]">{label}</dt>
      <dd className="font-mono text-[#dce7df]">{value}</dd>
    </div>
  )
}
