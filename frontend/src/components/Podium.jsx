import PlayerName from "./PlayerName.jsx";
import { COLUMNS } from "../lib/stats.js";

const MEDALS = ["gold", "silver", "bronze"];
const SMALL_STATS = ["wins", "finals", "beds"].map((key) => COLUMNS.find((c) => c.key === key));

function Card({ entry, place }) {
  if (!entry) {
    return (
      <div className={`podium-card place-${place} empty`}>
        <span className={`medal ${MEDALS[place - 1]}`}>{place}</span>
        <span className="podium-dash">–</span>
      </div>
    );
  }
  const { player, stats, sortColumn } = entry;
  return (
    <div className={`podium-card place-${place}`}>
      <span className={`medal ${MEDALS[place - 1]}`}>{place}</span>
      <img className="bust" src={`https://skins.mcstats.com/bust/${player.uuid}`} alt="" loading="lazy" />
      <PlayerName player={player} />
      <div className="podium-main">
        <strong>{sortColumn.format(sortColumn.value(player, stats))}</strong>
        <span>{sortColumn.label}</span>
      </div>
      <div className="podium-small">
        {SMALL_STATS.map((c) => (
          <span key={c.key} title={c.label}>
            <i className={`dot ${c.tone}`} />
            {c.format(c.value(player, stats))}
          </span>
        ))}
      </div>
    </div>
  );
}

/** The top three as a podium: second, first, third. */
export default function Podium({ rows, sortColumn }) {
  const entry = (i) => (rows[i] ? { ...rows[i], sortColumn } : null);
  return (
    <section className="podium">
      <Card entry={entry(1)} place={2} />
      <Card entry={entry(0)} place={1} />
      <Card entry={entry(2)} place={3} />
    </section>
  );
}
