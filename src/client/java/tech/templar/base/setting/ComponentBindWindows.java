package tech.templar.base.setting;

import net.minecraft.client.input.MouseButtonEvent;
import java.util.HashMap;
import java.util.Map;
import tech.templar.render.BlurAware;
import tech.templar.render.Font;
import tech.templar.render.FontRegistry;
import tech.templar.render.UiTextBatch;
import tech.templar.render.core.Color;
import tech.templar.ui.ClickGui;
import tech.templar.util.render.AccentUtil;
import tech.templar.util.render.Animation;
import tech.templar.util.render.UiAnimation;
import tech.templar.util.render.Rects;
import tech.templar.util.text.ClientText;
import tech.templar.util.text.Texts;

/** The rendered controls and their hit regions share one scaled layout. */
public final class ComponentBindWindows implements BlurAware {
    public final ClickGui gui;
    private final Map<String, Animation> hovers = new HashMap<>();
    private final Map<String, Animation> selections = new HashMap<>();

    public ComponentBindWindows(ClickGui gui) { this.gui = gui; }

    private record Rect(float x, float y, float w, float h) {
        boolean contains(double x, double y) {
            return x >= this.x && x < this.x + this.w && y >= this.y && y < this.y + this.h;
        }
    }

    private record Layout(float scale, Rect modal, Rect close, Rect key, Rect edit, Rect delete,
                          Rect eye, Rect first, Rect second, Rect value) { }

    private boolean visible() {
        return this.gui.bindWindowAnimation.getValue() > 0.001
            && (this.gui.bindWindowTarget != null || this.gui.bindWindowModule != null);
    }

    private Bind bind() {
        return this.gui.bindWindowTarget != null ? this.gui.bindWindowTarget.bind() : this.gui.bindWindowModule.getBind();
    }

    private boolean recording() {
        return this.gui.bindWindowTarget != null ? this.gui.bindingTarget == this.gui.bindWindowTarget
            : this.gui.bindingModule == this.gui.bindWindowModule;
    }

    private Layout layout(float width, float height) {
        boolean slider = this.gui.bindWindowTarget != null && this.gui.bindWindowTarget.slider() != null;
        boolean module = this.gui.bindWindowTarget == null;
        float logicalHeight = slider ? 234.0F : 190.0F;
        float s = Math.max(0.1F, Math.min(Math.clamp(Math.min(width / 1000.0F, height / 620.0F), 0.8F, 1.35F),
            Math.min((width - 24.0F) / 320.0F, (height - 24.0F) / logicalHeight)));
        float w = 320.0F * s, h = logicalHeight * s;
        float x = (width - w) * 0.5F, y = (height - h) * 0.5F;
        float pad = 16.0F * s, gap = 6.0F * s, button = 28.0F * s;
        float deleteX = x + w - pad - button - (module ? button + gap : 0.0F);
        float editX = deleteX - gap - button;
        float keyY = y + 58.0F * s;
        float modeY = y + (slider ? 174.0F : 130.0F) * s;
        float modeW = (w - 2.0F * pad - gap) * 0.5F;
        return new Layout(s, new Rect(x, y, w, h), new Rect(x + w - pad - 24.0F * s, y + 12.0F * s, 24.0F * s, 24.0F * s),
            new Rect(x + pad, keyY, editX - gap - x - pad, button),
            new Rect(editX, keyY, button, button), new Rect(deleteX, keyY, button, button),
            new Rect(x + w - pad - button, keyY, button, button),
            new Rect(x + pad, modeY, modeW, button), new Rect(x + pad + modeW + gap, modeY, modeW, button),
            new Rect(x + pad, y + 116.0F * s, w - 2.0F * pad, button));
    }

    private static String fit(Font font, String text, float width) {
        if (font.getTextWidth(text) <= width) return text;
        for (int end = text.length(); end > 0; end--) {
            String shown = text.substring(0, end).stripTrailing() + "…";
            if (font.getTextWidth(shown) <= width) return shown;
        }
        return "";
    }

    private static void text(Font font, String text, Rect rect, Color color, float padding) {
        String shown = fit(font, text, Math.max(0.0F, rect.w - 2.0F * padding));
        UiTextBatch.text(font, shown, rect.x + (rect.w - font.getTextWidth(shown)) * 0.5F,
            UiTextBatch.centerYText(font, shown, rect.y + rect.h * 0.5F), color);
    }

