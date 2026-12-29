package local.aimassist;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public class AimAssist implements ClientModInitializer {
    private boolean enabled = false;
    private long lastFrame = System.nanoTime();

    private final Config config = Config.load();

    @Override
    public void onInitializeClient() {
        KeyBinding toggle = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Aim Assist", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "Aim Assist"));

        KeyBinding menu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Aim Assist Menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "Aim Assist"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menu.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new ConfigScreen(config));
            }
            while (toggle.wasPressed()) {
                enabled = !enabled;
                if (client.player != null) {
                    client.player.sendMessage(Text.literal("Aim Assist: " + (enabled ? "ON" : "OFF")
                            + (isSingleplayer(client) ? "" : " (singleplayer only)")), true);
                }
            }
        });

        WorldRenderEvents.START.register(context -> aim(MinecraftClient.getInstance()));
    }

    // فقط دنیای تک‌نفره‌ای که به LAN باز نشده
    private static boolean isSingleplayer(MinecraftClient client) {
        return client.getServer() != null && !client.getServer().isRemote();
    }

    // 2 = Auto: حرکت به راست، سمت چپ هدف؛ حرکت به چپ، سمت راست هدف
    private double aimSide(MinecraftClient client) {
        if (config.side != 2) return config.side;
        return Math.signum(client.player.input.movementSideways);
    }

    private void aim(MinecraftClient client) {
        long now = System.nanoTime();
        double seconds = Math.min((now - lastFrame) / 1_000_000_000.0, 0.05);
        lastFrame = now;

        if (!enabled || client.player == null || client.world == null
                || client.currentScreen != null || !isSingleplayer(client)) return;

        Vec3d eye = client.player.getEyePos();
        double best = config.fov;
        float yawDiff = 0, pitchDiff = 0;

        for (Entity e : client.world.getEntities()) {
            // فقط ماب‌های متخاصم
            if (!(e instanceof Monster) || !e.isAlive() || e.isInvisible()) continue;
            if (client.player.distanceTo(e) > config.range || !client.player.canSee(e)) continue;

            Vec3d d = e.getBoundingBox().getCenter().subtract(eye);
            // جابه‌جا کردن نقطه هدف به چپ (-1)، وسط (0) یا راست (1)
            Vec3d right = new Vec3d(-d.z, 0, d.x).normalize();
            d = d.add(right.multiply(aimSide(client) * e.getWidth() * 0.35));
            float yaw = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90f;
            float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
            float dy = MathHelper.wrapDegrees(yaw - client.player.getYaw());
            float dp = pitch - client.player.getPitch();
            double angle = Math.sqrt(dy * dy + dp * dp);

            if (angle < best) {
                best = angle;
                yawDiff = dy;
                pitchDiff = dp;
            }
        }

        float step = (float) (1 - Math.exp(-config.strength * seconds));
        client.player.setYaw(client.player.getYaw() + yawDiff * step);
        client.player.setPitch(MathHelper.clamp(client.player.getPitch() + pitchDiff * step, -90f, 90f));
    }
}
