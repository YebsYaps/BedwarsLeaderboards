import { colour } from "../lib/minecraft.js";

/** "[MVP++] Name [GUILD]", coloured like Minecraft chat. */
export default function PlayerName({ player }) {
  const { rank = {}, name, tag, tagColor } = player;
  return (
    <span className="mc">
      {rank.label && (
        <span className="mc-rank">
          <span style={{ color: colour(rank.bracket) }}>[</span>
          <span style={{ color: colour(rank.text) }}>{rank.label}</span>
          {rank.plus && <span style={{ color: colour(rank.plusColor) }}>{rank.plus}</span>}
          <span style={{ color: colour(rank.bracket) }}>]</span>
        </span>
      )}
      <a style={{ color: colour(rank.name) }} href={`https://plancke.io/hypixel/player/stats/${name}`} target="_blank" rel="noreferrer">
        {name}
      </a>
      {tag && <span className="mc-guild" style={{ color: colour(tagColor) }}>[{tag}]</span>}
    </span>
  );
}
