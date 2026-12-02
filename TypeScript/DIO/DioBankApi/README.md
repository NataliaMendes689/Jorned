# Dio Bank API com Node.js e TypeScript — DIO

Resolução do desafio de projeto **Introdução ao Node com TypeScript** da DIO, baseado em [`digitalinnovationone/desafio04-ts`](https://github.com/digitalinnovationone/desafio04-ts): API de usuários do Dio Bank com Express, TypeScript e Jest.

## Desafios propostos

- [x] **Testes unitários pendentes no controller.** Há testes para a resposta de erro quando o `name` não é informado e para conferir que `getAllUsers` do service é chamada (uma vez) e que a lista volta com status 200.
- [x] **Validação do campo email.** `POST /user` sem `email` responde `400` com `Bad request! Email obrigatório`, e o service não é chamado. O teste unitário cobre o caso.
- [x] **Refatoração da rota de deletar.** A rota `DELETE /user` deixou de ser uma função solta em `routes.ts` com `console.log` e passou para `UserController.deleteUser`, que usa o novo `UserService.deleteUser(email)`. Ela responde `400` sem e-mail, `404` para usuário inexistente e `200` quando apaga. Controller e service têm testes.

## Estrutura

- [`DesafioApi/`](DesafioApi/): **primeira entrega.** O código do repositório oficial com os três desafios implementados e 11 testes Jest.

## Rotas

| Método | Rota | Corpo | Respostas |
|---|---|---|---|
| `GET` | `/` | — | `200` |
| `POST` | `/user` | `{ "name", "email" }` | `201`, `400` sem name ou email |
| `GET` | `/user` | — | `200` com a lista |
| `DELETE` | `/user` | `{ "email" }` | `200`, `400` sem email, `404` se não existir |

## Como executar e testar

```powershell
cd DesafioApi
npm ci
npm run dev        # http://localhost:5000
npm test           # 11 testes
npm run build; npm start
```
