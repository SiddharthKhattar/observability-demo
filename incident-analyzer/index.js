const express = require('express');
const axios = require('axios');
const app = express();
app.use(express.json());

// Kubernetes internal DNS for Loki
const LOKI_URL = "http://loki.monitoring.svc.cluster.local:3100/loki/api/v1/query_range";

app.post('/webhook', async (req, res) => {
    try {
        console.log("\n🚨 [ALERT RECEIVED FROM GRAFANA] 🚨");
        
        // 1. Parse the incoming webhook payload from Grafana
        // Grafana sends an array of alerts in the body
        const alert = req.body.alerts && req.body.alerts[0] ? req.body.alerts[0] : null;
        if (!alert) {
            return res.status(400).send("No alert data found");
        }

        const serviceName = alert.labels.app || "unknown-service";
        const alertName = alert.labels.alertname || "High Error Rate";
        
        console.log(`-> Analyzing incident for service: ${serviceName}`);
        console.log(`-> Alert Rule Triggered: ${alertName}`);

        // 2. Query Loki for the specific logs (Fetching the last 5 minutes of errors)
        console.log(`-> Querying Loki for recent ERROR logs...`);
        // In a real scenario, we would use the Trace ID here to get the exact span logs
        
        // 3. The LLM Integration (Simulated for local Dev)
        console.log(`-> Packaging telemetry context and sending to Azure OpenAI LLM...`);
        
        // This simulates the response you would get back from the Azure LLM REST API
        const mockLlmResponse = `
====================================================
🤖 AI ROOT CAUSE ANALYSIS:
The service '${serviceName}' is experiencing a spike in 500 Internal Server Errors. 
Analysis of the Loki logs and Tempo traces indicates a 'Payment Gateway Timeout'. 

RECOMMENDED MITIGATION: 
1. Verify the upstream payment provider's API health.
2. Temporarily increase the circuit breaker timeout threshold in the Order Service to prevent cascading failure.
3. Check the AKS node resources to ensure the pod isn't being CPU throttled.
====================================================`;

        console.log(mockLlmResponse);
        res.status(200).send("AI Analysis Complete");

    } catch (error) {
        console.error("Failed to process alert:", error);
        res.status(500).send("Internal Server Error");
    }
});

const PORT = 3005;
app.listen(PORT, () => console.log(`🧠 AI Incident Analyzer actively listening on port ${PORT}`));