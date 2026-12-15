import { AlertTriangle, LoaderCircle } from 'lucide-react'

export function ErrorBanner({ message }: { message: string }) {
  return (
    <div role="alert" className="flex items-start gap-3 border border-[#ff7f75]/25 bg-[#ff7f75]/7 p-4 text-sm text-[#ffb0aa]">
      <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
      <span>{message}</span>
    </div>
  )
}

export function LoadingBlock({ label = 'Reading live measurements' }: { label?: string }) {
  return (
    <div className="panel grid min-h-52 place-items-center p-8">
      <div className="text-center">
        <LoaderCircle className="mx-auto h-6 w-6 animate-spin text-[#b7f34a]" />
        <p className="mt-3 text-xs text-[#7c8e84]">{label}</p>
      </div>
    </div>
  )
}
