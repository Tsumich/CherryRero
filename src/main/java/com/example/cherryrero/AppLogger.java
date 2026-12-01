package com.example.cherryrero;

import javafx.application.Platform;
import javafx.scene.control.TextArea;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.logging.*;

public class AppLogger {
    private static final String LOG_FILE_NAME = "player_errors.log";

    private static final File LOG_FILE = new File(PropertiesReader.getConfigDir(), LOG_FILE_NAME);

    private static final Logger logger = Logger.getLogger(AppLogger.class.getName());
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static TextArea uiLogArea;
    private static final StringBuilder sessionLogHistory = new StringBuilder();

    static {
        try {
            FileHandler fileHandler = new FileHandler(LOG_FILE.getAbsolutePath(), true);
            fileHandler.setFormatter(new SimpleFormatter());
            fileHandler.setLevel(Level.WARNING);
            logger.addHandler(fileHandler);
        } catch (IOException e) {
            System.err.println("Не удалось создать файл логов: " + e.getMessage());
        }
    }

    public static void setUiLogArea(TextArea area) {
        uiLogArea = area;
        if (uiLogArea != null) {
            uiLogArea.setText(sessionLogHistory.toString());
        }
    }

    public static void log(String message) {
        String formatted = "[" + LocalTime.now().format(TIME_FMT) + "] " + message + "\n";
        System.out.print("[LOG] " + formatted);
        sessionLogHistory.append(formatted);
        if (uiLogArea != null) {
            Platform.runLater(() -> uiLogArea.appendText(formatted));
        }
    }

    public static void logError(String message, Throwable ex) {
        logger.log(Level.SEVERE, message, ex);
        log("ОШИБКА: " + message);
    }

    public static String getAllLogsText() {
        StringBuilder fullLogs = new StringBuilder();
        fullLogs.append("=== ЛОГИ ТЕКУЩЕЙ СЕССИИ ===\n");
        fullLogs.append(sessionLogHistory.isEmpty() ? "Пока нет действий.\n" : sessionLogHistory.toString());

        // Выводим путь к файлу логов, чтобы было понятно, где он лежит
        fullLogs.append("\n=== ЖУРНАЛ ОШИБОК ИЗ ФАЙЛА (").append(LOG_FILE.getAbsolutePath()).append(") ===\n");

        try {
            Path path = LOG_FILE.toPath();
            if (Files.exists(path)) {
                String fileContent = Files.readString(path);
                fullLogs.append(fileContent.isEmpty() ? "Ошибок не зафиксировано.\n" : fileContent);
            } else {
                fullLogs.append("Файл ошибок еще не создавался.\n");
            }
        } catch (IOException e) {
            fullLogs.append("Не удалось прочитать файл логов: ").append(e.getMessage());
        }
        return fullLogs.toString();
    }
}