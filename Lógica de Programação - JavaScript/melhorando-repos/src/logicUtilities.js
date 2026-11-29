function assertPositiveFinite(value, fieldName) {
  if (typeof value !== "number" || !Number.isFinite(value) || value <= 0) {
    throw new RangeError(`${fieldName} deve ser um numero finito positivo.`);
  }
}

export function calculateBmi(heightMeters, weightKg) {
  assertPositiveFinite(heightMeters, "heightMeters");
  assertPositiveFinite(weightKg, "weightKg");

  const bmi = Number((weightKg / (heightMeters * heightMeters)).toFixed(2));
  let classification;
  if (bmi < 18.5) {
    classification = "Abaixo do peso";
  } else if (bmi < 25) {
    classification = "Peso normal";
  } else if (bmi < 30) {
    classification = "Sobrepeso";
  } else {
    classification = "Obesidade";
  }

  return { bmi, classification };
}

export function factorial(n) {
  if (!Number.isInteger(n) || n < 0) {
    throw new RangeError("n deve ser um inteiro nao negativo.");
  }

  let acc = 1n;
  for (let i = 2n; i <= BigInt(n); i++) {
    acc *= i;
  }
  return acc;
}

export function convertUsdToBrl(usdAmount, rate = 4.8) {
  if (typeof usdAmount !== "number" || !Number.isFinite(usdAmount) || usdAmount < 0) {
    throw new RangeError("usdAmount deve ser um numero nao negativo.");
  }
  assertPositiveFinite(rate, "rate");

  const brl = Number((usdAmount * rate).toFixed(2));
  return {
    usd: usdAmount,
    rate,
    brl,
    formatted: `R$ ${brl.toFixed(2)}`
  };
}

export function rectangleMetrics(height, width) {
  assertPositiveFinite(height, "height");
  assertPositiveFinite(width, "width");

  return {
    area: Number((height * width).toFixed(2)),
    perimeter: Number((2 * (height + width)).toFixed(2))
  };
}

export function circleMetrics(radius) {
  assertPositiveFinite(radius, "radius");

  return {
    area: Number((Math.PI * radius * radius).toFixed(2)),
    circumference: Number((2 * Math.PI * radius).toFixed(2))
  };
}

export function multiplicationTable(n, limit = 10) {
  if (!Number.isInteger(n)) {
    throw new RangeError("n deve ser um numero inteiro.");
  }
  if (!Number.isInteger(limit) || limit <= 0) {
    throw new RangeError("limit deve ser um inteiro positivo.");
  }

  const rows = [];
  for (let factor = 1; factor <= limit; factor++) {
    rows.push({
      factor,
      result: n * factor,
      expression: `${n} x ${factor} = ${n * factor}`
    });
  }
  return rows;
}

export function analyzeNumbers(values) {
  if (!Array.isArray(values) || values.length === 0) {
    throw new RangeError("values deve ser um array nao vazio de numeros.");
  }
  for (const value of values) {
    if (typeof value !== "number" || !Number.isFinite(value)) {
      throw new TypeError("Todos os itens de values devem ser numeros finitos.");
    }
  }

  const sorted = [...values].sort((a, b) => a - b);
  const sum = sorted.reduce((acc, n) => acc + n, 0);
  const mid = Math.floor(sorted.length / 2);
  const median = sorted.length % 2 === 0
    ? Number(((sorted[mid - 1] + sorted[mid]) / 2).toFixed(2))
    : sorted[mid];

  return {
    count: sorted.length,
    min: sorted[0],
    max: sorted[sorted.length - 1],
    sum: Number(sum.toFixed(2)),
    average: Number((sum / sorted.length).toFixed(2)),
    median,
    uniqueSorted: [...new Set(sorted)]
  };
}
