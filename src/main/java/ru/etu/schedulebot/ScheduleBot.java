package ru.etu.schedulebot;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboard;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

@Service
public class ScheduleBot extends TelegramLongPollingBot {

    private final String botName;
    private final String botToken;
    private final BotMenuHandler menuHandler;

    public ScheduleBot(
            @Value("${telegram.token}") String botToken,
            @Value("${telegram.botName}") String botName,
            BotMenuHandler menuHandler) {
        this.botToken = botToken;
        this.botName = botName;
        this.menuHandler = menuHandler;
    }

    @Override
    public String getBotUsername() {
        return botName;
    }

    @Override
    public String getBotToken() {
        return botToken;
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (!update.hasMessage()) {
            return;
        }
        Message message = update.getMessage();
        Long chatId = message.getChatId();

        if (!message.hasText()) {
            sendMessage(chatId, "Пожалуйста, отправьте текстовое сообщение или выберите кнопку.", null);
            return;
        }

        BotMenuHandler.BotReply reply = menuHandler.handleText(chatId, message.getText());
        sendMessage(chatId, reply.text(), reply.keyboard());
    }

    private void sendMessage(Long chatId, String text, ReplyKeyboard keyboard) {
        SendMessage message = new SendMessage();
        message.setChatId(chatId.toString());
        message.setText(text);
        if (keyboard != null) {
            message.setReplyMarkup(keyboard);
        }
        try {
            execute(message);
        } catch (TelegramApiException e) {
            throw new IllegalStateException("Не удалось отправить сообщение в Telegram", e);
        }
    }
}