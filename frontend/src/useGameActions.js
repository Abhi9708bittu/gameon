import { useCallback, useState } from 'react';
import { api } from './api.js';

/**
 * Join / leave / cancel with shared busy + error state.
 * onChanged receives the updated game returned by the server.
 */
export function useGameActions(onChanged) {
  const [busyId, setBusyId] = useState(null);
  const [error, setError] = useState('');

  const run = useCallback(
    async (game, action) => {
      setBusyId(game.id);
      setError('');
      try {
        onChanged(await action(game.id));
      } catch (err) {
        setError(err.message);
      } finally {
        setBusyId(null);
      }
    },
    [onChanged]
  );

  return {
    busyId,
    error,
    clearError: () => setError(''),
    join: (game) => run(game, api.joinGame),
    leave: (game) => run(game, api.leaveGame),
    cancel: (game) => run(game, api.cancelGame),
  };
}
