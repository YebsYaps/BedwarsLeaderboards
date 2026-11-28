import { useMemo, useState } from "react";
import { useLeaderboard } from "./hooks/useLeaderboard.js";
import { COLUMNS, DEFAULT_COLUMNS, DEFAULT_TOP, MODES, placement, rankPlayers } from "./lib/stats.js";
import Toolbar from "./components/Toolbar.jsx";
import ColumnChips from "./components/ColumnChips.jsx";
import Podium from "./components/Podium.jsx";
import LeaderboardTable from "./components/LeaderboardTable.jsx";
import PlacementCard from "./components/PlacementCard.jsx";

const PODIUM_SIZE = 3;
const USERNAME = /^[A-Za-z0-9_]{1,16}$/;

export default function App() {
  const { data, error, players, addPlayer } = useLeaderboard();
  const [mode, setMode] = useState("overall");
  const [sort, setSort] = useState({ key: "level", direction: -1 });
  const [selected, setSelected] = useState(DEFAULT_COLUMNS);
  const [editingColumns, setEditingColumns] = useState(false);
  const [query, setQuery] = useState("");
  const [lookup, setLookup] = useState({ busy: false, error: "" });

  const top = data?.top ?? DEFAULT_TOP;
  const columns = COLUMNS.filter((c) => selected.includes(c.key));
  const sortColumn = COLUMNS.find((c) => c.key === sort.key);

  const ranked = useMemo(
    () => rankPlayers(players, mode, sortColumn, sort.direction),
    [players, mode, sortColumn, sort.direction]);

  // The podium already shows the top three, so the table runs from #4 to the cap unless the user is searching.
  const rows = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return ranked.slice(PODIUM_SIZE, top);
    return ranked.filter((r) => r.player.name.toLowerCase().includes(q)).slice(0, top);
  }, [ranked, query, top]);

  const found = useMemo(
    () => (query.trim() ? placement(ranked, query, sortColumn, top) : null),
    [ranked, query, sortColumn, top]);
  const modeLabel = MODES.find((m) => m.id === mode)?.label ?? mode;
  const canLookUp = USERNAME.test(query.trim()) && !found;

  const toggleSort = (key) => setSort((s) => (s.key === key ? { key, direction: -s.direction } : { key, direction: -1 }));
  const toggleColumn = (key) => setSelected((s) => (s.includes(key) ? s.filter((k) => k !== key) : [...s, key]));

  async function lookUpPlayer() {
    setLookup({ busy: true, error: "" });
    try {
      const player = await addPlayer(query.trim());
      setQuery(player.name);
      setLookup({ busy: false, error: "" });
    } catch (e) {
      setLookup({ busy: false, error: e.message });
    }
  }

  if (error) {
    return <div className="status error">Could not load the leaderboard: {error}<small>Check the API key in config.properties.</small></div>;
  }
  if (!data) {
    return <div className="status">Loading…<small>The first load fetches every player's stats from Hypixel and can take a minute or two. This page keeps trying on its own.</small></div>;
  }

  return (
    <>
      <header className="topbar"><span className="brand">Bedwars Leaderboard</span></header>

      <section className="hero">
        <h1>Bedwars Top {Math.min(top, players.length)}</h1>
        <p>The best of <b>{players.length.toLocaleString("en-GB")}</b> tracked Hypixel Bedwars players</p>
      </section>

      <Podium rows={ranked.slice(0, PODIUM_SIZE)} sortColumn={sortColumn} />

      <main className="panel">
        <Toolbar
          query={query}
          onQuery={(q) => { setQuery(q); setLookup({ busy: false, error: "" }); }}
          onEnter={() => canLookUp && !lookup.busy && lookUpPlayer()}
          mode={mode}
          onMode={setMode}
          onToggleColumns={() => setEditingColumns((v) => !v)}
        />
        <ColumnChips selected={selected} editing={editingColumns} onToggle={toggleColumn} />
        {found && <PlacementCard info={found} column={sortColumn} modeLabel={modeLabel} top={top} />}
        {canLookUp && (
          <div className="lookup">
            {rows.length === 0 ? <>No tracked player matches “{query.trim()}”.</> : <>Not who you meant?</>}{" "}
            <button className="button" disabled={lookup.busy} onClick={lookUpPlayer}>
              {lookup.busy ? "Looking up…" : `Look up “${query.trim()}” on Hypixel`}
            </button>
            {lookup.error && <span className="error"> {lookup.error}</span>}
          </div>
        )}
        <LeaderboardTable
          rows={rows} columns={columns} sort={sort} onSort={toggleSort} top={top}
          empty={query.trim() ? "No tracked player matches that search." : "No other players to show."} />
        <p className="note">
          Hypixel only publishes about ten players per board, so this ranks everyone on its {data.boards.length} official Bedwars
          boards plus anyone who has been searched for and is strong enough to make the top {top}. Search any username to see where
          they place.
        </p>
      </main>

      <footer className="footer">Not affiliated with Hypixel, Mojang or Microsoft.</footer>
    </>
  );
}
