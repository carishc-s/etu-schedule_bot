package ru.etu.schedulebot;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class EtuScheduleClient {

    private static final String SCHEDULE_API_URL =
            "https://digital.etu.ru/api/mobile/schedule?groupNumber=";

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public GroupSchedule fetchSchedule(String groupNumber) {
        if (groupNumber == null || groupNumber.isBlank()) {
            return null;
        }
        String normalizedGroup = groupNumber.trim();
        try {
            String url = SCHEDULE_API_URL + normalizedGroup;
            String jsonResponse = restTemplate.getForObject(url, String.class);
            if (jsonResponse == null || jsonResponse.isBlank()) {
                return null;
            }
            JsonNode root = objectMapper.readTree(jsonResponse);
            JsonNode groupNode = root.path(normalizedGroup);
            if (groupNode.isMissingNode() || groupNode.isNull()) {
                return null;
            }
            return objectMapper.treeToValue(groupNode, GroupSchedule.class);
        } catch (Exception e) {
            return null;
        }
    }
}