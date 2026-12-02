# Criando a API do Dio Bank com Node — DIO TypeScript

![Dio Bank API](../../../docs/capas/37-dio-bank-api.png)

Resolução do desafio de projeto **Criando a API do Dio Bank Com Node** da DIO, baseado em [`digitalinnovationone/desafio04-ts`](https://github.com/digitalinnovationone/desafio04-ts): API de usuários do Dio Bank com Express, TypeScript e Jest.

## Desafios propostos

- [x] **Testes unitários pendentes no controller.** Há testes para a resposta de erro quando o `name` não é informado e para conferir que `getAllUsers` do service é chamada (uma vez) e que a lista volta com status 200.
- [x] **Validação do campo email.** `POST /user` sem `email` responde `400` com `Bad request! Email obrigatório`, e o service não é chamado. O teste unitário cobre o caso.
- [x] **Refatoração da rota de deletar.** A rota `DELETE /user` deixou de ser uma função solta em `routes.ts` com `console.log` e passou para `UserController.deleteUser`, que usa o novo `UserService.deleteUser(email)`. Ela responde `400` sem e-mail, `404` para usuário inexistente e `200` quando apaga. Controller e service têm testes.

## Estrutura

- [`DesafioApi/`](DesafioApi/): **primeira entrega.** O código do repositório oficial com os três desafios implementados e 11 testes Jest.
- [`melhorando-repos/`](melhorando-repos/): **evolução profissional.** Express 5 em camadas, rotas REST por id, validação com zod, e-mail único e normalizado, erros no padrão RFC 9457 e 31 testes Vitest, entre unitários e de integração HTTP, com 100% de cobertura. Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).

## Rotas da primeira entrega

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

# Versão avançada
cd ../melhorando-repos
npm ci
npm run dev        # http://localhost:5000
npm run lint; npm run typecheck
npm test           # 31 testes com cobertura de 100%
```
