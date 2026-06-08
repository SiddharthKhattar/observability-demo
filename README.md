# AI-Enhanced Service Monitoring Platform

A cloud-native observability and distributed tracing platform built to monitor microservices at scale. This project demonstrates W3C Trace Context propagation, chaotic failure simulation, and full-stack telemetry routing using the LGTM stack (Loki, Grafana, Tempo, Mimir) and OpenTelemetry. 

It includes an event-driven AI incident analyzer that acts as an automated SRE, intercepting Grafana webhooks during simulated production outages to provide real-time, plain-English root cause analysis.

## 🧠 AI Integration (The "SRE Brain")
To reduce incident triage time without incurring the massive cost and latency of streaming 150GB+ of daily logs directly to an LLM, this platform utilizes an **event-driven Retrieval-Augmented Generation (RAG) architecture**:

1. **Detection:** Grafana monitors Prometheus metrics and triggers an Alertmanager webhook when failure thresholds (e.g., HTTP 500 spikes) are breached.
2. **Interception:** A lightweight Node.js intermediary service catches the webhook payload.
3. **Context Retrieval:** The Node.js service dynamically queries the Loki API, retrieving the exact error logs and stack traces associated with the failing service and W3C Trace ID.
4. **AI Inference:** The exact telemetry context is packaged into a strict prompt and sent to the LLM (Azure OpenAI), forcing the AI to ground its Root Cause Analysis (RCA) purely in the provided logs, preventing hallucinations.
5. **Resolution:** Engineers receive a plain-English mitigation strategy instantly, bypassing manual log parsing.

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
