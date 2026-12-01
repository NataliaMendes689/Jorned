# Wireframe de Média Fidelidade: Foco — DIO UX/UI

![Wireframe Foco](../../../docs/capas/30-wireframe-foco.png)

Resolução do desafio de projeto **Criando um Wireframe de Média Fidelidade** da DIO: uma página única (One Page) para o **Foco**, um app fictício de rotina de estudos.

## Estrutura

- [`DesafioWireframe/`](DesafioWireframe/): **primeira entrega.** Wireframe de média fidelidade em tons de cinza, com textos reais, hierarquia definida e espaços reservados para imagens. Foi construído em HTML e CSS e exportado como imagem.
- [`melhorando-repos/`](melhorando-repos/): **evolução profissional.** Protótipo navegável com o mesmo wireframe: menu que acompanha a rolagem, seletor mensal/anual funcionando, FAQ interativo e uma camada de 10 anotações de UX que liga e desliga, além de 15 testes automatizados de acessibilidade e das decisões de UX. Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).
- [`images/`](images/): o wireframe exportado em desktop (1280 px) e mobile (500 px).

| Desktop | Mobile |
|---|---|
| ![Wireframe desktop](images/wireframe-desktop.png) | ![Wireframe mobile](images/wireframe-mobile.png) |

## Objetivo do produto

Ajudar estudantes a transformar "preciso estudar" em um plano semanal possível de cumprir. A página precisa explicar o valor em poucos segundos e levar a pessoa a criar uma conta grátis.

**Público:** estudantes do ensino médio e de cursinho, e professores que acompanham turmas.

**Ação principal:** "Começar grátis".

## Estrutura da página

1. **Cabeçalho** com logo, âncoras para as seções e o CTA sempre visível.
2. **Hero** com uma promessa, CTA primário, CTA secundário e a objeção mais comum respondida logo abaixo.
3. **Benefícios** em três cartões.
4. **Como funciona** em três passos numerados.
5. **Telas do app** como espaços reservados na proporção 9:16.
6. **Planos** com seletor mensal/anual e o plano do meio destacado.
7. **Depoimentos** curtos, identificados como fictícios.
8. **Dúvidas frequentes** em acordeão.
9. **CTA final** e rodapé.

## Decisões de UX

| Decisão | Fundamento |
|---|---|
| Um único CTA primário escuro e o secundário só com contorno | Lei de Von Restorff e hierarquia visual: o olho encontra a ação principal primeiro |
| "Sem cartão de crédito · Cancele quando quiser" abaixo do CTA | Nielsen 5, prevenção de erros: responde à objeção antes que ela vire abandono |
| Três benefícios, três passos, três planos | Lei de Miller e Lei de Hick: poucas opções por bloco reduzem esforço e tempo de decisão |
| Mesmo texto, "Começar grátis", em todos os CTAs de entrada | Nielsen 4, consistência e padrões; Bastien e Scapin, homogeneidade |
| Plano do meio com borda forte e selo "Mais escolhido" | Efeito de ancoragem e prova social, com o plano Turma ancorando o preço |
| Seletor mensal/anual explícito | Bastien e Scapin, controle explícito: a pessoa escolhe como ver os preços |
| FAQ fechado por padrão | Nielsen 8, estética e design minimalista; Nielsen 10, ajuda sob demanda |
| Botões com no mínimo 48 px de altura e largura total no celular | Lei de Fitts: alvos grandes e próximos do polegar |
| Âncoras no menu e "Voltar ao topo" no rodapé | Nielsen 3, controle e liberdade: a navegação em página longa nunca prende |
| Seções alternando branco e cinza claro | Gestalt, proximidade e região comum: separa os blocos sem precisar de linhas |
| Depoimentos marcados como fictícios | Honestidade com quem lê: o wireframe não simula prova social real |

## Ferramenta

O enunciado cita Figma, Sketch e Adobe XD como exemplos. Este wireframe foi feito em HTML e CSS para ficar versionado no próprio GitHub, com o código-fonte editável e as imagens exportadas.

## Como visualizar e testar

```powershell
# Sirva a pasta para o protótipo carregar o CSS compartilhado
python -m http.server 5190
# Wireframe:  http://localhost:5190/DesafioWireframe/wireframe.html
# Protótipo:  http://localhost:5190/melhorando-repos/prototipo/

cd melhorando-repos
npm test        # 15 testes
```
