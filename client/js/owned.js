requireLogin();

async function loadOwnedGames() {
  const user = getUser();
  if (!user) return;

  const container = document.getElementById("games");
  const message = document.getElementById("message");
  try {
    const response = await fetch(SERVICES.game + "/ownedgames?userId=" + user.userId);
    if (!response.ok) throw new Error("Request failed");
    const games = await response.json();

    if (games.length === 0) {
      message.textContent = "You don't own any games yet.";
    }

    for (const game of games) {
      const card = document.createElement("div");
      card.className = "card";

      const title = document.createElement("h3");
      title.textContent = game.title;

      const description = document.createElement("p");
      description.textContent = game.description;

      const link = document.createElement("a");
      link.href = SERVICES.game + "/download?userId=" + user.userId + "&gameId=" + game.id;
      link.textContent = "Download";

      card.append(title, description, link);
      container.append(card);
    }
  } catch (error) {
    message.textContent = "Could not load your games.";
    message.className = "error";
  }
}

loadOwnedGames();
