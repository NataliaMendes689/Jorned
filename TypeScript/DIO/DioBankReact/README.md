# Dio Bank React — DIO Homepage com React

![Dio Bank React](../../../docs/capas/27-dio-bank-react.png)

Resolução do desafio de projeto **Criando uma Homepage com React** da DIO, baseado em [`digitalinnovationone/desafio02-ts`](https://github.com/digitalinnovationone/desafio02-ts).

## Estrutura

- [`DesafioHomepage/`](DesafioHomepage/): **primeira entrega, fiel ao desafio oficial.** Mantém o projeto original em Create React App com React 18, TypeScript e Chakra UI 2 e cumpre as tarefas do enunciado:
  - `Header` com o título da aplicação (Dio Bank).
  - `Button` reutilizável que recebe `onClick` por props.
  - `Card` refatorado para conter todo o formulário de login, e o `App` renderiza apenas `Layout` + `Card`.
  - Função de boas-vindas (`login`) que exibe um `alert` ao clicar no botão, com teste unitário.
- [`melhorando-repos/`](melhorando-repos/): **evolução profissional.** Vite, React 19, TypeScript strict e Chakra UI v3, com rotas, conta protegida, formulário validado com zod, toast de boas-vindas, tema claro e escuro e 41 testes Vitest com 99% de cobertura. Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).

## Primeira entrega: testes

São 10 testes com Jest e Testing Library: os 4 testes oficiais de `soma`, 2 da função de boas-vindas e 4 de componentes (Card, Button e App).

> O Jest 27 do Create React App não lê o campo `exports` do `package.json`, usado pelo Chakra UI 2.10. Um `moduleNameMapper` no `package.json` aponta `@chakra-ui/utils/*` para o build CommonJS. O aviso de `ReactDOMTestUtils.act` nos testes vem da combinação oficial de Testing Library 13 com React 18.3 e não afeta os resultados.

## Como executar e testar

```powershell
# Primeira entrega (desafio DIO)
cd DesafioHomepage
npm ci
npm start                         # http://localhost:3000
$env:CI="true"; npm test          # 10 testes
npm run build

# Versão avançada (Vite + React 19 + Chakra UI v3)
cd ../melhorando-repos
npm ci
npm run dev                       # http://localhost:5173
npm run lint
npm run typecheck
npm test                          # 41 testes com limite de cobertura
npm run build
```
