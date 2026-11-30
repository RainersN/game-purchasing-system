const SERVICES = {
  user: "http://localhost:8081",
  game: "http://localhost:8082",
  payment: "http://localhost:8083",
};

function saveUser(user) {
  sessionStorage.setItem("user", JSON.stringify(user));
}

function getUser() {
  const raw = sessionStorage.getItem("user");
  return raw ? JSON.parse(raw) : null;
}

function clearUser() {
  sessionStorage.removeItem("user");
}

// Sends the visitor to the login page when nobody is logged in.
// The pageshow check also covers the browser's back button after logout.
function requireLogin() {
  const check = () => {
    if (!getUser()) location.href = "login.html";
  };
  check();
  window.addEventListener("pageshow", check);
}

async function logout() {
  try {
    await postJson(SERVICES.user + "/logout");
  } catch (e) {
    // the client forgets the user either way
  }
  clearUser();
  location.href = "login.html";
}

// Returns the parsed JSON response, or null if the body is empty.
// Throws an Error with the service's message when the response is not OK.
async function postJson(url, body) {
  const response = await fetch(url, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: body === undefined ? undefined : JSON.stringify(body),
  });

  const text = await response.text();
  let data = null;
  try {
    data = text ? JSON.parse(text) : null;
  } catch (e) {
    data = null;
  }

  if (!response.ok) {
    throw new Error((data && data.message) || "Request failed (" + response.status + ")");
  }
  return data;
}
