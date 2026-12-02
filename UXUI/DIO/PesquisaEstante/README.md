# Pesquisa de UX: Estante — DIO UX/UI

![Pesquisa UX](../../../docs/capas/38-pesquisa-ux.png)

Resolução do desafio de projeto de **UX Research** da DIO: uma pesquisa completa sobre hábitos de leitura para o **Estante**, o app fictício do [Protótipo Navegável](../PrototipoEstante/). O caminho vai do plano de pesquisa às oportunidades priorizadas, passando por entrevistas, mapa de afinidade, personas e jornada.

> **Transparência.** Este é um projeto de estudo e as cinco entrevistas são **simuladas**: perfis e falas foram escritos para exercitar o método, não são registros de pessoas reais. O processo está pronto para receber entrevistas reais. Basta aplicar o roteiro e trocar as notas.

![Mapa de afinidade](images/mapa-afinidade.png)

## Etapas da pesquisa

| # | Etapa | Documento |
|---|---|---|
| 1 | Plano de pesquisa: pergunta, 4 objetivos, 5 hipóteses, métodos, recrutamento e cronograma | [01-plano-de-pesquisa.md](DesafioPesquisa/01-plano-de-pesquisa.md) |
| 2 | Roteiro de entrevista semiestruturada (40 min) | [02-roteiro-de-entrevista.md](DesafioPesquisa/02-roteiro-de-entrevista.md) |
| 3 | Termo de consentimento e confidencialidade | [03-termo-de-confidencialidade.md](DesafioPesquisa/03-termo-de-confidencialidade.md) |
| 4 | Sínteses das 5 entrevistas, com 28 notas codificadas | [04-entrevistas.md](DesafioPesquisa/04-entrevistas.md) |
| 5 | Mapa de afinidade (7 padrões) e veredito das hipóteses | [05-mapa-de-afinidade.md](DesafioPesquisa/05-mapa-de-afinidade.md) |
| 6 | Personas: Bruna, a leitora metódica, e Rafael, o leitor que quer voltar | [06-personas.md](DesafioPesquisa/06-personas.md) |
| 7 | Jornada do Rafael, com curva de emoção | [07-jornada-do-usuario.md](DesafioPesquisa/07-jornada-do-usuario.md) |
| 8 | Insights, oportunidades priorizadas por RICE e impacto no protótipo | [08-insights-e-oportunidades.md](DesafioPesquisa/08-insights-e-oportunidades.md) |

## Principais achados

| Hipótese | Veredito |
|---|---|
| H1. Registro fragmentado faz perder o histórico | Confirmada pelos 5 participantes |
| H2. Meta em número de livros desmotiva | Confirmada; meta pequena e semanal funciona |
| H3. Lembretes diários ajudam o hábito | **Refutada**: o hábito vem de um ritual de contexto |
| H4. Indicação de pessoas pesa mais que algoritmo | Confirmada |
| H5. Leitores querem compartilhar nas redes | **Refutada**: a leitura é íntima |

A oportunidade mais bem priorizada é o **registro rápido de "onde parei" para qualquer formato** (RICE 6,0). A pesquisa também mostra que a tela de Metas do protótipo, com o anel "8 de 12 livros", precisa mudar para metas em minutos ou páginas por semana.

## Personas e jornada

![Personas](images/personas.png)

![Jornada do usuário](images/jornada.png)

## Estrutura

- [`DesafioPesquisa/`](DesafioPesquisa/): **primeira entrega.** Os 8 documentos da pesquisa e os quadros visuais em HTML ([`quadros/`](DesafioPesquisa/quadros/)) usados para gerar as imagens.
- [`melhorando-repos/`](melhorando-repos/): **evolução profissional.** A pesquisa vira dados rastreáveis em JSON. Os vereditos das hipóteses são calculados pelas evidências (pelo menos 3 pessoas do mesmo lado). Cada insight exige falas de 2 ou mais participantes, as personas só citam falas das pessoas em que se baseiam, há um verificador de dados pessoais, o RICE é calculado, um linter acha perguntas com viés no roteiro (3 na primeira entrega) e um relatório HTML é gerado dos dados. São 22 testes. Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).
- [`images/`](images/): mapa de afinidade, personas, jornada e o relatório gerado.

## Como visualizar e testar

Os documentos abrem direto no GitHub. Para ver os quadros, abra os arquivos de [`DesafioPesquisa/quadros/`](DesafioPesquisa/quadros/) no navegador.

```powershell
cd melhorando-repos
npm test             # 22 testes: evidências, confidencialidade, linter de roteiro e relatório
npm run relatorio    # gera relatorio/index.html a partir de dados/pesquisa.json
```
