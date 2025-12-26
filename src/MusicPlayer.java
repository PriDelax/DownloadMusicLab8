import java.io.File;
import java.io.IOException;
import java.util.*;

public class MusicPlayer {
    private final Map<Integer, String> previewMap;
    private final Scanner scanner = new Scanner(System.in);
    private volatile boolean running = true;

    public MusicPlayer(Map<Integer, String> previewMap) {
        this.previewMap = previewMap;
    }

    public void start() {
        System.out.println("\nМузыкальный плеер запущен");
        while (running) {
            List<File> tracks = findAvailableTracks();
            if (tracks.isEmpty()) {
                System.out.println("Нет доступных треков. Проверьте загрузку.");
                pause(2000);
                continue;
            }
            showPlaylist(tracks);
            UserInput(tracks);
        }
        scanner.close();
    }

    private List<File> findAvailableTracks() {
        File dir = new File("music/");
        File[] files = dir.listFiles((d, name) -> name.endsWith(".mp3"));
        if (files == null) return new ArrayList<>();
        List<File> valid = new ArrayList<>();
        for (File f : files) {
            if (f.length() > 1024) { // минимум 1KB
                valid.add(f);
            }
        }
        valid.sort((a, b) -> {
            int numA = extractId(a.getName());
            int numB = extractId(b.getName());
            return Integer.compare(numA, numB);
        });
        return valid;
    }

    private void showPlaylist(List<File> tracks) {
        System.out.println("\n📌 Плейлист:");
        for (int i = 0; i < tracks.size(); i++) {
            File track = tracks.get(i);
            int id = extractId(track.getName());
            String previewStatus = previewMap.containsKey(id) ? "[✓]" : "[✗]";
            long size = track.length();
            String sizeStr = size < 1024 ? size + " B" : size < 1024*1024 ? (size / 1024) + " KB" : String.format("%.1f MB", size / 1024.0 / 1024.0);
            System.out.printf("%d. %s %s [%s]\n", i + 1, track.getName(), previewStatus, sizeStr);
        }
        System.out.println("r - Обновить");
        System.out.println("q - Выход");
    }

    private void UserInput(List<File> tracks) {
        System.out.print("Выберите трек: ");
        String input = scanner.nextLine().trim();
        switch (input.toLowerCase()) {
            case "q":
                running = false;
                break;
            case "r":
                break;
            default:
                try {
                    int index = Integer.parseInt(input) - 1;
                    if (index >= 0 && index < tracks.size()) {
                        playTrack(tracks.get(index));
                    } else {
                        System.out.println("Неверный номер.");
                    }
                } catch (NumberFormatException e) {
                    System.out.println("Введите число или команду.");
                }
                break;
        }
    }

    private void playTrack(File musicFile) {
        int trackId = extractId(musicFile.getName());
        System.out.println("\n▶ Воспроизведение: " + musicFile.getName());
        try {
            ProcessBuilder pb = new ProcessBuilder("cmd", "/c", "start", "\"\"", "\"" + musicFile.getAbsolutePath() + "\"");
            pb.start();
            System.out.println("Файл открыт в системном плеере.");
            showPreviewIfAvailable(trackId);
        } catch (IOException e) {
            System.err.println("Не удалось открыть: " + e.getMessage());
            System.out.println("Откройте вручную: " + musicFile.getAbsolutePath());
        }
        System.out.print("Нажмите Enter для продолжения");
        scanner.nextLine();
    }

    private void showPreviewIfAvailable(int trackId) {
        String previewPath = previewMap.get(trackId);
        if (previewPath != null) {
            File preview = new File(previewPath);
            if (preview.exists() && preview.length() > 0) {
                System.out.print("Показать обложку? (y/n): ");
                if ("y".equalsIgnoreCase(scanner.nextLine())) {
                    try {
                        ProcessBuilder pb = new ProcessBuilder("cmd", "/c", "start", "\"\"", "\"" + preview.getAbsolutePath() + "\"");
                        pb.start();
                        System.out.println("Обложка открыта!");
                    } catch (IOException e) {
                        System.err.println("Не удалось открыть обложку.");
                    }
                }
            } else {
                System.out.println("Обложка не найдена.");
            }
        } else {
            System.out.println("Для этого трека нет обложки.");
        }
    }

    private int extractId(String filename) {
        if (filename.startsWith("music_") && filename.endsWith(".mp3")) {
            try {
                return Integer.parseInt(filename.substring(6, filename.length() - 4));
            } catch (NumberFormatException ignored) {}
        }
        return 0;
    }

    private void pause(int ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
