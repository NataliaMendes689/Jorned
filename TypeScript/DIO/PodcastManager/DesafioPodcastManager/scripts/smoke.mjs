/**
 * Teste de fumaça: sobe o servidor compilado (dist/server.js) numa porta livre,
 * faz as requisições das duas rotas, confere status e JSON e prova que um erro vira 500.
 * O processo roda com outro diretório atual (pasta temporária) para provar que o JSON
 * é achado pelo caminho do módulo, e não pelo `process.cwd()`.
 */
import { spawn } from "node:child_process";
import assert from "node:assert/strict";
import { existsSync, mkdtempSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join, resolve } from "node:path";

if (!existsSync("dist/server.js")) {
  console.error("dist/server.js não existe. Rode npm run build antes.");
  process.exit(1);
}

/** Sobe dist/server.js com o ambiente dado e devolve o processo e a porta anunciada. */
async function startServer(extraEnv = {}) {
  const child = spawn(process.execPath, [resolve("dist/server.js")], {
    cwd: tmpdir(),
    env: { ...process.env, PORT: "0", PODCASTS_FILE: "", ...extraEnv },
    stdio: ["ignore", "pipe", "ignore"],
  });
  const port = await new Promise((done, fail) => {
    const timer = setTimeout(() => fail(new Error("servidor não subiu em 10 s")), 10_000);
    child.stdout.on("data", (chunk) => {
      const match = /porta (\d+)/.exec(String(chunk));
      if (match) {
        clearTimeout(timer);
        done(Number(match[1]));
      }
    });
    child.once("exit", (code) => fail(new Error(`servidor saiu com código ${code}`)));
  });
  return { child, port };
}

const { child: server, port } = await startServer();
const base = `http://127.0.0.1:${port}`;
const checks = [];

async function check(name, fn) {
  await fn();
  checks.push(name);
  console.log(`ok - ${name}`);
}

try {
  await check("GET /api/list lista os 6 episódios em JSON", async () => {
    const res = await fetch(`${base}/api/list`);
    assert.equal(res.status, 200);
    assert.match(res.headers.get("content-type"), /application\/json/);
    const body = await res.json();
    assert.equal(body.length, 6);
    for (const item of body) {
      assert.deepEqual(Object.keys(item).sort(), [
        "categories",
        "cover",
        "episode",
        "link",
        "podcastName",
        "videoId",
      ]);
    }
  });

  await check("GET /api/podcasts?p=papo-de-bancada filtra pelo nome", async () => {
    const res = await fetch(`${base}/api/podcasts?p=papo-de-bancada`);
    assert.equal(res.status, 200);
    const body = await res.json();
    assert.equal(body.length, 2);
    assert.ok(body.every((item) => item.podcastName === "papo-de-bancada"));
  });

  await check("GET /api/podcasts?p=inexistente responde 204 sem corpo", async () => {
    const res = await fetch(`${base}/api/podcasts?p=inexistente`);
    assert.equal(res.status, 204);
    assert.equal(await res.text(), "");
  });

  await check("GET /api/podcasts sem p responde 204", async () => {
    const res = await fetch(`${base}/api/podcasts`);
    assert.equal(res.status, 204);
  });

  await check("rota desconhecida responde 404", async () => {
    const res = await fetch(`${base}/api/nada`);
    assert.equal(res.status, 404);
    assert.deepEqual(await res.json(), { message: "rota não encontrada" });
  });

  await check("JSON ilegível responde 500 e o servidor continua de pé", async () => {
    const dir = mkdtempSync(join(tmpdir(), "podcast-smoke-"));
    const broken = join(dir, "quebrado.json");
    writeFileSync(broken, "{ isto não é json", "utf-8");
    const faulty = await startServer({ PODCASTS_FILE: broken });
    try {
      const url = `http://127.0.0.1:${faulty.port}/api/list`;
      const first = await fetch(url);
      assert.equal(first.status, 500);
      assert.deepEqual(await first.json(), { message: "erro interno" });
      const second = await fetch(url);
      assert.equal(second.status, 500);
      assert.equal(faulty.child.exitCode, null);
    } finally {
      faulty.child.kill();
      rmSync(dir, { recursive: true, force: true });
    }
  });

  console.log(`\n${checks.length} verificações passaram`);
} finally {
  server.kill();
}
