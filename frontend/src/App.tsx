import { lazy, Suspense } from 'react'
import { AnimatePresence } from 'framer-motion'
import { Navigate, Route, Routes, useLocation } from 'react-router-dom'
import { AppShell } from './components/AppShell'
import { LoadingBlock } from './components/Status'

const OverviewPage = lazy(() => import('./pages/OverviewPage').then((module) => ({ default: module.OverviewPage })))
const StrategyComparisonPage = lazy(() => import('./pages/StrategyComparisonPage').then((module) => ({ default: module.StrategyComparisonPage })))
const ExperimentRunnerPage = lazy(() => import('./pages/ExperimentRunnerPage').then((module) => ({ default: module.ExperimentRunnerPage })))
const CacheInspectorPage = lazy(() => import('./pages/CacheInspectorPage').then((module) => ({ default: module.CacheInspectorPage })))
const MetricsPage = lazy(() => import('./pages/MetricsPage').then((module) => ({ default: module.MetricsPage })))

export function App() {
  const location = useLocation()

  return (
    <AppShell>
      <Suspense fallback={<LoadingBlock label="Loading laboratory view" />}>
        <AnimatePresence mode="wait">
          <Routes location={location} key={location.pathname}>
            <Route path="/" element={<OverviewPage />} />
            <Route path="/compare" element={<StrategyComparisonPage />} />
            <Route path="/experiments" element={<ExperimentRunnerPage />} />
            <Route path="/cache" element={<CacheInspectorPage />} />
            <Route path="/metrics" element={<MetricsPage />} />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </AnimatePresence>
      </Suspense>
    </AppShell>
  )
}
