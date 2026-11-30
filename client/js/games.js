requireLogin();

async function loadGames() {
  const list = document.getElementById("games");
  try {
    const response = await fetch(SERVICES.game + "/games");
    if (!response.ok) throw new Error("Request failed");
    const games = await response.json();

    for (const game of games) {
      const item = document.createElement("li");
      const title = document.createElement("strong");
      title.textContent = game.title;
      item.append(title, " - " + game.description);
      list.append(item);
    }
  } catch (error) {
    list.textContent = "Could not load games.";
  }
}

loadGames();
