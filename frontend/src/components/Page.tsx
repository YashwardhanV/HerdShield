import { motion } from 'framer-motion'
import type { ReactNode } from 'react'

export function Page({ children }: { children: ReactNode }) {
  return (
    <motion.div
      initial={{ opacity: 0, y: 8 }}
      animate={{ opacity: 1, y: 0 }}
      exit={{ opacity: 0, y: -5 }}
      transition={{ duration: 0.24, ease: 'easeOut' }}
      className="space-y-7"
    >
      {children}
    </motion.div>
  )
}

export function PageHeader({
  eyebrow,
  title,
  description,
  action,
}: {
  eyebrow: string
  title: string
  description: string
  action?: ReactNode
}) {
  return (
    <header className="flex flex-col gap-5 border-b border-white/8 pb-7 sm:flex-row sm:items-end sm:justify-between">
      <div className="max-w-3xl">
        <p className="mb-3 font-mono text-[10px] uppercase tracking-[0.22em] text-[#b7f34a]">{eyebrow}</p>
        <h1 className="text-3xl font-semibold tracking-[-0.04em] text-white sm:text-4xl">{title}</h1>
        <p className="mt-3 max-w-2xl text-sm leading-6 text-[#8fa097]">{description}</p>
      </div>
      {action}
    </header>
  )
}
