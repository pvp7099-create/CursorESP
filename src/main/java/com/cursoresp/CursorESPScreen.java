package com.cursoresp;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.util.function.Consumer;
import java.util.function.Function;

public class CursorESPScreen extends Screen {
    private static final int W = 300;
    private static final int CELLS = 48, CELL = 2, SV = CELLS * CELL; // 96px square
    private static final int[] PRESETS = {
            0xFFFFFF, 0x000000, 0xFF0000, 0x00FF00, 0x0000FF,
            0x8000FF, 0xFF69B4, 0xFFFF00, 0xFF8000, 0x00FFFF};

    private final Screen parent;
    private final CursorESPConfig cfg = CursorESPConfig.get();

    private float hue, sat, val;
    private boolean updating;
    private int drag; // 0 none, 1 SV square, 2 hue bar

    private int left, top, pickerY;
    private ButtonWidget toggle;
    private TextFieldWidget hexField;
    private Slider sr, sg, sb;

    public CursorESPScreen(Screen parent) {
        super(Text.literal("CursorESP Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        left = width / 2 - W / 2;
        top = Math.max(8, height / 2 - 135);
        pickerY = top + 120;

        toggle = addDrawableChild(ButtonWidget.builder(toggleText(), b -> {
            cfg.enabled = !cfg.enabled;
            b.setMessage(toggleText());
        }).dimensions(left, top + 18, W, 20).build());

        addDrawableChild(new Slider(left, top + 42, W, 20, (cfg.thickness - 1) / 7.0,
                v -> Text.literal(String.format("Thickness: %.1f", 1 + v * 7)),
                v -> cfg.thickness = (float) (1 + v * 7)));
        addDrawableChild(new Slider(left, top + 66, W, 20, (cfg.size - 0.5) / 2.0,
                v -> Text.literal(String.format("Size: %.2fx", 0.5 + v * 2)),
                v -> cfg.size = (float) (0.5 + v * 2)));
        addDrawableChild(new Slider(left, top + 90, W, 20, cfg.animationSpeed / 5.0,
                v -> Text.literal(String.format("Animation speed: %.1f", v * 5)),
                v -> cfg.animationSpeed = (float) (v * 5)));

        int rx = left + SV + 28, rw = W - (SV + 28);
        hexField = new TextFieldWidget(textRenderer, rx, pickerY + 28, 80, 18, Text.literal("HEX"));
        hexField.setMaxLength(7);
        hexField.setChangedListener(s -> {
            if (updating) return;
            String h = s.startsWith("#") ? s.substring(1) : s;
            if (h.length() == 6) {
                try { setColor(Integer.parseInt(h, 16), false); } catch (NumberFormatException ignored) {}
            }
        });
        addDrawableChild(hexField);

        sr = addDrawableChild(new Slider(rx, pickerY + 50, rw, 14, 0, v -> Text.literal("R: " + (int) Math.round(v * 255)), v -> rgbChanged()));
        sg = addDrawableChild(new Slider(rx, pickerY + 66, rw, 14, 0, v -> Text.literal("G: " + (int) Math.round(v * 255)), v -> rgbChanged()));
        sb = addDrawableChild(new Slider(rx, pickerY + 82, rw, 14, 0, v -> Text.literal("B: " + (int) Math.round(v * 255)), v -> rgbChanged()));

        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close())
                .dimensions(left, pickerY + 124, W, 20).build());

        setColor(cfg.rgb(), false);
    }

    private Text toggleText() {
        return Text.literal("ESP: " + (cfg.enabled ? "ON" : "OFF"));
    }

    private void rgbChanged() {
        if (updating || sr == null || sb == null) return;
        int r = (int) Math.round(sr.value() * 255), g = (int) Math.round(sg.value() * 255), b = (int) Math.round(sb.value() * 255);
        setColor((r << 16) | (g << 8) | b, false);
    }

    /** fromPicker = true keeps current hue/sat/val (avoids hue loss on grey/black). */
    private void setColor(int rgb, boolean fromPicker) {
        updating = true;
        cfg.setRgb(rgb);
        if (!fromPicker) {
            float[] hsv = rgbToHsv(rgb);
            if (hsv[1] > 0 && hsv[2] > 0) hue = hsv[0];
            sat = hsv[1];
            val = hsv[2];
        }
        if (hexField != null && !hexField.isFocused()) hexField.setText(cfg.color);
        else if (hexField != null && fromPicker) hexField.setText(cfg.color);
        if (sr != null) {
            sr.set(((rgb >> 16) & 0xFF) / 255.0);
            sg.set(((rgb >> 8) & 0xFF) / 255.0);
            sb.set((rgb & 0xFF) / 255.0);
        }
        updating = false;
    }

