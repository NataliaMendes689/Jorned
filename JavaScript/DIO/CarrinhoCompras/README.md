# Carrinho de Compras no Terminal (Node.js) — DIO

![Carrinho de Compras](../../../docs/capas/46-carrinho-compras.png)

Resolução do desafio de projeto **carrinho de compras inspirado em marketplace** da [Formação Node.js da DIO](https://github.com/digitalinnovationone/formacao-nodejs/tree/main/06-shopee-cart). Toda a lógica roda no terminal: adicionar, remover e modificar produtos, com o total e as quantidades calculados automaticamente.

## Desafio proposto

- [x] **Módulos ES** separando os casos de uso do item (`services/item.js`) e do carrinho (`services/cart.js`).
- [x] **Adicionar item** ao carrinho.
- [x] **Remover uma unidade** e tirar o item quando ele chega a zero.
- [x] **Excluir o item** inteiro do carrinho.
- [x] **Listar o carrinho** com preço, quantidade e subtotal.
- [x] **Calcular o total** automaticamente.

## Estrutura

- [`DesafioCarrinho/`](DesafioCarrinho/): **primeira entrega, fiel ao enunciado**, com duas correções sobre o código de referência.
  - O subtotal era uma closure que guardava a quantidade da criação, então remover uma unidade não mudava o total. Aqui ele lê `this.quantity`.
  - Adicionar o mesmo produto de novo soma a quantidade em vez de duplicar a linha.
- [`melhorando-repos/`](melhorando-repos/): **evolução interativa.**
  - Menu no terminal: `add`, `rm`, `qtd`, `del`, `ver`, `catalogo`.
  - Catálogo com estoque, e a quantidade nunca passa do disponível.
  - Dinheiro em centavos inteiros, exibido como `R$ 1.234,56`.
  - Frete de R$ 19,90, grátis a partir de R$ 199,00.
  - Carrinho imutável: um comando inválido mostra o motivo e deixa o carrinho como estava.
  - 12 testes `node:test` com 100% de cobertura, sem nenhuma dependência.

  Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).

## Execução

```powershell
cd DesafioCarrinho
npm start

cd ../melhorando-repos
npm test          # 12 testes, 100% de cobertura
npm start         # menu interativo
```

```text
Itens do carrinho:
1. Fone sem fio - R$ 199.90 | 1x | Subtotal = R$ 199.90
2. Caneca térmica - R$ 79.00 | 2x | Subtotal = R$ 158.00

🎁 Total: R$ 357.90
```
