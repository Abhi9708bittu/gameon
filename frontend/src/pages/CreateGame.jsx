import { useNavigate } from 'react-router-dom';
import { api } from '../api.js';
import GameForm from '../components/GameForm.jsx';

export default function CreateGame() {
  const navigate = useNavigate();

  async function create(payload) {
    const game = await api.createGame(payload);
    navigate(`/games/${game.id}`);
  }

  return (
    <div className="narrow">
      <div className="page-head">
        <div>
          <h1>Create a game</h1>
          <p className="muted">Pick a sport, a venue and a free slot. You're added as the first player.</p>
        </div>
      </div>
      <GameForm submitLabel="Create game" onSubmit={create} />
    </div>
  );
}
