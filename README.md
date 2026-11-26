# ReUseNet (step 1: gateway + user-service)

1. docker compose -f docker-compose.dev.yml up -d
2. cd user-service && mvn spring-boot:run     (port 8081)
3. cd api-gateway  && mvn spring-boot:run     (port 8080)

Test:
  curl -X POST localhost:8080/api/auth/register -H "Content-Type: application/json" -d '{"username":"asha","password":"secret123","role":"CITIZEN"}'
  curl -X POST localhost:8080/api/auth/login    -H "Content-Type: application/json" -d '{"username":"asha","password":"secret123"}'
  curl -i localhost:8080/api/users/anything     # -> 401 without token

# Step 2: facility-service (port 8084)
  cd facility-service && mvn spring-boot:run     (seeds 3 demo centres)
  TOKEN=<token from login>
  curl -H "Authorization: Bearer $TOKEN" "localhost:8080/api/facilities/available?wasteType=PLASTIC&quantityKg=100"
  curl -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
       -d '{"requestId":"req-1","wasteType":"PLASTIC","quantityKg":150}' localhost:8080/api/facilities/1/reserve
  # same requestId again -> same reservation (idempotent); a second 150 kg with a new id -> 409 Insufficient capacity
  # release (compensation): DELETE localhost:8080/api/facilities/reservations/req-1

# Step 3: waste-service (port 8082) + RabbitMQ
  docker compose -f docker-compose.dev.yml up -d      (now also starts RabbitMQ)
  cd waste-service && mvn spring-boot:run
  # log in as a CITIZEN, then:
  curl -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
       -d '{"wasteType":"PLASTIC","quantityKg":35,"address":"MG Road","latitude":12.97,"longitude":77.59}' \
       localhost:8080/api/waste/requests
  # RabbitMQ UI (localhost:15672): exchange "reusenet.events" appears; the event is routed once Collection Service binds a queue (step 4)
  # Resilience check: stop RabbitMQ, create a request (still 201, published=false), start RabbitMQ, it is re-published within ~10 s.

# Step 4: collection-service (port 8083)
  cd collection-service && mvn spring-boot:run
  Start order: mysql+rabbitmq, user, facility, collection, waste, gateway.

  End-to-end flow:
  1. login as CITIZEN -> POST /api/waste/requests {"wasteType":"PLASTIC","quantityKg":100,...}
  2. within a second Collection consumes the event, calls Facility (sync), reserves a centre
     -> GET /api/waste/requests shows status ALLOCATED (status event came back via RabbitMQ)
  3. register a DRIVER, login, GET /api/collections/pickups, PUT /api/collections/pickups/{id}/accept, then /collected

  Resilience demo (rubric: one service down, others still answer):
  1. stop facility-service (locally: Ctrl+C; in Minikube: kubectl scale deployment facility-service --replicas=0)
  2. POST /api/waste/requests still returns 201, login still works, GET requests still works
  3. the pickup stays PENDING; after 3 failed calls the circuit opens: curl localhost:8083/actuator/health shows circuit breaker "facility" OPEN
  4. start facility-service again -> within ~25 s the pending pickup becomes ALLOCATED automatically

# Step 5: frontend + admin-server
  Admin dashboard:  cd admin-server && mvn spring-boot:run     -> http://localhost:9090
  Frontend:         cd frontend && python3 -m http.server 3000 -> http://localhost:3000
  (config.js holds the gateway URL.) Every service now registers itself with the Admin server.

  Demo logins to create via the Register form: a CITIZEN, a DRIVER, an ADMIN.
  Citizen submits -> status moves CREATED -> ALLOCATED automatically -> driver accepts and collects -> citizen sees COLLECTED.

# Step 6: Docker + Minikube
  1. minikube start --memory=6144 --cpus=4
  2. Point Docker at Minikube so images are built inside it:
       bash/zsh:    eval $(minikube docker-env)
       PowerShell:  & minikube -p minikube docker-env --shell powershell | Invoke-Expression
  3. Build images:   ./build-images.sh     (PowerShell: ./build-images.ps1)
  4. Deploy:         kubectl apply -f k8s/
  5. Watch:          kubectl get pods -w     (first start takes 2-3 minutes; services wait for their DB)
  6. Open:
       frontend:  minikube service frontend --url
       gateway:   minikube service api-gateway --url      (use this for the curl / 401 security demo)
       admin:     kubectl port-forward svc/admin-server 9090:9090   -> http://localhost:9090
       rabbitmq:  kubectl port-forward svc/rabbitmq 15672:15672     -> http://localhost:15672
       k8s UI:    minikube dashboard

  Demos
    scaling:     kubectl scale deployment collection-service --replicas=3
    resilience:  kubectl scale deployment facility-service --replicas=0   (login, waste requests still work; pickup stays PENDING)
                 kubectl scale deployment facility-service --replicas=1   (pending pickups allocate automatically)
    security:    curl -i <gateway-url>/api/waste/requests   -> 401 ; with a login token -> 200
    databases:   kubectl get pods | grep -- -db           (one MySQL pod per service)
    redeploy one service:  docker build -t reusenet/waste-service:1.1 ./waste-service
                           kubectl set image deployment/waste-service waste-service=reusenet/waste-service:1.1
