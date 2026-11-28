// Paths are relative so the app works under any base path (e.g. /bedwars/).
async function getJson(url) {
  const res = await fetch(url);
  const text = await res.text();
  let body;
  try {
    body = JSON.parse(text);
  } catch {
    throw new Error(`${new URL(url, location.href).pathname} returned a web page, not data (HTTP ${res.status}). ` +
      "The server may be behind a proxy that changes the path; see base-path in config.properties.");
  }
  if (!body.success) throw new Error(body.cause || "Request failed");
  return body;
}

export const fetchLeaderboard = () => getJson("api/bedwars");

export async function fetchPlayer(name) {
  const { player } = await getJson("api/bedwars/lookup?name=" + encodeURIComponent(name));
  return player;
}
