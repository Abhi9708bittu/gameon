export const SPORT_ICONS = {
  BADMINTON: '🏸',
  FOOTBALL: '⚽',
  CRICKET: '🏏',
  TENNIS: '🎾',
  TABLE_TENNIS: '🏓',
  SQUASH: '🥎',
  BASKETBALL: '🏀',
};

export function sportLabel(sport) {
  return sport
    .toLowerCase()
    .split('_')
    .map((w) => w[0].toUpperCase() + w.slice(1))
    .join(' ');
}

/** "18:00:00" -> "6 PM", "18:30:00" -> "6:30 PM" */
export function formatTime(time) {
  const [h, m] = time.split(':').map(Number);
  const hour = h % 12 === 0 ? 12 : h % 12;
  const suffix = h < 12 ? 'AM' : 'PM';
  return m === 0 ? `${hour} ${suffix}` : `${hour}:${String(m).padStart(2, '0')} ${suffix}`;
}

export function formatSlot(slot) {
  return `${formatTime(slot.startTime)} – ${formatTime(slot.endTime)}`;
}

/** Local-date ISO string (yyyy-mm-dd) without UTC shifting. */
export function toIsoDate(date) {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const d = String(date.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

export function todayIso() {
  return toIsoDate(new Date());
}

export function formatDate(iso) {
  const [y, m, d] = iso.split('-').map(Number);
  const date = new Date(y, m - 1, d);
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  const diffDays = Math.round((date - today) / 86400000);
  const text = date.toLocaleDateString(undefined, { weekday: 'short', day: 'numeric', month: 'short' });
  if (diffDays === 0) return `Today, ${text}`;
  if (diffDays === 1) return `Tomorrow, ${text}`;
  return text;
}

export const STATUS_LABELS = {
  OPEN: 'Open',
  FULL: 'Full',
  CANCELLED: 'Cancelled',
  COMPLETED: 'Completed',
};
