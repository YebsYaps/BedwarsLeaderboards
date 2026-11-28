import PlayerName from "./PlayerName.jsx";

const MEDALS = ["#f5c542", "#c8d0d8", "#cd8a52"];

export default function LeaderboardTable({ rows, columns, sort, onSort, empty, top }) {
  return (
    <div className="table-wrap">
      <table>
        <thead>
          <tr>
            <th className="col-rank">#</th>
            <th>Player</th>
            {columns.map((c) => (
              <th key={c.key} className={sort.key === c.key ? "sortable sorted" : "sortable"} onClick={() => onSort(c.key)}>
                {c.label} <span className="arrow">{sort.key === c.key && sort.direction === 1 ? "▲" : "▼"}</span>
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {rows.map(({ player, stats, rank }) => (
            <tr key={player.uuid}>
              <td className="col-rank" style={rank <= 3 ? { boxShadow: `inset 3px 0 0 ${MEDALS[rank - 1]}`, color: MEDALS[rank - 1] } : undefined}>
                {rank <= top ? rank : "–"}
              </td>
              <td>
                <div className="player" title={player.tops ? `Top: ${player.tops.join(", ")}` : undefined}>
                  <img src={`https://skins.mcstats.com/skull/${player.uuid}`} alt="" width="36" height="36" loading="lazy" />
                  <PlayerName player={player} />
                </div>
              </td>
              {columns.map((c) => (
                <td key={c.key}><span className={`badge ${c.tone}`}>{c.format(c.value(player, stats))}</span></td>
              ))}
            </tr>
          ))}
          {rows.length === 0 && <tr><td colSpan={2 + columns.length} className="empty">{empty}</td></tr>}
        </tbody>
      </table>
    </div>
  );
}
