import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';
import GameCard from '../components/GameCard.jsx';
import { sportLabel, todayIso } from '../format.js';
import { useGameActions } from '../useGameActions.js';

export default function Explore() {
  const [venues, setVenues] = useState([]);
  const [games, setGames] = useState(null);
  const [filters, setFilters] = useState({ sport: '', venueId: '', date: '' });
  const [loadError, setLoadError] = useState('');

  const replaceGame = useCallback(
    (updated) => setGames((list) => list.map((g) => (g.id === updated.id ? updated : g))),
    []
  );
  const actions = useGameActions(replaceGame);

  useEffect(() => {
    api.venues().then(setVenues).catch((err) => setLoadError(err.message));
  }, []);

  useEffect(() => {
    let stale = false;
    setLoadError('');
    api
      .games(filters)
      .then((list) => !stale && setGames(list))
      .catch((err) => !stale && setLoadError(err.message));
    return () => {
      stale = true;
    };
  }, [filters]);

  const sports = [...new Set(venues.flatMap((v) => v.sports))].sort();
  const set = (key) => (e) => setFilters((f) => ({ ...f, [key]: e.target.value }));
  const hasFilters = filters.sport || filters.venueId || filters.date;

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Explore games</h1>
          <p className="muted">Upcoming games you can join.</p>
        </div>
        <Link className="btn btn-primary" to="/create">
          + Create game
        </Link>
      </div>

      <div className="card filters">
        <label className="field">
          <span>Sport</span>
          <select value={filters.sport} onChange={set('sport')}>
            <option value="">All sports</option>
            {sports.map((s) => (
              <option key={s} value={s}>
                {sportLabel(s)}
              </option>
            ))}
          </select>
        </label>
        <label className="field">
          <span>Venue</span>
          <select value={filters.venueId} onChange={set('venueId')}>
            <option value="">All venues</option>
            {venues.map((v) => (
              <option key={v.id} value={v.id}>
                {v.name}
              </option>
            ))}
          </select>
        </label>
        <label className="field">
          <span>Date</span>
          <input type="date" min={todayIso()} value={filters.date} onChange={set('date')} />
        </label>
        {hasFilters && (
          <button className="btn btn-ghost" onClick={() => setFilters({ sport: '', venueId: '', date: '' })}>
            Clear
          </button>
        )}
      </div>

      {loadError && <div className="alert alert-error">{loadError}</div>}
      {actions.error && (
        <div className="alert alert-error" onClick={actions.clearError}>
          {actions.error}
        </div>
      )}

      {games === null && !loadError && <p className="muted">Loading games…</p>}
      {games?.length === 0 && (
        <div className="card empty">
          <p>No upcoming games{hasFilters ? ' match these filters' : ''}.</p>
          <Link className="btn btn-primary" to="/create">
            Create the first one
          </Link>
        </div>
      )}

      <div className="grid">
        {games?.map((game) => (
          <GameCard
            key={game.id}
            game={game}
            busy={actions.busyId === game.id}
            onJoin={actions.join}
            onLeave={actions.leave}
          />
        ))}
      </div>
    </>
  );
}
