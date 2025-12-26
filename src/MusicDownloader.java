import java.io.*;
import java.net.URL;
import java.nio.channels.Channels;
import java.nio.channels.ReadableByteChannel;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class MusicDownloader {
    private static final String INPUT_FILE = "inFile.txt";
    private static final String MUSIC_DIR = "music/";
    private static final String PREVIEW_DIR = "preview/";
    private static final int MAX_THREADS = 5;
    private final ExecutorService executor = Executors.newFixedThreadPool(MAX_THREADS);
    private final Map<Integer, String> trackPreviewMap;
    private final AtomicInteger musicCount = new AtomicInteger(0);
    private final AtomicInteger previewCount = new AtomicInteger(0);
    public MusicDownloader(Map<Integer, String> sharedPreviewMap) {
        this.trackPreviewMap = sharedPreviewMap;
    }

    public void start() {
        // Создаем папки
        new File(MUSIC_DIR).mkdirs();
        new File(PREVIEW_DIR).mkdirs();
        try {
            List<String> lines = Files.readAllLines(Paths.get(INPUT_FILE));
            List<String> musicUrls = new ArrayList<>();
            List<String> previewUrls = new ArrayList<>();

            for (String line : lines) {
                if (line.trim().isEmpty()) continue;
                if (line.contains(".mp3")) {
                    musicUrls.add(line);
                } else if (isImage(line)) {
                    previewUrls.add(line);
                }
            }
            CountDownLatch latch = new CountDownLatch(musicUrls.size() * 2); // аудио + обложка
            for (int i = 0; i < musicUrls.size(); i++) {
                int id = i + 1;
                String musicUrl = musicUrls.get(i);
                String previewUrl = i < previewUrls.size() ? previewUrls.get(i) : null;
                downloadMusic(id, musicUrl, latch);
                if (previewUrl != null) {
                    downloadPreview(id, previewUrl, latch);
                }
            }
            latch.await(); // Ждем завершения всех загрузок
            System.out.printf("\nЗагрузка завершена:\nАудио: %d\nОбложки: %d\n", musicCount.get(), previewCount.get());
        } catch (Exception e) {
            System.err.println("Ошибка загрузки: " + e.getMessage());
        } finally {
            executor.shutdown();
        }
    }

    private void downloadMusic(int id, String url, CountDownLatch latch) {
        executor.submit(() -> {
            try {
                String fileName = MUSIC_DIR + "music_" + id + ".mp3";
                downloadFile(url, fileName);
                musicCount.incrementAndGet();
                System.out.println("Музыка загружена: music_" + id + ".mp3");
            } catch (IOException e) {
                System.err.println("Ошибка загрузки музыки: " + e.getMessage());
            } finally {
                latch.countDown();
            }
        });
    }

    private void downloadPreview(int id, String url, CountDownLatch latch) {
        executor.submit(() -> {
            try {
                String ext = getFileExtension(url);
                String fileName = PREVIEW_DIR + "preview_" + id + ext;
                File file = new File(fileName);
                if (file.exists()) {
                    System.out.println("Обложка уже существует: " + fileName);
                    trackPreviewMap.put(id, fileName); // всё равно добавляем в карту
                    previewCount.incrementAndGet();
                    latch.countDown();
                    return;
                }
                downloadFile(url, fileName);
                trackPreviewMap.put(id, fileName);
                previewCount.incrementAndGet();
                System.out.println("Обложка загружена: preview_" + id + ext);
            } catch (IOException e) {
                System.err.println("Ошибка загрузки обложки: " + e.getMessage());
                trackPreviewMap.remove(id);
            } finally {
                latch.countDown();
            }
        });
    }

    private void downloadFile(String urlString, String localPath) throws IOException {
        URL url = new URL(urlString);
        try (ReadableByteChannel rbc = Channels.newChannel(url.openStream()); FileOutputStream fos = new FileOutputStream(localPath)) {
            fos.getChannel().transferFrom(rbc, 0, Long.MAX_VALUE);
        }
    }

    private boolean isImage(String url) {
        return url.matches(".*\\.(jpg|jpeg|png|gif)$");
    }

    private String getFileExtension(String url) {
        String lower = url.toLowerCase();
        if (lower.endsWith(".png")) return ".png";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return ".jpg";
        if (lower.endsWith(".gif")) return ".gif";
        return ".jpg";
    }
}