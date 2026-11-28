import { useCallback, useEffect, useState } from "react";
import { fetchLeaderboard, fetchPlayer } from "../api.js";

/** Loads the leaderboard and lets callers add players found through search. */
export function useLeaderboard() {
  const [data, setData] = useState(null);
  const [error, setError] = useState(null);
  const [extra, setExtra] = useState([]);

  // The server answers {loading: true} while it is still gathering players, so ask again until it is ready.
  useEffect(() => {
    let cancelled = false;
    let timer;
    const load = () =>
      fetchLeaderboard()
        .then((body) => {
          if (cancelled) return;
          if (body.loading) timer = setTimeout(load, 3000);
          else setData(body);
        })
        .catch((e) => !cancelled && setError(e.message));
    load();
    return () => { cancelled = true; clearTimeout(timer); };
  }, []);

  const addPlayer = useCallback(async (name) => {
    const player = await fetchPlayer(name);
    setExtra((current) => (current.some((p) => p.uuid === player.uuid) ? current : [...current, player]));
    return player;
  }, []);

  const tracked = data ? new Set(data.players.map((p) => p.uuid)) : new Set();
  const players = data ? [...data.players, ...extra.filter((p) => !tracked.has(p.uuid))] : [];

  return { data, error, players, addPlayer };
}
