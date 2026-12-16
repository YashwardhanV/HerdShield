import type { Strategy } from './types'

export const strategyNames: Record<Strategy, string> = {
  NAIVE_CACHE_ASIDE: 'Naive cache-aside',
  SINGLE_FLIGHT: 'Single-flight',
  STALE_WHILE_REVALIDATE: 'Stale-while-revalidate',
  TTL_JITTER: 'TTL jitter',
  NEGATIVE_CACHE: 'Negative cache',
}
