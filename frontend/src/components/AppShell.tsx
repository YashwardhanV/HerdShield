import type { ReactNode } from 'react'
import {
  Activity,
  ChartColumn,
  FlaskConical,
  Gauge,
  Layers,
  ShieldCheck,
} from 'lucide-react'
import { NavLink } from 'react-router-dom'

const navigation = [
  { to: '/', label: 'Overview', icon: Gauge },
  { to: '/compare', label: 'Compare', icon: ChartColumn },
  { to: '/experiments', label: 'Experiment', icon: FlaskConical },
  { to: '/cache', label: 'Cache', icon: Layers },
  { to: '/metrics', label: 'Metrics', icon: Activity },
]

export function AppShell({ children }: { children: ReactNode }) {
  return (
    <div className="min-h-screen bg-[#07100e] text-[#edf5ee]">
      <div className="ambient ambient-one" />
      <div className="ambient ambient-two" />
      <aside className="fixed inset-y-0 left-0 z-30 hidden w-64 border-r border-white/8 bg-[#08110f]/90 px-5 py-6 backdrop-blur-xl lg:flex lg:flex-col">
        <Brand />
        <nav className="mt-10 space-y-1" aria-label="Primary navigation">
          {navigation.map(({ to, label, icon: Icon }) => (
            <NavLink
              key={to}
              to={to}
              end={to === '/'}
              className={({ isActive }) =>
                `group flex items-center gap-3 border-l-2 px-4 py-3 text-sm font-medium transition-all ${
                  isActive
                    ? 'border-[#b7f34a] bg-[#b7f34a]/8 text-white'
                    : 'border-transparent text-[#8ea096] hover:border-white/20 hover:bg-white/[0.03] hover:text-white'
                }`
              }
            >
              <Icon className="h-[18px] w-[18px]" aria-hidden="true" />
              {label}
            </NavLink>
          ))}
        </nav>
        <div className="mt-auto border border-white/8 bg-white/[0.025] p-4">
          <div className="mb-2 flex items-center gap-2 text-xs font-semibold text-[#b7f34a]">
            <span className="h-1.5 w-1.5 animate-pulse rounded-full bg-[#b7f34a]" />
            LAB ONLINE
          </div>
          <p className="text-xs leading-5 text-[#75877d]">
            One backend. One database. Five measurable cache behaviors.
          </p>
        </div>
      </aside>

      <header className="sticky top-0 z-20 border-b border-white/8 bg-[#07100e]/88 px-4 py-3 backdrop-blur-xl lg:hidden">
        <div className="flex items-center justify-between">
          <Brand compact />
          <span className="font-mono text-[10px] tracking-[0.18em] text-[#b7f34a]">LIVE LAB</span>
        </div>
        <nav className="mt-3 flex gap-1 overflow-x-auto pb-1" aria-label="Mobile navigation">
          {navigation.map(({ to, label, icon: Icon }) => (
            <NavLink
              key={to}
              to={to}
              end={to === '/'}
              className={({ isActive }) =>
                `flex shrink-0 items-center gap-2 px-3 py-2 text-xs transition-colors ${
                  isActive ? 'bg-[#b7f34a] text-[#07100e]' : 'bg-white/[0.04] text-[#91a198]'
                }`
              }
            >
              <Icon className="h-3.5 w-3.5" aria-hidden="true" />
              {label}
            </NavLink>
          ))}
        </nav>
      </header>

      <main className="relative z-10 px-4 py-6 sm:px-6 lg:ml-64 lg:px-10 lg:py-9">
        <div className="mx-auto max-w-[1440px]">{children}</div>
      </main>
    </div>
  )
}

function Brand({ compact = false }: { compact?: boolean }) {
  return (
    <div className="flex items-center gap-3">
      <div className={`${compact ? 'h-8 w-8' : 'h-10 w-10'} grid place-items-center bg-[#b7f34a] text-[#07100e] shadow-[0_0_28px_rgba(183,243,74,0.16)]`}>
        <ShieldCheck className={compact ? 'h-4 w-4' : 'h-5 w-5'} strokeWidth={2.3} />
      </div>
      <div>
        <div className="text-[15px] font-bold tracking-[-0.02em] text-white">HerdShield</div>
        {!compact && (
          <div className="font-mono text-[9px] uppercase tracking-[0.2em] text-[#6f8177]">
            Cache behavior lab
          </div>
        )}
      </div>
    </div>
  )
}
