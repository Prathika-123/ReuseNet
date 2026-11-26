#!/usr/bin/env bash
# Run AFTER:  eval $(minikube docker-env)   so images are built inside Minikube.
set -e
for s in user-service facility-service waste-service collection-service api-gateway admin-server frontend; do
  echo "== building reusenet/$s:1.0"
  docker build -t reusenet/$s:1.0 ./$s
done
