import { login, register, continueAsGuest } from "../api.js";
import { initAmbientNetwork } from "../components/ambient.js";

initAmbientNetwork();

const $ = (selector) => document.querySelector(selector);
const form = $("#auth-form");
const tabs = { login: $("#tab-login"), signup: $("#tab-signup") };
let mode = "login";

function setMode(next) {
  mode = next;
  const signup = mode === "signup";
  tabs.login.setAttribute("aria-selected", String(!signup));
  tabs.signup.setAttribute("aria-selected", String(signup));
  form.setAttribute("aria-labelledby", signup ? "tab-signup" : "tab-login");
  $("#name-field").hidden = !signup;
  $("#password-hint").hidden = !signup;
  $("#password").autocomplete = signup ? "new-password" : "current-password";
  $("#submit").textContent = signup ? "Create account" : "Log in";
  showError("");
}

function showError(message) {
  const box = $("#error");
  box.textContent = message;
  box.hidden = !message;
}

const EMAIL_PATTERN = /^[A-Za-z0-9_%+-]+(?:\.[A-Za-z0-9_%+-]+)*@(?:[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?\.)+[A-Za-z]{2,63}$/;

function validatePasswordStrength(password) {
  if (password.length < 8) return "Password must be at least 8 characters long.";
  if (password.length > 72) return "Password must be 72 characters or fewer.";
  if (!/[A-Z]/.test(password)) return "Password must include at least one uppercase letter.";
  if (!/[a-z]/.test(password)) return "Password must include at least one lowercase letter.";
  if (!/\d/.test(password)) return "Password must include at least one number.";
  if (!/[^A-Za-z0-9\s]/.test(password)) return "Password must include at least one special character.";
  return "";
}

function validate({ name, email, password }) {
  if (mode === "signup" && !name) return "Enter your name.";
  if (!email || !password) return "Enter your e-mail and password.";
  if (!EMAIL_PATTERN.test(email)) return "Enter a valid e-mail address (for example, name@example.com).";
  if (mode === "signup") {
    const passwordProblem = validatePasswordStrength(password);
    if (passwordProblem) return passwordProblem;
  }
  return "";
}

tabs.login.addEventListener("click", () => setMode("login"));
tabs.signup.addEventListener("click", () => setMode("signup"));
$("#guest").addEventListener("click", continueAsGuest);

$("#toggle").addEventListener("click", (event) => {
  const input = $("#password");
  const show = input.type === "password";
  input.type = show ? "text" : "password";
  event.currentTarget.setAttribute("aria-pressed", String(show));
  event.currentTarget.setAttribute("aria-label", show ? "Hide password" : "Show password");
  event.currentTarget.firstElementChild.textContent = show ? "visibility_off" : "visibility";
});

form.addEventListener("submit", async (event) => {
  event.preventDefault();
  const values = {
    name: $("#name").value.trim(),
    email: $("#email").value.trim(),
    password: $("#password").value,
  };
  const problem = validate(values);
  if (problem) return showError(problem);

  const button = $("#submit");
  button.disabled = true;
  showError("");
  try {
    if (mode === "signup") await register(values.name, values.email, values.password);
    else await login(values.email, values.password);
    location.href = "/pages/home.html";
  } catch (error) {
    // E-08 for wrong login details; other errors keep the server's own message.
    showError(error.message);
    button.disabled = false;
  }
});

setMode(location.hash === "#signup" ? "signup" : "login");
