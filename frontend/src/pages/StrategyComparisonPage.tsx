import { useState, type ReactNode } from 'react'
import { BarChart3, Database, GitCompareArrows, LoaderCircle, Play } from 'lucide-react'
import {
  Bar,
  BarChart,
  CartesianGrid,
  Legend,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import { api } from '../api'
import { Page, PageHeader } from '../components/Page'
import { ErrorBanner } from '../components/Status'
import type { ExperimentRequest, ExperimentResult, Strategy } from '../types'

const baseRequest: ExperimentRequest = {
  strategy: 'NAIVE_CACHE_ASIDE',
  key: 42,
  requests: 200,
  concurrency: 100,
  keyCount: 1,
  ttlMs: 1000,
  staleTtlMs: 1000,
  negativeTtlMs: 500,
  loadTimeoutMs: 5000,
  jitterMs: 300,
  jitterSeed: 42,
  originMode: 'CONTROLLED_LATENCY',
  originLatencyMs: 75,
  clearCacheBeforeRun: true,
  warmCache: false,
  waitForExpiry: false,
  scheduleAtExpiry: false,
  expirationBucketMs: 100,
}

export function StrategyComparisonPage() {
  const [requests, setRequests] = useState(200)
  const [concurrency, setConcurrency] = useState(100)
  const [latency, setLatency] = useState(75)
  const [results, setResults] = useState<ExperimentResult[]>([])
  const [running, setRunning] = useState(false)
  const [error, setError] = useState<string | null>(null)

  async function compare() {
    setRunning(true)
    setError(null)
    try {
      const run = async (strategy: Strategy) =>
        api.runExperiment({
          ...baseRequest,
          strategy,
          requests,
          concurrency: Math.min(concurrency, requests),
          originLatencyMs: latency,
        })
      const naive = await run('NAIVE_CACHE_ASIDE')
      const singleFlight = await run('SINGLE_FLIGHT')
      setResults([naive, singleFlight])
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : 'Comparison failed')
    } finally {
      setRunning(false)
    }
  }

  const chartData = results.map((result) => ({
    name: result.strategy === 'NAIVE_CACHE_ASIDE' ? 'Naive' : 'Single-flight',
    originLoads: result.originLoads,
    p95Ms: Number(result.p95Ms.toFixed(2)),
  }))

  return (
    <Page>
      <PageHeader
        eyebrow="Controlled A/B"
        title="Same workload. Different miss behavior."
        description="Runs the naive baseline and single-flight sequentially with the same key, request volume, concurrency, and controlled origin latency."
      />

      <section className="panel p-5 sm:p-6">
        <div className="grid gap-4 md:grid-cols-3 xl:grid-cols-[1fr_1fr_1fr_auto] xl:items-end">
          <Field label="Requests">
            <input className="field" type="number" min={1} max={5000} value={requests} onChange={(event) => setRequests(Number(event.target.value))} />
          </Field>
          <Field label="Concurrency">
            <input className="field" type="number" min={1} max={500} value={concurrency} onChange={(event) => setConcurrency(Number(event.target.value))} />
          </Field>
          <Field label="Origin latency (ms)">
            <input className="field" type="number" min={0} max={5000} value={latency} onChange={(event) => setLatency(Number(event.target.value))} />
          </Field>
          <button className="button-primary h-[45px]" onClick={() => void compare()} disabled={running}>
            {running ? <LoaderCircle className="h-4 w-4 animate-spin" /> : <Play className="h-4 w-4 fill-current" />}
            {running ? 'Running both…' : 'Run comparison'}
          </button>
        </div>
      </section>

      {error && <ErrorBanner message={error} />}

      {results.length === 0 ? (
        <section className="panel grid min-h-[380px] place-items-center p-8 text-center">
          <div className="max-w-md">
            <GitCompareArrows className="mx-auto h-8 w-8 text-[#52645a]" />
            <h2 className="mt-5 text-lg font-semibold text-white">The chart waits for real measurements</h2>
            <p className="mt-2 text-sm leading-6 text-[#75877d]">Start the controlled A/B run. No example values are rendered before the backend returns them.</p>
          </div>
        </section>
      ) : (
        <div className="grid gap-4 xl:grid-cols-[1.15fr_0.85fr]">
          <section className="panel p-5 sm:p-6">
            <div className="flex items-center justify-between">
              <div>
                <h2 className="text-sm font-semibold text-white">Origin pressure and tail latency</h2>
                <p className="mt-1 text-xs text-[#718279]">Direct values from two completed runs</p>
              </div>
              <BarChart3 className="h-4 w-4 text-[#b7f34a]" />
            </div>
            <div className="mt-6 h-[330px]">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={chartData} margin={{ top: 10, right: 5, left: -18, bottom: 0 }}>
                  <CartesianGrid stroke="#ffffff0b" vertical={false} />
                  <XAxis dataKey="name" stroke="#718279" axisLine={false} tickLine={false} fontSize={11} />
                  <YAxis stroke="#718279" axisLine={false} tickLine={false} fontSize={10} />
                  <Tooltip contentStyle={{ background: '#0c1714', border: '1px solid #ffffff18', fontSize: 12 }} cursor={{ fill: '#ffffff08' }} />
                  <Legend wrapperStyle={{ fontSize: 11, paddingTop: 16 }} />
                  <Bar dataKey="originLoads" name="Origin loads" fill="#ffc36a" radius={[2, 2, 0, 0]} />
                  <Bar dataKey="p95Ms" name="p95 (ms)" fill="#72c8ff" radius={[2, 2, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </section>
          <section className="space-y-3">
            {results.map((result) => (
              <article key={result.experimentId} className="panel p-5 sm:p-6">
                <div className="flex items-center justify-between">
                  <h3 className="text-sm font-semibold text-white">{result.strategy === 'NAIVE_CACHE_ASIDE' ? 'Naive cache-aside' : 'Single-flight'}</h3>
                  <Database className={`h-4 w-4 ${result.strategy === 'NAIVE_CACHE_ASIDE' ? 'text-[#ffc36a]' : 'text-[#b7f34a]'}`} />
                </div>
                <div className="mt-5 grid grid-cols-3 gap-3">
                  <ComparisonStat label="Origin" value={result.originLoads} />
                  <ComparisonStat label="Coalesced" value={result.coalescedRequests} />
                  <ComparisonStat label="p95" value={`${result.p95Ms.toFixed(1)}ms`} />
                </div>
                <p className="mt-5 border-t border-white/7 pt-4 font-mono text-[9px] uppercase tracking-[0.08em] text-[#687a70]">
                  {result.totalRequests} requests · {result.concurrency} concurrent · key {result.key}
                </p>
              </article>
            ))}
          </section>
        </div>
      )}
    </Page>
  )
}

function Field({ label, children }: { label: string; children: ReactNode }) {
  return <label><span className="field-label">{label}</span>{children}</label>
}

function ComparisonStat({ label, value }: { label: string; value: string | number }) {
  return <div><div className="font-mono text-lg font-semibold text-white">{value}</div><div className="mt-1 text-[10px] text-[#6b7d73]">{label}</div></div>
}
