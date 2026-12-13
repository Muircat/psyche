package dev.psyche.client;

import dev.psyche.core.Content;
import dev.psyche.core.Profile;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Your progress: mastery, questions answered and accuracy for every course topic, recent mistakes to revisit,
 * and how often questions come. Opened with P, or the Progress button in the pause menu.
 */
final class ProgressScreen extends Screen {
    private static final int[] COOLDOWNS = {30, 60, 120, 300};
    private static final int ROW = 12;
    private final List<Content.Topic> topics = new ArrayList<>(PsycheClient.CONTENT.topics.values());
    private final Map<String, Integer> total = new HashMap<>(), learned = new HashMap<>();
    private int allTotal, allLearned, allAnswered, allRight;
    private int px, py, pw, ph, scroll;

    ProgressScreen() {
        super(Text.literal("Your progress"));
        for (Content.Challenge c : PsycheClient.CONTENT.challenges) {
            if (c.topic == null) continue;
            total.merge(c.topic, 1, Integer::sum);
            allTotal++;
            if (p().learned(c)) { learned.merge(c.topic, 1, Integer::sum); allLearned++; }
        }
        for (Content.Topic t : topics) { allAnswered += p().answered(t.id()); allRight += p().right(t.id()); }
    }

    private Profile p() { return PsycheClient.profile; }

    private int listTop() { return py + 56; }

    private int listBottom() { return py + ph - 34; }

    private int visibleRows() { return Math.max(1, (listBottom() - listTop()) / ROW); }

    private int maxScroll() { return Math.max(0, topics.size() - visibleRows()); }

