import http from "k6/http";
import { check, sleep } from "k6";

const BASE_URL = __ENV.BASE_URL || "http://localhost:8080";
const SUGESTAO_URL = __ENV.SUGESTAO_URL || "http://localhost:8081";

export const options = {
  stages: [
    { duration: "15s", target: 10 },
    { duration: "30s", target: 30 },
    { duration: "15s", target: 0 },
  ],
  thresholds: {
    http_req_failed: ["rate<0.05"],
    http_req_duration: ["p(95)<500"],
  },
};

export function setup() {
  const unique = Date.now();
  const salaRes = http.post(
    `${BASE_URL}/api/v1/salas`,
    JSON.stringify({
      nome: `Sala Carga ${unique}`,
      capacidade: 12,
      ativa: true,
      localizacao: "Bloco A",
    }),
    { headers: { "Content-Type": "application/json" } }
  );
  const usuarioRes = http.post(
    `${BASE_URL}/api/v1/usuarios`,
    JSON.stringify({
      nome: "Usuario Carga",
      email: `carga-${unique}@example.com`,
    }),
    { headers: { "Content-Type": "application/json" } }
  );

  return {
    salaId: salaRes.json("id"),
    usuarioId: usuarioRes.json("id"),
  };
}

export default function (data) {
  // 1. Leitura quente cacheada em Redis
  const salasRes = http.get(`${BASE_URL}/api/v1/salas?page=0&size=10`);
  check(salasRes, { "salas 200": (r) => r.status === 200 });

  // 2. Endpoint reativo WebFlux de disponibilidade
  const dispRes = http.get(
    `${BASE_URL}/api/v1/reativo/disponibilidade?inicio=2026-12-20T10:00:00&fim=2026-12-20T11:00:00&capacidadeMinima=5`
  );
  check(dispRes, { "disponibilidade 200": (r) => r.status === 200 });

  // 3. Microserviço Quarkus de Sugestão de Horários
  const sugRes = http.post(
    `${SUGESTAO_URL}/api/v1/sugestoes`,
    JSON.stringify({
      capacidadeMinima: 5,
      inicioDesejado: "2026-12-20T10:00:00",
      fimDesejado: "2026-12-20T11:00:00",
      localizacao: "Bloco A",
      toleranciaHoras: 2,
      limiteSugestoes: 3,
    }),
    { headers: { "Content-Type": "application/json" } }
  );
  check(sugRes, { "sugestoes 200": (r) => r.status === 200 });

  // 4. Escrita concorrente (pode gerar 201 ou 409 esperado em conflito)
  if (data.salaId && data.usuarioId && __ITER % 5 === 0) {
    const hora = 8 + (__VU % 10);
    const dia = 10 + (__ITER % 15);
    const inicio = `2026-12-${String(dia).padStart(2, "0")}T${String(hora).padStart(2, "0")}:00:00`;
    const fim = `2026-12-${String(dia).padStart(2, "0")}T${String(hora + 1).padStart(2, "0")}:00:00`;
    const resRes = http.post(
      `${BASE_URL}/api/v1/reservas`,
      JSON.stringify({
        salaId: data.salaId,
        usuarioId: data.usuarioId,
        inicio,
        fim,
      }),
      { headers: { "Content-Type": "application/json" } }
    );
    check(resRes, {
      "reserva 201 ou 409": (r) => r.status === 201 || r.status === 409,
    });
  }

  sleep(0.2);
}
