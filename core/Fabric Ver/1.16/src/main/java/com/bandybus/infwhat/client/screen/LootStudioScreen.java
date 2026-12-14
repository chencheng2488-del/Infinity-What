package com.bandybus.infwhat.client.screen;

import static net.minecraft.class_332.method_25294;
import com.bandybus.infwhat.loot.LootStudioService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.class_1297;
import net.minecraft.class_1299;
import net.minecraft.class_1309;
import net.minecraft.class_2378;
import net.minecraft.class_2585;
import net.minecraft.class_2588;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_342;
import net.minecraft.class_437;
import net.minecraft.class_4587;
import net.minecraft.class_490;

/** Entity list; double-click a row to open the drop editor. */
public class LootStudioScreen extends class_437 {

    private static final int ROW_H = 26;
    private static final int VISIBLE_ROWS = 4;
    private static final int PANEL_W = 220;
    private static final int PANEL_H = 150;

    private static final int PANEL_BG = 0xE012171A;
    private static final int PANEL_BORDER = 0xFF070B0E;
    private static final int ROW_SELECTED = 0xFF256B43;
    private static final int ROW_HOVER = 0xFF303B42;
    private static final int TEXT = 0xFFF0F5F7;
    private static final int TEXT_MUTED = 0xFF7A8A92;
    private static final int TEXT_ACCENT = 0xFF7FD08A;

    private final List<class_1299<?>> entities = new ArrayList<>();
    private final List<class_1299<?>> allEntities = new ArrayList<>();
    private class_342 searchField;
    private final Map<class_1299<?>, class_1309> previews = new HashMap<>();
    private int left;
    private int top;
    private int scroll;
    private int selected = -1;
    private int lastClick = -1;
    private long lastClickTime;

    public LootStudioScreen() {
        super(new class_2588("screen.infwhat.mob_loot_editor"));
    }

    @Override
    protected void method_25426() {
        entities.clear();
        for (class_1299<?> type : class_2378.field_11145) {
            if (LootStudioService.defaultLootTable(type) != null && isBiological(type)) {
                entities.add(type);
            }
        }
        entities.sort((a, b) -> class_1299.method_5890(a).toString().compareTo(class_1299.method_5890(b).toString()));
        allEntities.clear();
        allEntities.addAll(entities);
        this.left = (this.field_22789 - PANEL_W) / 2;
        this.top = (this.field_22790 - PANEL_H) / 2;
        this.searchField = new class_342(this.field_22793, left + 6, top + PANEL_H + 4, PANEL_W - 12, 18,
                new class_2585("搜索名称或 @ID"));
        this.searchField.method_1880(64);
        this.searchField.method_1863(value -> {
            scroll = 0;
            selected = -1;
            applyFilter();
        });
        method_25411(this.searchField);
    }

    private void applyFilter() {
        String query = searchField == null ? "" : searchField.method_1882().trim().toLowerCase();
        entities.clear();
        for (class_1299<?> type : allEntities) {
            class_2960 id = class_1299.method_5890(type);
            String name = type.method_5897().getString().toLowerCase();
            if (query.startsWith("@")) {
                if (id.toString().toLowerCase().contains(query.substring(1))) {
                    entities.add(type);
                }
                continue;
            }
            String pinyin = pinyin(name);
            String initials = pinyinInitials(name);
            String haystack = name + " " + id.toString().toLowerCase() + " "
                    + pinyin.replace(" ", "") + " " + initials;
            if (query.isEmpty() || haystack.contains(query)) {
                entities.add(type);
            }
        }
    }

