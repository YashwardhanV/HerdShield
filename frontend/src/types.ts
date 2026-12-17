export type Strategy =
  | 'NAIVE_CACHE_ASIDE'
  | 'SINGLE_FLIGHT'
  | 'STALE_WHILE_REVALIDATE'
  | 'TTL_JITTER'
  | 'NEGATIVE_CACHE'

export type OriginMode = 'REAL_DATABASE' | 'CONTROLLED_LATENCY'

export interface MetricsSnapshot {
  totalRequests: number
  cacheHits: number
  cacheMisses: number
  originLoads: number
  coalescedRequests: number
  staleResponses: number
  backgroundRefreshes: number
  refreshFailures: number
  negativeCacheHits: number
  errors: number
  p50Ms: number
  p95Ms: number
  p99Ms: number
  latencySampleCount: number
  generatedAt: string
}

export interface ExperimentRequest {
  strategy: Strategy
  key: number
  requests: number
  concurrency: number
  keyCount: number
  ttlMs: number
  staleTtlMs: number
  negativeTtlMs: number
  loadTimeoutMs: number
  jitterMs: number
  jitterSeed: number
  originMode: OriginMode
  originLatencyMs: number
  clearCacheBeforeRun: boolean
  warmCache: boolean
  waitForExpiry: boolean
  scheduleAtExpiry: boolean
  expirationBucketMs: number
}

export interface ExperimentResult {
  experimentId: string
  strategy: Strategy
  key: number
  keyCount: number
  totalRequests: number
  concurrency: number
  originMode: OriginMode
  originLatencyMs: number
  ttlMs: number
  jitterMs: number
  cacheHits: number
  cacheMisses: number
  originLoads: number
  coalescedRequests: number
  staleResponses: number
  backgroundRefreshes: number
  refreshFailures: number
  negativeCacheHits: number
  errors: number
  notFoundResponses: number
  p50Ms: number
  p95Ms: number
  p99Ms: number
  wallClockMs: number
  expirationBucketMs: number
  peakOriginLoadsPerBucket: number
  peakOriginQueriesPerSecond: number
  expirationDistribution: Record<string, number>
  completedAt: string
}

export interface CacheEntry {
  key: number
  state: 'FRESH' | 'STALE' | 'EXPIRED'
  negative: boolean
  freshForMs: number
  staleForMs: number
}

export interface StrategyInspection {
  strategy: Strategy
  inFlightCount: number
  entries: CacheEntry[]
}

export interface ApiError {
  status: number
  message: string
  validationErrors?: Record<string, string>
}
