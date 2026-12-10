import { CircleAlert, CircleCheck } from 'lucide-react'

export default function Feedback({ message, tone = 'error' }) {
  if (!message) return null
  const Icon = tone === 'success' ? CircleCheck : CircleAlert
  return <div className={`feedback feedback-${tone}`} role="status"><Icon size={17} aria-hidden="true" /><span>{message}</span></div>
}