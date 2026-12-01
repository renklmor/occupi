import { useEffect, useRef } from 'react'

function useAutoRefresh(refreshFn, dependencies = [], intervalMs = 30000) {
  const refreshRef = useRef(refreshFn)

  useEffect(() => {
    refreshRef.current = refreshFn
  }, [refreshFn])

  useEffect(() => {
    function triggerRefresh() {
      refreshRef.current()
    }

    const intervalId = window.setInterval(triggerRefresh, intervalMs)
    window.addEventListener('online', triggerRefresh)

    return () => {
      window.clearInterval(intervalId)
      window.removeEventListener('online', triggerRefresh)
    }
  }, [intervalMs, ...dependencies])
}

export default useAutoRefresh
