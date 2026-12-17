import type { LucideIcon } from 'lucide-react'

export function MetricCard({
  label,
  value,
  detail,
  icon: Icon,
  tone = 'lime',
}: {
  label: string
  value: string | number
  detail: string
  icon: LucideIcon
  tone?: 'lime' | 'amber' | 'blue' | 'red'
}) {
  const colors = {
    lime: 'text-[#b7f34a] bg-[#b7f34a]/8',
    amber: 'text-[#ffc36a] bg-[#ffc36a]/8',
    blue: 'text-[#72c8ff] bg-[#72c8ff]/8',
    red: 'text-[#ff7f75] bg-[#ff7f75]/8',
  }

  return (
    <article className="panel group min-h-36 p-5 transition-colors hover:border-white/15">
      <div className="flex items-start justify-between">
        <span className="text-xs font-medium text-[#83958b]">{label}</span>
        <span className={`grid h-8 w-8 place-items-center ${colors[tone]}`}>
          <Icon className="h-4 w-4" aria-hidden="true" />
        </span>
      </div>
      <div className="mt-6 font-mono text-3xl font-semibold tracking-[-0.05em] text-white">{value}</div>
      <p className="mt-2 text-[11px] text-[#697b71]">{detail}</p>
    </article>
  )
}
