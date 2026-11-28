import PlayerName from "./PlayerName.jsx";

/** Says where a searched player places, or how far they are from the top. */
export default function PlacementCard({ info, column, modeLabel, top }) {
  const { entry, value, inTop } = info;
  const fmt = (v) => column.format(v);
  return (
    <div className={inTop ? "placement in-top" : "placement"}>
      <PlayerName player={entry.player} />
      {inTop ? (
        <p>
          is ranked <b>#{entry.rank}</b> of the top {top} by {column.label} ({modeLabel}), with {fmt(value)}.
        </p>
      ) : (
        <p>
          is <b>outside the top {top}</b> by {column.label} ({modeLabel}): {fmt(value)} against {fmt(info.cutoff)} at
          #{top}. They need {fmt(info.gap)} more to get in.
        </p>
      )}
    </div>
  );
}
