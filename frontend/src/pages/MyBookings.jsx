import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';
import GameCard from '../components/GameCard.jsx';
import { useGameActions } from '../useGameActions.js';

const TABS = [
  { key: 'all', label: 'All', match: () => true },
  { key: 'created', label: 'Created by me', match: (g) => g.createdByMe },
  { key: 'joined', label: 'Joined', match: (g) => g.joinedByMe },
];

const isUpcoming = (g) => g.status === 'OPEN' || g.status === 'FULL';

export default function MyBookings() {
  const [games, setGames] = useState(null);
  const [tab, setTab] = useState('all');
  const [loadError, setLoadError] = useState('');

  // A game drops out of bookings once the user neither hosts nor plays in it.
  const replaceGame = useCallback(
    (updated) =>
      setGames((list) =>
        list
          .map((g) => (g.id === updated.id ? updated : g))
          .filter((g) => g.createdByMe || g.joinedByMe)
      ),
    []
  );
  const actions = useGameActions(replaceGame);

  useEffect(() => {
    api.bookings().then(setGames).catch((err) => setLoadError(err.message));
  }, []);

  const current = TABS.find((t) => t.key === tab);
  const visible = games?.filter(current.match) ?? [];
  const upcoming = visible.filter(isUpcoming);
  const past = visible.filter((g) => !isUpcoming(g)).reverse();

  const section = (title, list) =>
    list.length > 0 && (
      <>
        <h2 className="section-title">{title}</h2>
        <div className="grid">
          {list.map((game) => (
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

  return (
    <>
      <div className="page-head">
        <div>
          <h1>My bookings</h1>
          <p className="muted">Games you host and games you've joined. Each game is listed once.</p>
        </div>
      </div>

      <div className="tabs">
        {TABS.map((t) => (
          <button key={t.key} className={`tab ${tab === t.key ? 'active' : ''}`} onClick={() => setTab(t.key)}>
            {t.label}
            {games && <span className="count">{games.filter(t.match).length}</span>}
          </button>
        ))}
      </div>

      {loadError && <div className="alert alert-error">{loadError}</div>}
      {actions.error && <div className="alert alert-error">{actions.error}</div>}
      {games === null && !loadError && <p className="muted">Loading…</p>}

      {games && visible.length === 0 && (
        <div className="card empty">
          <p>Nothing here yet.</p>
          <Link className="btn btn-primary" to="/">
            Explore games
          </Link>
        </div>
      )}

      {section('Upcoming', upcoming)}
      {section('Past & cancelled', past)}
    </>
  );
}
