# Cluster Swarm com Vagrant — DIO Docker

![Cluster Swarm](../../../docs/capas/33-cluster-swarm.png)

Resolução do desafio de projeto **Criando um Cluster Swarm com Vagrant e Docker** da DIO: quatro máquinas virtuais com Docker pré-instalado, provisionadas por um único `Vagrantfile` e unidas num cluster Docker Swarm sem nenhum passo manual.

## Requisitos do desafio

1. Um `Vagrantfile` com 4 máquinas virtuais: `master`, `node01`, `node02` e `node03`.
2. Cada máquina com IP fixo.
3. Docker pré-instalado em todas.
4. `master` como nó **manager** do cluster.
5. As demais incluídas no Swarm como **workers**.

## Estrutura

- [`DesafioSwarm/`](DesafioSwarm/): **primeira entrega, fiel ao passo a passo.**
  - [`Vagrantfile`](DesafioSwarm/Vagrantfile) define as 4 VMs Ubuntu 22.04 numa rede privada.
  - [`docker.sh`](DesafioSwarm/docker.sh) instala o Docker em todas as máquinas.
  - [`master.sh`](DesafioSwarm/master.sh) executa o `docker swarm init` e grava o comando de join na pasta compartilhada `/vagrant`.
  - Os workers executam esse comando gravado e entram no cluster.
- [`melhorando-repos/`](melhorando-repos/): **evolução profissional.** Scripts POSIX idempotentes, Docker pelo repositório apt oficial, token publicado de forma atômica, quantidade de workers configurável, uma stack de demonstração distribuída nos workers e um teste que simula as 4 VMs com `docker:dind` para validar o cluster no CI. Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).

| Máquina | IP | Papel no Swarm |
|---|---|---|
| master | 10.10.10.100 | Manager (Leader) |
| node01 | 10.10.10.101 | Worker |
| node02 | 10.10.10.102 | Worker |
| node03 | 10.10.10.103 | Worker |

## Como executar

Pré-requisitos: [VirtualBox](https://www.virtualbox.org/) e [Vagrant](https://developer.hashicorp.com/vagrant/install).

```powershell
cd DesafioSwarm
vagrant up                      # sobe master primeiro, depois os workers
vagrant ssh master -c "docker node ls"
vagrant destroy -f              # remove as VMs
```

Versão avançada, validada só com Docker:

```powershell
cd melhorando-repos
bash test/simular-cluster.sh    # 4 nós docker:dind, 8 verificações
```

O `docker node ls` deve listar os 4 nós com status `Ready`, e o `master` como `Leader`.

## Por que os workers usam `inline`

O Vagrant valida todos os arquivos `path:` antes de subir a primeira máquina. Nesse momento, o arquivo com o token de join ainda não existe, porque quem o cria é o `master`. Com `inline: "bash /vagrant/join-worker.sh"`, o arquivo só é lido na hora do provisionamento de cada worker, quando o `master` já terminou.
