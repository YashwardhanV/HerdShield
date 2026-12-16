import {
  ArrowRight,
  Clock3,
  Database,
  GitMerge,
  Layers,
  ShieldCheck,
  TimerReset,
  Zap,
} from 'lucide-react'
import { Link } from 'react-router-dom'
import { MetricCard } from '../components/MetricCard'
import { Page, PageHeader } from '../components/Page'
import { ErrorBanner, LoadingBlock } from '../components/Status'
import { useMetrics } from '../hooks/useMetrics'

const strategies = [
  {
    index: '01',
    title: 'Naive cache-aside',
    description: 'The intentionally unsafe baseline. Concurrent misses independently reach PostgreSQL.',
    signal: 'Exposes stampede',
  },
  {
    index: '02',
    title: 'Single-flight',
    description: 'A per-key future lets one loader do the work while followers reuse its outcome.',
    signal: 'Collapses same-key misses',
  },
  {
    index: '03',
    title: 'Stale-while-revalidate',
    description: 'Stale data stays immediately available while one background refresh restores freshness.',
    signal: 'Availability over freshness',
  },
  {
    index: '04',
    title: 'TTL jitter',
    description: 'Deterministic per-key offsets spread expiration deadlines across measurable buckets.',
    signal: 'Reduces avalanche clustering',
  },
  {
    index: '05',
    title: 'Negative cache',
    description: 'A typed NOT_FOUND result blocks repeated missing-key traffic for a short TTL.',
    signal: 'Stops penetration',
  },
]

export function OverviewPage() {
  const { metrics, error, loading } = useMetrics(5000)

  return (
    <Page>
      <PageHeader
        eyebrow="Cache behavior laboratory"
        title="See the herd. Then collapse it."
        description="HerdShield turns invisible cache races into repeatable workloads. Every counter below comes from the running Spring application—not a demo fixture."
        action={
          <Link to="/experiments" className="button-primary">
            Run an experiment <ArrowRight className="h-4 w-4" />
          </Link>
        }
      />

      {error && <ErrorBanner message={error} />}
      {loading && !metrics ? (
        <LoadingBlock />
      ) : (
        <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
          <MetricCard label="Requests observed" value={metrics?.totalRequests ?? '—'} detail="Application read path" icon={Zap} />
          <MetricCard label="Origin loads" value={metrics?.originLoads ?? '—'} detail="Queries that crossed the cache" icon={Database} tone="amber" />
          <MetricCard label="Requests coalesced" value={metrics?.coalescedRequests ?? '—'} detail="Followers sharing one future" icon={GitMerge} tone="blue" />
          <MetricCard label="p95 latency" value={metrics ? `${metrics.p95Ms.toFixed(1)} ms` : '—'} detail={`${metrics?.latencySampleCount ?? 0} samples in reservoir`} icon={Clock3} />
        </div>
      )}

      <section className="panel relative overflow-hidden p-6 sm:p-8 xl:p-10">
        <div className="absolute inset-0 opacity-[0.035] [background-image:linear-gradient(#fff_1px,transparent_1px),linear-gradient(90deg,#fff_1px,transparent_1px)] [background-size:42px_42px]" />
        <div className="relative grid gap-10 xl:grid-cols-[0.82fr_1.18fr] xl:items-center">
          <div>
            <p className="font-mono text-[10px] uppercase tracking-[0.22em] text-[#b7f34a]">Core invariant</p>
            <h2 className="mt-4 max-w-lg text-2xl font-semibold tracking-[-0.035em] text-white sm:text-3xl">
              N same-key misses. Approximately one origin load.
            </h2>
            <p className="mt-4 max-w-xl text-sm leading-6 text-[#8b9d93]">
              A thread-safe map is not enough. HerdShield installs a promise for the key before the expensive work starts, then makes every overlapping caller reuse that exact promise.
            </p>
            <div className="mt-6 flex flex-wrap gap-2 text-[11px]">
              <span className="border border-white/10 px-3 py-2 text-[#b9c5be]">ConcurrentHashMap</span>
              <span className="border border-white/10 px-3 py-2 text-[#b9c5be]">CompletableFuture</span>
              <span className="border border-white/10 px-3 py-2 text-[#b9c5be]">Per-key generations</span>
            </div>
          </div>
          <SingleFlightVisual />
        </div>
      </section>

      <section>
        <div className="mb-4 flex items-end justify-between">
          <div>
            <p className="font-mono text-[10px] uppercase tracking-[0.2em] text-[#6f8177]">Strategy matrix</p>
            <h2 className="mt-2 text-xl font-semibold text-white">One failure mode at a time</h2>
          </div>
          <Layers className="h-5 w-5 text-[#607269]" />
        </div>
        <div className="grid gap-3 md:grid-cols-2 xl:grid-cols-5">
          {strategies.map((strategy) => (
            <article key={strategy.index} className="panel flex min-h-56 flex-col p-5 transition-transform duration-200 hover:-translate-y-0.5 hover:border-white/15">
              <span className="font-mono text-[10px] text-[#617269]">{strategy.index}</span>
              <h3 className="mt-6 text-sm font-semibold text-white">{strategy.title}</h3>
              <p className="mt-3 text-xs leading-5 text-[#7b8d83]">{strategy.description}</p>
              <p className="mt-auto border-t border-white/7 pt-4 font-mono text-[9px] uppercase tracking-[0.08em] text-[#b7f34a]">
                {strategy.signal}
              </p>
            </article>
          ))}
        </div>
      </section>
    </Page>
  )
}

