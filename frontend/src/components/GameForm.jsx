import { useEffect, useMemo, useState } from 'react';
import { api } from '../api.js';
import { formatSlot, sportLabel, todayIso, toIsoDate } from '../format.js';

function tomorrowIso() {
  const d = new Date();
  d.setDate(d.getDate() + 1);
  return toIsoDate(d);
}

/**
 * Create/edit form. `game` (optional) switches it to edit mode:
 * the game's own slot stays selectable and capacity is floored at the current participant count.
 */
export default function GameForm({ game, submitLabel, onSubmit, onCancel }) {
  const [venues, setVenues] = useState([]);
  const [form, setForm] = useState({
    sport: game?.sport ?? '',
    venueId: game ? String(game.venue.id) : '',
    date: game?.date ?? tomorrowIso(),
    slotId: game ? String(game.slot.id) : '',
    maxPlayers: game ? String(game.maxPlayers) : '4',
  });
  const [slots, setSlots] = useState([]);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const minPlayers = Math.max(2, game?.participantCount ?? 0);

  useEffect(() => {
    api.venues().then(setVenues).catch((err) => setError(err.message));
  }, []);

  // Slots depend on venue + date; reload whenever either changes.
  useEffect(() => {
    if (!form.venueId || !form.date) {
      setSlots([]);
      return;
    }
    let stale = false;
    api
      .slots(form.venueId, form.date, game?.id)
      .then((list) => {
        if (stale) return;
        setSlots(list);
        // Drop a selection that is no longer bookable for this venue/date.
        setForm((f) =>
          list.some((s) => String(s.id) === f.slotId && s.available) ? f : { ...f, slotId: '' }
        );
      })
      .catch((err) => !stale && setError(err.message));
    return () => {
      stale = true;
    };
  }, [form.venueId, form.date, game?.id]);

  const sports = useMemo(() => [...new Set(venues.flatMap((v) => v.sports))].sort(), [venues]);
  const venuesForSport = useMemo(
    () => venues.filter((v) => !form.sport || v.sports.includes(form.sport)),
    [venues, form.sport]
  );

  function changeSport(e) {
    const sport = e.target.value;
    setForm((f) => {
      const venue = venues.find((v) => String(v.id) === f.venueId);
      // Keep the venue only if it supports the newly chosen sport.
      const keepVenue = venue && venue.sports.includes(sport);
      return { ...f, sport, venueId: keepVenue ? f.venueId : '', slotId: keepVenue ? f.slotId : '' };
    });
  }

  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));

  async function submit(e) {
    e.preventDefault();
    setError('');
    if (!form.slotId) {
      setError('Pick a time slot');
      return;
    }
    setBusy(true);
    try {
      await onSubmit({
        sport: form.sport,
        venueId: Number(form.venueId),
        date: form.date,
        slotId: Number(form.slotId),
        maxPlayers: Number(form.maxPlayers),
      });
    } catch (err) {
      setError(err.message);
      setBusy(false);
      // Someone may have taken the slot in the meantime: refresh availability.
      if (form.venueId && form.date) {
        api.slots(form.venueId, form.date, game?.id).then(setSlots).catch(() => {});
      }
    }
  }

  return (
    <form className="card form" onSubmit={submit}>
      <div className="form-row">
        <label className="field">
          <span>Sport</span>
          <select value={form.sport} onChange={changeSport} required>
            <option value="" disabled>
              Choose a sport
            </option>
            {sports.map((s) => (
              <option key={s} value={s}>
                {sportLabel(s)}
              </option>
            ))}
          </select>
        </label>
        <label className="field">
          <span>Venue</span>
          <select value={form.venueId} onChange={set('venueId')} required disabled={!form.sport}>
            <option value="" disabled>
              {form.sport ? 'Choose a venue' : 'Choose a sport first'}
            </option>
            {venuesForSport.map((v) => (
              <option key={v.id} value={v.id}>
                {v.name} · {v.location}
              </option>
            ))}
          </select>
        </label>
      </div>

      <div className="form-row">
        <label className="field">
          <span>Date</span>
          <input type="date" min={todayIso()} value={form.date} onChange={set('date')} required />
        </label>
        <label className="field">
          <span>Max players</span>
          <input
            type="number"
            min={minPlayers}
            max={50}
            value={form.maxPlayers}
            onChange={set('maxPlayers')}
            required
          />
          {game && game.participantCount > 0 && (
            <small className="muted">
              {game.participantCount} already joined, so capacity can't go below that.
            </small>
          )}
        </label>
      </div>

      <div className="field">
        <span>Time slot</span>
        {!form.venueId ? (
          <p className="muted small">Choose a venue to see its slots.</p>
        ) : (
          <div className="slots">
            {slots.map((slot) => (
              <button
                type="button"
                key={slot.id}
                className={`slot ${String(slot.id) === form.slotId ? 'selected' : ''}`}
                disabled={!slot.available}
                title={slot.available ? '' : slot.reason}
                onClick={() => setForm((f) => ({ ...f, slotId: String(slot.id) }))}
              >
                {formatSlot(slot)}
                {!slot.available && <small>{slot.reason}</small>}
              </button>
            ))}
          </div>
        )}
      </div>

      {error && <div className="alert alert-error">{error}</div>}

      <div className="form-actions">
        {onCancel && (
          <button type="button" className="btn btn-ghost" onClick={onCancel} disabled={busy}>
            Discard
          </button>
        )}
        <button className="btn btn-primary" disabled={busy}>
          {busy ? 'Saving…' : submitLabel}
        </button>
      </div>
    </form>
  );
}