    private String pinyin(String text) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            String syllable = pinyinOf(text.charAt(i));
            if (!syllable.isEmpty()) {
                out.append(syllable).append(' ');
            }
        }
        return out.toString().trim();
    }

    private String pinyinInitials(String text) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            String syllable = pinyinOf(text.charAt(i));
            if (!syllable.isEmpty()) {
                out.append(syllable.charAt(0));
            }
        }
        return out.toString();
    }

    private static String pinyinOf(char c) {
        switch (c) {
            case '猪': return "zhu";
            case '牛': return "niu";
            case '羊': return "yang";
            case '鸡': return "ji";
            case '僵': return "jiang";
            case '尸': return "shi";
            case '骷': return "ku";
            case '髅': return "lou";
            case '苦': return "ku";
            case '力': return "li";
            case '怕': return "pa";
            case '蜘': return "zhi";
            case '蛛': return "zhu";
            case '末': return "mo";
            case '影': return "ying";
            case '人': return "ren";
            case '村': return "cun";
            case '民': return "min";
            case '守': return "shou";
            case '卫': return "wei";
            case '者': return "zhe";
            case '溺': return "ni";
            case '壳': return "ke";
            case '凋': return "diao";
            case '灵': return "ling";
            case '龙': return "long";
            case '史': return "shi";
            case '莱': return "lai";
            case '姆': return "mu";
            case '岩': return "yan";
            case '浆': return "jiang";
            case '怪': return "guai";
            case '幻': return "huan";
            case '翼': return "yi";
            case '掠': return "lve";
            case '夺': return "duo";
            case '道': return "dao";
            case '唤': return "huan";
            case '魔': return "mo";
            case '女': return "nv";
            case '巫': return "wu";
            case '铁': return "tie";
            case '傀': return "kui";
            case '儡': return "lei";
            case '雪': return "xue";
            case '豹': return "bao";
            case '猫': return "mao";
            case '狼': return "lang";
            case '马': return "ma";
            case '驴': return "lv";
            case '骡': return "luo";
            case '驼': return "tuo";
            case '兔': return "tu";
            case '鱼': return "yu";
            case '鱿': return "you";
            case '海': return "hai";
            case '豚': return "tun";
            case '龟': return "gui";
            case '熊': return "xiong";
            case '狐': return "hu";
            case '狸': return "li";
            case '蜜': return "mi";
            case '蜂': return "feng";
            case '烈': return "lie";
            case '焰': return "yan";
            case '恶': return "e";
            case '魂': return "hun";
            case '疣': return "you";
            case '兽': return "shou";
            case '蠹': return "du";
            case '虫': return "chong";
            case '深': return "shen";
            case '远': return "yuan";
            case '古': return "gu";
            case '劫': return "jie";
            case '潜': return "qian";
            case '贝': return "bei";
            case '流': return "liu";
            case '浪': return "lang";
            case '蝙': return "bian";
            case '蝠': return "fu";
            case '蘑': return "mo";
            case '菇': return "gu";
            case '北': return "bei";
            case '极': return "ji";
            case '商': return "shang";
            case '恼': return "nao";
            case '鬼': return "gui";
            case '监': return "jian";
            case '悦': return "yue";
            case '青': return "qing";
            case '蛙': return "wa";
            case '蝌': return "ke";
            case '蚪': return "dou";
            case '美': return "mei";
            case '西': return "xi";
            case '螈': return "yuan";
            case '山': return "shan";
            case '发': return "fa";
            case '光': return "guang";
            case '蛮': return "man";
            case '兵': return "bing";
            case '骑': return "qi";
            case '士': return "shi";
            case '零': return "ling";
            default: return "";
        }
    }

    private int rowAt(double mouseX, double mouseY) {
        int first = Math.min(scroll, Math.max(0, entities.size() - VISIBLE_ROWS));
        int last = Math.min(entities.size(), first + VISIBLE_ROWS);
        for (int index = first; index < last; index++) {
            int rowY = top + 30 + (index - first) * ROW_H;
            if (mouseX >= left + 6 && mouseX < left + PANEL_W - 6
                    && mouseY >= rowY && mouseY < rowY + ROW_H - 2) {
                return index;
            }
        }
        return -1;
    }

    @Override
    public void method_25394(class_4587 graphics, int mouseX, int mouseY, float partialTick) {
        this.method_25420(graphics);
        method_25294(graphics, left - 1, top - 1, left + PANEL_W + 1, top + PANEL_H + 1, PANEL_BORDER);
        method_25294(graphics, left, top, left + PANEL_W, top + PANEL_H, PANEL_BG);
        this.field_22793.method_27517(graphics, new class_2588("screen.infwhat.mob_loot_editor"), left + 8, top + 7, TEXT_ACCENT);
        this.field_22793.method_27517(graphics, new class_2585("click a row to edit drops"), left + 8, top + 18, TEXT_MUTED);

        int first = Math.min(scroll, Math.max(0, entities.size() - VISIBLE_ROWS));
        int last = Math.min(entities.size(), first + VISIBLE_ROWS);
        for (int index = first; index < last; index++) {
            class_1299<?> type = entities.get(index);
            int rowY = top + 30 + (index - first) * ROW_H;
            boolean hovered = rowAt(mouseX, mouseY) == index;
            if (index == selected) {
                method_25294(graphics, left + 6, rowY, left + PANEL_W - 6, rowY + ROW_H - 2, ROW_SELECTED);
            } else if (hovered) {
                method_25294(graphics, left + 6, rowY, left + PANEL_W - 6, rowY + ROW_H - 2, ROW_HOVER);
            }

            class_1309 preview = unstablePreview(type) ? null
                    : previews.computeIfAbsent(type, this::createPreview);
            if (preview != null) {
                stabilize(preview);
                int modelScale = previewScale(preview, 12);
                ;
                try {
                    class_490.method_2486(left + 18, rowY + ROW_H - 4, modelScale, (float) (left + 16) - (float) mouseX, (float) (rowY + ROW_H - 4) - (float) mouseY, preview);
                } catch (RuntimeException ignored) {
                    // Skip renderers that need live block/entity data.
                } finally {
                    ;
                }
            }
            String name = type.method_5897().getString();
            class_2960 id = class_1299.method_5890(type);
            this.field_22793.method_1720(graphics, name, left + 36, rowY + 4, TEXT);
            this.field_22793.method_1720(graphics, id.toString(), left + 36, rowY + 15, TEXT_MUTED);
            this.field_22793.method_1720(graphics, ">", left + PANEL_W - 12, rowY + 8, TEXT_MUTED);
        }

        if (entities.size() > VISIBLE_ROWS) {
            this.field_22793.method_1720(graphics, (first + 1) + "/" + entities.size(), left + PANEL_W - 48, top + 7, TEXT_MUTED);
        }
        super.method_25394(graphics, mouseX, mouseY, partialTick);
    }

    private boolean isBiological(class_1299<?> type) {
        try {
            class_1297 entity = type.method_5883(class_310.method_1551().field_1687);
            return entity instanceof class_1309
                    && !(entity instanceof net.minecraft.class_1531);
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    private boolean unstablePreview(class_1299<?> type) {
        class_2960 id = class_1299.method_5890(type);
        return id.method_12832().contains("animated");
    }

    private void stabilize(class_1309 entity) {
        entity.field_6012 = 0;
        entity.method_18800(0, 0, 0);
        entity.field_6031 = 0;
        entity.field_5965 = 0;
        entity.field_6241 = 0;
        entity.field_6283 = 0;
        entity.field_6225 = 0.0F;
        entity.field_6235 = 0;
    }

    private int previewScale(class_1309 entity, int base) {
        float height = Math.max(0.5F, entity.method_17682());
        float factor = Math.min(1.0F, 1.8F / height);
        return Math.max(2, Math.round(base * factor));
    }

    private class_1309 createPreview(class_1299<?> type) {
        try {
            class_1297 entity = type.method_5883(class_310.method_1551().field_1687);
            return entity instanceof class_1309 ? (class_1309) entity : null;
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    @Override
    public boolean method_25402(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int index = rowAt(mouseX, mouseY);
            if (index >= 0) {
                long now = System.currentTimeMillis();
                if (index == lastClick && now - lastClickTime <= 500) {
                    class_310.method_1551().method_1507(new LootStudioDetailScreen(entities.get(index)));
                } else {
                    selected = index;
                    lastClick = index;
                    lastClickTime = now;
                }
                return true;
            }
        }
        return super.method_25402(mouseX, mouseY, button);
    }

    @Override
    public boolean method_25401(double mouseX, double mouseY, double delta) {
        if (entities.size() > VISIBLE_ROWS) {
            scroll = Math.max(0, Math.min(entities.size() - VISIBLE_ROWS,
                    scroll + (delta < 0 ? 1 : -1)));
            return true;
        }
        return super.method_25401(mouseX, mouseY, delta);
    }

    @Override
    public boolean method_25421() {
        return false;
    }
}
