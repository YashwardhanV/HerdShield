import { useCallback, useEffect, useState } from 'react'
import { Layers, RefreshCw, Trash2 } from 'lucide-react'
import { api } from '../api'
import { Page, PageHeader } from '../components/Page'
import { ErrorBanner, LoadingBlock } from '../components/Status'
import { StrategyLabel } from '../components/StrategyLabel'
import type { StrategyInspection } from '../types'

export function CacheInspectorPage() {
  const [data, setData] = useState<StrategyInspection[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  const refresh = useCallback(async () => {
    try {
      setData(await api.inspectCache())
      setError(null)
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : 'Unable to inspect caches')
    }
  }, [])

  useEffect(() => { void refresh() }, [refresh])

  async function clear() {
    setBusy(true)
    try {
      await api.clearCache()
      await refresh()
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : 'Unable to clear caches')
    } finally {
      setBusy(false)
    }
  }

  return (
    <Page>
      <PageHeader
        eyebrow="Cache inspector"
        title="Look inside every strategy."
        description="Inspect freshness state, negative markers, remaining lifetime, and active per-key load windows. Values are metadata from the running cache."
        action={
          <div className="flex gap-2">
            <button className="button-secondary" onClick={() => void refresh()}><RefreshCw className="h-3.5 w-3.5" />Refresh</button>
            <button className="button-secondary text-[#ff9c94]" onClick={() => void clear()} disabled={busy}><Trash2 className="h-3.5 w-3.5" />Clear all</button>
          </div>
        }
      />
      {error && <ErrorBanner message={error} />}
      {!data ? <LoadingBlock label="Inspecting strategy state" /> : (
        <div className="grid gap-4 xl:grid-cols-2">
          {data.map((inspection) => (
            <section key={inspection.strategy} className="panel overflow-hidden">
              <div className="flex items-center justify-between border-b border-white/8 px-5 py-4">
                <StrategyLabel strategy={inspection.strategy} />
                <span className="flex items-center gap-2 font-mono text-[10px] text-[#73857b]">
                  <span className={`h-1.5 w-1.5 rounded-full ${inspection.inFlightCount ? 'animate-pulse bg-[#ffc36a]' : 'bg-[#52645a]'}`} />
                  {inspection.inFlightCount} in-flight
                </span>
              </div>
              {inspection.entries.length === 0 ? (
                <div className="grid min-h-40 place-items-center p-6 text-center">
                  <div><Layers className="mx-auto h-5 w-5 text-[#45564d]" /><p className="mt-3 text-xs text-[#65776d]">No entries in this strategy cache</p></div>
                </div>
              ) : (
                <div className="max-h-80 overflow-auto">
                  <table className="w-full text-left text-xs">
                    <thead className="sticky top-0 bg-[#0a1512] text-[9px] uppercase tracking-[0.1em] text-[#607269]">
                      <tr><th className="px-5 py-3 font-medium">Key</th><th className="px-3 py-3 font-medium">State</th><th className="px-3 py-3 font-medium">Fresh for</th><th className="px-5 py-3 text-right font-medium">Value</th></tr>
                    </thead>
                    <tbody className="divide-y divide-white/6">
                      {inspection.entries.map((entry) => (
                        <tr key={entry.key} className="text-[#aab7b0]">
                          <td className="px-5 py-3.5 font-mono text-white">{entry.key}</td>
                          <td className="px-3 py-3.5"><State state={entry.state} /></td>
                          <td className="px-3 py-3.5 font-mono">{entry.freshForMs} ms</td>
                          <td className="px-5 py-3.5 text-right text-[10px] uppercase tracking-[0.08em] text-[#718279]">{entry.negative ? 'NOT_FOUND' : 'PRODUCT'}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </section>
          ))}
        </div>
      )}
    </Page>
  )
}

function State({ state }: { state: 'FRESH' | 'STALE' | 'EXPIRED' }) {
  const color = state === 'FRESH' ? 'text-[#b7f34a]' : state === 'STALE' ? 'text-[#ffc36a]' : 'text-[#ff7f75]'
  return <span className={`font-mono text-[9px] tracking-[0.08em] ${color}`}>{state}</span>
}
