import { MODES } from "../lib/stats.js";

export default function Toolbar({ query, onQuery, onEnter, mode, onMode, onToggleColumns }) {
  return (
    <div className="toolbar">
      <input
        className="search"
        type="search"
        placeholder="Find a player…"
        value={query}
        onChange={(e) => onQuery(e.target.value)}
        onKeyDown={(e) => e.key === "Enter" && onEnter()}
      />
      <div className="modes" role="tablist">
        {MODES.map((m) => (
          <button key={m.id} role="tab" aria-selected={m.id === mode} className={m.id === mode ? "active" : ""} onClick={() => onMode(m.id)}>
            {m.label}
          </button>
        ))}
      </div>
      <button className="button" onClick={onToggleColumns}>Columns</button>
    </div>
  );
}
