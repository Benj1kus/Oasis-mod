package com.benji.oasiso.client.glass;

import com.benji.oasiso.common.glass.GlassNetwork;
import com.benji.oasiso.common.glass.GlassRules;
import com.benji.oasiso.registry.ModItems;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;

import static com.benji.oasiso.client.glass.GlassArt.*;
import static com.benji.oasiso.common.glass.GlassNetwork.*;
import static java.lang.Math.*;

final class GlassScreen extends Screen {
    private enum Phase {SELECT, WAIT_TIME, SPIN, READY, WAIT_LEVEL, LEVEL, FINISH, EXIT}

    private static final double HOLD = .57, SLIDE = .34;
    private static final int CENTER = 16, CELL = 21, TOP = 135;
    private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V"};

    static String roman(int i) {
        return i >= 1 && i < ROMAN.length ? ROMAN[i] : Integer.toString(i);
    }

    private final Player player;
    private final boolean ru;
    private final GlassArt art = new GlassArt();
    private final ItemStack[] items = new ItemStack[GlassRules.SLOTS];
    private final List<List<ResourceLocation>> options = new ArrayList<>();
    private final int[] source = new int[17], variant = new int[16];
    private final double[] broken = new double[16];
    private final int[][] shardColors = new int[16][];
    private final List<GlassNetwork.Pick> used = new ArrayList<>();
    private final long birth = System.nanoTime(), nonce = new Random().nextLong();
    private Phase phase = Phase.SELECT;
    private int holding = -1, drawer = -1, minutes, power, step = -1, number;
    private double heldAt, openedAt, phaseAt, noticeEnd, drawnAt = -1;
    private boolean closingDrawer;
    private String notice = "";
    private GlassIcons icons;
    private DynamicTexture surface;
    private ResourceLocation texture;

    GlassScreen(Player player) {
        super(Component.translatable("item.oasiso.nephriying_glass2"));
        this.player = player;
        ru = Minecraft.getInstance().getLanguageManager().getSelected().startsWith("ru");
        Arrays.fill(source, -1);
        Arrays.fill(broken, -100);
        List<Integer> bag = new ArrayList<>();
        for (int i = 0; i < items.length; i++) {
            items[i] = player.getInventory().getItem(i).copy();
            options.add(GlassRules.options(items[i]));
            if (!options.get(i).isEmpty()) bag.add(i);
        }
        Collections.shuffle(bag);
        Set<ResourceLocation> seen = new HashSet<>();
        int n = 0;
        for (int pass = 0; pass < 2; pass++)
            for (int slot : bag) {
                if (n == 16 || assigned(slot, -1) > 0) continue;
                var opts = options.get(slot);
                int v = 0;
                while (v < opts.size() && seen.contains(opts.get(v))) v++;
                if (v == opts.size() && pass == 0) continue;
                variant[n] = v % opts.size();
                seen.add(opts.get(variant[n]));
                source[n++] = slot;
            }
    }

    private double time() {
        return (System.nanoTime() - birth) / 1e9;
    }

    private double scale() {
        return min(width / (double) W, height / (double) H);
    }

    private int ux(double x) {
        return (int) floor((x - width * .5) / scale() + W * .5);
    }

    private int uy(double y) {
        return (int) floor((y - height * .5) / scale() + H * .5);
    }

    private int hit(int mx, int my) {
        for (int i = 0; i <= CENTER; i++) if (hypot(mx - x(i), my - y(i)) <= (i == CENTER ? 34 : 16)) return i;
        return -1;
    }

    private String tr(String russian, String english) {
        return ru ? russian : english;
    }

    private void sound(SoundEvent event, float pitch) {
        player.playSound(event, .56F, pitch);
    }

    private void note(String msg) {
        notice = msg;
        noticeEnd = time() + 1.8;
        sound(SoundEvents.AMETHYST_BLOCK_HIT, .75F);
    }

    private void change(Phase next) {
        phase = next;
        phaseAt = time();
        holding = -1;
        drawnAt = -1;
    }

    private ResourceLocation effect(int cell) {
        return options.get(source[cell]).get(variant[cell]);
    }

