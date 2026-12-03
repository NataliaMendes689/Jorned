# E-commerce: esquema conceitual refinado — DIO

![E-commerce](../../../docs/capas/45-ecommerce-conceitual.png)

Resolução do desafio **Refinando um Projeto Conceitual de Banco de Dados — E-commerce** da DIO.

## Contexto do projeto conceitual

O cenário é um marketplace pequeno. Clientes fazem pedidos de produtos, e cada produto pode estar em um ou mais estoques, vir de fornecedores e também ser vendido por vendedores terceiros. O modelo visto em aula cobria cliente, pedido, produto, estoque, fornecedor e vendedor terceiro. Este refinamento acrescenta as regras de quem compra, de como paga e de como o pedido chega.

## Desafio proposto

- [x] **Cliente PJ e PF:** uma conta pode ser PJ ou PF, mas não pode ter as duas informações.
- [x] **Pagamento:** o cliente pode ter cadastrada mais de uma forma de pagamento.
- [x] **Entrega:** possui status e código de rastreio.
- [x] **PKs e FKs especificadas**, porque o esquema usa a notação do modelo ER no dbdiagram.io.
- [x] **README com a descrição do projeto conceitual.**

## Estrutura

- [`DesafioEcommerce/`](DesafioEcommerce/): **primeira entrega.** É o esquema conceitual em [`ecommerce.dbml`](DesafioEcommerce/ecommerce.dbml), que importa no [dbdiagram.io](https://dbdiagram.io), com o mesmo diagrama em Mermaid no [README](DesafioEcommerce/README.md) e a explicação de cada refinamento.
- [`melhorando-repos/`](melhorando-repos/): **o esquema implementado em PostgreSQL 17**, com as regras impostas pelo próprio banco.
  - **PF ou PJ:** FK composta `(id_cliente, tipo)` com `CHECK` em cada especialização, mais uma constraint trigger adiada que exige que todo cliente seja um dos dois.
  - **Documentos:** CPF e CNPJ validados pelos dígitos verificadores.
  - **Pagamento:** o pedido pode ser dividido entre várias formas, mas só entre as do próprio cliente. Só vira `PAGO` quando a soma das partes é exatamente o total.
  - **Entrega:** status como `ENUM` com transições validadas e código de rastreio obrigatório a partir do envio, com formato fixo e imutável. Cada mudança de status fica registrada em um histórico.
  - **Testes:** 26 testes pytest rodando contra um PostgreSQL real, cada um tentando violar uma regra.

  Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).
