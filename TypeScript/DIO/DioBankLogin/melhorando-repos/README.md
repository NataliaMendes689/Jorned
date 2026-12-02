# Dio Bank com sessão persistida — `melhorando-repos`

Evolução da [primeira entrega](../DesafioDioBank/). A base é a versão React 19 do desafio anterior, que já tinha login com senha validada por `zod` e rota protegida. Em cima dela entram as quatro tarefas deste desafio, feitas para produção: sessão no `localStorage`, tela de login pulada para quem já está logado, página de perfil protegida e deploy no Netlify.

```mermaid
flowchart LR
    Store["session.ts<br/>chave versionada, zod, expiração"] -->|"init preguiçoso<br/>antes do 1º render"| Auth["AuthContext<br/>authReducer"]
    Auth -->|"login ok: save<br/>logout: clear"| Store
    Tabs["evento storage<br/>outras abas"] --> Store
    Auth --> Home["/ HomePage<br/>logado → Navigate /conta"]
    Auth --> Conta["/conta<br/>RequireAuth"]
    Auth --> Perfil["/perfil<br/>RequireAuth + ProfilePage"]
```

## Evoluções aplicadas

| Primeira entrega (`DesafioDioBank/`)                         | Versão avançada (`melhorando-repos/`)                                                                                                     |
| ------------------------------------------------------------ | ----------------------------------------------------------------------------------------------------------------------------------------- |
| `login(email, password)` compara com a resposta da API       | Formulário com `react-hook-form` e `zod`; e-mail ou senha errados recebem a mesma mensagem, sem revelar quais contas existem              |
| `{ login, user }` gravado em JSON solto na chave `diobank`   | `createSessionStore()` grava `{ version, expiresAt, user }` na chave `diobank:session:v1`, com expiração de 8 horas                       |
| `JSON.parse` sem proteção: um valor corrompido derruba o app | Leitura validada por schema; JSON inválido, versão desconhecida, formato antigo ou sessão expirada viram "sem sessão" e a chave é apagada |
| `localStorage` acessado direto                               | Funciona com storage bloqueado, modo privado ou cota cheia, sem lançar exceção                                                            |
| Sessão lida dentro do Context                                | Sessão restaurada no inicializador do `useReducer`, antes do primeiro render, sem a tela de login piscar                                  |
| Cada aba tem seu próprio estado                              | Login ou logout numa aba é seguido pelas outras através do evento `storage`                                                               |
| Rotas protegidas renderizam `<Home/>` no lugar               | `RequireAuth` redireciona com `<Navigate replace>`, e a `HomePage` manda quem já está logado direto para `/conta`                         |
| Página `/infoconta` com nome e e-mail                        | `/perfil` com `DataList` acessível e link "Minha conta" no cabeçalho                                                                      |
| `netlify.toml` com redirect de SPA                           | Também fixa a versão do Node e envia CSP, `X-Frame-Options`, `nosniff`, `Referrer-Policy` e cache imutável para `/assets`                 |
| 17 testes Jest                                               | 60 testes Vitest, com 98,6% das linhas e 93% dos branches cobertos, mais ESLint, Prettier, `tsc` e build no CI                            |

## Conta de demonstração

| Campo  | Valor             |
| ------ | ----------------- |
| E-mail | `dio@example.com` |
| Senha  | `dio-demo-123`    |

As credenciais são públicas de propósito e só liberam dados fictícios. Num app real, a sessão guardaria um token emitido pelo servidor, e não os dados do usuário.

## Como executar e testar

```powershell
npm ci
npm run dev          # http://localhost:5173
npm run lint
npm run typecheck
npm test             # 60 testes com cobertura
npm run build
```

> No Windows, rode os testes a partir de um caminho com a letra do drive em maiúscula (`C:\...`). Com `c:\` minúsculo, o Vitest carrega o mesmo módulo duas vezes e todos os arquivos falham com `Cannot read properties of undefined (reading 'config')`. No CI, em Linux, isso não acontece.

## Deploy no Netlify

O `netlify.toml` já tem tudo o que o deploy precisa. Basta importar o repositório no Netlify e apontar o _base directory_ para `TypeScript/DIO/DioBankLogin/melhorando-repos`.
