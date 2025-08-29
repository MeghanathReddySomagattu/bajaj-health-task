package com.example.bajaj_health_task.runner;

import com.example.bajaj_health_task.dto.RegistrationRequest;
import com.example.bajaj_health_task.dto.SolutionRequest;
import com.example.bajaj_health_task.dto.WebhookResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Collections;

@Component
public class ApiTaskRunner implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(ApiTaskRunner.class);
    private final RestTemplate restTemplate;

    public ApiTaskRunner(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @Override
    public void run(String... args) {
        logger.info("Application started. Beginning the API task flow.");

        // Step 1: Generate the webhook + token
        WebhookResponse webhookResponse = generateWebhook();
        if (webhookResponse == null || webhookResponse.getWebhookURL() == null) {
            logger.error("Failed to generate webhook. Halting execution.");
            return;
        }

        // Step 2: Submit the SQL solution
        submitSolution(webhookResponse);

        logger.info("Task flow completed.");
    }

    private WebhookResponse generateWebhook() {
        String url = "https://bfhldevapigw.healthrx.co.in/hiring/generateWebhook/JAVA";

        // API expects: { "name": "...", "regNo": "...", "email": "..." }
        RegistrationRequest requestBody = new RegistrationRequest("John Doe", "REG12347", "john@example.com");

        try {
            logger.info("Sending POST request to generate webhook at: {}", url);

            ResponseEntity<WebhookResponse> response = restTemplate.postForEntity(url, requestBody,
                    WebhookResponse.class);

            if (response.getStatusCode() == HttpStatus.OK) {
                logger.info("Webhook generated successfully!");
                logger.info("Webhook URL: {}", response.getBody().getWebhookURL());
                logger.info("Access Token: {}", response.getBody().getAccessToken());
                return response.getBody();
            } else {
                logger.error("Failed to generate webhook. Status: {}, Body: {}", response.getStatusCode(),
                        response.getBody());
                return null;
            }
        } catch (Exception e) {
            logger.error("An error occurred while generating webhook: ", e);
            return null;
        }
    }

    private void submitSolution(WebhookResponse webhookData) {
        String submissionUrl = webhookData.getWebhookURL();

        // Your SQL query
        String yourSolvedQuery = """
                SELECT
                    e1.EMP_ID,
                    e1.FIRST_NAME,
                    e1."LAST NAME" AS LAST_NAME,
                    d.DEPARTMENT_NAME,
                    COUNT(e2.EMP_ID) AS YOUNGER_EMPLOYEES_COUNT
                FROM
                    EMPLOYEE e1
                JOIN
                    DEPARTMENT d ON e1.DEPARTMENT = d.DEPARTMENT_ID
                LEFT JOIN
                    EMPLOYEE e2 ON e1.DEPARTMENT = e2.DEPARTMENT AND e2.DOB > e1.DOB
                GROUP BY
                    e1.EMP_ID,
                    e1.FIRST_NAME,
                    e1."LAST NAME",
                    d.DEPARTMENT_NAME
                ORDER BY
                    e1.EMP_ID DESC
                """;

        SolutionRequest solutionBody = new SolutionRequest(yourSolvedQuery);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", webhookData.getAccessToken());
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));

        HttpEntity<SolutionRequest> entity = new HttpEntity<>(solutionBody, headers);

        try {
            logger.info("Sending solution to webhook URL: {}", submissionUrl);
            ResponseEntity<String> response = restTemplate.exchange(submissionUrl, HttpMethod.POST, entity,
                    String.class);

            if (response.getStatusCode() == HttpStatus.OK) {
                logger.info("Solution submitted successfully! Response: {}", response.getBody());
            } else {
                logger.error("Failed to submit solution. Status: {}, Body: {}",
                        response.getStatusCode(), response.getBody());
            }
        } catch (Exception e) {
            logger.error("An error occurred during solution submission: ", e);
        }
    }
}
