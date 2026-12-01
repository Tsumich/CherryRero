package com.example.cherryrero;

import javazoom.jl.player.Player;
import lombok.Getter;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.List;

public class LocalMusicPlayer {
    private static final String FOLDER_KEY = "last_music_folder";

    private Player jlayerPlayer;
    private Thread playThread;
    private List<File> playlist = new ArrayList<>();
    @Getter
    private int currentIndex = -1;

    public void saveFolderPath(String path) {
        PropertiesReader.writeToProperties(FOLDER_KEY, path);
        AppLogger.log("Выбрана и сохранена папка: " + path);
    }

    public String loadSavedFolderPath() {
        String savedPath = PropertiesReader.readFromProperties(FOLDER_KEY);

        if (savedPath == null || savedPath.isEmpty()) {
            return null;
        }

        AppLogger.log("Загружен сохраненный путь: " + savedPath);
        return savedPath;
    }

    public List<File> loadFolder(File folder) throws LocalAudioException {
        if (folder == null || !folder.exists() || !folder.isDirectory()) {
            LocalAudioException ex = new LocalAudioException("Папка не существует или недоступна: " + folder);
            AppLogger.logError("Папка недоступна", ex);
            throw ex;
        }

        playlist.clear();
        currentIndex = -1;
        File[] files = folder.listFiles((dir, name) -> name.toLowerCase().endsWith(".mp3"));
        if (files != null) {
            for (File f : files) {
                playlist.add(f);
            }
        }

        if (playlist.isEmpty()) {
            LocalAudioException ex = new LocalAudioException("В выбранной папке нет MP3 файлов!");
            AppLogger.log("Предупреждение: В папке нет MP3 файлов");
            throw ex;
        }

        AppLogger.log("Найдено MP3 треков: " + playlist.size());
        return playlist;
    }

    public String playTrackAt(int index) throws LocalAudioException {
        if (playlist.isEmpty() || index < 0 || index >= playlist.size()) {
            throw new LocalAudioException("Трек не найден в списке");
        }
        currentIndex = index;
        File file = playlist.get(index);
        playFile(file);
        return file.getName().replaceFirst("[.][^.]+$", "");
    }

    public String playNext() throws LocalAudioException {
        if (playlist.isEmpty()) {
            return null;
        }
        int nextIndex = (currentIndex + 1) % playlist.size();
        AppLogger.log("Переключение на следующий трек");
        return playTrackAt(nextIndex);
    }

    private void playFile(File file) throws LocalAudioException {
        if (file == null || !file.exists()) {
            LocalAudioException ex = new LocalAudioException("Аудиофайл не найден на устройстве!");
            AppLogger.logError("Файл не найден", ex);
            throw ex;
        }

        stopSilent();

        playThread = new Thread(() -> {
            try (FileInputStream fis = new FileInputStream(file);
                 BufferedInputStream bis = new BufferedInputStream(fis)) {
                AppLogger.log("Играет трек: " + file.getName());
                jlayerPlayer = new Player(bis);
                jlayerPlayer.play();
            } catch (Exception e) {
                AppLogger.logError("Ошибка воспроизведения файла: " + file.getName(), e);
            }
        });
        playThread.setDaemon(true);
        playThread.start();
    }

    public void stop() {
        stopSilent();
        AppLogger.log("Воспроизведение остановлено");
    }

    private void stopSilent() {
        if (jlayerPlayer != null) {
            jlayerPlayer.close();
            jlayerPlayer = null;
        }
        if (playThread != null && playThread.isAlive()) {
            playThread.interrupt();
        }
    }
}