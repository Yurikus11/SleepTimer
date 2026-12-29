package ua.sleeptimer;

/** Виконання команд із root-правами. Викликати не з головного потоку. */
final class Root {
    static boolean run(String command) {
        try {
            Process p = new ProcessBuilder("su", "-c", command)
                    .redirectErrorStream(true).start();
            java.io.InputStream in = p.getInputStream();
            byte[] buf = new byte[256];
            while (in.read(buf) != -1) { /* вичитуємо вивід */ }
            return p.waitFor() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    /** 223 = KEYCODE_SLEEP */
    static boolean sleep() {
        return run("input keyevent 223");
    }
}
