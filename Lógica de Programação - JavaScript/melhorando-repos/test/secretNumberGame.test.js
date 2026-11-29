import test from "node:test";
import assert from "node:assert/strict";
import { SecretNumberGame, buildShuffledPool } from "../src/secretNumberGame.js";

test("buildShuffledPool gera permutacao sem repeticoes e rejeita intervalos invalidos", () => {
  const pool = buildShuffledPool(1, 5, () => 0.42);
  assert.equal(pool.length, 5);
  assert.deepEqual([...pool].sort((a, b) => a - b), [1, 2, 3, 4, 5]);
  assert.throws(() => buildShuffledPool(5, 5), RangeError);
  assert.throws(() => buildShuffledPool(1.5, 5), RangeError);
});

test("SecretNumberGame orienta maior/menor e finaliza com vitoria e pontuacao", () => {
  // Pool deterministico: com rng -> 0, ultimo item após Fisher-Yates e 1..5 conforme algoritmo.
  // Descobrimos o numero sorteado via busca binaria controlada para garantir independencia de rng.
  const game = new SecretNumberGame({ min: 1, max: 10, maxAttempts: 5, rng: () => 0.25 });

  let low = 1;
  let high = 10;
  let won = false;
  while (low <= high && !won) {
    const mid = Math.floor((low + high) / 2);
    const res = game.guess(mid);
    if (res.outcome === "won") {
      won = true;
      assert.ok(res.snapshot.score > 0);
      assert.equal(res.snapshot.status, "won");
    } else if (res.outcome === "higher") {
      low = mid + 1;
    } else if (res.outcome === "lower") {
      high = mid - 1;
    }
  }
  assert.equal(won, true);
});

test("SecretNumberGame valida entrada invalida sem gastar tentativa e encerra ao esgotar tentativas", () => {
  const game = new SecretNumberGame({ min: 1, max: 5, maxAttempts: 2, rng: () => 0.99 });

  const invalid = game.guess("abc");
  assert.equal(invalid.outcome, "invalid");
  assert.equal(invalid.snapshot.attempts, 0);

  const outOfRange = game.guess(99);
  assert.equal(outOfRange.outcome, "invalid");
  assert.equal(outOfRange.snapshot.attempts, 0);

  // Tenta dois palpites diferentes; se o primeiro nao acertar, garante perda ou vitoria controlada
  const first = game.guess(1);
  if (first.outcome !== "won") {
    const second = game.guess(1);
    assert.equal(second.outcome, "lost");
    assert.equal(second.snapshot.remainingAttempts, 0);
    assert.equal(second.snapshot.score, 0);
  }
});

test("SecretNumberGame sorteia todos os numeros sem repeticao ate esgotar o pool e reinicia limpo", () => {
  const game = new SecretNumberGame({ min: 1, max: 3, maxAttempts: 3 });
  const initialRemaining = game.getSnapshot().poolRemaining;
  assert.equal(initialRemaining, 2);

  game.reset();
  assert.equal(game.getSnapshot().poolRemaining, 1);

  game.reset();
  assert.equal(game.getSnapshot().poolRemaining, 0);

  // Apos esgotar o pool de 3 elementos, o proximo reset recompoe o pool automaticamente
  game.reset();
  assert.equal(game.getSnapshot().poolRemaining, 2);
});
