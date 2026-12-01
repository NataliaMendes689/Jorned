# Dio Bank React (Vite + React 19) — `melhorando-repos`

Evolução da [primeira entrega](../DesafioHomepage/): a mesma homepage de login, agora como uma pequena aplicação com rotas, sessão, validação, acessibilidade e testes com cobertura mínima exigida.

```mermaid
flowchart LR
    Home["HomePage<br/>LoginCard + LoginForm"] --> Auth["AuthContext<br/>authReducer"]
    Auth --> Service["AuthService<br/>demonstração em memória"]
    Home -->|login ok| Welcome["notifyWelcome<br/>toast"]
    Home -->|navigate| Conta["/conta<br/>RequireAuth + AccountPage"]
```

## Evoluções aplicadas

| Primeira entrega (`DesafioHomepage/`)                   | Versão avançada (`melhorando-repos/`)                                                                                                    |
| ------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------- |
| Create React App, React 18, Chakra UI 2, TypeScript 4.9 | Vite 7, React 19, Chakra UI v3, TypeScript 6 com `strict`, `noUncheckedIndexedAccess` e `exactOptionalPropertyTypes`                     |
| Página única                                            | React Router com página inicial, `/conta` protegida por `RequireAuth` e página 404                                                       |
| Botão chama `alert` direto                              | `welcomeMessage` é uma função pura e `notifyWelcome` recebe o notificador, exibido como toast                                            |
| Inputs sem rótulo nem validação                         | `react-hook-form` + `zod`, rótulos associados, `aria-invalid` e mensagens de erro acessíveis                                             |
| Sem sessão                                              | `authReducer` puro (anônimo, carregando, autenticado, erro) num contexto, com logout                                                     |
| —                                                       | Serviço de login de demonstração que responde igual para e-mail ou senha errados, sem revelar contas                                     |
| —                                                       | Botão `type="button"` por padrão e desabilitado durante o carregamento                                                                   |
| —                                                       | Saldo em centavos inteiros formatado com `Intl.NumberFormat` em pt-BR                                                                    |
| —                                                       | Tema claro e escuro com `next-themes` e layout responsivo                                                                                |
| 10 testes Jest                                          | 41 testes Vitest + Testing Library + user-event, com limites de cobertura (90% linhas) atingindo 98,86% das linhas e 93,02% dos branches |
| —                                                       | ESLint (typescript-eslint strict, react-hooks, jsx-a11y) e Prettier no CI                                                                |
| Bundle único                                            | Chunks separados para React, Chakra UI e demais bibliotecas, com 6,85 kB de código da aplicação                                          |

## Conta de demonstração

| Campo  | Valor             |
| ------ | ----------------- |
| E-mail | `dio@example.com` |
| Senha  | `dio-demo-123`    |

As credenciais são públicas de propósito e só liberam dados fictícios.

## Como executar e testar

```powershell
npm ci
npm run dev          # http://localhost:5173
npm run lint
npm run typecheck
npm test             # 41 testes com cobertura
npm run build
```

> No Windows, rode os testes a partir de um caminho com a letra do drive em maiúscula (`C:\...`). Com `c:\` minúsculo, o relatório de cobertura V8 conta cada arquivo duas vezes e reprova o limite por engano. No CI, em Linux, isso não acontece.
