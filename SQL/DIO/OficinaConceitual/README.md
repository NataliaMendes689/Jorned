# Oficina mecânica: esquema conceitual do zero — DIO

![Oficina](../../../docs/capas/47-oficina-conceitual.png)

Resolução do desafio **Construa um Esquema Conceitual para Banco de Dados — Oficina** da DIO: um esquema criado do zero a partir de uma narrativa.

## Contexto do projeto conceitual

É um sistema de controle e gerenciamento da execução de ordens de serviço (OS) numa oficina mecânica. Clientes levam veículos para conserto ou revisão periódica. Uma equipe de mecânicos avalia o veículo e preenche a OS com os serviços, cada um precificado por uma tabela de referência de mão de obra, e com as peças. O cliente autoriza, e a mesma equipe executa os serviços.

## Desafio proposto

- [x] **Entidades, relacionamentos e atributos** criados a partir da narrativa.
- [x] **Clientes e veículos** levados para conserto ou revisão periódica.
- [x] **Equipe de mecânicos designada a cada veículo**, que identifica os serviços e preenche a OS com a data de entrega.
- [x] **Valor dos serviços** calculado a partir da tabela de referência de mão de obra.
- [x] **Valor das peças** compondo a OS.
- [x] **Autorização do cliente** antes da execução.
- [x] **A mesma equipe avalia e executa.**
- [x] **Mecânico** com código, nome, endereço e especialidade.
- [x] **OS** com número, data de emissão, valor, status e data para conclusão dos trabalhos.
- [x] **README** com o contexto e as decisões tomadas onde a narrativa não define.

## O que a narrativa não definia (premissas)

- **A equipe fica na OS, não no veículo.** O mesmo veículo pode voltar outras vezes e ser atendido por outra equipe. Um mecânico pode estar em mais de uma equipe (N:N).
- **A OS tem um tipo** (`CONSERTO` ou `REVISAO`), que distingue os dois motivos da narrativa.
- **Ciclo de status:** `ABERTA` (equipe avaliando) → `AGUARDANDO_AUTORIZACAO` → `AUTORIZADA` → `EM_EXECUCAO` → `CONCLUIDA`. O cliente pode recusar, o que leva a `CANCELADA`.
- **Preços copiados para a OS.** Serviço e peça guardam o valor unitário da emissão, para que um reajuste na tabela de referência não altere uma OS já emitida.
- **Quem executou cada serviço** fica registrado no item, e só pode ser um mecânico da equipe da OS.
- **"Data de entrega" e "data para conclusão dos trabalhos"** são a mesma data prevista, guardada em `data_conclusao`.

## Estrutura

- [`DesafioOficina/`](DesafioOficina/): **primeira entrega.** É o esquema conceitual em [`oficina.dbml`](DesafioOficina/oficina.dbml), que importa no [dbdiagram.io](https://dbdiagram.io), com o diagrama Mermaid no [README](DesafioOficina/README.md).
- [`melhorando-repos/`](melhorando-repos/): **o esquema em PostgreSQL 17**, com a narrativa garantida pelo banco.
  - O valor da OS é recalculado por trigger: mão de obra da tabela de referência mais peças.
  - Os itens congelam depois da avaliação.
  - A execução só começa depois da autorização, e só um mecânico da equipe da OS pode executar (FK composta).
  - A OS só é concluída com todos os serviços executados.
  - Placa no padrão antigo ou Mercosul.
  - 21 testes pytest contra um PostgreSQL real.

  Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).
