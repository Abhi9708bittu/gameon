import { Link } from 'react-router-dom';
import { SPORT_ICONS, STATUS_LABELS, formatDate, formatSlot, sportLabel } from '../format.js';

export function StatusBadge({ status }) {
  return <span className={`badge badge-${status.toLowerCase()}`}>{STATUS_LABELS[status]}</span>;
}

/** Join / Leave button for a game, or nothing when neither applies. */
export function JoinLeaveButton({ game, busy, onJoin, onLeave, size = 'btn-sm' }) {
  const active = game.status === 'OPEN' || game.status === 'FULL';
  if (!active) return null;
  if (game.joinedByMe) {
    return (
      <button className={`btn btn-outline ${size}`} disabled={busy} onClick={() => onLeave(game)}>
        Leave
      </button>
    );
  }
  if (game.status === 'FULL') {
    return (
      <button className={`btn btn-outline ${size}`} disabled>
        Full
      </button>
    );
  }
  return (
    <button className={`btn btn-primary ${size}`} disabled={busy} onClick={() => onJoin(game)}>
      Join
    </button>
  );
}

export default function GameCard({ game, busy, onJoin, onLeave }) {
  const names = game.participants.map((p) => p.name.split(' ')[0]);
  return (
    <article className={`card game-card ${game.status === 'CANCELLED' ? 'is-cancelled' : ''}`}>
      <div className="game-card-head">
        <span className="sport-icon">{SPORT_ICONS[game.sport] || '🎯'}</span>
        <div className="grow">
          <h3>
            <Link to={`/games/${game.id}`}>{sportLabel(game.sport)}</Link>
          </h3>
          <div className="muted small">Hosted by {game.createdByMe ? 'you' : game.creator.name}</div>
        </div>
        <StatusBadge status={game.status} />
      </div>

      <dl className="facts">
        <div>
          <dt>Venue</dt>
          <dd>
            {game.venue.name} <span className="muted">· {game.venue.location}</span>
          </dd>
        </div>
        <div>
          <dt>When</dt>
          <dd>
            {formatDate(game.date)} · {formatSlot(game.slot)}
          </dd>
        </div>
        <div>
          <dt>Players</dt>
          <dd>
            {game.participantCount} / {game.maxPlayers}
            <span className="muted"> · {names.length ? names.join(', ') : 'no one yet'}</span>
          </dd>
        </div>
      </dl>

      <div className="capacity" aria-hidden="true">
        <div style={{ width: `${Math.min(100, (game.participantCount / game.maxPlayers) * 100)}%` }} />
      </div>

      <div className="game-card-foot">
        <div className="tags">
          {game.createdByMe && <span className="tag tag-host">Host</span>}
          {game.joinedByMe && <span className="tag tag-joined">Joined</span>}
        </div>
        <div className="actions">
          <Link className="btn btn-ghost btn-sm" to={`/games/${game.id}`}>
            Details
          </Link>
          <JoinLeaveButton game={game} busy={busy} onJoin={onJoin} onLeave={onLeave} />
        </div>
      </div>
    </article>
  );
}
