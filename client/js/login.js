const messageEl = document.getElementById("message");

if (getUser()) {
  location.href = "games.html";
}

function showMessage(text, isError) {
  messageEl.textContent = text;
  messageEl.className = isError ? "error" : "ok";
}

document.getElementById("signup-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  const form = event.target;
  try {
    await postJson(SERVICES.user + "/signup", {
      username: form.username.value,
      password: form.password.value,
    });
    form.reset();
    showMessage("Account created. You can log in now.", false);
  } catch (error) {
    showMessage(error.message, true);
  }
});

document.getElementById("login-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  const form = event.target;
  try {
    const user = await postJson(SERVICES.user + "/login", {
      username: form.username.value,
      password: form.password.value,
    });
    saveUser(user);
    location.href = "games.html";
  } catch (error) {
    showMessage(error.message, true);
  }
});
