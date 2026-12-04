/**
 * Teste de fumaça: sobe o servidor compilado (dist/server.js) numa porta livre
 * e confere as rotas /teams, /drivers e /drivers/:id, além do CORS.
 */
import { spawn } from "node:child_process";
import assert from "node:assert/strict";
import { existsSync } from "node:fs";
import { resolve } from "node:path";

if (!existsSync("dist/server.js")) {
  console.error("dist/server.js não existe. Rode npm run build antes.");
  process.exit(1);
}

const server = spawn(process.execPath, [resolve("dist/server.js")], {
  env: { ...process.env, PORT: "0" },
  stdio: ["ignore", "pipe", "ignore"],
});

const port = await new Promise((done, fail) => {
  const timer = setTimeout(() => fail(new Error("servidor não subiu em 10 s")), 10_000);
  server.stdout.on("data", (chunk) => {
    const match = /porta (\d+)/.exec(String(chunk));
    if (match) {
      clearTimeout(timer);
      done(Number(match[1]));
    }
  });
  server.once("exit", (code) => fail(new Error(`servidor saiu com código ${code}`)));
});

const base = `http://127.0.0.1:${port}`;
let passed = 0;

async function check(name, fn) {
  await fn();
  passed += 1;
  console.log(`ok - ${name}`);
}

try {
  await check("GET /teams lista as 6 equipes", async () => {
    const res = await fetch(`${base}/teams`);
    assert.equal(res.status, 200);
    assert.match(res.headers.get("content-type"), /application\/json/);
    const { teams } = await res.json();
    assert.equal(teams.length, 6);
    assert.deepEqual(Object.keys(teams[0]).sort(), ["base", "id", "name"]);
  });

  await check("GET /drivers lista os 4 pilotos com ids únicos", async () => {
    const res = await fetch(`${base}/drivers`);
    assert.equal(res.status, 200);
    const { drivers } = await res.json();
    assert.equal(drivers.length, 4);
    assert.equal(new Set(drivers.map((d) => d.id)).size, drivers.length);
  });

  await check("GET /drivers/2 devolve o piloto", async () => {
    const res = await fetch(`${base}/drivers/2`);
    assert.equal(res.status, 200);
    const { driver } = await res.json();
    assert.equal(driver.name, "Caio Ventura");
  });

  await check("GET /drivers/99 responde 404", async () => {
    const res = await fetch(`${base}/drivers/99`);
    assert.equal(res.status, 404);
    assert.deepEqual(await res.json(), { message: "Driver Not Found" });
  });

  await check("CORS libera qualquer origem", async () => {
    const res = await fetch(`${base}/teams`, { headers: { Origin: "http://exemplo.test" } });
    assert.equal(res.headers.get("access-control-allow-origin"), "*");
  });

  console.log(`\n${passed} verificações passaram`);
} finally {
  server.kill();
}
