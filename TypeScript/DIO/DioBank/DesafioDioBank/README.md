# Dio Bank — primeira entrega

Implementação fiel do desafio **Construindo Uma App Simples de Banco Com TypeScript** (DIO), mantendo a estrutura oficial (`app.ts` + `class/`), atualizada para TypeScript 5 com `strict` e executada com `tsx` no Node 22.

## Desafios

- [x] `deposit` e `withdraw` em `DioAccount`: o saldo muda conforme o valor; só contas com `status` `true` e saldo **maior** que o valor solicitado podem sacar.
- [x] `getLoan` em `CompanyAccount`: o saldo é acrescido do empréstimo; só contas ativas podem pegar empréstimo.
- [x] Novo tipo de conta `BonusAccount` (sem novos atributos): depósito de 100 resulta em 110.
- [x] Todos os atributos de qualquer conta são `private`.
- [x] `name` e `accountNumber` são `private readonly` e `setName` foi removido.
- [x] `app.ts` cria uma instância de cada tipo e executa os métodos possíveis.

Valores não positivos são rejeitados. A regra "saldo **maior** que o valor" foi seguida literalmente: com saldo 60, um saque de 60 é recusado.

## Como executar

```powershell
npm install
npm run dev     # executa app.ts
npm run build   # compila com tsc para dist/
npm test        # 5 testes com node:test
```

Saída de `npm run dev`:

```text
--- Conta pessoa física ---
Voce depositou R$ 100.00
Voce sacou R$ 40.00
Saque de 60 com saldo 60: Saldo insuficiente
Saldo de Ana: R$ 60.00
Ana 10 1
--- Conta empresa ---
Voce depositou R$ 500.00
Voce pegou um empréstimo de R$ 1000.00
Voce sacou R$ 200.00
Saldo de Padaria Exemplo: R$ 1300.00
Empréstimo com conta inativa: Conta inválida
Saque com conta inativa: Conta inválida
--- Conta bônus ---
Voce depositou R$ 110.00
Saldo de Bruno: R$ 110.00
Voce sacou R$ 50.00
Saldo de Bruno: R$ 60.00
```
