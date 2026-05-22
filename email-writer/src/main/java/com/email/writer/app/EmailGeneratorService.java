package com.email.writer.app;


import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.HashMap;
import java.util.Map;

@Service
public class EmailGeneratorService {


    private final WebClient webClient;
    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    public EmailGeneratorService(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }


    public String generateEmailReply(EmailRequest emailRequest) {
// Build the prompt
        String prompt = buildPrompt(emailRequest);

        //  craft a request

        Map<String, Object> requestBody = Map.of(
                "contents", new Object[]{
                        Map.of("parts", new Object[]{
                                Map.of("text", prompt)
                        })
                }
        );


        // Do request and get a response

        String response = webClient.post()
                .uri(geminiApiUrl + "?key=" + geminiApiKey)

                .header("Content-Type", "application/json")
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .block();

        // extract response and return
        return extractResponseContent(response);
    }

    private String extractResponseContent(String response) {
        try{
            ObjectMapper Mapper = new ObjectMapper();
            JsonNode rootNode = Mapper.readTree(response);
            return rootNode.path("candidates")
                    .get(0)
                    .path("content")
                    .path("parts")
                    .get(0)
                    .path("text")
                    .asText()
                    .replace("\n", "");
        }
        catch (Exception e)
        {
            return "Error in extracting response content"+e.getMessage();
        }
       // return response;
    }

    private String buildPrompt (EmailRequest emailRequest)
        {

            StringBuilder prompt = new StringBuilder();
            prompt.append("Write a professional reply to the following email:\n\n");

            if (emailRequest.getEmailContent() != null && emailRequest.getTone().isEmpty()) {
                prompt.append("Use a ").append(emailRequest.getTone()).append(" tone.");
            }

            prompt.append("\n original email :\n").append(emailRequest.getEmailContent());
            return prompt.toString();
        }
    }