    private String name(ResourceLocation id) {
        var e = GlassRules.enchant(id);
        return e == null ? id.toString() : Component.translatable(e.getDescriptionId()).getString();
    }

    private int assigned(int slot, int ignore) {
        int n = 0;
        for (int i = 0; i < 16; i++) if (source[i] == slot && i != ignore) n++;
        for (var p : used) if (p.slot() == slot) n++;
        return n;
    }

    private boolean allowed(int slot) {
        if (slot < 0 || items[slot].isEmpty()) return false;
        if (drawer == CENTER) return GlassRules.target(items[slot]) && used.isEmpty();
        return slot != source[CENTER] && !options.get(slot).isEmpty() && assigned(slot, drawer) < items[slot].getCount();
    }

    private int row(int slot) {
        return slot < 9 ? 3 : slot < 36 ? slot / 9 - 1 : 4;
    }

    private int col(int slot) {
        return slot < 36 ? slot % 9 : slot - 36 + 2;
    }

    private int slotX(int i) {
        return X + CELL * (col(i) - 4);
    }

    private int slotY(int i) {
        return TOP + CELL * row(i);
    }

    private int slotAt(int mx, int my) {
        for (int i = 0; i < items.length; i++)
            if (abs(mx - slotX(i)) <= 10 && abs(my - slotY(i)) <= 10) return i;
        return -1;
    }

    private void dismiss() {
        if (!closingDrawer) {
            closingDrawer = true;
            openedAt = time();
        }
    }

