# Dio Bank com Login e Sessão — DIO TypeScript

![Dio Bank Login](../../../docs/capas/34-dio-bank-login.png)

Resolução do desafio de projeto **Refinando a aplicação Dio Bank** da DIO, baseado em [`digitalinnovationone/desafio03-ts`](https://github.com/digitalinnovationone/desafio03-ts): aplicação React com TypeScript e Chakra UI.

## Desafios propostos

- [x] **Validação da senha no login.** Além do e-mail, `login(email, password)` confere a senha. A implementação seguiu TDD: os testes de senha válida, senha errada e senha vazia vieram antes do código.
- [x] **Login com Context API.** O `AppContext` guarda o usuário e expõe `signIn` e `signOut`. Os dados vão para o `localStorage` ao entrar. Se eles já existirem ao abrir o app, a tela de login não é exibida e a pessoa vai direto para a conta.
- [x] **Página de informações do usuário.** A rota `/infoconta` mostra nome e e-mail e só abre para quem está logado; sem login, a pessoa continua na tela de login. Há testes unitários para o Context, para a persistência e para a proteção da rota.
- [x] **Deploy no Netlify.** O `netlify.toml` define o build e o redirect de SPA, para que rotas como `/infoconta` funcionem ao recarregar a página.

## Estrutura

- [`DesafioDioBank/`](DesafioDioBank/): **primeira entrega.** O código do repositório oficial com os quatro desafios implementados.
- [`melhorando-repos/`](melhorando-repos/): **evolução profissional.** React 19, Vite e Chakra UI v3. A sessão fica numa chave versionada, validada por schema e com expiração, e é restaurada antes do primeiro render. Login e logout são sincronizados entre abas, o perfil é protegido e o Netlify recebe cabeçalhos de segurança. São 60 testes Vitest. Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).

## Conta de demonstração

| Campo | Valor |
|---|---|
| E-mail | `nath@dio.bank` |
| Senha | `123456` |

São os dados fictícios do repositório original. A API simulada responde depois de 3 segundos.

## Como executar e testar

```powershell
cd DesafioDioBank
npm ci
npm start                          # http://localhost:3000
npm test -- --watchAll=false       # 17 testes
npm run build

# Versão avançada (conta: dio@example.com / dio-demo-123)
cd ../melhorando-repos
npm ci
npm run dev                        # http://localhost:5173
npm test                           # 60 testes com cobertura
```

## Deploy

Para publicar, importe o repositório no Netlify com *base directory* `TypeScript/DIO/DioBankLogin/DesafioDioBank` ou `TypeScript/DIO/DioBankLogin/melhorando-repos`. O `netlify.toml` de cada pasta cuida do resto.
