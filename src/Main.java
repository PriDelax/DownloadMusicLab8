import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class Main {
    public static void main(String[] args) {
        Map<Integer, String> previewMap = new ConcurrentHashMap<>();
        MusicDownloader downloader = new MusicDownloader(previewMap);
        Thread downloadThread = new Thread(() -> {
            System.out.println("Загрузка музыки и обложек");
            downloader.start();
            System.out.println("Загрузка завершена");
        }, "Downloader");
        downloadThread.start();
        MusicPlayer player = new MusicPlayer(previewMap);
        player.start();
        try {
            downloadThread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}