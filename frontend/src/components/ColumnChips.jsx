import { COLUMNS } from "../lib/stats.js";

/** Shows the active columns as removable chips, or every column as toggles while editing. */
export default function ColumnChips({ selected, editing, onToggle }) {
  const visible = editing ? COLUMNS : COLUMNS.filter((c) => selected.includes(c.key));
  return (
    <div className="chips">
      {visible.map((c) => {
        const on = selected.includes(c.key);
        return (
          <button key={c.key} className={on ? "chip" : "chip off"} onClick={() => onToggle(c.key)}>
            <i className={`dot ${c.tone}`} />
            {c.label}
            <span className="chip-mark">{editing ? (on ? "✓" : "+") : "×"}</span>
          </button>
        );
      })}
    </div>
  );
}
