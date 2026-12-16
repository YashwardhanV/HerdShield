import { Activity, Database, GitMerge, RefreshCw, RotateCcw, ShieldAlert, Timer, Zap } from 'lucide-react'
import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import { api } from '../api'
import { MetricCard } from '../components/MetricCard'
import { Page, PageHeader } from '../components/Page'
import { ErrorBanner, LoadingBlock } from '../components/Status'
import { useMetrics } from '../hooks/useMetrics'

export function MetricsPage() {
  const { metrics, error, loading, refresh, setMetrics } = useMetrics(2000)

  async function reset() {
    setMetrics(await api.resetMetrics())
  }

  const operations = metrics ? [
    { name: 'Hits', value: metrics.cacheHits },
    { name: 'Misses', value: metrics.cacheMisses },
    { name: 'Origin', value: metrics.originLoads },
    { name: 'Coalesced', value: metrics.coalescedRequests },
    { name: 'Stale', value: metrics.staleResponses },
    { name: 'Negative', value: metrics.negativeCacheHits },
  ] : []

  return (
    <Page>
      <PageHeader
        eyebrow="Application metrics"
        title="Read the cache boundary."
        description="A bounded in-process collector captures the signals needed for this lab. The page refreshes every two seconds; no external monitoring stack is required."
        action={
          <div className="flex gap-2">
            <button className="button-secondary" onClick={() => void refresh()}><RefreshCw className="h-3.5 w-3.5" />Refresh</button>
            <button className="button-secondary" onClick={() => void reset()}><RotateCcw className="h-3.5 w-3.5" />Reset</button>
          </div>
        }
      />
      {error && <ErrorBanner message={error} />}
      {loading && !metrics ? <LoadingBlock /> : metrics && (
        <>
          <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-5">
            <MetricCard label="Requests" value={metrics.totalRequests} detail="Reads entering ProductService" icon={Zap} />
            <MetricCard label="Cache hits" value={metrics.cacheHits} detail={`${metrics.cacheMisses} misses`} icon={Activity} />
            <MetricCard label="Origin loads" value={metrics.originLoads} detail="Database load attempts" icon={Database} tone="amber" />
            <MetricCard label="Coalesced" value={metrics.coalescedRequests} detail="Existing future reused" icon={GitMerge} tone="blue" />
            <MetricCard label="Errors" value={metrics.errors} detail={`${metrics.refreshFailures} refresh failures`} icon={ShieldAlert} tone={metrics.errors ? 'red' : 'lime'} />
          </div>

          <div className="grid gap-4 xl:grid-cols-[1.2fr_0.8fr]">
            <section className="panel p-5 sm:p-6">
              <div className="flex items-center justify-between">
                <div><h2 className="text-sm font-semibold text-white">Operation counters</h2><p className="mt-1 text-xs text-[#718279]">Cumulative since the last reset</p></div>
                <Activity className="h-4 w-4 text-[#b7f34a]" />
              </div>
              <div className="mt-6 h-72">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={operations} margin={{ top: 5, right: 5, left: -22, bottom: 0 }}>
                    <CartesianGrid stroke="#ffffff0b" vertical={false} />
                    <XAxis dataKey="name" stroke="#718279" axisLine={false} tickLine={false} fontSize={10} />
                    <YAxis allowDecimals={false} stroke="#718279" axisLine={false} tickLine={false} fontSize={10} />
                    <Tooltip contentStyle={{ background: '#0c1714', border: '1px solid #ffffff18', fontSize: 12 }} cursor={{ fill: '#ffffff08' }} />
                    <Bar dataKey="value" name="Count" fill="#b7f34a" radius={[2, 2, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </section>

            <section className="panel p-5 sm:p-6">
              <div className="flex items-center gap-2"><Timer className="h-4 w-4 text-[#72c8ff]" /><h2 className="text-sm font-semibold text-white">Latency reservoir</h2></div>
              <div className="mt-7 space-y-6">
                <LatencyRow label="p50" value={metrics.p50Ms} max={Math.max(metrics.p99Ms, 1)} />
                <LatencyRow label="p95" value={metrics.p95Ms} max={Math.max(metrics.p99Ms, 1)} />
                <LatencyRow label="p99" value={metrics.p99Ms} max={Math.max(metrics.p99Ms, 1)} />
              </div>
              <div className="mt-8 border-t border-white/7 pt-5">
                <div className="flex items-center justify-between text-xs"><span className="text-[#718279]">Samples retained</span><span className="font-mono text-white">{metrics.latencySampleCount}</span></div>
                <p className="mt-3 text-[10px] leading-4 text-[#5f7167]">Nearest-rank percentiles over a fixed 50,000-sample ring. Old samples are overwritten, so memory is bounded.</p>
              </div>
            </section>
          </div>

          <div className="flex items-center justify-between border-t border-white/7 pt-4 font-mono text-[9px] uppercase tracking-[0.12em] text-[#5c6e64]">
            <span>Refresh cadence · 2 seconds</span>
            <span>Snapshot · {new Date(metrics.generatedAt).toLocaleTimeString()}</span>
          </div>
        </>
      )}
    </Page>
  )
}

function LatencyRow({ label, value, max }: { label: string; value: number; max: number }) {
  const width = Math.max(2, Math.min(100, (value / max) * 100))
  return (
    <div>
      <div className="mb-2 flex items-end justify-between"><span className="font-mono text-[10px] uppercase text-[#718279]">{label}</span><span className="font-mono text-lg text-white">{value.toFixed(2)} <small className="text-[9px] text-[#718279]">ms</small></span></div>
      <div className="h-1.5 bg-white/5"><div className="h-full bg-[#72c8ff] transition-[width] duration-500" style={{ width: `${width}%` }} /></div>
    </div>
  )
}
