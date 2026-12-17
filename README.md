# Demo

Needs JDK 17+ and Maven 3.6.3+.

    mvn spring-boot:run
    mvn test

Try (Windows: use curl.exe in PowerShell, or open the GET URLs in a browser):

    curl "http://localhost:8080/api/hello?name=Chethan"
    curl http://localhost:8080/api/items
    curl -X POST http://localhost:8080/api/items -H "Content-Type: application/json" -d '{"name":"pen"}'

The POST example uses bash quoting; on Windows, use Postman.

## Docker Compose

    docker compose up --build        # then http://localhost:8080/api/hello
    docker compose down

## Continuous integration

GitHub Actions runs `mvn verify` on every push and pull request. You can also
start the workflow manually from the Actions tab.

## Kubernetes (Docker Desktop, minikube or kind)

    docker build -t demo:0.0.1 .
    # minikube:  minikube image load demo:0.0.1
    # kind:      kind load docker-image demo:0.0.1
    kubectl apply -f k8s/
    kubectl get pods
    kubectl port-forward svc/demo 8080:80    # then http://localhost:8080/api/hello
    kubectl delete -f k8s/

Health endpoints: /actuator/health/liveness and /actuator/health/readiness

All endpoints are rate-limited per client IP to 100 requests per 60 seconds by
default. Exceeding the limit returns HTTP 429 with a `Retry-After` header. Set
`app.rate-limit.max-requests` and `app.rate-limit.window-ms` to change the limit.
Counters are kept in memory per application instance; deployments with multiple
instances do not share limits.
