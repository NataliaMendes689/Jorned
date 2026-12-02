# Pesquisa Estante como dados — `melhorando-repos`

Evolução da [primeira entrega](../DesafioPesquisa/). Na primeira entrega, vereditos, contagens e prioridades foram escritos à mão em Markdown e podiam divergir das falas sem ninguém notar. Aqui a pesquisa vira **dados rastreáveis**: cada afirmação aponta para as falas que a sustentam, e o código confere essas ligações.

![Relatório gerado](../images/relatorio.png)

```mermaid
flowchart LR
    notas["dados/pesquisa.json<br/>participantes, notas, hipóteses,<br/>insights, oportunidades, personas, jornada"] --> validar["validar.js<br/>evidência e confidencialidade"]
    notas --> analise["analise.js<br/>vereditos, força dos padrões,<br/>RICE, ponto crítico"]
    roteiro["roteiro da 1ª entrega<br/>+ dados/roteiro.json"] --> lint["roteiro.js<br/>linter de perguntas"]
    validar --> rel["relatorio/index.html"]
    analise --> rel
    lint --> rel
```

## Evoluções aplicadas

| Primeira entrega (`DesafioPesquisa/`) | Versão avançada (`melhorando-repos/`) |
|---|---|
| Veredito de cada hipótese escrito à mão | Veredito **calculado**: confirmar ou refutar exige pelo menos 3 participantes diferentes do mesmo lado, e esse lado precisa ser maior que o outro. Se o veredito declarado diverge do calculado, o teste falha |
| Insights citam notas, mas nada confere | Todo insight precisa de notas de pelo menos 2 participantes e precisa gerar ao menos uma oportunidade |
| Grupos do mapa de afinidade contados no olho | Força de cada padrão medida em **pessoas**, não em notas. Grupo de uma pessoa só é recusado como anedota |
| Personas com notas entre parênteses | Cada item da persona só pode citar notas dos participantes em que ela se baseia |
| Conta do RICE feita à mão | RICE calculado e validado (alcance até o total de participantes, impacto na escala 0,25 a 3, confiança entre 0 e 1) |
| Termo promete anonimato | Verificador de dados pessoais: e-mail, telefone, CPF ou @perfil numa fala ou num perfil bloqueiam a pesquisa |
| Roteiro revisado só por leitura | **Linter de roteiro** com 6 regras: pergunta fechada, dupla, hipotética, indutiva, que fala da solução ou longa demais. No roteiro da primeira entrega ele achou 3 perguntas com viés |
| Sem triagem de participantes | Roteiro revisado com 3 perguntas de triagem e perguntas de aprofundamento padrão |
| Relatório em vários arquivos | `relatorio/index.html` gerado a partir dos dados, com as falas ao lado de cada insight e hipótese, auditado pelo `htmlAudit.js`. O teste falha se o HTML ficar desatualizado |
| — | 22 testes com `node:test`, 100% das linhas cobertas, no CI |

## O que o linter encontrou no roteiro da primeira entrega

| Pergunta original | Problema | Versão revisada |
|---|---|---|
| 3. "Como você sabe hoje o que já leu e onde parou?" | Dupla | "Como você sabe hoje quais livros já leu?" e "Como você descobre onde parou no livro que está lendo?" |
| 7. "Com que frequência você lê e onde?" | Dupla | "Me conta como foi a sua última semana de leitura." |
| 10. "Você usaria um app que lembrasse você de ler todo dia?" | Fechada, hipotética e fala da solução | "Conte sobre a última vez em que alguma coisa ajudou você a manter o ritmo de leitura." |

A pergunta 10 é o exemplo clássico: quase todo mundo responde "sim" a um lembrete hipotético, e as falas mostraram o contrário (H3 foi refutada).

## Como usar com entrevistas reais

1. Aplique o roteiro de [`dados/roteiro.json`](dados/roteiro.json) com o [termo de confidencialidade](../DesafioPesquisa/03-termo-de-confidencialidade.md).
2. Troque as notas de [`dados/pesquisa.json`](dados/pesquisa.json) pelas falas reais, identificando as pessoas só por código, e mude `"simulada"` para `false`.
3. Rode `npm run relatorio`. Se uma hipótese, insight ou persona deixar de ter evidência suficiente, o script lista o problema e não gera o relatório.

## Como testar

```powershell
npm test               # 22 testes: evidências, confidencialidade, linter e relatório
npm run relatorio      # gera relatorio/index.html a partir dos dados
npm run verificar      # falha se o relatório estiver desatualizado
```
