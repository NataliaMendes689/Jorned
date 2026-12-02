#!/bin/bash
# Instala o Docker em todas as máquinas.
curl -fsSL https://get.docker.com | sh
usermod -aG docker vagrant
