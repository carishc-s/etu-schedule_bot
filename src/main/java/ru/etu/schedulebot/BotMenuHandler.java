package ru.etu.schedulebot;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboard;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboardRemove;

/**
 * Управляет состоянием диалога и обработкой нажатий кнопок пользователя.
 */
@Component
public class BotMenuHandler {

    /**
     * Ответ обработчика: текст сообщения и клавиатура.
     *
     * @param text     текст ответа
     * @param keyboard клавиатура или {@code null} / {@link ReplyKeyboardRemove}
     */
    public record BotReply(String text, ReplyKeyboard keyboard) { }

    private enum Step {
        WAITING_GROUP,
        MAIN_MENU,
        CHOOSING_DAY,
        CHOOSING_WEEK_FOR_DAY,
        CHOOSING_WEEK_FOR_ALL
    }

    private static class UserSession {
        Step step = Step.WAITING_GROUP;
        String groupNumber;
        String selectedDayCode;
    }

    private final ScheduleService scheduleService;
    private final Keyboard keyboard;
    private final Map<Long, UserSession> sessions = new ConcurrentHashMap<>();

    public BotMenuHandler(ScheduleService scheduleService, Keyboard keyboard) {
        this.scheduleService = scheduleService;
        this.keyboard = keyboard;
    }

    /**
     * Обрабатывает текст сообщения или нажатие кнопки.
     *
     * @param chatId идентификатор чата
     * @param text   текст сообщения
     * @return ответ бота с клавиатурой
     */
    public BotReply handleText(Long chatId, String text) {
        String trimmed = text == null ? "" : text.trim();
        UserSession session = sessions.computeIfAbsent(chatId, id -> new UserSession());

        if ("/start".equals(trimmed) || Keyboard.BTN_CHANGE_GROUP.equals(trimmed)) {
            session.step = Step.WAITING_GROUP;
            session.groupNumber = null;
            session.selectedDayCode = null;
            ReplyKeyboardRemove remove = new ReplyKeyboardRemove();
            remove.setRemoveKeyboard(true);
            return new BotReply("Введите номер учебной группы (например, 5353):", remove);
        }

        if (Keyboard.BTN_BACK.equals(trimmed) && session.groupNumber != null) {
            session.step = Step.MAIN_MENU;
            session.selectedDayCode = null;
            return new BotReply(
                    "Группа " + session.groupNumber + ". Выберите действие:",
                    keyboard.createMainMenu()
            );
        }

        return switch (session.step) {
            case WAITING_GROUP -> handleWaitingGroup(session, trimmed);
            case CHOOSING_DAY -> handleChoosingDay(session, trimmed);
            case CHOOSING_WEEK_FOR_DAY -> handleChoosingWeekForDay(session, trimmed);
            case CHOOSING_WEEK_FOR_ALL -> handleChoosingWeekForAll(session, trimmed);
            case MAIN_MENU -> handleMainMenu(session, trimmed);
        };
    }

    private BotReply handleWaitingGroup(UserSession session, String text) {
        if (!text.matches("\\d{4}")) {
            ReplyKeyboardRemove remove = new ReplyKeyboardRemove();
            remove.setRemoveKeyboard(true);
            return new BotReply(
                    "Введите номер группы (например, 5353):",
                    remove
            );
        }
        session.groupNumber = text;
        session.step = Step.MAIN_MENU;
        return new BotReply(
                "Вы выбрали группу " + session.groupNumber + ". Выберите действие:",
                keyboard.createMainMenu()
        );
    }

    private BotReply handleChoosingDay(UserSession session, String text) {
        String dayCode = mapDayButtonToCode(text);
        if (dayCode == null) {
            return new BotReply("Выберите день недели на клавиатуре:", keyboard.createDaysMenu());
        }
        session.selectedDayCode = dayCode;
        session.step = Step.CHOOSING_WEEK_FOR_DAY;
        return new BotReply("Выберите неделю:", keyboard.createWeekMenu());
    }

    private BotReply handleChoosingWeekForDay(UserSession session, String text) {
        String weekNumber = mapWeekButtonToCode(text);
        if (weekNumber == null || session.selectedDayCode == null) {
            return new BotReply("Выберите неделю на клавиатуре:", keyboard.createWeekMenu());
        }
        String answer = scheduleService.getDaySchedule(
                session.groupNumber,
                session.selectedDayCode,
                weekNumber
        );
        session.selectedDayCode = null;
        session.step = Step.MAIN_MENU;
        return new BotReply(answer, keyboard.createMainMenu());
    }

    private BotReply handleChoosingWeekForAll(UserSession session, String text) {
        String weekNumber = mapWeekButtonToCode(text);
        if (weekNumber == null) {
            return new BotReply("Выберите неделю на клавиатуре:", keyboard.createWeekMenu());
        }
        String answer = scheduleService.getWeekSchedule(session.groupNumber, weekNumber);
        session.step = Step.MAIN_MENU;
        return new BotReply(answer, keyboard.createMainMenu());
    }

    private BotReply handleMainMenu(UserSession session, String text) {
        return switch (text) {
            case Keyboard.BTN_NEAR -> new BotReply(
                    scheduleService.getNearLesson(session.groupNumber),
                    keyboard.createMainMenu()
            );
            case Keyboard.BTN_DAY -> {
                session.step = Step.CHOOSING_DAY;
                yield new BotReply("Выберите день недели:", keyboard.createDaysMenu());
            }
            case Keyboard.BTN_TOMORROW -> new BotReply(
                    scheduleService.getTomorrowSchedule(session.groupNumber),
                    keyboard.createMainMenu()
            );
            case Keyboard.BTN_WEEK -> {
                session.step = Step.CHOOSING_WEEK_FOR_ALL;
                yield new BotReply("Выберите неделю:", keyboard.createWeekMenu());
            }
            default -> new BotReply(
                    "Используйте кнопки меню (текущая группа: " + session.groupNumber + "):",
                    keyboard.createMainMenu()
            );
        };
    }

    private String mapDayButtonToCode(String label) {
        return switch (label) {
            case Keyboard.DAY_MON -> "monday";
            case Keyboard.DAY_TUE -> "tuesday";
            case Keyboard.DAY_WED -> "wednesday";
            case Keyboard.DAY_THU -> "thursday";
            case Keyboard.DAY_FRI -> "friday";
            case Keyboard.DAY_SAT -> "saturday";
            default -> null;
        };
    }

    private String mapWeekButtonToCode(String label) {
        return switch (label) {
            case Keyboard.WEEK_1 -> "1";
            case Keyboard.WEEK_2 -> "2";
            default -> null;
        };
    }
}