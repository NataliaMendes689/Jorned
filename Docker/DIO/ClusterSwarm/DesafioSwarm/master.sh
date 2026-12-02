#!/bin/bash
# Inicia o Swarm no master e grava o comando de join na pasta compartilhada /vagrant.
docker swarm init --advertise-addr=10.10.10.100
docker swarm join-token worker | grep docker > /vagrant/join-worker.sh
