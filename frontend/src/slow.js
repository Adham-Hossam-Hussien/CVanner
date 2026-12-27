import { useEffect, useState } from 'react'
import { SLOW_AFTER } from './waiting.js'

// True once the same task has been running for a while
export function useSlow(busy, task) {
  const [slow, setSlow] = useState(false)
  useEffect(() => {
    if (!busy) return
    const timer = setTimeout(() => setSlow(true), SLOW_AFTER)
    return () => {
      clearTimeout(timer)
      setSlow(false)
    }
  }, [busy, task])
  return busy && slow
}
