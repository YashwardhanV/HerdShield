#!/usr/bin/env bash
set -euo pipefail

api_base="${HERDSHIELD_API_BASE:-http://localhost:8080}"
output_dir="${HERDSHIELD_RESULTS_DIR:-benchmark-results}"
timestamp="$(date -u +%Y%m%dT%H%M%SZ)"
mkdir -p "$output_dir"

run_experiment() {
  local name="$1"
  local payload="$2"
  local destination="$output_dir/${timestamp}-${name}.json"
  curl --fail-with-body --silent --show-error \
    -H 'Content-Type: application/json' \
    -X POST "$api_base/api/experiments" \
    --data "$payload" \
    -o "$destination"
  echo "saved $destination"
  if command -v jq >/dev/null 2>&1; then
    jq '{strategy,totalRequests,concurrency,originLoads,coalescedRequests,staleResponses,negativeCacheHits,p50Ms,p95Ms,p99Ms,errors,peakOriginLoadsPerBucket,peakOriginQueriesPerSecond}' "$destination"
  fi
}

run_experiment "naive-stampede" '{"strategy":"NAIVE_CACHE_ASIDE","key":42,"requests":500,"concurrency":100,"keyCount":1,"ttlMs":1000,"staleTtlMs":1000,"negativeTtlMs":500,"loadTimeoutMs":5000,"jitterMs":0,"jitterSeed":42,"originMode":"CONTROLLED_LATENCY","originLatencyMs":75,"clearCacheBeforeRun":true,"warmCache":false,"waitForExpiry":false,"scheduleAtExpiry":false,"expirationBucketMs":100}'

run_experiment "single-flight" '{"strategy":"SINGLE_FLIGHT","key":42,"requests":500,"concurrency":100,"keyCount":1,"ttlMs":1000,"staleTtlMs":1000,"negativeTtlMs":500,"loadTimeoutMs":5000,"jitterMs":0,"jitterSeed":42,"originMode":"CONTROLLED_LATENCY","originLatencyMs":75,"clearCacheBeforeRun":true,"warmCache":false,"waitForExpiry":false,"scheduleAtExpiry":false,"expirationBucketMs":100}'

run_experiment "stale-while-revalidate" '{"strategy":"STALE_WHILE_REVALIDATE","key":42,"requests":500,"concurrency":100,"keyCount":1,"ttlMs":250,"staleTtlMs":2000,"negativeTtlMs":500,"loadTimeoutMs":5000,"jitterMs":0,"jitterSeed":42,"originMode":"CONTROLLED_LATENCY","originLatencyMs":75,"clearCacheBeforeRun":true,"warmCache":true,"waitForExpiry":true,"scheduleAtExpiry":false,"expirationBucketMs":100}'

run_experiment "negative-cache" '{"strategy":"NEGATIVE_CACHE","key":999999,"requests":500,"concurrency":1,"keyCount":1,"ttlMs":1000,"staleTtlMs":1000,"negativeTtlMs":2000,"loadTimeoutMs":5000,"jitterMs":0,"jitterSeed":42,"originMode":"CONTROLLED_LATENCY","originLatencyMs":25,"clearCacheBeforeRun":true,"warmCache":false,"waitForExpiry":false,"scheduleAtExpiry":false,"expirationBucketMs":100}'

run_experiment "fixed-ttl-avalanche" '{"strategy":"NAIVE_CACHE_ASIDE","key":1,"requests":200,"concurrency":200,"keyCount":200,"ttlMs":750,"staleTtlMs":1000,"negativeTtlMs":500,"loadTimeoutMs":5000,"jitterMs":0,"jitterSeed":42,"originMode":"REAL_DATABASE","originLatencyMs":0,"clearCacheBeforeRun":true,"warmCache":true,"waitForExpiry":false,"scheduleAtExpiry":true,"expirationBucketMs":100}'

run_experiment "jittered-ttl-avalanche" '{"strategy":"TTL_JITTER","key":1,"requests":200,"concurrency":200,"keyCount":200,"ttlMs":750,"staleTtlMs":1000,"negativeTtlMs":500,"loadTimeoutMs":5000,"jitterMs":500,"jitterSeed":42,"originMode":"REAL_DATABASE","originLatencyMs":0,"clearCacheBeforeRun":true,"warmCache":true,"waitForExpiry":false,"scheduleAtExpiry":true,"expirationBucketMs":100}'
