export const MODES = [
  { id: "overall", label: "Overall" },
  { id: "solo", label: "Solo" },
  { id: "doubles", label: "Doubles" },
  { id: "threes", label: "3v3v3v3" },
  { id: "fours", label: "4v4v4v4" },
  { id: "4v4", label: "4v4" },
];

// Each mode's stats arrive as [wins, losses, finalKills, finalDeaths, bedsBroken, bedsLost, kills, deaths, winstreak].
const WINS = 0, LOSSES = 1, FINALS = 2, FINAL_DEATHS = 3, BEDS = 4, BEDS_LOST = 5, KILLS = 6, DEATHS = 7, STREAK = 8;

// With no deaths the ratio is just the raw count, which is how the community usually shows it.
const ratio = (a, b) => (b === 0 ? a : a / b);
const decimal = (v) => v.toFixed(2);

export function compact(n) {
  if (n >= 1e6) return (n / 1e6).toFixed(2).replace(/\.?0+$/, "") + "M";
  if (n >= 1e4) return (n / 1e3).toFixed(1).replace(/\.0$/, "") + "K";
  return Math.round(n).toLocaleString("en-GB");
}

export const COLUMNS = [
  { key: "level", label: "Level", tone: "purple", value: (p) => p.level, format: (v) => Math.floor(v).toLocaleString("en-GB") },
  { key: "wins", label: "Wins", tone: "green", value: (_, s) => s[WINS], format: compact },
  { key: "wlr", label: "WLR", tone: "blue", value: (_, s) => ratio(s[WINS], s[LOSSES]), format: decimal },
  { key: "finals", label: "Final Kills", tone: "red", value: (_, s) => s[FINALS], format: compact },
  { key: "fkdr", label: "FKDR", tone: "red", value: (_, s) => ratio(s[FINALS], s[FINAL_DEATHS]), format: decimal },
  { key: "beds", label: "Beds Broken", tone: "orange", value: (_, s) => s[BEDS], format: compact },
  { key: "bblr", label: "BBLR", tone: "orange", value: (_, s) => ratio(s[BEDS], s[BEDS_LOST]), format: decimal },
  { key: "kdr", label: "KDR", tone: "teal", value: (_, s) => ratio(s[KILLS], s[DEATHS]), format: decimal },
  { key: "streak", label: "Winstreak", tone: "yellow", value: (_, s) => s[STREAK], format: compact },
];

export const DEFAULT_COLUMNS = ["level", "wins", "wlr", "finals", "fkdr", "beds"];

/** Sorts players by a column for one mode and numbers them from 1. */
export function rankPlayers(players, mode, column, direction) {
  return players
    .map((player) => ({ player, stats: player.modes[mode] }))
    .sort((a, b) => direction * (column.value(a.player, a.stats) - column.value(b.player, b.stats)))
    .map((row, i) => ({ ...row, rank: i + 1 }));
}

export const DEFAULT_TOP = 100;

/**
 * Where a named player stands in a ranked list. Inside the top they get a rank; outside it
 * only the gap to the last place is known, because nobody below the top is tracked.
 */
export function placement(ranked, name, column, top) {
  const target = name.trim().toLowerCase();
  const entry = ranked.find((r) => r.player.name.toLowerCase() === target);
  if (!entry) return null;
  const value = column.value(entry.player, entry.stats);
  if (entry.rank <= top) return { entry, value, inTop: true };
  const last = ranked[top - 1];
  const cutoff = column.value(last.player, last.stats);
  return { entry, value, inTop: false, cutoff, gap: Math.max(0, cutoff - value) };
}
