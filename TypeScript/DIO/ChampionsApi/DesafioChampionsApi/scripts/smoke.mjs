/**
 * Teste de fumaça: sobe src/server.ts com tsx numa porta livre (PORT=0)
 * e confere cada rota da API, os status HTTP e o CORS.
 */
import { spawn } from "node:child_process";
import assert from "node:assert/strict";

const server = spawn(process.execPath, ["--import", "tsx", "src/server.ts"], {
  env: { ...process.env, PORT: "0" },
  stdio: ["ignore", "pipe", "inherit"],
});

const port = await new Promise((done, fail) => {
  const timer = setTimeout(() => fail(new Error("servidor não subiu em 15 s")), 15_000);
  server.stdout.on("data", (chunk) => {
    const match = /porta (\d+)/.exec(String(chunk));
    if (match) {
      clearTimeout(timer);
      done(Number(match[1]));
    }
  });
  server.once("exit", (code) => fail(new Error(`servidor saiu com código ${code}`)));
});

const base = `http://127.0.0.1:${port}/api`;
const json = (method, body) => ({
  method,
  headers: { "content-type": "application/json" },
  body: JSON.stringify(body),
});
const stats = { overall: 80, pace: 81, shooting: 70, passing: 75, dribbling: 77, defending: 60, physical: 72 };
let passed = 0;

async function check(name, fn) {
  await fn();
  passed += 1;
  console.log(`ok - ${name}`);
}

try {
  await check("GET /api/players lista os 4 jogadores", async () => {
    const res = await fetch(`${base}/players`);
    assert.equal(res.status, 200);
    assert.equal((await res.json()).length, 4);
  });

  await check("GET /api/players/1 devolve o jogador", async () => {
    const res = await fetch(`${base}/players/1`);
    assert.equal(res.status, 200);
    assert.equal((await res.json()).name, "Tiago Seravalle");
  });

  await check("GET /api/players/99 responde 404 e /abc responde 400", async () => {
    assert.equal((await fetch(`${base}/players/99`)).status, 404);
    assert.equal((await fetch(`${base}/players/abc`)).status, 400);
  });

  let createdId;
  await check("POST /api/players cria com 201", async () => {
    const res = await fetch(
      `${base}/players`,
      json("POST", { name: "Ravi Monteiro", club: "Dínamo Pedra Branca", nationality: "Brasil", position: "Lateral", statistics: stats })
    );
    assert.equal(res.status, 201);
    createdId = (await res.json()).id;
    assert.equal(createdId, 5);
  });

  await check("POST /api/players inválido ou com JSON malformado responde 400", async () => {
    assert.equal((await fetch(`${base}/players`, json("POST", { name: "Sem clube" }))).status, 400);
    const malformed = await fetch(`${base}/players`, {
      method: "POST",
      headers: { "content-type": "application/json" },
      body: '{"name":',
    });
    assert.equal(malformed.status, 400);
  });

  await check("PATCH /api/players/5 atualiza as estatísticas", async () => {
    const res = await fetch(`${base}/players/${createdId}`, json("PATCH", { ...stats, overall: 83 }));
    assert.equal(res.status, 200);
    assert.equal((await res.json()).statistics.overall, 83);
    assert.equal((await fetch(`${base}/players/${createdId}`, json("PATCH", { overall: "alto" }))).status, 400);
    assert.equal((await fetch(`${base}/players/99`, json("PATCH", stats))).status, 404);
  });

  await check("DELETE /api/players/5 responde 204 e depois 404", async () => {
    const res = await fetch(`${base}/players/${createdId}`, { method: "DELETE" });
    assert.equal(res.status, 204);
    assert.equal(await res.text(), "");
    assert.equal((await fetch(`${base}/players/${createdId}`, { method: "DELETE" })).status, 404);
  });

  await check("GET /api/clubs lê os 6 clubes do JSON", async () => {
    const res = await fetch(`${base}/clubs`);
    assert.equal(res.status, 200);
    const clubs = await res.json();
    assert.equal(clubs.length, 6);
    assert.deepEqual(Object.keys(clubs[0]).sort(), ["city", "id", "name"]);
  });

  await check("CORS libera a origem e rota desconhecida responde 404", async () => {
    const res = await fetch(`${base}/clubs`, { headers: { Origin: "http://exemplo.test" } });
    assert.equal(res.headers.get("access-control-allow-origin"), "*");
    assert.equal((await fetch(`${base}/nada`)).status, 404);
  });

  console.log(`\n${passed} verificações passaram`);
} finally {
  server.kill();
}
