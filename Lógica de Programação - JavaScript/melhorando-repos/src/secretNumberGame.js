/**
 * Gera um pool embaralhado (Fisher-Yates) para evitar recursao infinita
 * ou colisoes repetidas ao sortear numeros unicos dentro de um intervalo.
 */
export function buildShuffledPool(min, max, rng = Math.random) {
  if (!Number.isInteger(min) || !Number.isInteger(max) || min >= max) {
    throw new RangeError("Intervalo invalido: min e max devem ser inteiros com min < max.");
  }

  const pool = [];
  for (let n = min; n <= max; n++) {
    pool.push(n);
  }

  for (let i = pool.length - 1; i > 0; i--) {
    const j = Math.floor(rng() * (i + 1));
    [pool[i], pool[j]] = [pool[j], pool[i]];
  }
  return pool;
}

export class SecretNumberGame {
  #min;
  #max;
  #maxAttempts;
  #rng;
  #pool;
  #secretNumber;
  #attempts;
  #status;
  #history;

  constructor({ min = 1, max = 100, maxAttempts = 10, rng = Math.random } = {}) {
    if (!Number.isInteger(min) || !Number.isInteger(max) || min >= max) {
      throw new RangeError("Limites invalidos: informe inteiros com min < max.");
    }
    if (!Number.isInteger(maxAttempts) || maxAttempts <= 0) {
      throw new RangeError("maxAttempts deve ser um inteiro positivo.");
    }

    this.#min = min;
    this.#max = max;
    this.#maxAttempts = maxAttempts;
    this.#rng = rng;
    this.#pool = [];
    this.reset();
  }

  reset() {
    if (this.#pool.length === 0) {
      this.#pool = buildShuffledPool(this.#min, this.#max, this.#rng);
    }
    this.#secretNumber = this.#pool.pop();
    this.#attempts = 0;
    this.#status = "playing";
    this.#history = [];
    return this.getSnapshot();
  }

  guess(rawValue) {
    if (this.#status !== "playing") {
      return {
        outcome: this.#status,
        message: "A partida ja terminou. Reinicie para jogar novamente.",
        snapshot: this.getSnapshot()
      };
    }

    const parsed = typeof rawValue === "number" ? rawValue : Number(String(rawValue).trim());
    if (!Number.isInteger(parsed) || parsed < this.#min || parsed > this.#max) {
      return {
        outcome: "invalid",
        message: `Digite um numero inteiro entre ${this.#min} e ${this.#max}.`,
        snapshot: this.getSnapshot()
      };
    }

    this.#attempts += 1;
    let hint = "exact";
    let message;

    if (parsed === this.#secretNumber) {
      this.#status = "won";
      const label = this.#attempts === 1 ? "tentativa" : "tentativas";
      message = `Acertou! Voce descobriu o numero secreto (${this.#secretNumber}) em ${this.#attempts} ${label}.`;
    } else if (this.#attempts >= this.#maxAttempts) {
      this.#status = "lost";
      hint = parsed > this.#secretNumber ? "lower" : "higher";
      message = `Fim de jogo! Suas ${this.#maxAttempts} tentativas acabaram. O numero secreto era ${this.#secretNumber}.`;
    } else if (parsed > this.#secretNumber) {
      hint = "lower";
      message = `O numero secreto e menor que ${parsed}.`;
    } else {
      hint = "higher";
      message = `O numero secreto e maior que ${parsed}.`;
    }

    this.#history.push({ attempt: this.#attempts, guess: parsed, hint });

    return {
      outcome: this.#status === "playing" ? hint : this.#status,
      message,
      snapshot: this.getSnapshot()
    };
  }

  getSnapshot() {
    const remainingAttempts = Math.max(0, this.#maxAttempts - this.#attempts);
    const score = this.#status === "won"
      ? Math.max(10, Math.round(((this.#maxAttempts - this.#attempts + 1) / this.#maxAttempts) * 100))
      : 0;

    return {
      min: this.#min,
      max: this.#max,
      maxAttempts: this.#maxAttempts,
      attempts: this.#attempts,
      remainingAttempts,
      status: this.#status,
      score,
      history: this.#history.map((entry) => ({ ...entry })),
      poolRemaining: this.#pool.length
    };
  }
}
