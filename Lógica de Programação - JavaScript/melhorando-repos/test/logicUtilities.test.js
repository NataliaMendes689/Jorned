import test from "node:test";
import assert from "node:assert/strict";
import {
  analyzeNumbers,
  calculateBmi,
  circleMetrics,
  convertUsdToBrl,
  factorial,
  multiplicationTable,
  rectangleMetrics
} from "../src/logicUtilities.js";

test("calculateBmi retorna valor e classificacao corretos", () => {
  const normal = calculateBmi(1.75, 68);
  assert.equal(normal.bmi, 22.2);
  assert.equal(normal.classification, "Peso normal");

  const over = calculateBmi(1.70, 82);
  assert.equal(over.classification, "Sobrepeso");
  assert.throws(() => calculateBmi(0, 70), RangeError);
});

test("factorial usa BigInt evitando overflow em valores grandes", () => {
  assert.equal(factorial(0), 1n);
  assert.equal(factorial(5), 120n);
  assert.equal(factorial(25), 15511210043330985984000000n);
  assert.throws(() => factorial(-1), RangeError);
});

test("convertUsdToBrl, rectangleMetrics e circleMetrics calculam e validam entradas", () => {
  const brl = convertUsdToBrl(100, 4.8);
  assert.equal(brl.brl, 480);
  assert.equal(brl.formatted, "R$ 480.00");

  assert.deepEqual(rectangleMetrics(4, 5), { area: 20, perimeter: 18 });

  const circle = circleMetrics(3);
  assert.equal(circle.area, 28.27);
  assert.equal(circle.circumference, 18.85);
});

test("multiplicationTable e analyzeNumbers produzem estruturas completas", () => {
  const table = multiplicationTable(7, 3);
  assert.equal(table.length, 3);
  assert.equal(table[2].expression, "7 x 3 = 21");

  const stats = analyzeNumbers([10, 2, 10, 4]);
  assert.deepEqual(stats, {
    count: 4,
    min: 2,
    max: 10,
    sum: 26,
    average: 6.5,
    median: 7,
    uniqueSorted: [2, 4, 10]
  });
  assert.throws(() => analyzeNumbers([]), RangeError);
});
