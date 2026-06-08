# AI-Enhanced Service Monitoring Platform

A cloud-native observability and distributed tracing platform built to monitor microservices at scale. This project demonstrates W3C Trace Context propagation, chaotic failure simulation, and full-stack telemetry routing using the LGTM stack (Loki, Grafana, Tempo, Mimir) and OpenTelemetry. 

It includes an event-driven AI incident analyzer that acts as an automated SRE, intercepting Grafana webhooks during simulated production outages to provide real-time, plain-English root cause analysis.

## 🏗 Architecture
* **Applications:** Java Spring Boot 3 microservices natively instrumented with Micrometer.
* **AI Intermediary:** Node.js Express server handling webhook payloads and LLM prompting.
* **Orchestration:** Kubernetes (Minikube) segmented by strict logical namespaces.
* **Log Routing:** Promtail -> Loki
* **Trace Routing:** OpenTelemetry (OTLP) Collector -> Tempo
* **Metrics:** Prometheus
* **Visualization & Alerting:** Grafana 

## 🛠 Prerequisites
Ensure you have the following installed on your machine:
* [Docker Desktop](https://www.docker.com/products/docker-desktop/)
* [Minikube](https://minikube.sigs.k8s.io/docs/start/)
* [kubectl](https://kubernetes.io/docs/tasks/tools/)
* [Helm](https://helm.sh/docs/intro/install/)
* Java 21 & Node.js

---

## 🚀 Initial Setup Instructions (From Scratch)

### 1. Provision the Cluster
Start a Minikube cluster with sufficient resources to run the distributed databases:
```powershell
minikube start --driver=docker --cpus=4 --memory=7168 --disk-size=20g
kubectl create namespace apps
kubectl create namespace monitoring
```

### 2. Build the Application Images
Link your terminal to Minikube's internal Docker daemon to avoid pushing to an external registry:
```powershell
& minikube -p minikube docker-env | Invoke-Expression
```
Compile the JARs and build the Docker images for the services:
```powershell
# Order Service
cd order-service
mvn clean package -DskipTests
docker build -t order-service:latest .

# Payment Service
cd ../payment-service
mvn clean package -DskipTests
docker build -t payment-service:latest .

# AI Incident Analyzer
cd ../incident-analyzer
docker build -t incident-analyzer:latest .
```

### 3. Deploy the Microservices
Return to the root directory and apply the Kubernetes manifests:
```powershell
cd ..
kubectl apply -f kubernetes/microservices-deployment.yaml
kubectl apply -f incident-analyzer/analyzer-deployment.yaml

# Inject 12-Factor App environment variables for proper OTel labeling
kubectl set env deployment/order-service OTEL_SERVICE_NAME=order-service -n apps
kubectl set env deployment/payment-service OTEL_SERVICE_NAME=payment-service -n apps
```

### 4. Deploy the Observability Stack (Helm)
Add the necessary Helm repositories:
```powershell
helm repo add grafana [https://grafana.github.io/helm-charts](https://grafana.github.io/helm-charts)
helm repo add open-telemetry [https://open-telemetry.github.io/opentelemetry-helm-charts](https://open-telemetry.github.io/opentelemetry-helm-charts)
helm repo update
```
Install Tempo, Loki, Promtail, and Grafana:
```powershell
helm install tempo grafana/tempo --namespace monitoring --set persistence.enabled=false
helm install loki grafana/loki-stack --namespace monitoring --set grafana.enabled=true,loki.persistence.enabled=false
```
Install the OpenTelemetry Collector:
```powershell
helm install otel-collector open-telemetry/opentelemetry-collector -f otel-values.yaml --namespace monitoring
```

---

## 🚦 Usage & Traffic Generation

**1. Port-Forward the Application:**
Open a new terminal and expose the Order Service:
```powershell
kubectl port-forward svc/order-service 8080:8080 -n apps
```

**2. Generate Telemetry:**
Simulate user traffic (and intentional chaos/500 errors) using PowerShell:
```powershell
1..10 | ForEach-Object { Invoke-WebRequest -Uri http://localhost:8080/order/create -ErrorAction SilentlyContinue ; Start-Sleep -Milliseconds 500 }
```

**3. View the Dashboards:**
Extract your Grafana Admin Password:
```powershell
kubectl get secret --namespace monitoring grafana -o jsonpath="{.data.admin-password}" | out-string | %{ [System.Text.Encoding]::UTF8.GetString([System.Convert]::FromBase64String($_)) }
```
Port-forward Grafana and navigate to `http://localhost:3000`:
```powershell
kubectl port-forward svc/grafana 3000:80 -n monitoring
```
*Go to **Explore** -> Select **Tempo** as the data source -> Query `order-service` to view the distributed W3C traces.*

---

## 🔄 What Happens When You Restart Your PC?

Kubernetes is declarative. This means when you shut down your PC, Minikube simply goes to sleep. It remembers the exact state of your namespaces, your deployments, and your Helm charts. 

When you turn your PC back on, **you do not need to rebuild the Docker images or reinstall the Helm charts.** 

You only need to run these three commands to wake everything up and reconnect:

**1. Wake up the cluster:**
```powershell
minikube start
```
*(Wait a minute or two for all the pods to automatically spin back up into a `Running` state).*

**2. Reconnect the Application Port:**
```powershell
kubectl port-forward svc/order-service 8080:8080 -n apps
```

**3. Reconnect Grafana:**
```powershell
kubectl port-forward svc/grafana 3000:80 -n monitoring
```
