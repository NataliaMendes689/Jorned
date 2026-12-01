# Dio Bank React — DIO Homepage com React

Resolução do desafio de projeto **Criando uma Homepage com React** da DIO, baseado em [`digitalinnovationone/desafio02-ts`](https://github.com/digitalinnovationone/desafio02-ts).

## Estrutura

- [`DesafioHomepage/`](DesafioHomepage/): **primeira entrega, fiel ao desafio oficial.** Mantém o projeto original em Create React App com React 18, TypeScript e Chakra UI 2 e cumpre as tarefas do enunciado:
  - `Header` com o título da aplicação (Dio Bank).
  - `Button` reutilizável que recebe `onClick` por props.
  - `Card` refatorado para conter todo o formulário de login, e o `App` renderiza apenas `Layout` + `Card`.
  - Função de boas-vindas (`login`) que exibe um `alert` ao clicar no botão, com teste unitário.

## Testes

São 10 testes com Jest e Testing Library: os 4 testes oficiais de `soma`, 2 da função de boas-vindas e 4 de componentes (Card, Button e App).

> O Jest 27 do Create React App não lê o campo `exports` do `package.json`, usado pelo Chakra UI 2.10. Um `moduleNameMapper` no `package.json` aponta `@chakra-ui/utils/*` para o build CommonJS.

## Como executar

```powershell
cd DesafioHomepage
npm ci
npm start                         # http://localhost:3000
$env:CI="true"; npm test          # 10 testes
npm run build
```