function SingleFlightVisual() {
  return (
    <div className="border border-white/8 bg-[#07100e]/70 p-5 sm:p-7">
      <div className="flex items-center justify-between border-b border-white/7 pb-4">
        <span className="font-mono text-[10px] tracking-[0.12em] text-[#819289]">SAME KEY · 42</span>
        <span className="flex items-center gap-2 text-[10px] text-[#b7f34a]">
          <span className="h-1.5 w-1.5 animate-pulse rounded-full bg-[#b7f34a]" /> WINDOW ACTIVE
        </span>
      </div>
      <div className="mt-7 grid grid-cols-[1fr_auto_1fr_auto_1fr] items-center gap-3">
        <div className="space-y-2">
          {[1, 2, 3, 4].map((item) => (
            <div key={item} className="flex h-8 items-center justify-between border border-white/7 bg-white/[0.025] px-3 text-[10px] text-[#82948a]">
              <span>REQ {String(item).padStart(2, '0')}</span>
              <span className="h-1 w-1 rounded-full bg-[#72c8ff]" />
            </div>
          ))}
        </div>
        <ArrowRight className="h-4 w-4 text-[#52645a]" />
        <div className="relative grid min-h-36 place-items-center border border-[#b7f34a]/30 bg-[#b7f34a]/5 p-4 text-center">
          <div>
            <GitMerge className="mx-auto h-6 w-6 text-[#b7f34a]" />
            <div className="mt-3 text-xs font-semibold text-white">ONE FUTURE</div>
            <div className="mt-1 font-mono text-[9px] text-[#778980]">followers wait here</div>
          </div>
        </div>
        <ArrowRight className="h-4 w-4 text-[#52645a]" />
        <div className="grid min-h-36 place-items-center border border-[#ffc36a]/20 bg-[#ffc36a]/5 p-4 text-center">
          <div>
            <Database className="mx-auto h-6 w-6 text-[#ffc36a]" />
            <div className="mt-3 text-xs font-semibold text-white">POSTGRESQL</div>
            <div className="mt-1 font-mono text-[9px] text-[#778980]">origin load × 1</div>
          </div>
        </div>
      </div>
      <div className="mt-5 grid grid-cols-3 gap-2 text-center font-mono text-[9px] text-[#6d7f75]">
        <span className="border border-white/7 py-2"><TimerReset className="mx-auto mb-1 h-3 w-3" />timeout cleanup</span>
        <span className="border border-white/7 py-2"><ShieldCheck className="mx-auto mb-1 h-3 w-3" />failure sharing</span>
        <span className="border border-white/7 py-2"><Zap className="mx-auto mb-1 h-3 w-3" />key isolation</span>
      </div>
    </div>
  )
}
