import { useCallback, useEffect, useState } from 'react'
import { api } from '../api'
import type { MetricsSnapshot } from '../types'

export function useMetrics(pollMs?: number) {
  const [metrics, setMetrics] = useState<MetricsSnapshot | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [loading, setLoading] = useState(true)

  const refresh = useCallback(async () => {
    try {
      const next = await api.metrics()
      setMetrics(next)
      setError(null)
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : 'Unable to read metrics')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    void refresh()
    if (!pollMs) return
    const timer = window.setInterval(() => void refresh(), pollMs)
    return () => window.clearInterval(timer)
  }, [pollMs, refresh])

  return { metrics, error, loading, refresh, setMetrics }
}
