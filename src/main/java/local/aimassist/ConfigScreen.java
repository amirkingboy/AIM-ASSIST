package local.aimassist;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.function.DoubleConsumer;

public class ConfigScreen extends Screen {
    private final Config config;

    ConfigScreen(Config config) {
        super(Text.literal("Aim Assist"));
        this.config = config;
    }

    @Override
    protected void init() {
        int x = width / 2 - 100;
        int y = height / 4;
        addSlider(x, y, "Sens", 1, 20, config.strength, v -> config.strength = v);
        addSlider(x, y + 24, "Range", 1, 6, config.range, v -> config.range = v);
        addSlider(x, y + 48, "FOV", 5, 90, config.fov, v -> config.fov = v);
        addDrawableChild(ButtonWidget.builder(sideText(), button -> {
            config.side = config.side >= 2 ? -1 : config.side + 1;
            button.setMessage(sideText());
        }).dimensions(x, y + 72, 200, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close())
                .dimensions(x, y + 108, 200, 20).build());
    }

    private Text sideText() {
        String name = config.side == 2 ? "Auto" : config.side < 0 ? "Left" : config.side > 0 ? "Right" : "Center";
        return Text.literal("Aim point: " + name);
    }

    private void addSlider(int x, int y, String label, double min, double max,
                           double current, DoubleConsumer setter) {
        double start = Math.max(0, Math.min(1, (current - min) / (max - min)));
        addDrawableChild(new SliderWidget(x, y, 200, 20, Text.empty(), start) {
            { updateMessage(); }

            @Override
            protected void updateMessage() {
                setMessage(Text.literal(label + ": " + String.format("%.1f", min + value * (max - min))));
            }

            @Override
            protected void applyValue() {
                setter.accept(min + value * (max - min));
            }
        });
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 4 - 20, 0xFFFFFF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public void removed() {
        config.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
