import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api } from '../api.js';
import GameForm from '../components/GameForm.jsx';
import { JoinLeaveButton, StatusBadge } from '../components/GameCard.jsx';
import { SPORT_ICONS, formatDate, formatSlot, sportLabel } from '../format.js';
import { useGameActions } from '../useGameActions.js';

export default function GameDetail() {
  const { id } = useParams();
  const [game, setGame] = useState(null);
  const [loadError, setLoadError] = useState('');
  const [editing, setEditing] = useState(false);
  const [confirmingCancel, setConfirmingCancel] = useState(false);
  const actions = useGameActions(setGame);

  useEffect(() => {
    let stale = false;
    setGame(null);
    setLoadError('');
    api
      .game(id)
      .then((g) => !stale && setGame(g))
      .catch((err) => !stale && setLoadError(err.message));
    return () => {
      stale = true;
    };
  }, [id]);

  if (loadError) {
    return (
      <div className="narrow">
        <div className="alert alert-error">{loadError}</div>
        <Link to="/">← Back to explore</Link>
      </div>
    );
  }
  if (!game) return <p className="muted">Loading…</p>;

  const active = game.status === 'OPEN' || game.status === 'FULL';
  const busy = actions.busyId === game.id;

  async function saveEdit(payload) {
    setGame(await api.updateGame(game.id, payload));
    setEditing(false);
  }

  async function cancelGame() {
    await actions.cancel(game);
    setConfirmingCancel(false);
  }

  if (editing) {
    return (
      <div className="narrow">
        <div className="page-head">
          <div>
            <h1>Edit game</h1>
            <p className="muted">Change the details or the player capacity.</p>
          </div>
        </div>
        <GameForm game={game} submitLabel="Save changes" onSubmit={saveEdit} onCancel={() => setEditing(false)} />
      </div>
    );
  }

  return (
    <div className="narrow">
      <Link to="/" className="back">
        ← Back to explore
      </Link>

      <div className="card detail">
        <div className="detail-head">
          <span className="sport-icon sport-icon-lg">{SPORT_ICONS[game.sport] || '🎯'}</span>
          <div className="grow">
            <h1>{sportLabel(game.sport)}</h1>
            <div className="muted">Hosted by {game.createdByMe ? 'you' : game.creator.name}</div>
          </div>
          <StatusBadge status={game.status} />
        </div>

        {game.status === 'CANCELLED' && (
          <div className="alert alert-warn">This game was cancelled by the host.</div>
        )}

        <dl className="facts facts-lg">
          <div>
            <dt>Venue</dt>
            <dd>
              {game.venue.name} <span className="muted">· {game.venue.location}</span>
            </dd>
          </div>
          <div>
            <dt>Date</dt>
            <dd>{formatDate(game.date)}</dd>
          </div>
          <div>
            <dt>Time</dt>
            <dd>{formatSlot(game.slot)}</dd>
          </div>
          <div>
            <dt>Players</dt>
            <dd>
              {game.participantCount} / {game.maxPlayers}
              {active && (
                <span className="muted">
                  {' '}
                  · {game.spotsLeft === 0 ? 'no spots left' : `${game.spotsLeft} spot${game.spotsLeft === 1 ? '' : 's'} left`}
                </span>
              )}
            </dd>
          </div>
        </dl>

        <div className="capacity" aria-hidden="true">
          <div style={{ width: `${Math.min(100, (game.participantCount / game.maxPlayers) * 100)}%` }} />
        </div>

        <h2>Participants ({game.participantCount})</h2>
        {game.participants.length === 0 ? (
          <p className="muted">No one has joined yet.</p>
        ) : (
          <ul className="people">
            {game.participants.map((p) => (
              <li key={p.id}>
                <span className="avatar">{p.name[0]}</span>
                <span>{p.name}</span>
                {p.id === game.creator.id && <span className="tag tag-host">Host</span>}
              </li>
            ))}
          </ul>
        )}

        {actions.error && <div className="alert alert-error">{actions.error}</div>}

        {active && (
          <div className="detail-actions">
            <JoinLeaveButton game={game} busy={busy} onJoin={actions.join} onLeave={actions.leave} size="" />
            {game.createdByMe && (
              <>
                <button className="btn btn-outline" onClick={() => setEditing(true)} disabled={busy}>
                  Edit
                </button>
                {confirmingCancel ? (
                  <span className="confirm">
                    Cancel this game for everyone?
                    <button className="btn btn-danger btn-sm" onClick={cancelGame} disabled={busy}>
                      Yes, cancel it
                    </button>
                    <button className="btn btn-ghost btn-sm" onClick={() => setConfirmingCancel(false)} disabled={busy}>
                      Keep
                    </button>
                  </span>
                ) : (
                  <button className="btn btn-danger-outline" onClick={() => setConfirmingCancel(true)} disabled={busy}>
                    Cancel game
                  </button>
                )}
              </>
            )}
          </div>
        )}
        {active && game.createdByMe && !game.joinedByMe && (
          <p className="muted small">You're hosting but not playing. You can still edit or cancel this game.</p>
        )}
      </div>
    </div>
  );
}
