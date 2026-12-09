package ru.etu.schedulebot;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class ScheduleService {

    private static final ZoneId SPB_ZONE = ZoneId.of("Europe/Moscow");
    private static final Comparator<Lesson> BY_START_TIME =
            Comparator.comparing(lesson -> parseTimeSafe(lesson.getStartTime(), LocalTime.MIDNIGHT));

    private final EtuScheduleClient apiClient;

    public ScheduleService(EtuScheduleClient apiClient) {
        this.apiClient = apiClient;
    }

    public String getNearLesson(String groupNumber) {
        GroupSchedule schedule = apiClient.fetchSchedule(groupNumber);
        if (schedule == null || schedule.getDays() == null) {
            return "Не удалось получить расписание для группы " + groupNumber + ".";
        }

        LocalDate today = LocalDate.now(SPB_ZONE);
        LocalTime now = LocalTime.now(SPB_ZONE);

        for (int offset = 0; offset <= 7; offset++) {
            LocalDate checkDate = today.plusDays(offset);
            if (checkDate.getDayOfWeek() == DayOfWeek.SUNDAY) {
                continue;
            }
            String dayIndex = String.valueOf(checkDate.getDayOfWeek().getValue() - 1);
            String weekNumber = resolveWeekParity(checkDate);

            DaySchedule day = schedule.getDays().get(dayIndex);
            if (day == null || day.getLessons() == null) {
                continue;
            }

            List<Lesson> lessons = filterAndSortLessons(day.getLessons(), weekNumber);
            for (Lesson lesson : lessons) {
                LocalTime endTime = parseTimeSafe(lesson.getEndTime(), LocalTime.MAX);
                if (offset > 0 || !endTime.isBefore(now)) {
                    String prefix = offset == 0
                            ? "Ближайшее занятие для группы " + groupNumber + " (" + formatWeekTitle(weekNumber) + "):\n\n"
                            : "Ближайшее занятие для группы " + groupNumber + " (" + day.getName()
                            + ", " + formatWeekTitle(weekNumber) + "):\n\n";
                    return prefix + lesson.formatInfo();
                }
            }
        }
        return "Ближайших занятий для группы " + groupNumber + " не найдено.";
    }

    public String getDaySchedule(String groupNumber, String dayCode, String weekNumber) {
        GroupSchedule schedule = apiClient.fetchSchedule(groupNumber);
        if (schedule == null || schedule.getDays() == null) {
            return "Не удалось получить расписание для группы " + groupNumber + ".";
        }

        String dayIndex = mapDayCodeToIndex(dayCode);
        if (dayIndex == null) {
            return "Неизвестный день недели: " + dayCode;
        }

        DaySchedule day = schedule.getDays().get(dayIndex);
        String dayTitle = (day != null && day.getName() != null && !day.getName().isBlank())
                ? day.getName()
                : dayCode.toUpperCase(Locale.ROOT);

        if (day == null || day.getLessons() == null || day.getLessons().isEmpty()) {
            return "Группа " + groupNumber + " — " + dayTitle
                    + " (" + formatWeekTitle(weekNumber) + "):\nЗанятий нет.";
        }

        List<Lesson> filtered = filterAndSortLessons(day.getLessons(), weekNumber);
        if (filtered.isEmpty()) {
            return "Группа " + groupNumber + " — " + dayTitle
                    + " (" + formatWeekTitle(weekNumber) + "):\nЗанятий нет.";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Группа ").append(groupNumber)
                .append(" — ").append(dayTitle)
                .append(" (").append(formatWeekTitle(weekNumber)).append("):\n\n");
        for (Lesson lesson : filtered) {
            sb.append(lesson.formatInfo()).append("\n");
        }
        return sb.toString().trim();
    }

    public String getTomorrowSchedule(String groupNumber) {
        LocalDate tomorrow = LocalDate.now(SPB_ZONE).plusDays(1);
        if (tomorrow.getDayOfWeek() == DayOfWeek.SUNDAY) {
            tomorrow = tomorrow.plusDays(1);
        }
        String dayCode = tomorrow.getDayOfWeek().name().toLowerCase(Locale.ROOT);
        String weekNumber = resolveWeekParity(tomorrow);
        return getDaySchedule(groupNumber, dayCode, weekNumber);
    }


    public String getWeekSchedule(String groupNumber, String weekNumber) {
        GroupSchedule schedule = apiClient.fetchSchedule(groupNumber);
        if (schedule == null || schedule.getDays() == null) {
            return "Не удалось получить расписание для группы " + groupNumber + ".";
        }

        Map<String, DaySchedule> days = schedule.getDays();
        StringBuilder sb = new StringBuilder();
        sb.append("Расписание группы ").append(groupNumber)
                .append(" (").append(formatWeekTitle(weekNumber)).append("):\n\n");

        boolean hasAnyLesson = false;
        for (int i = 0; i <= 5; i++) {
            DaySchedule day = days.get(String.valueOf(i));
            if (day == null || day.getLessons() == null) {
                continue;
            }
            List<Lesson> lessons = filterAndSortLessons(day.getLessons(), weekNumber);
            if (!lessons.isEmpty()) {
                hasAnyLesson = true;
                String dayTitle = (day.getName() != null && !day.getName().isBlank())
                        ? day.getName()
                        : "День " + (i + 1);
                sb.append(dayTitle).append(":\n");
                for (Lesson lesson : lessons) {
                    sb.append(lesson.formatInfo()).append("\n");
                }
                sb.append("\n");
            }
        }

        if (!hasAnyLesson) {
            return "Занятий для группы " + groupNumber
                    + " (" + formatWeekTitle(weekNumber) + ") не найдено.";
        }
        return sb.toString().trim();
    }

    private List<Lesson> filterAndSortLessons(List<Lesson> lessons, String weekNumber) {
        List<Lesson> result = new ArrayList<>();
        for (Lesson lesson : lessons) {
            String lessonWeek = lesson.getWeek() == null ? "" : lesson.getWeek().trim();
            if (lessonWeek.isEmpty() || "all".equalsIgnoreCase(lessonWeek) || weekNumber.equals(lessonWeek)) {
                result.add(lesson);
            }
        }
        result.sort(BY_START_TIME);
        return result;
    }

    private String resolveWeekParity(LocalDate date) {
        LocalDate semesterStart = resolveAcademicYearStart(date);
        long weeksBetween = ChronoUnit.WEEKS.between(semesterStart, date);
        long academicWeekNumber = weeksBetween + 1;
        return (academicWeekNumber % 2 != 0) ? "1" : "2";
    }

    private LocalDate resolveAcademicYearStart(LocalDate date) {
        int academicYear = (date.getMonthValue() >= 9)
                ? date.getYear()
                : date.getYear() - 1;
        LocalDate septemberFirst = LocalDate.of(academicYear, 9, 1);
        return septemberFirst.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    private String formatWeekTitle(String weekNumber) {
        return switch (weekNumber) {
            case "1" -> "Неделя 1";
            case "2" -> "Неделя 2";
            default -> "Неделя " + weekNumber;
        };
    }

    private String mapDayCodeToIndex(String dayCode) {
        return switch (dayCode.trim().toLowerCase(Locale.ROOT)) {
            case "monday" -> "0";
            case "tuesday" -> "1";
            case "wednesday" -> "2";
            case "thursday" -> "3";
            case "friday" -> "4";
            case "saturday" -> "5";
            default -> null;
        };
    }

    private static LocalTime parseTimeSafe(String raw, LocalTime fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return LocalTime.parse(raw.trim());
        } catch (Exception e) {
            return fallback;
        }
    }
}