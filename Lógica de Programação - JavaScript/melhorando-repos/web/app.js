import { SecretNumberGame } from "../src/secretNumberGame.js";

const PRESETS = {
  10: { min: 1, max: 10, maxAttempts: 5 },
  100: { min: 1, max: 100, maxAttempts: 10 },
  500: { min: 1, max: 500, maxAttempts: 12 }
};

const difficultySelect = document.getElementById("difficulty-select");
const guessForm = document.getElementById("guess-form");
const guessInput = document.getElementById("guess-input");
const submitBtn = document.getElementById("submit-btn");
const restartBtn = document.getElementById("restart-btn");
const subtitleEl = document.getElementById("game-subtitle");
const attemptsEl = document.getElementById("attempts-value");
const remainingEl = document.getElementById("remaining-value");
const scoreEl = document.getElementById("score-value");
const historyListEl = document.getElementById("history-list");

let game = createGame(difficultySelect.value);

function createGame(limitKey) {
  const preset = PRESETS[limitKey] ?? PRESETS[100];
  guessInput.min = String(preset.min);
  guessInput.max = String(preset.max);
  return new SecretNumberGame(preset);
}

function render(message) {
  const snap = game.getSnapshot();
  subtitleEl.textContent = message ?? `Escolha um numero entre ${snap.min} e ${snap.max}.`;
  attemptsEl.textContent = String(snap.attempts);
  remainingEl.textContent = String(snap.remainingAttempts);
  scoreEl.textContent = String(snap.score);
  submitBtn.disabled = snap.status !== "playing";

  historyListEl.innerHTML = "";
  for (const item of snap.history) {
    const li = document.createElement("li");
    const marker = item.hint === "higher" ? "↑" : item.hint === "lower" ? "↓" : "✓";
    li.textContent = `#${item.attempt}: ${item.guess} ${marker}`;
    historyListEl.appendChild(li);
  }
}

guessForm.addEventListener("submit", (event) => {
  event.preventDefault();
  const result = game.guess(guessInput.value);
  render(result.message);
  guessInput.value = "";
  guessInput.focus();
});

restartBtn.addEventListener("click", () => {
  game.reset();
  guessInput.value = "";
  render();
  guessInput.focus();
});

difficultySelect.addEventListener("change", () => {
  game = createGame(difficultySelect.value);
  guessInput.value = "";
  render();
  guessInput.focus();
});

render();
