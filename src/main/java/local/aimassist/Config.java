package local.aimassist;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    public double strength = 8.0; // سنس / قدرت کمک
    public double range = 4.5;    // فاصله (بلاک)
    public double fov = 30.0;     // زاویه (درجه)
    public int side = 0;          // -1 چپ، 0 وسط، 1 راست

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("aimassist.json");
    }

    static Config load() {
        try {
            Config c = new Gson().fromJson(Files.readString(file()), Config.class);
            if (c != null) return c;
        } catch (Exception ignored) {
            // فایل وجود ندارد یا خراب است
        }
        return new Config();
    }

    void save() {
        try {
            Files.writeString(file(), new Gson().toJson(this));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
