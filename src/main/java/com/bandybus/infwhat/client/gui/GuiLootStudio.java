package com.bandybus.infwhat.client.gui;

import com.bandybus.infwhat.client.LootStudioClient;
import com.bandybus.infwhat.loot.LootStudioService;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Loot Studio entity list: left preview, middle name/id, double-click opens the drops. */
public class GuiLootStudio extends GuiScreen {

    private static final int ROW_H = 26;
    private static final int VISIBLE = 4;
    private static final int PANEL_W = 220;
    private static final int PANEL_H = 150;

    private final List<String> allEntities = new ArrayList<String>();
    private final List<String> entities = new ArrayList<String>();
    private final Map<String, String> displayNames = new HashMap<String, String>();
    private GuiTextField searchField;
    private String lastSearch = "";
    private int left;
    private int top;
    private int scroll;
    private int selected = -1;
    private int lastClick = -1;
    private long lastClickTime;

    @Override
    public void initGui() {
        super.initGui();
        allEntities.clear();
        displayNames.clear();
        for (String id : LootStudioService.listEntities()) {
            allEntities.add(id);
            displayNames.put(id, LootStudioService.entityDisplayName(id));
        }
        left = (width - PANEL_W) / 2;
        top = (height - PANEL_H) / 2;
        searchField = new GuiTextField(0, GuiCompat.font(), left + 6, top + PANEL_H + 4,
                PANEL_W - 12, 18);
        searchField.setMaxStringLength(64);
        searchField.setText(lastSearch);
        applyFilter();
    }

    private void applyFilter() {
        String query = searchField == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        lastSearch = searchField == null ? "" : searchField.getText();
        entities.clear();
        for (String id : allEntities) {
            String display = displayNames.containsKey(id) ? displayNames.get(id) : id;
            String idLower = id.toLowerCase(Locale.ROOT);
            if (query.startsWith("@")) {
                if (idLower.contains(query.substring(1))) {
                    entities.add(id);
                }
                continue;
            }
            String haystack = display.toLowerCase(Locale.ROOT) + " " + idLower + " "
                    + pinyin(display).replace(" ", "") + " " + pinyinInitials(display);
            if (query.isEmpty() || haystack.contains(query)) {
                entities.add(id);
            }
        }
        if (scroll > Math.max(0, entities.size() - VISIBLE)) {
            scroll = Math.max(0, entities.size() - VISIBLE);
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
        int first = Math.min(scroll, Math.max(0, entities.size() - VISIBLE));
        for (int i = first; i < Math.min(entities.size(), first + VISIBLE); i++) {
            int y = top + 30 + (i - first) * ROW_H;
            if (mouseX >= left + 6 && mouseX < left + PANEL_W - 6
                    && mouseY >= y && mouseY < y + ROW_H - 2) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (searchField != null) {
            searchField.updateCursorCounter();
            if (!lastSearch.equals(searchField.getText())) {
                applyFilter();
            }
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        GuiCompat.rect(left, top, left + PANEL_W, top + PANEL_H, 0xE012171A);
        GuiCompat.rect(left, top, left + PANEL_W, top + 1, 0xFF070B0E);
        GuiCompat.rect(left, top + PANEL_H - 1, left + PANEL_W, top + PANEL_H, 0xFF070B0E);
        GuiCompat.text("生物掉落表编辑器", left + 8, top + 7, 0xFF7FD08A);
        GuiCompat.text(entities.size() + " mobs", left + PANEL_W - 48, top + 7, 0xFF7A8A92);
        GuiCompat.text("double-click a row to edit drops", left + 8, top + 17, 0xFF7A8A92);

        int first = Math.min(scroll, Math.max(0, entities.size() - VISIBLE));
        for (int i = first; i < Math.min(entities.size(), first + VISIBLE); i++) {
            int y = top + 30 + (i - first) * ROW_H;
            if (i == selected) {
                GuiCompat.rect(left + 6, y, left + PANEL_W - 6, y + ROW_H - 2, 0xFF256B43);
            }
            String id = entities.get(i);
            EntityLivingBase preview = LootStudioClient.createPreview(id);
            if (preview != null) {
                LootStudioEntityRenderer.drawClipped(left + 16, y + 22,
                        LootStudioEntityRenderer.previewScale(preview, 12),
                        (float) (left + 16) - mouseX, (float) (y + 22) - mouseY,
                        preview, left + 2, y + 1, 32, ROW_H - 3);
            }
            GuiCompat.text(displayNames.containsKey(id) ? displayNames.get(id) : id,
                    left + 36, y + 4, 0xFFF0F5F7);
            GuiCompat.text(id, left + 36, y + 15, 0xFF7A8A92);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
        if (searchField != null) {
            searchField.drawTextBox();
        }
    }

    private void drawEntityClipped(int posX, int posY, int scale, float mouseX, float mouseY,
                                   EntityLivingBase entity, int clipX, int clipY,
                                   int clipW, int clipH) {
        int sf = new ScaledResolution(mc).getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(clipX * sf, mc.displayHeight - (clipY + clipH) * sf,
                clipW * sf, clipH * sf);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GuiInventory.drawEntityOnScreen(posX, posY, scale, mouseX, mouseY, entity);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    private int previewScale(EntityLivingBase entity, int base) {
        float height = Math.max(0.5F, entity.height);
        float factor = Math.min(1.0F, 1.8F / height);
        return Math.max(2, Math.round(base * factor));
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (searchField != null) {
            searchField.mouseClicked(mouseX, mouseY, mouseButton);
        }
        int index = rowAt(mouseX, mouseY);
        if (index >= 0) {
            if (searchField != null) {
                searchField.setFocused(false);
            }
            long now = System.currentTimeMillis();
            if (index == lastClick && now - lastClickTime <= 500) {
                String id = entities.get(index);
                ResourceLocation table = LootStudioService.defaultLootTable(id);
                if (table != null) {
                    mc.displayGuiScreen(new GuiLootStudioDetail(id, table));
                    return;
                }
            } else {
                selected = index;
                lastClick = index;
                lastClickTime = now;
            }
            return;
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0 && !entities.isEmpty()) {
            scroll = Math.max(0, Math.min(Math.max(0, entities.size() - VISIBLE),
                    scroll - (int) Math.signum(wheel)));
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(null);
            return;
        }
        if (searchField != null && searchField.isFocused()) {
            if (keyCode == Keyboard.KEY_UP) {
                scroll = Math.max(0, scroll - 1);
            } else if (keyCode == Keyboard.KEY_DOWN) {
                scroll = Math.min(Math.max(0, entities.size() - VISIBLE), scroll + 1);
            } else {
                searchField.textboxKeyTyped(typedChar, keyCode);
            }
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
