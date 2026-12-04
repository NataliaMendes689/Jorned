# Padrões de Projeto com Java — DIO

![Padrões de Projeto](../../../docs/capas/65-padroes-projeto.png)

Resolução do desafio **Explorando Padrões de Projetos na Prática com Java** da DIO, a partir dos laboratórios de referência [`lab-padroes-projeto-java`](https://github.com/digitalinnovationone/lab-padroes-projeto-java) e [`lab-padroes-projeto-spring`](https://github.com/digitalinnovationone/lab-padroes-projeto-spring). Os dados usados são fictícios.

## Desafio proposto

- [x] **Singleton:** versões lazy, eager e lazy holder em Java puro; beans do Spring na API.
- [x] **Strategy:** comportamentos do robô em Java puro; provedores de CEP trocados por perfil na API.
- [x] **Facade:** migração de cliente (CEP + CRM) em Java puro; `ClienteService` na API.
- [x] **Extras na evolução:** Chain of Responsibility, Proxy e Adapter.

## Estrutura

- [`DesafioPadroes/`](DesafioPadroes/) — **Primeira entrega, fiel ao laboratório em Java puro:**
  - `singleton`: `SingletonLazy`, `SingletonEager` e `SingletonLazyHolder`.
  - `strategy`: `Robo` com `ComportamentoNormal`, `ComportamentoDefensivo` e `ComportamentoAgressivo`.
  - `facade`: `Facade` integra os subsistemas `CepApi` e `CrmService`.
  - `Main` imprime o roteiro do laboratório; o CI confere a saída com `grep`.
- [`melhorando-repos/`](melhorando-repos/) — **Evolução com Spring Boot 3.5 e Java 21:** API REST de clientes com endereço buscado pelo CEP.

| Padrão | Onde |
|---|---|
| Singleton | Todos os beans (`ClienteServiceImpl`, `CepComCache`, a cadeia de validação) têm escopo singleton |
| Strategy | `ProvedorCep` com `CepFake` (padrão, offline) e `ViaCepProvedor` (perfil `viacep`) |
| Facade | `ClienteService` esconde validação, consulta de CEP e persistência do controller |
| Chain of Responsibility | `RegraCliente`: formato do CEP → nome e sobrenome → nome único |
| Proxy | `CepComCache` tem a mesma interface e guarda cada consulta de CEP |
| Adapter | `ViaCepProvedor` converte o JSON do ViaCEP para `DadosCep` |

Outros detalhes da evolução:

- Banco H2 em memória e Spring Data JPA; o endereço é salvo uma vez e reaproveitado.
- Erros no formato Problem Details (`application/problem+json`): 400, 404, 409 e 422.
- 13 testes (JUnit 5, MockMvc e `MockRestServiceServer`), sem acesso à internet.
- JaCoCo exige 100% de linhas (121/121) e branches (12/12); só a classe `main` fica de fora.

## Execução

```powershell
cd DesafioPadroes
mvn -B verify
java -cp target/classes one.digitalinnovation.gof.Main

cd ../melhorando-repos
mvn -B verify                                     # 13 testes, 100% de cobertura
java -jar target/padroes-projeto-spring-2.0.0.jar # CEPs fictícios (offline)
java -jar target/padroes-projeto-spring-2.0.0.jar --spring.profiles.active=viacep  # ViaCEP real
```

```powershell
curl -X POST localhost:8080/clientes -H "Content-Type: application/json" -d '{"nome":"Bianca Rocha","cep":"14801-788"}'
curl localhost:8080/clientes
```

CEPs do perfil padrão: `01001000`, `14801788` e `30140071`.

## Obs.

Os slides da apresentação estavam indisponíveis, então o projeto segue o código dos dois laboratórios de referência.