    // ---------- drawing ----------
    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, "CursorESP", width / 2, top + 4, 0xFFFFFFFF);

        int px = left, py = pickerY;
        // saturation / value square
        for (int cx = 0; cx < CELLS; cx++) {
            for (int cy = 0; cy < CELLS; cy++) {
                int c = 0xFF000000 | hsvToRgb(hue, cx / (CELLS - 1f), 1f - cy / (CELLS - 1f));
                ctx.fill(px + cx * CELL, py + cy * CELL, px + (cx + 1) * CELL, py + (cy + 1) * CELL, c);
            }
        }
        // marker
        int mx = px + Math.round(sat * (SV - 1)), my = py + Math.round((1 - val) * (SV - 1));
        ctx.fill(mx - 3, my - 1, mx + 4, my + 2, 0xFF000000);
        ctx.fill(mx - 1, my - 3, mx + 2, my + 4, 0xFF000000);
        ctx.fill(mx - 2, my, mx + 3, my + 1, 0xFFFFFFFF);
        ctx.fill(mx, my - 2, mx + 1, my + 3, 0xFFFFFFFF);

        // hue bar
        int hx = px + SV + 8;
        for (int i = 0; i < SV; i++) {
            ctx.fill(hx, py + i, hx + 12, py + i + 1, 0xFF000000 | hsvToRgb(i / (SV - 1f), 1f, 1f));
        }
        int hy = py + Math.round(hue * (SV - 1));
        ctx.fill(hx - 2, hy - 1, hx + 14, hy + 2, 0xFF000000);
        ctx.fill(hx - 1, hy, hx + 13, hy + 1, 0xFFFFFFFF);

        // live preview
        int rx = px + SV + 28, rw = W - (SV + 28);
        ctx.fill(rx - 1, py - 1, rx + rw + 1, py + 25, 0xFFFFFFFF);
        ctx.fill(rx, py, rx + rw, py + 24, 0xFF000000 | cfg.rgb());
        ctx.drawTextWithShadow(textRenderer, "HEX", rx + 84, py + 33, 0xFFAAAAAA);

        // presets
        int sw = W / PRESETS.length;
        for (int i = 0; i < PRESETS.length; i++) {
            int x = px + i * sw;
            ctx.fill(x, py + 102, x + sw - 2, py + 118, 0xFFFFFFFF);
            ctx.fill(x + 1, py + 103, x + sw - 3, py + 117, 0xFF000000 | PRESETS[i]);
        }
    }

    // ---------- mouse ----------
    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        if (click.button() == 0) {
            if (inSV(mx, my)) { drag = 1; pickSV(mx, my); return true; }
            if (inHue(mx, my)) { drag = 2; pickHue(my); return true; }
            int sw = W / PRESETS.length;
            if (my >= pickerY + 102 && my < pickerY + 118 && mx >= left && mx < left + sw * PRESETS.length) {
                setColor(PRESETS[(int) ((mx - left) / sw)], false);
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (drag == 1) { pickSV(click.x(), click.y()); return true; }
        if (drag == 2) { pickHue(click.y()); return true; }
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(Click click) {
        drag = 0;
        return super.mouseReleased(click);
    }

    private boolean inSV(double x, double y) { return x >= left && x < left + SV && y >= pickerY && y < pickerY + SV; }
    private boolean inHue(double x, double y) { int hx = left + SV + 8; return x >= hx && x < hx + 12 && y >= pickerY && y < pickerY + SV; }

    private void pickSV(double x, double y) {
        sat = (float) MathHelper.clamp((x - left) / (SV - 1), 0, 1);
        val = 1f - (float) MathHelper.clamp((y - pickerY) / (SV - 1), 0, 1);
        setColor(hsvToRgb(hue, sat, val), true);
    }

    private void pickHue(double y) {
        hue = (float) MathHelper.clamp((y - pickerY) / (SV - 1), 0, 0.9999);
        setColor(hsvToRgb(hue, sat, val), true);
    }

    @Override
    public void close() {
        CursorESPConfig.save();
        client.setScreen(parent);
    }

    // ---------- color math (no java.awt) ----------
    static int hsvToRgb(float h, float s, float v) {
        float hh = (h - (float) Math.floor(h)) * 6f;
        int i = (int) hh;
        float f = hh - i, p = v * (1 - s), q = v * (1 - s * f), t = v * (1 - s * (1 - f));
        float r, g, b;
        switch (i) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return (Math.round(r * 255) << 16) | (Math.round(g * 255) << 8) | Math.round(b * 255);
    }

    static float[] rgbToHsv(int rgb) {
        float r = ((rgb >> 16) & 0xFF) / 255f, g = ((rgb >> 8) & 0xFF) / 255f, b = (rgb & 0xFF) / 255f;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), d = max - min, h;
        if (d == 0) h = 0;
        else if (max == r) h = ((g - b) / d) % 6f;
        else if (max == g) h = (b - r) / d + 2f;
        else h = (r - g) / d + 4f;
        h /= 6f;
        if (h < 0) h += 1f;
        return new float[]{h, max == 0 ? 0 : d / max, max};
    }

    // ---------- slider ----------
    private static class Slider extends SliderWidget {
        private final Function<Double, Text> label;
        private final Consumer<Double> apply;

        Slider(int x, int y, int w, int h, double value, Function<Double, Text> label, Consumer<Double> apply) {
            super(x, y, w, h, Text.empty(), MathHelper.clamp(value, 0, 1));
            this.label = label;
            this.apply = apply;
            updateMessage();
        }

        double value() { return value; }

        void set(double v) { value = MathHelper.clamp(v, 0, 1); updateMessage(); }

        @Override protected void updateMessage() { if (label != null) setMessage(label.apply(value)); }
        @Override protected void applyValue() { apply.accept(value); }
    }
}