    private void choose(int slot) {
        if (slot < 0) return;
        if (!allowed(slot)) {
            note(drawer == CENTER ? tr("Выбери нестакаемый предмет", "Choose an unstackable item") : tr("Нет доступных чар", "No available enchantment"));
            return;
        }
        if (drawer == CENTER) {
            for (int i = 0; i < 16; i++) if (source[i] == slot) source[i] = -1;
        } else {
            variant[drawer] = 0;
            broken[drawer] = -100;
        }
        source[drawer] = slot;
        sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.5F);
        dismiss();
    }

    private boolean duplicate(int i) {
        for (var p : used) if (p.enchant().equals(effect(i))) return true;
        return false;
    }

    private void shatter(int i, double now) {
        int slot = source[i];
        used.add(new GlassNetwork.Pick(slot, ForgeRegistries.ITEMS.getKey(items[slot].getItem()), effect(i)));
        shardColors[i] = icons.colors[slot];
        source[i] = -1;
        broken[i] = now;
        holding = -1;
        sound(SoundEvents.GLASS_BREAK, 1.24F);
        sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.14F + used.size() * .04F);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (time() < .45 || icons == null) return true;
        int mx = ux(x), my = uy(y), i = hit(mx, my);
        if (drawer >= 0) {
            if (!closingDrawer && time() - openedAt > SLIDE) {
                int slot = slotAt(mx, my);
                if (button == 1 || slot < 0) dismiss();
                else if (button == 0) choose(slot);
            }
            return true;
        }
        if (phase == Phase.READY && i == CENTER && button == 1) {
            change(Phase.WAIT_LEVEL);
            GlassNetwork.send(REVEAL, nonce);
            return true;
        }
        if (phase != Phase.SELECT || i < 0) return true;
        if (button == 1) {
            holding = -1;
            if (i == CENTER && !used.isEmpty()) {
                if (used.size() < GlassRules.MIN) {
                    note(tr("Нужно хотя бы три колбы", "Select at least three flasks"));
                    return true;
                }
                change(Phase.WAIT_TIME);
                GlassNetwork.start(nonce, source[CENTER], ForgeRegistries.ITEMS.getKey(items[source[CENTER]].getItem()), used);
            } else if (used.size() < 16) {
                drawer = i;
                openedAt = time();
                closingDrawer = false;
                sound(SoundEvents.BOOK_PAGE_TURN, 1.13F);
            }
        } else if (button == 0 && i < CENTER && source[i] >= 0 && used.size() < 16) {
            if (source[CENTER] < 0) note(tr("Сначала выбери предмет в центре", "Choose the central item first"));
            else if (duplicate(i)) note(tr("Эти чары уже выбраны", "Already selected"));
            else {
                holding = i;
                heldAt = time();
                sound(SoundEvents.AMETHYST_BLOCK_HIT, 1F);
            }
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (button == 0) holding = -1;
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        int i = hit(ux(x), uy(y));
        if (i >= 0 && i < CENTER && drawer < 0 && phase == Phase.SELECT && holding < 0 && source[i] >= 0) {
            int n = options.get(source[i]).size();
            if (n > 1) {
                variant[i] = Math.floorMod(variant[i] + (delta > 0 ? 1 : -1), n);
                sound(SoundEvents.AMETHYST_BLOCK_HIT, 1.6F);
            }
        }
        return true;
    }

    void response(int op, long id, int value) {
        if (id != nonce || phase == Phase.EXIT) return;
        if (op == FAIL) {
            player.displayClientMessage(Component.literal(tr("Инвентарь изменился. Открой стекло снова.", "Inventory changed. Reopen the glass.")), true);
            change(Phase.EXIT);
        } else if (op == ROLL && phase == Phase.WAIT_TIME) {
            minutes = value;
            change(Phase.SPIN);
        } else if (op == REVEAL && phase == Phase.WAIT_LEVEL) {
            power = value;
            change(Phase.LEVEL);
            sound(SoundEvents.PLAYER_LEVELUP, 1.48F);
        } else if (op == COMMIT && phase == Phase.FINISH) change(Phase.EXIT);
    }

    private void advance(double now, int over) {
        if (drawer >= 0 && closingDrawer && now - openedAt > SLIDE) {
            drawer = -1;
            closingDrawer = false;
        }
        if (holding >= 0) {
            if (holding != over || !minecraft.isWindowActive()) holding = -1;
            else if (now - heldAt >= HOLD) shatter(holding, now);
        }
        double dt = now - phaseAt;
        if (phase == Phase.SPIN) {
            double f = unit(dt / 2.35);
            int next = (int) floor(26 * (1 - pow(1 - f, 2.35)));
            if (next != step) {
                step = next;
                number = next == 26 ? minutes : 1 + Math.floorMod(minutes - 1 - (26 - next) * 3, 10);
                if (next == 26) sound(SoundEvents.PLAYER_LEVELUP, 1.24F);
                else sound(SoundEvents.AMETHYST_BLOCK_HIT, 1.06F + .085F * number);
            }
            if (dt > 3.75) change(Phase.READY);
        } else if (phase == Phase.LEVEL && dt > 1.55) {
            change(Phase.FINISH);
            GlassNetwork.send(COMMIT, nonce);
        } else if ((phase == Phase.WAIT_TIME || phase == Phase.WAIT_LEVEL || phase == Phase.FINISH) && dt > 12)
            change(Phase.EXIT);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        if (drawer >= 0) {
            dismiss();
            return;
        }
        if (phase != Phase.FINISH && phase != Phase.EXIT) change(Phase.EXIT);
    }

    @Override
    public void removed() {
        if (texture != null) minecraft.getTextureManager().release(texture);
        if (minecraft.getConnection() != null) GlassNetwork.send(CANCEL, nonce);
        super.removed();
    }

    @Override
    public void tick() {
        if (!player.isAlive() || !player.isHolding(ModItems.NEPHRIYING_GLASS.get())) minecraft.setScreen(null);
    }

    private int[] palette(int cell) {
        return source[cell] < 0 ? NEUTRAL : icons.colors[source[cell]];
    }

    private double appear(int cell, double t) {
        return smooth((t - (cell == CENTER ? .05 : .13 + (cell & 7) * .047)) / .37);
    }

    private void raster(double t, int over, double out, int mx, int my) {
        art.background(mx, my);
        for (int i = 0; i < 16; i++) if ((i & 7) < 7) art.bridge(i, palette(i), palette(i + 1), t, appear(i + 1, t));
        for (int i = 0; i <= CENTER; i++) {
            boolean center = i == CENTER;
            double visibility = appear(i, t);
            if (!center) visibility *= smooth((t - broken[i] - .44) / .38);
            boolean focus = over == i && drawer < 0 && (phase == Phase.SELECT || center && phase == Phase.READY);
            boolean glowing = center && (phase == Phase.READY || phase == Phase.LEVEL || phase == Phase.WAIT_LEVEL);
            double held = holding == i ? unit((t - heldAt) / HOLD) : 0;
            double zoom = visibility * (focus ? 1.065 : 1);
            art.flask(i, palette(i), t, zoom, focus, held, glowing);
            if (source[i] >= 0)
                icons.draw(art, source[i], x(i), y(i), (int) round(zoom * (center ? 38 : 16)), center ? 2 : 1, false);
            else if (visibility > .9) art.star(x(i), y(i), center ? 11 : 4, 0xff91FFD6);
            if (held > 0) art.crack(i, held);
        }
        for (int i = 0; i < 16; i++) if (t - broken[i] < 1) art.shards(i, shardColors[i], t - broken[i]);
        if (drawer >= 0) drawTray(t);
        art.vanish(max(1 - smooth(t / .45), out));
        var image = surface.getPixels();
        for (int i = 0; i < art.pixels.length; i++) {
            int c = art.pixels[i];
            image.setPixelRGBA(i % art.canvasW, i / art.canvasW, (c & 0xff00ff00) | ((c >> 16) & 255) | ((c & 255) << 16));
        }
        surface.upload();
    }

    private double tray(double t) {
        return closingDrawer ? 1 - smooth((t - openedAt) / SLIDE) : smooth((t - openedAt) / SLIDE);
    }

    private void drawTray(double t) {
        double amount = tray(t);
        int shift = (int) round((1 - amount) * 170);
        for (int i = 0; i < art.pixels.length; i++) art.pixels[i] = mix(art.pixels[i], 0xff032A21, .70 * amount);
        for (int y = TOP - 31 + shift; y <= TOP + 100 + shift; y++)
            for (int x = X - 106; x <= X + 106; x++) {
                int d = min(106 - abs(x - X), min(y - TOP + 31 - shift, TOP + 100 + shift - y));
                if (d < 2 && abs(x - X) > 102) continue;
                art.dot(x, y, d == 0 ? CYAN : d == 2 ? 0xff056449 : dither(x, y) < 4 ? 0xff069F76 : 0xff05A67B);
            }
        for (int i = 0; i < items.length; i++) {
            int x = slotX(i), y = slotY(i) + shift;
            int color = allowed(i) ? 0xff9AFFCF : 0xff49BB93;
            art.disk(x, y, 10, color);
            art.disk(x, y, 9, 0xff115943);
            art.disk(x, y, 8, 0xff063D32);
            double show = closingDrawer ? amount : smooth((t - openedAt - SLIDE - .028 * row(i)) / .16);
            if (show > 0) icons.draw(art, i, x, y, (int) round(15 * show), 0, !allowed(i));
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        double t = time();
        if (icons == null) icons = new GlassIcons(g, items);
        if (art.resize(width, height, scale())) {
            if (texture != null) minecraft.getTextureManager().release(texture);
            drawnAt = -1;
            surface = new DynamicTexture(art.canvasW, art.canvasH, false);
            texture = minecraft.getTextureManager().register("oasiso_glass", surface);
        }
        int mx = ux(mouseX), my = uy(mouseY), over = hit(mx, my);
        advance(t, over);
        double out = phase == Phase.EXIT ? smooth((t - phaseAt) / .45) : 0;
        if (out >= 1) {
            minecraft.setScreen(null);
            return;
        }
        float scale = (float) scale();
        double fade = smooth(t / .45) * (1 - out);
        g.fill(0, 0, width, height, ((int) (fade * 146) << 24) | 0x031611);
        g.flush();
        if (t - drawnAt >= 1. / 45) {
            raster(t, over, out, mx, my);
            drawnAt = t;
        }
        var pose = g.pose();
        pose.pushPose();
        pose.translate((width - W * scale) / 2F, (height - H * scale) / 2F, 0);
        pose.scale(scale, scale, 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blit(texture, -art.marginX, -art.marginY, 0F, 0F, art.canvasW, art.canvasH, art.canvasW, art.canvasH);
        g.flush();
        RenderSystem.disableBlend();
        if (fade > .06) {
            pose.translate(0, 0, 16);
            if (drawer < 0) labels(g, t, fade, over, mx, my);
            else if (tray(t) > .98) inventoryLabels(g, t, fade, mx, my);
        }
        pose.popPose();
    }

    private void centered(GuiGraphics g, String text, int y, int color, double alpha) {
        int a = (int) (unit(alpha) * 255);
        if (a > 4) g.drawString(font, text, X - font.width(text) / 2, y, (color & 0xffffff) | (a << 24), true);
    }

    private void labels(GuiGraphics g, double t, double fade, int over, int mx, int my) {
        double dt = t - phaseAt;
        centered(g, title.getString(), 45, ICE, fade);
        centered(g, used.size() + " / 16", 183, 0xff78FFC2, fade);
        String tip;
        if (t < noticeEnd) tip = notice;
        else if (phase == Phase.READY) tip = tr("ПКМ по центру - Уровень", "RMB center - Power");
        else if (phase == Phase.SPIN || phase == Phase.LEVEL) tip = "";
        else if (phase != Phase.SELECT) tip = "✦";
        else if (source[CENTER] < 0) tip = tr("ПКМ по центру - Выбрать предмет", "RMB center - Choose item");
        else if (used.size() < GlassRules.MIN) tip = tr("Удерживай ЛКМ - Разбей три колбы", "Hold LMB");
        else tip = tr("ПКМ по центру - Время", "RMB center - Duration");
        centered(g, tip, 198, ICE, fade);
        if (phase == Phase.SELECT && t >= noticeEnd)
            centered(g, tr("ПКМ по колбе - Заменить", "RMB a flask - Replace"), 212, PALE_MINT, fade);
        if (phase == Phase.SPIN || phase == Phase.LEVEL) {
            boolean spin = phase == Phase.SPIN;
            String s = spin ? Integer.toString(number) : roman(power);
            double opacity = fade * (1 - smooth((dt - (spin ? 3.05 : .85)) / .70));
            centered(g, spin ? tr("МИНУТЫ", "MINUTES") : tr("УРОВЕНЬ", "LEVEL"), 88, ICE, opacity);
            if (opacity > .04) {
                g.pose().pushPose();
                g.pose().translate(X, 61, 0);
                g.pose().scale(2.4F, 2.4F, 1);
                int alpha = (int) (255 * opacity) << 24;
                for (int dx = -1; dx <= 1; dx++)
                    for (int dy = -1; dy <= 1; dy++)
                        if (dx != 0 || dy != 0)
                            g.drawString(font, s, dx - font.width(s) / 2, dy, alpha | 0x10AD7A, false);
                g.drawString(font, s, -font.width(s) / 2, 0, alpha | 0x91FFCC, false);
                g.pose().popPose();
            }
        }
        if (over < 0 || holding >= 0 || (phase != Phase.SELECT && phase != Phase.READY)) return;
        var lines = new ArrayList<String>();
        if (over == CENTER) {
            if (source[CENTER] >= 0) lines.add(items[source[CENTER]].getHoverName().getString());
            for (var p : used) lines.add(name(p.enchant()));
            if (phase == Phase.READY) lines.add(minutes + tr(" мин.", " min"));
        } else if (source[over] >= 0) {
            lines.add(name(effect(over)));
            if (options.get(source[over]).size() > 1) lines.add(tr("Колёсико - Сменить", "Scroll - Switch"));
        }
        plaque(g, lines, mx, my, t);
    }

    private void inventoryLabels(GuiGraphics g, double t, double fade, int mx, int my) {
        centered(g, t < noticeEnd ? notice : drawer == CENTER ? tr("Предмет", "Item") : tr("Ингредиент", "Ingredient"), TOP - 24, ICE, fade);
        int selected = slotAt(mx, my);
        for (int i = 0; i < items.length; i++) {
            if (items[i].isEmpty()) continue;
            int n = items[i].getCount() - assigned(i, drawer);
            if (n > 1 && t - openedAt > .56) {
                String text = Integer.toString(n);
                g.pose().pushPose();
                g.pose().translate(slotX(i) + 9, slotY(i) + 3, 0);
                g.pose().scale(.78F, .78F, 1);
                g.drawString(font, text, -font.width(text), 0, ICE, true);
                g.pose().popPose();
            }
        }
        if (selected < 0 || items[selected].isEmpty()) return;
        var lines = new ArrayList<String>();
        lines.add(items[selected].getHoverName().getString());
        if (drawer != CENTER) for (ResourceLocation id : options.get(selected)) lines.add(name(id));
        if (!allowed(selected)) lines.add(tr("Недоступно", "Unavailable"));
        plaque(g, lines, mx, my, t);
    }

    private static void plaqueFrame(GuiGraphics g, int left, int top, int w, int h, double t) {
        final int spread = 9;
        for (int y = -spread; y < h + spread; y++) {
            int dy = max(0, max(-y, y - h + 1));
            for (int x = -spread; x < w + spread; x++) {
                if (dy == 0 && x == 0) x = w;
                int dx = max(0, max(-x, x - w + 1));
                double distance = sqrt(dx * dx + dy * dy);
                double wave = sin(x * .27 + y * .11 + t * 2.1) + .7 * cos(y * .39 - x * .09 - t * 1.55);
                double reach = 6.2 + wave * 1.42;
                double weight = unit(1 - (distance - .55) / reach);
                if (weight <= 0) continue;
                double threshold = (dither(x, y) + .5) / 16.;
                if (threshold > weight * 1.17) continue;
                int tint = mix(0xff15ECA6, 0xff87FFD1, .5 + .5 * sin(t * 2 + x * .08 + y * .13));
                int alpha = (int) (45 + weight * 110);
                g.fill(left + x, top + y, left + x + 1, top + y + 1, (alpha << 24) | (tint & 0xffffff));
            }
        }
        g.fill(left, top, left + w, top + h, 0xff062E27);
        for (int i = 0; i < w; i++) {
            double p = t * 2.2 + i * .13;
            int c = mix(0xff1ACE9C, 0xff87FFD0, .5 + .5 * sin(p));
            int a = 2 + (int) round(.82 * sin(p) + .35 * cos(i * .64 - t));
            int b = 2 + (int) round(.77 * cos(p + .8) + .42 * sin(i * .48 + t));
            g.fill(left + i, top + 1 - a, left + i + 1, top + 1, c);
            g.fill(left + i, top + h - 1, left + i + 1, top + h - 1 + b, c);
        }
        for (int j = 0; j < h; j++) {
            double p = t * 2.2 + j * .21;
            int c = mix(0xff1ACE9C, 0xff87FFD0, .5 + .5 * cos(p));
            int a = 2 + (int) round(.9 * cos(p) + .28 * sin(j * .88 + t));
            int b = 2 + (int) round(.8 * sin(p) + .34 * cos(j * .72 - t));
            g.fill(left + 1 - a, top + j, left + 1, top + j + 1, c);
            g.fill(left + w - 1, top + j, left + w - 1 + b, top + j + 1, c);
        }
    }

    private void plaque(GuiGraphics g, List<String> lines, int mx, int my, double t) {
        if (lines.isEmpty()) return;
        int w = 18 + lines.stream().mapToInt(font::width).max().orElse(0), h = 10 + 11 * lines.size();
        int left = mx + w + 20 < W ? mx + 11 : max(9, mx - w - 11);
        int top = max(9, min(H - h - 9, my - h / 2));
        g.drawManaged(() -> plaqueFrame(g, left, top, w, h, t));
        int y = top + 6;
        for (String line : lines) {
            int x = left + 9;
            for (int i = 0; i < line.length(); ) {
                int cp = line.codePointAt(i);
                String glyph = new String(Character.toChars(cp));
                int c = mix(0xffA5FFDA, 0xffE3FFF1, .5 + .5 * sin(t * 3 + x * .08));
                g.drawString(font, glyph, x, y, c, true);
                x += font.width(glyph);
                i += Character.charCount(cp);
            }
            y += 11;
        }
    }
}
