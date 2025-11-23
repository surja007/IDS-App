package com.ids.backend.services

import com.ids.shared.models.ChatbotRequest
import com.ids.shared.models.ChatbotResponse
import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.serialization.json.*

class ChatbotService {
    private val client = HttpClient(CIO) {
        install(io.ktor.client.plugins.contentnegotiation.ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
            })
        }
    }
    private val geminiApiKey = System.getenv("GEMINI_API_KEY") 
        ?: System.getProperty("GEMINI_API_KEY") 
        ?: ""
    
    suspend fun processQuery(request: ChatbotRequest): ChatbotResponse {
        if (geminiApiKey.isEmpty()) {
            return getLocalResponse(request.message)
        }
        
        return try {
            getGeminiResponse(request)
        } catch (e: Exception) {
            getLocalResponse(request.message)
        }
    }
    
    private suspend fun getGeminiResponse(request: ChatbotRequest): ChatbotResponse {
        val prompt = buildPrompt(request)
        
        return try {
            val response = client.post("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash-exp:generateContent?key=$geminiApiKey") {
                contentType(ContentType.Application.Json)
                setBody(buildJsonRequest(prompt))
            }
            
            val responseText = response.bodyAsText()
            val jsonResponse = Json { ignoreUnknownKeys = true }.parseToJsonElement(responseText).jsonObject
            val text = jsonResponse["candidates"]?.jsonArray?.get(0)
                ?.jsonObject?.get("content")
                ?.jsonObject?.get("parts")?.jsonArray?.get(0)
                ?.jsonObject?.get("text")?.jsonPrimitive?.content
                ?: "Unable to process request"
            
            ChatbotResponse(
                response = text,
                suggestions = generateSuggestions(request.message)
            )
        } catch (e: Exception) {
            println("Gemini API Error: ${e.message}")
            getLocalResponse(request.message)
        }
    }
    
    private fun buildJsonRequest(prompt: String): String {
        val escapedPrompt = prompt.replace("\"", "\\\"").replace("\n", "\\n")
        return """
            {
                "contents": [{
                    "parts": [{
                        "text": "$escapedPrompt"
                    }]
                }]
            }
        """.trimIndent()
    }
    
    private fun buildPrompt(request: ChatbotRequest): String {
        val context = request.context ?: ""
        return """
            You are an AI security assistant for an Intrusion Detection System (IDS).
            Help users understand security threats, attack types, and mitigation strategies.
            
            Context: $context
            
            User Question: ${request.message}
            
            Provide a clear, concise, and actionable response focused on cybersecurity.
        """.trimIndent()
    }
    
    private fun getLocalResponse(message: String): ChatbotResponse {
        val lowerMessage = message.lowercase()
        
        val response = when {
            "ddos" in lowerMessage -> {
                """
                DDoS (Distributed Denial of Service) Attack:
                
                Description: Overwhelms a target system with massive traffic from multiple sources.
                
                Detection Signs:
                - Sudden spike in traffic
                - High packet count from multiple IPs
                - Network slowdown or unavailability
                
                Mitigation:
                1. Enable rate limiting
                2. Use traffic filtering
                3. Deploy DDoS protection services (Cloudflare, AWS Shield)
                4. Block attacking IPs
                5. Scale infrastructure
                """.trimIndent()
            }
            "brute force" in lowerMessage || "bruteforce" in lowerMessage -> {
                """
                Brute Force Attack:
                
                Description: Attempts to gain access by trying multiple password combinations.
                
                Detection Signs:
                - Multiple failed login attempts
                - Connections to SSH (22), Telnet (23), RDP (3389)
                - Same source IP with different credentials
                
                Mitigation:
                1. Implement account lockout policies
                2. Use strong password requirements
                3. Enable multi-factor authentication (MFA)
                4. Deploy fail2ban or similar tools
                5. Monitor authentication logs
                """.trimIndent()
            }
            "sql injection" in lowerMessage || "sqli" in lowerMessage -> {
                """
                SQL Injection Attack:
                
                Description: Injects malicious SQL code to manipulate database queries.
                
                Detection Signs:
                - Unusual SQL keywords in requests
                - Special characters (', ", --, ;)
                - Database error messages
                
                Mitigation:
                1. Use parameterized queries/prepared statements
                2. Input validation and sanitization
                3. Implement Web Application Firewall (WAF)
                4. Principle of least privilege for DB accounts
                5. Regular security audits
                """.trimIndent()
            }
            "port scan" in lowerMessage || "scanning" in lowerMessage -> {
                """
                Port Scanning Attack:
                
                Description: Probes network ports to identify open services and vulnerabilities.
                
                Detection Signs:
                - Sequential connection attempts to multiple ports
                - Small packet sizes
                - Short connection durations
                - SYN packets without completion
                
                Mitigation:
                1. Use firewall to block unnecessary ports
                2. Implement intrusion prevention system (IPS)
                3. Enable port knocking
                4. Monitor network traffic patterns
                5. Use honeypots to detect scanners
                """.trimIndent()
            }
            "malware" in lowerMessage -> {
                """
                Malware Detection & Prevention:
                
                Types: Viruses, Trojans, Ransomware, Spyware, Worms
                
                Detection Signs:
                - Unusual network traffic patterns
                - Connections to known malicious IPs
                - Unexpected file modifications
                - High CPU/memory usage
                
                Mitigation:
                1. Keep antivirus software updated
                2. Regular system patching
                3. Email filtering and scanning
                4. User awareness training
                5. Network segmentation
                6. Backup critical data regularly
                """.trimIndent()
            }
            "mitigation" in lowerMessage || "prevent" in lowerMessage -> {
                """
                General Security Mitigation Strategies:
                
                1. Network Level:
                   - Firewall configuration
                   - Network segmentation
                   - VPN for remote access
                   - IDS/IPS deployment
                
                2. Application Level:
                   - Input validation
                   - Secure coding practices
                   - Regular updates and patches
                   - WAF implementation
                
                3. System Level:
                   - Strong authentication
                   - Principle of least privilege
                   - Regular security audits
                   - Logging and monitoring
                
                4. User Level:
                   - Security awareness training
                   - Strong password policies
                   - Multi-factor authentication
                   - Phishing awareness
                """.trimIndent()
            }
            "model" in lowerMessage || "accuracy" in lowerMessage -> {
                """
                IDS Machine Learning Models:
                
                1. Random Forest:
                   - Ensemble learning method
                   - High accuracy for classification
                   - Handles non-linear patterns well
                   - Less prone to overfitting
                
                2. Support Vector Machine (SVM):
                   - Effective for binary classification
                   - Works well with high-dimensional data
                   - Good generalization capability
                
                3. Deep Neural Network (DNN):
                   - Learns complex patterns
                   - Best for large datasets
                   - Requires more training time
                   - Highest accuracy potential
                
                Key Metrics:
                - Accuracy: Overall correctness
                - Precision: True positive rate
                - Recall: Detection rate
                - F1 Score: Balance of precision/recall
                - False Positive Rate: False alarms
                """.trimIndent()
            }
            else -> {
                """
                I'm your IDS security assistant. I can help with:
                
                - Explaining attack types (DDoS, Brute Force, SQL Injection, etc.)
                - Providing mitigation strategies
                - Understanding ML models and metrics
                - Security best practices
                - Threat analysis and response
                
                Ask me about specific attacks, security concepts, or how to respond to threats!
                """.trimIndent()
            }
        }
        
        return ChatbotResponse(
            response = response,
            suggestions = generateSuggestions(message)
        )
    }
    
    private fun generateSuggestions(message: String): List<String> {
        return listOf(
            "What is a DDoS attack?",
            "How to prevent brute force attacks?",
            "Explain SQL injection mitigation",
            "What are the ML model metrics?",
            "How to respond to detected threats?"
        )
    }
}
