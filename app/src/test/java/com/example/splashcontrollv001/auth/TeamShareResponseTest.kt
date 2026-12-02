package com.example.splashcontrollv001.auth

import org.junit.Assert.*
import org.junit.Test

class TeamShareResponseTest {
    @Test fun privateHostingGateIsExplainedInsteadOfReportedAsAnOutage() {
        val message = teamShareResponseProblem(401, "text/html; charset=utf-8", "<html><link href=\"/_sites/dispatch-assets/openai-logo.png\"></html>")
        assertNotNull(message)
        assertTrue(message!!.contains("ChatGPT"))
        assertTrue(message.contains("ainda não está ativado"))
    }
    @Test fun redirectToHostingLoginIsNotFollowedOrReportedAsInvalidJson() {
        val message = teamShareResponseProblem(302, "text/html", "", "https://example.test/signin-with-chatgpt?return_to=/api/manage")
        assertTrue(message!!.contains("ChatGPT"))
    }
    @Test fun realApiErrorsRemainAvailableToTheJsonParser() {
        assertNull(teamShareResponseProblem(401, "application/json; charset=utf-8", "{\"error\":\"Inicia sessão na app.\"}"))
        assertNull(teamShareResponseProblem(200, "application/json", "{\"enabled\":false}"))
    }
    @Test fun firewallResponseIsNotMistakenForAWrongPassword() {
        val message = teamShareResponseProblem(403, "application/json", "{\"title\":\"Error 1010: Access denied\"}")
        assertTrue(message!!.contains("alojamento"))
    }
    @Test fun unexpectedHtmlResponseHasADiagnosticMessage() {
        assertTrue(teamShareResponseProblem(503, "text/html", "<h1>Unavailable</h1>")!!.contains("HTTP 503"))
    }
}
