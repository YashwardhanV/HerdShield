import type {
  ApiError,
  ExperimentRequest,
  ExperimentResult,
  MetricsSnapshot,
  StrategyInspection,
} from './types'

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(path, {
    ...init,
    headers: {
      'Content-Type': 'application/json',
      ...init?.headers,
    },
  })
  if (!response.ok) {
    const error = (await response.json().catch(() => ({
      status: response.status,
      message: response.statusText,
    }))) as ApiError
    throw new Error(error.message || `Request failed with ${response.status}`)
  }
  if (response.status === 204) {
    return undefined as T
  }
  return response.json() as Promise<T>
}

export const api = {
  metrics: () => request<MetricsSnapshot>('/api/metrics'),
  resetMetrics: () => request<MetricsSnapshot>('/api/metrics/reset', { method: 'POST' }),
  inspectCache: () => request<StrategyInspection[]>('/api/cache'),
  clearCache: () => request<void>('/api/cache', { method: 'DELETE' }),
  runExperiment: (body: ExperimentRequest) =>
    request<ExperimentResult>('/api/experiments', {
      method: 'POST',
      body: JSON.stringify(body),
    }),
}
