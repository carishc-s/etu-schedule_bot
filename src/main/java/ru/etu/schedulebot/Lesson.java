package ru.etu.schedulebot;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;


@JsonIgnoreProperties(ignoreUnknown = true)
public class Lesson {

    private String name;
    private String subjectType;
    private String teacher;
    private String room;
    private String week;
    private String form;
    private String url;

    @JsonProperty("start_time")
    private String startTime;

    @JsonProperty("end_time")
    private String endTime;

    public String getName() {
        return name;
    }

    public String getSubjectType() {
        return subjectType;
    }

    public String getTeacher() {
        return teacher;
    }

    public String getRoom() {
        return room;
    }

    public String getWeek() {
        return week;
    }

    public String getForm() {
        return form;
    }

    public String getUrl() {
        return url;
    }

    public String getStartTime() {
        return startTime;
    }

    public String getEndTime() {
        return endTime;
    }
    public String formatInfo() {
        StringBuilder sb = new StringBuilder();
        sb.append("• ").append(safe(startTime, "??:??")).append("–").append(safe(endTime, "??:??"));
        if (subjectType != null && !subjectType.isBlank()) {
            sb.append(" [").append(subjectType).append("]");
        }
        sb.append(" ").append(safe(name, "Занятие"));

        if (room != null && !room.isBlank()) {
            sb.append(", ауд. ").append(room);
        } else if ("distant".equalsIgnoreCase(form) || "online".equalsIgnoreCase(form)) {
            sb.append(", дистант");
        }

        if (teacher != null && !teacher.isBlank()) {
            sb.append(" — ").append(teacher);
        }
        if (url != null && !url.isBlank()) {
            sb.append(" (").append(url).append(")");
        }
        return sb.toString();
    }

    private String safe(String value, String fallback) {
        return (value == null || value.isBlank()) ? fallback : value;
    }
}