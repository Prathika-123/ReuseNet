# Run AFTER:  & minikube -p minikube docker-env --shell powershell | Invoke-Expression
$ErrorActionPreference = "Stop"
foreach ($s in "user-service","facility-service","waste-service","collection-service","api-gateway","admin-server","frontend") {
  Write-Host "== building reusenet/${s}:1.0"
  docker build -t "reusenet/${s}:1.0" "./$s"
}