    private void button(Rect rect, Font font, String label, boolean selected, boolean disabled, float s, double mx, double my) {
        this.button(rect, font, label, selected, disabled, s, mx, my, 5.0F * s);
    }

    private void button(Rect rect, Font font, String label, boolean selected, boolean disabled, float s, double mx, double my, float padding) {
        boolean hovered = !disabled && rect.contains(mx, my);
        float hover = UiAnimation.animate(this.hovers.computeIfAbsent(label, ignored -> UiAnimation.create(150L)), hovered);
        float selection = UiAnimation.animate(this.selections.computeIfAbsent(label, ignored -> UiAnimation.create(180L)), selected);
        UiTextBatch.rect(rect.x, rect.y, rect.w, rect.h, 6.0F * s,
            Color.interpolateColors(Color.interpolateColors(AccentUtil.surface(255), AccentUtil.surfaceHover(255), hover), AccentUtil.accentSurface(255), selection));
        UiTextBatch.stroke(rect.x, rect.y, rect.w, rect.h, 6.0F * s, s,
            Color.interpolateColors(AccentUtil.surfaceLine(255), AccentUtil.accent(255), selection));
        text(font, label, rect, disabled ? AccentUtil.textMuted(115.0)
            : Color.interpolateColors(AccentUtil.textSecondary(255), AccentUtil.accentText(255), selection), padding);
        if (hovered) this.gui.wantCursor(221188, 11);
    }

    public void renderBindWindow(float screenWidth, float screenHeight) {
        if (!this.visible()) return;
        Layout l = this.layout(screenWidth, screenHeight);
        float s = l.scale, alpha = (float)(this.gui.animation.getValue() * this.gui.bindWindowAnimation.getValue());
        double mx = mc.mouseHandler.xpos(), my = mc.mouseHandler.ypos();
        boolean target = this.gui.bindWindowTarget != null;
        boolean slider = target && this.gui.bindWindowTarget.slider() != null;
        boolean listening = this.recording();
        Font title = FontRegistry.sfbold(Math.max(10, Math.round(15.0F * s)));
        Font body = FontRegistry.sfmedium(Math.max(9, Math.round(11.0F * s)));
        Font small = FontRegistry.sfmedium(Math.max(8, Math.round(9.5F * s)));
        Font icons = FontRegistry.icons(Math.max(12, Math.round(16.0F * s)));
        this.gui.wantCursor(221185, 10);
        UiTextBatch.flushFrame();
        UiTextBatch.beginBatchFrame(1.0F);
        Color.globalAlpha(alpha);
        UiTextBatch.rect(0, 0, screenWidth, screenHeight, 0, AccentUtil.backdrop(130.0));
        UiTextBatch.rect(l.modal.x, l.modal.y, l.modal.w, l.modal.h, 12.0F * s, AccentUtil.bg(255.0));
        UiTextBatch.stroke(l.modal.x, l.modal.y, l.modal.w, l.modal.h, 12.0F * s, s, AccentUtil.surfaceLine(255.0));
        UiTextBatch.text(title, fit(title, ClientText.label("Назначение клавиши"), l.close.x - l.modal.x - 24.0F * s), l.modal.x + 16.0F * s,
            UiTextBatch.centerYCap(title, l.modal.y + 23.0F * s), AccentUtil.textPrimary(255.0));
        String subtitle = target ? this.gui.bindWindowTarget.label() : this.gui.bindWindowModule.getInfo().displayName();
        UiTextBatch.text(small, fit(small, subtitle, l.modal.w - 32.0F * s), l.modal.x + 16.0F * s,
            UiTextBatch.centerYCap(small, l.modal.y + 42.0F * s), AccentUtil.textMuted(255.0));
        this.button(l.close, icons, "\ue5cd", false, false, s, mx, my, 2.0F * s);
        String key = listening ? ClientText.label("Нажмите клавишу…") : this.bind().getKey() == -1 ? "—" : this.gui.getBindText(this.bind());
        this.button(l.key, body, key, listening, false, s, mx, my);
        this.button(l.edit, icons, "\uf097", false, false, s, mx, my);
        this.button(l.delete, icons, "\ue92e", false, this.bind().getKey() == -1 && !listening, s, mx, my);
        if (!target) this.button(l.eye, icons, this.gui.bindWindowModule.isHidden() ? "\ue8f5" : "\ue8f4",
            !this.gui.bindWindowModule.isHidden(), false, s, mx, my);
        float labelY = l.first.y - 12.0F * s;
        UiTextBatch.text(small, ClientText.label("Режим срабатывания"), l.first.x,
            UiTextBatch.centerYCap(small, labelY), AccentUtil.textMuted(255.0));
        this.button(l.first, body, ClientText.label("Переключение"), this.bind().getActionType() == ActionType.TOGGLE, false, s, mx, my);
        this.button(l.second, body, ClientText.label("Удержание"), this.bind().getActionType() == ActionType.HOLD, false, s, mx, my);
        text(small, ClientText.label(listening ? "Esc — отменить · Delete — сбросить" : "Нажмите на клавишу, чтобы изменить"),
            new Rect(l.modal.x + 12.0F * s, l.modal.y + l.modal.h - 25.0F * s, l.modal.w - 24.0F * s, 18.0F * s), AccentUtil.textMuted(255.0), 0);
        if (slider) {
            UiTextBatch.text(small, ClientText.label("Значение"), l.value.x,
                UiTextBatch.centerYCap(small, l.value.y - 12.0F * s), AccentUtil.textMuted(255.0));
            UiTextBatch.rect(l.value.x, l.value.y, l.value.w, l.value.h, 6.0F * s, AccentUtil.surface(255.0));
            UiTextBatch.stroke(l.value.x, l.value.y, l.value.w, l.value.h, 6.0F * s, s,
                this.gui.sliderBindField.focused ? AccentUtil.accent(255.0) : AccentUtil.surfaceLine(255.0));
        }
        UiTextBatch.flushFrame();
        if (slider) {
            try (Rects rects = new Rects(); Texts texts = new Texts(body)) {
                this.gui.sliderBindField.render(rects, texts, body, l.value.x + 8.0F * s, l.value.y,
                    l.value.h, "Value", alpha, System.currentTimeMillis(), l.value.x + l.value.w - 20.0F * s, l.value.x + l.value.w - 8.0F * s);
                rects.build().tryDraw().close();
                texts.build().tryDraw().close();
            }
        }
        Color.globalAlpha((float)this.gui.animation.getValue());
        UiTextBatch.beginBatchFrame(1.0F);
    }