    @Override
    protected void init() {
        pw = Math.min(500, width - 24);
        ph = Math.min(56 + topics.size() * ROW + 38, height - 12);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        scroll = Math.min(scroll, maxScroll());
        int bw = (pw - 24 - 8) / 3, by = py + ph - 26, x = px + 12;
        addDrawableChild(ButtonWidget.builder(Text.literal("A question every " + p().cooldown + " s"), b -> {
            int i = 0;
            while (i < COOLDOWNS.length && COOLDOWNS[i] <= p().cooldown) i++;
            p().cooldown = COOLDOWNS[i % COOLDOWNS.length]; p().save(); clearAndInit();
        }).dimensions(x, by, bw, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Revise"), b -> PsycheClient.openNext(client)).dimensions(x + bw + 4, by, bw, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Close"), b -> close()).dimensions(x + 2 * (bw + 4), by, bw, 20).build());
    }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        super.renderBackground(ctx, mx, my, delta);
        UI.panel(ctx, px, py, pw, ph);
    }

    /** Width of the topic table; the rest (on wide screens) shows mistakes to revisit. */
    private int split() { return pw >= 420 ? pw * 12 / 20 : pw - 24; }

    private static int accColor(int acc) { return acc < 0 ? UI.MUTED : acc >= 80 ? UI.GREEN : acc >= 50 ? UI.AMBER : UI.RED; }

    private void right(DrawContext ctx, String s, int rightEdge, int y, int color) {
        ctx.drawText(textRenderer, s, rightEdge - textRenderer.getWidth(s), y, color, false);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        int x = px + 12, split = split(), end = x + split - 8;
        ctx.drawText(textRenderer, title, x, py + 10, UI.WHITE, false);
        String level = Profile.levelName(p().level()) + " · streak " + p().streak + " · best " + p().best;
        right(ctx, level, px + pw - 12, py + 10, UI.MUTED);

        // Summary tiles: answered, accuracy, questions learned.
        int acc = Profile.accuracy(allRight, allAnswered);
        String[][] tiles = {
                {String.valueOf(Math.max(allAnswered, p().solved)), "answered"},
                {acc < 0 ? "–" : acc + "%", "correct"},
                {allLearned + " / " + allTotal, "questions learned"}};
        int tw = (pw - 24 - 8) / 3;
        for (int i = 0; i < tiles.length; i++) {
            int tx = x + i * (tw + 4);
            UI.round(ctx, tx, py + 22, tw, 16, UI.INSET);
            int vw = textRenderer.getWidth(tiles[i][0]);
            ctx.drawText(textRenderer, tiles[i][0], tx + 6, py + 26, i == 1 ? accColor(acc) : UI.WHITE, false);
            ctx.drawText(textRenderer, textRenderer.trimToWidth(tiles[i][1], tw - vw - 16), tx + 10 + vw, py + 26, UI.MUTED, false);
        }

        // Column headings.
        int hy = py + 44, accR = end, doneR = end - 34, barX = doneR - 34 - 58;
        ctx.drawText(textRenderer, textRenderer.trimToWidth("Topic (click to practise)", barX - x - 6), x, hy, UI.MUTED, false);
        ctx.drawText(textRenderer, "Mastery", barX, hy, UI.MUTED, false);
        right(ctx, "Done", doneR, hy, UI.MUTED);
        right(ctx, "Right", accR, hy, UI.MUTED);

        Content.Topic hover = null;
        int rows = visibleRows();
        for (int i = scroll; i < topics.size() && i < scroll + rows; i++) {
            Content.Topic t = topics.get(i);
            int y = listTop() + (i - scroll) * ROW, s = p().score(t.id()), n = p().answered(t.id());
            int[] row = {x - 4, y - 2, split - 4, ROW};
            if (UI.in(row, mx, my)) { UI.round(ctx, row[0], row[1], row[2], row[3], UI.TILE); hover = t; }
            ctx.drawText(textRenderer, textRenderer.trimToWidth(t.name(), barX - x - 6), x, y, UI.WHITE, false);
            for (int k = 0; k < 5; k++)
                ctx.fill(barX + k * 12, y + 1, barX + k * 12 + 10, y + 7, s >= (k + 1) * 2 ? UI.VIOLET : s > k * 2 ? UI.VIOLET_DARK : UI.INSET);
            right(ctx, n == 0 ? "–" : String.valueOf(n), doneR, y, n == 0 ? UI.MUTED : UI.WHITE);
            int a = Profile.accuracy(p().right(t.id()), n);
            right(ctx, a < 0 ? "–" : a + "%", accR, y, accColor(a));
        }
        if (maxScroll() > 0) { // slim scrollbar
            int top = listTop() - 2, h = rows * ROW, bar = Math.max(10, h * rows / topics.size());
            int by = top + (h - bar) * scroll / maxScroll();
            ctx.fill(x + split - 5, top, x + split - 3, top + h, UI.INSET);
            ctx.fill(x + split - 5, by, x + split - 3, by + bar, UI.VIOLET_LIGHT);
        }

        if (split < pw - 24) {
            int rx = px + split + 16, rw = pw - split - 28, y = py + 44;
            ctx.drawText(textRenderer, "To revisit", rx, y, UI.MUTED, false);
            y += 2;
            if (p().mistakes.isEmpty()) ctx.drawText(textRenderer, "Nothing yet. Nice work!", rx, y + 12, UI.GREEN, false);
            for (Profile.Mistake m : p().mistakes) {
                Content.Challenge c = PsycheClient.CONTENT.byId(m.id);
                if (c == null) continue;
                if ((y += 12) > listBottom() - 20) break;
                ctx.drawText(textRenderer, textRenderer.trimToWidth("✗ " + (m.given == null || m.given.isBlank() ? "(no answer)" : m.given), rw), rx, y, UI.RED, false);
                ctx.drawText(textRenderer, textRenderer.trimToWidth("✓ " + c.answer, rw), rx, y += 10, UI.GREEN, false);
                if (m.why != null && y + 22 <= listBottom())
                    ctx.drawText(textRenderer, textRenderer.trimToWidth("⚠ " + m.why, rw), rx, y += 10, UI.AMBER, false);
            }
        }
        if (hover != null) {
            String id = hover.id();
            String tip = hover.rule() + (hover.src().isEmpty() ? "" : "\n(" + hover.src() + ")")
                    + "\nLearned " + learned.getOrDefault(id, 0) + " of " + total.getOrDefault(id, 0) + " questions · new ones start at "
                    + Profile.Mode.of(p().score(id)).label;
            List<OrderedText> lines = new ArrayList<>();
            for (String part : tip.split("\n")) lines.addAll(textRenderer.wrapLines(Text.literal(part), 230));
            ctx.drawOrderedTooltip(textRenderer, lines, mx, my);
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(v)));
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int split = split(), rows = visibleRows();
        for (int i = scroll; i < topics.size() && i < scroll + rows; i++) {
            int y = listTop() + (i - scroll) * ROW;
            if (UI.in(new int[]{px + 8, y - 2, split - 4, ROW}, mx, my)) {
                Content.Challenge c = PsycheClient.CONTENT.pick(null, topics.get(i).id(), p(), PsycheClient.RND);
                if (c != null) client.setScreen(new ChallengeScreen(c, "review"));
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }
}
