# Cluster Swarm idempotente e testado — `melhorando-repos`

Evolução da [primeira entrega](../DesafioSwarm/). O cluster é o mesmo, com `master` como manager e os nós `node01` a `node03` como workers. O que muda é a confiabilidade do provisionamento e a forma de comprovar que ele funciona.

```mermaid
flowchart TB
    V["Vagrantfile<br/>WORKERS, VM_MEMORY"] --> D["scripts/docker.sh<br/>repositório apt oficial"]
    D --> M["scripts/swarm-manager.sh<br/>init idempotente"]
    M -->|"token em /vagrant/.swarm<br/>escrita atômica"| W["scripts/swarm-worker.sh<br/>espera o token, join idempotente"]
    W --> S["stack/stack.yml<br/>3 réplicas, 1 por worker"]
    T["test/simular-cluster.sh<br/>4 contêineres docker:dind"] -.->|"roda os mesmos scripts"| M
    T -.-> W
    T -.-> S
```

## Evoluções aplicadas

| Primeira entrega (`DesafioSwarm/`) | Versão avançada (`melhorando-repos/`) |
|---|---|
| `curl get.docker.com \| sh` | Docker instalado pelo repositório apt oficial com chave GPG, sem executar script remoto |
| `vagrant provision` de novo quebra: o `swarm init` falha porque o nó já é manager | Scripts idempotentes: se o nó já está no Swarm, eles mantêm o cluster e só republicam o token |
| Worker roda o join assim que sobe, sem garantia de que o token existe | O worker espera o token com timeout e mensagem clara; o manager grava o token num arquivo temporário e renomeia, então nunca há leitura pela metade |
| IPs e nomes repetidos no código | Lista de nós gerada a partir de `WORKERS` (1 a 9) e `VM_MEMORY`, configuráveis por variável de ambiente |
| Comando de join inteiro, com o token, gravado como script executável | Só o token (`join-token -q`) e o endereço do manager, em `.swarm/` e fora do Git |
| Sem aplicação no cluster | `stack/stack.yml` com 3 réplicas nginx restritas aos workers, uma por nó, com healthcheck, limite de memória e rollback automático |
| Validação só subindo as VMs | `test/simular-cluster.sh` simula as 4 VMs com `docker:dind` na mesma rede e IPs, roda os mesmos scripts e confere 8 itens: falha sem token, 4 nós Ready, master Leader, 3 workers, reprovisionamento sem duplicar, 3/3 réplicas, uma por worker e routing mesh respondendo |
| — | CI com `ruby -c` nos Vagrantfiles, ShellCheck nos scripts e a simulação completa do cluster |

## Como usar

```powershell
# Com VirtualBox e Vagrant
vagrant up
WORKERS=2 vagrant up                         # cluster menor (no PowerShell: $env:WORKERS=2)
vagrant ssh master -c "docker stack deploy -c /vagrant/stack/stack.yml demo"
# http://10.10.10.100:8080 responde pelo routing mesh

# Só com Docker: valida o cluster sem criar VMs
bash test/simular-cluster.sh
```