    public void renderSettingBindWindow(float width, float height) { this.renderBindWindow(width, height); }

    /** Modal controls take priority over mouse-button capture, including during recording. */
    public boolean clickControl(MouseButtonEvent event, double mx, double my) {
        if (!this.visible()) return false;
        Layout l = this.layout(this.gui.guiScreenWidth(), this.gui.guiScreenHeight());
        if (!l.modal.contains(mx, my) || event.button() == 0 && l.close.contains(mx, my)) {
            this.gui.closeBindWindow();
            return true;
        }
        if (event.button() != 0) return false;
        if (l.delete.contains(mx, my)) {
            this.bind().setKey(-1);
            this.gui.bindingTarget = null;
            this.gui.bindingModule = null;
            return true;
        }
        if (l.edit.contains(mx, my) || l.key.contains(mx, my)) {
            if (this.gui.sliderBindField.focused) this.gui.commitSliderBindValue();
            if (this.gui.bindWindowTarget != null) this.gui.bindingTarget = this.gui.bindWindowTarget;
            else this.gui.bindingModule = this.gui.bindWindowModule;
            this.gui.binding = null;
            this.gui.clicked = false;
            return true;
        }
        if (l.first.contains(mx, my) || l.second.contains(mx, my)) {
            this.bind().setActionType(l.first.contains(mx, my) ? ActionType.TOGGLE : ActionType.HOLD);
            return true;
        }
        if (this.gui.bindWindowTarget == null && l.eye.contains(mx, my)) {
            this.gui.bindWindowModule.setHidden(!this.gui.bindWindowModule.isHidden());
            return true;
        }
        if (this.gui.bindWindowTarget != null && this.gui.bindWindowTarget.slider() != null && l.value.contains(mx, my)) {
            this.gui.sliderBindField.focus();
            return true;
        }
        if (this.gui.sliderBindField.focused) this.gui.commitSliderBindValue();
        return false;
    }

    public boolean clickSettingBind(MouseButtonEvent event, double x, double y) {
        if (!this.visible()) return false;
        this.clickControl(event, x, y);
        return true;
    }

    public boolean clickModuleBind(MouseButtonEvent event, double x, double y) {
        return this.clickSettingBind(event, x, y);
    }
}
