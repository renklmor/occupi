import { useT } from '../translations'

/**
 * Status badge component for room states
 */
function StatusBadge({ status }) {
  const { t } = useT()
  const statusKey = status?.toLowerCase() || 'free'

  return (
    <span className={`status-badge status-${statusKey}`}>
      {status ? t(`status.${statusKey}`) : t('common.unknown')}
    </span>
  )
}

export default StatusBadge
