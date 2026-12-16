import { useState, type FormEvent, type ReactNode } from 'react'
import { FlaskConical, LoaderCircle, Play, RotateCcw, SlidersHorizontal } from 'lucide-react'
import { api } from '../api'
import { ExperimentResultPanel } from '../components/ExperimentResultPanel'
import { Page, PageHeader } from '../components/Page'
import { ErrorBanner } from '../components/Status'
import { strategyNames } from '../strategyMetadata'
import type { ExperimentRequest, ExperimentResult, Strategy } from '../types'

const initialRequest: ExperimentRequest = {
  strategy: 'SINGLE_FLIGHT',
  key: 42,
  requests: 500,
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

const allStrategies = Object.keys(strategyNames) as Strategy[]

export function ExperimentRunnerPage() {
  const [request, setRequest] = useState<ExperimentRequest>(initialRequest)
  const [result, setResult] = useState<ExperimentResult | null>(null)
  const [running, setRunning] = useState(false)
  const [error, setError] = useState<string | null>(null)

  function setNumber(field: keyof ExperimentRequest, value: string) {
    setRequest((current) => ({ ...current, [field]: Number(value) }))
  }

  async function submit(event: FormEvent) {
    event.preventDefault()
    setRunning(true)
    setError(null)
    try {
      setResult(await api.runExperiment(request))
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : 'Experiment failed')
    } finally {
      setRunning(false)
    }
  }

  return (
    <Page>
      <PageHeader
        eyebrow="Experiment runner"
        title="Shape the pressure wave."
        description="Control request alignment, key count, expiration, and origin behavior. Safety limits keep the laboratory repeatable on a laptop."
        action={
          <button className="button-secondary" type="button" onClick={() => setRequest(initialRequest)} disabled={running}>
            <RotateCcw className="h-3.5 w-3.5" /> Reset controls
          </button>
        }
      />

      <form onSubmit={(event) => void submit(event)} className="panel overflow-hidden">
        <div className="flex items-center justify-between border-b border-white/8 px-5 py-4 sm:px-6">
          <div className="flex items-center gap-2.5">
            <SlidersHorizontal className="h-4 w-4 text-[#b7f34a]" />
            <h2 className="text-sm font-semibold text-white">Workload configuration</h2>
          </div>
          <span className="font-mono text-[9px] uppercase tracking-[0.16em] text-[#61736a]">Live backend</span>
        </div>

        <div className="grid gap-7 p-5 sm:p-6 xl:grid-cols-[1.05fr_0.95fr]">
          <section>
            <h3 className="mb-4 font-mono text-[10px] uppercase tracking-[0.16em] text-[#75877d]">Traffic</h3>
            <div className="grid gap-4 sm:grid-cols-2">
              <Field label="Strategy">
                <select className="field" value={request.strategy} onChange={(event) => setRequest((current) => ({ ...current, strategy: event.target.value as Strategy }))}>
                  {allStrategies.map((strategy) => <option key={strategy} value={strategy}>{strategyNames[strategy]}</option>)}
                </select>
              </Field>
              <Field label="Starting key">
                <input className="field" type="number" min={1} value={request.key} onChange={(event) => setNumber('key', event.target.value)} />
              </Field>
              <Field label="Total requests">
                <input className="field" type="number" min={1} max={5000} value={request.requests} onChange={(event) => setNumber('requests', event.target.value)} />
              </Field>
              <Field label="Concurrency">
                <input className="field" type="number" min={1} max={500} value={request.concurrency} onChange={(event) => setNumber('concurrency', event.target.value)} />
              </Field>
              <Field label="Number of keys">
                <input className="field" type="number" min={1} max={250} value={request.keyCount} onChange={(event) => setNumber('keyCount', event.target.value)} />
              </Field>
              <Field label="Origin mode">
                <select className="field" value={request.originMode} onChange={(event) => setRequest((current) => ({ ...current, originMode: event.target.value as ExperimentRequest['originMode'] }))}>
                  <option value="CONTROLLED_LATENCY">Database + controlled latency</option>
                  <option value="REAL_DATABASE">Real database only</option>
                </select>
              </Field>
              <Field label="Controlled latency (ms)" hint="Ignored in real-database mode">
                <input className="field" type="number" min={0} max={5000} disabled={request.originMode === 'REAL_DATABASE'} value={request.originLatencyMs} onChange={(event) => setNumber('originLatencyMs', event.target.value)} />
              </Field>
              <Field label="Load timeout (ms)">
                <input className="field" type="number" min={1} max={30000} value={request.loadTimeoutMs} onChange={(event) => setNumber('loadTimeoutMs', event.target.value)} />
              </Field>
            </div>
          </section>

          <section>
            <h3 className="mb-4 font-mono text-[10px] uppercase tracking-[0.16em] text-[#75877d]">Expiration</h3>
            <div className="grid gap-4 sm:grid-cols-2">
              <Field label="Base TTL (ms)">
                <input className="field" type="number" min={10} max={60000} value={request.ttlMs} onChange={(event) => setNumber('ttlMs', event.target.value)} />
              </Field>
              <Field label="Stale window (ms)">
                <input className="field" type="number" min={0} max={60000} value={request.staleTtlMs} onChange={(event) => setNumber('staleTtlMs', event.target.value)} />
              </Field>
              <Field label="Negative TTL (ms)">
                <input className="field" type="number" min={1} max={60000} value={request.negativeTtlMs} onChange={(event) => setNumber('negativeTtlMs', event.target.value)} />
              </Field>
              <Field label="Jitter ± (ms)">
                <input className="field" type="number" min={0} max={30000} value={request.jitterMs} onChange={(event) => setNumber('jitterMs', event.target.value)} />
              </Field>
              <Field label="Jitter seed">
                <input className="field" type="number" value={request.jitterSeed} onChange={(event) => setNumber('jitterSeed', event.target.value)} />
              </Field>
              <Field label="Histogram bucket (ms)">
                <input className="field" type="number" min={10} max={5000} value={request.expirationBucketMs} onChange={(event) => setNumber('expirationBucketMs', event.target.value)} />
              </Field>
            </div>

            <div className="mt-5 grid gap-2 sm:grid-cols-2">
              <Toggle label="Clear selected cache first" checked={request.clearCacheBeforeRun} onChange={(checked) => setRequest((current) => ({ ...current, clearCacheBeforeRun: checked }))} />
              <Toggle label="Warm keys before run" checked={request.warmCache} onChange={(checked) => setRequest((current) => ({ ...current, warmCache: checked, waitForExpiry: checked ? current.waitForExpiry : false }))} />
              <Toggle label="Wait for warm entry expiry" checked={request.waitForExpiry} disabled={!request.warmCache} onChange={(checked) => setRequest((current) => ({ ...current, waitForExpiry: checked }))} />
              <Toggle label="Schedule each key at expiry" checked={request.scheduleAtExpiry} onChange={(checked) => setRequest((current) => ({ ...current, scheduleAtExpiry: checked, keyCount: checked && current.keyCount === 1 ? 100 : current.keyCount, requests: checked && current.requests < 100 ? 100 : current.requests }))} />
            </div>
          </section>
        </div>

        <div className="flex flex-col gap-4 border-t border-white/8 bg-black/10 px-5 py-4 sm:flex-row sm:items-center sm:justify-between sm:px-6">
          <p className="max-w-2xl text-[11px] leading-5 text-[#6d7f75]">
            Schedule-at-expiry is the avalanche mode: keys are warmed, then each request is released just after that key’s computed TTL.
          </p>
          <button className="button-primary min-w-44" type="submit" disabled={running}>
            {running ? <LoaderCircle className="h-4 w-4 animate-spin" /> : <Play className="h-4 w-4 fill-current" />}
            {running ? 'Running experiment…' : 'Run experiment'}
          </button>
        </div>
      </form>

      {error && <ErrorBanner message={error} />}

      {result ? (
        <ExperimentResultPanel result={result} />
      ) : (
        <section className="panel grid min-h-64 place-items-center p-8 text-center">
          <div className="max-w-sm">
            <FlaskConical className="mx-auto h-7 w-7 text-[#52645a]" />
            <p className="mt-4 text-sm font-medium text-[#d1dcd5]">Results appear only after a measured run.</p>
            <p className="mt-2 text-xs leading-5 text-[#6d7f75]">Start with 500 requests, 100 concurrent workers, and single-flight.</p>
          </div>
        </section>
      )}
    </Page>
  )
}

function Field({ label, hint, children }: { label: string; hint?: string; children: ReactNode }) {
  return <label><span className="field-label">{label}</span>{children}{hint && <span className="mt-1 block text-[9px] text-[#5f7167]">{hint}</span>}</label>
}

function Toggle({ label, checked, disabled = false, onChange }: { label: string; checked: boolean; disabled?: boolean; onChange: (checked: boolean) => void }) {
  return (
    <label className={`flex cursor-pointer items-center justify-between border border-white/8 bg-white/[0.02] px-3.5 py-3 text-[11px] text-[#93a39a] ${disabled ? 'cursor-not-allowed opacity-40' : 'hover:border-white/15'}`}>
      {label}
      <input className="h-3.5 w-3.5 accent-[#b7f34a]" type="checkbox" checked={checked} disabled={disabled} onChange={(event) => onChange(event.target.checked)} />
    </label>
  )
}
