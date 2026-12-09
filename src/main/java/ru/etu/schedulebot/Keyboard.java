package ru.etu.schedulebot;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardRow;

@Component
public class Keyboard {

    public static final String BTN_NEAR = "Ближайшее занятие";
    public static final String BTN_DAY = "Расписание на день";
    public static final String BTN_TOMORROW = "Расписание на завтра";
    public static final String BTN_WEEK = "Расписание на неделю";
    public static final String BTN_CHANGE_GROUP = "Сменить группу";
    public static final String BTN_BACK = "Назад в меню";

    public static final String DAY_MON = "Понедельник";
    public static final String DAY_TUE = "Вторник";
    public static final String DAY_WED = "Среда";
    public static final String DAY_THU = "Четверг";
    public static final String DAY_FRI = "Пятница";
    public static final String DAY_SAT = "Суббота";

    public static final String WEEK_1 = "Неделя 1";
    public static final String WEEK_2 = "Неделя 2";

    public ReplyKeyboardMarkup createMainMenu() {
        List<KeyboardRow> rows = new ArrayList<>();

        KeyboardRow row1 = new KeyboardRow();
        row1.add(BTN_NEAR);
        row1.add(BTN_DAY);

        KeyboardRow row2 = new KeyboardRow();
        row2.add(BTN_TOMORROW);
        row2.add(BTN_WEEK);

        KeyboardRow row3 = new KeyboardRow();
        row3.add(BTN_CHANGE_GROUP);

        rows.add(row1);
        rows.add(row2);
        rows.add(row3);
        return buildMarkup(rows);
    }

    public ReplyKeyboardMarkup createDaysMenu() {
        List<KeyboardRow> rows = new ArrayList<>();

        KeyboardRow row1 = new KeyboardRow();
        row1.add(DAY_MON);
        row1.add(DAY_TUE);
        row1.add(DAY_WED);

        KeyboardRow row2 = new KeyboardRow();
        row2.add(DAY_THU);
        row2.add(DAY_FRI);
        row2.add(DAY_SAT);

        KeyboardRow row3 = new KeyboardRow();
        row3.add(BTN_BACK);

        rows.add(row1);
        rows.add(row2);
        rows.add(row3);
        return buildMarkup(rows);
    }

    public ReplyKeyboardMarkup createWeekMenu() {
        List<KeyboardRow> rows = new ArrayList<>();

        KeyboardRow row1 = new KeyboardRow();
        row1.add(WEEK_1);
        row1.add(WEEK_2);

        KeyboardRow row2 = new KeyboardRow();
        row2.add(BTN_BACK);

        rows.add(row1);
        rows.add(row2);
        return buildMarkup(rows);
    }

    private ReplyKeyboardMarkup buildMarkup(List<KeyboardRow> rows) {
        ReplyKeyboardMarkup markup = new ReplyKeyboardMarkup();
        markup.setKeyboard(rows);
        markup.setResizeKeyboard(true);
        markup.setOneTimeKeyboard(false);
        return markup;
    }
}