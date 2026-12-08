requireLogin();

const messageEl = document.getElementById("message");
const dialog = document.getElementById("confirm-dialog");
let selectedGame = null;

function showMessage(text, isError) {
  messageEl.textContent = text;
  messageEl.className = isError ? "error" : "ok";
}

function openDialog(game) {
  selectedGame = game;
  document.getElementById("confirm-text").textContent = "Buy " + game.title + "?";
  dialog.showModal();
}

// Cancelling is sent as a failed payment (simulateFailure), as described in DESIGN.md.
async function sendPayment(simulateFailure) {
  try {
    await postJson(SERVICES.payment + "/purchases", {
      userId: getUser().userId,
      gameId: selectedGame.id,
      simulateFailure: simulateFailure,
    });
    showMessage("Payment successful: " + selectedGame.title + ". It will show up in My games in a moment.", false);
  } catch (error) {
    showMessage(error.message, true);
  }
}

document.getElementById("confirm-button").addEventListener("click", () => {
  dialog.close();
  sendPayment(false);
});

document.getElementById("cancel-button").addEventListener("click", () => {
  dialog.close();
  sendPayment(true);
});

dialog.addEventListener("cancel", () => sendPayment(true));

async function loadGames() {
  const container = document.getElementById("games");
  try {
    const response = await fetch(SERVICES.game + "/games");
    if (!response.ok) throw new Error("Request failed");
    const games = await response.json();

    for (const game of games) {
      const card = document.createElement("div");
      card.className = "card";

      const title = document.createElement("h3");
      title.textContent = game.title;

      const description = document.createElement("p");
      description.textContent = game.description;

      const button = document.createElement("button");
      button.textContent = "Buy";
      button.addEventListener("click", () => openDialog(game));

      card.append(title, description, button);
      container.append(card);
    }
  } catch (error) {
    container.textContent = "Could not load games.";
  }
}

loadGames();
