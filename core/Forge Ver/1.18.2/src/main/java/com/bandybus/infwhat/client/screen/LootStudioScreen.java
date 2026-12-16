package com.bandybus.infwhat.client.screen;

import org.lwjgl.opengl.GL11;
import com.mojang.blaze3d.systems.RenderSystem;
import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.loot.LootStudioService;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.ChatFormatting;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class LootStudioScreen extends Screen {
    private static final int ROW_H = 26;
    private static final int VISIBLE = 4;
    private static final int PANEL_W = 220;
    private static final int PANEL_H = 150;
    private final List<EntityType<?>> entities = new ArrayList<>();
    private final List<EntityType<?>> allEntities = new ArrayList<>();
    private EditBox searchField;
    private int left;
    private int top;
    private int scroll;
    private int selected = -1;
    private int lastClick = -1;
    private long lastClickTime;

    public LootStudioScreen() {
        super(new TextComponent("生物掉落表编辑器"));
    }

    @Override
    protected void init() {
        entities.clear();
        java.util.List<EntityType<?>> listed = LootStudioService.listEntities();
        InfinityWhat.LOGGER.info("loot list entities={} registry={}", listed.size(), net.minecraftforge.registries.ForgeRegistries.ENTITIES.getValues().size());
        for (EntityType<?> type : listed) {
            if (isLiving(type)) {
                entities.add(type);
            }
        }
        allEntities.clear();
        allEntities.addAll(entities);
        left = (width - PANEL_W) / 2;
        top = (height - PANEL_H) / 2;
        searchField = new EditBox(font, left + 6, top + PANEL_H + 4, PANEL_W - 12, 18,
                new TextComponent("search"));
        searchField.setSuggestion("搜索名称/拼音，@只搜ID");
        searchField.setResponder(value -> {
            scroll = 0;
            selected = -1;
            applyFilter();
        });
        addRenderableWidget(searchField);
    }

    private boolean isLiving(EntityType<?> type) {
        return type.getCategory() != MobCategory.MISC;
    }

    private void applyFilter() {
        String query = searchField == null ? "" : searchField.getValue().trim().toLowerCase();
        entities.clear();
        for (EntityType<?> type : allEntities) {
            ResourceLocation id = type.getRegistryName();
            if (id == null) continue;
            String name = type.getDescription().getString().toLowerCase();
            if (query.startsWith("@")) {
                if (id.toString().toLowerCase().contains(query.substring(1))) entities.add(type);
                continue;
            }
            String py = pinyin(name);
            String initials = pinyinInitials(name);
            String haystack = name + " " + id.toString().toLowerCase() + " "
                    + py.replace(" ", "") + " " + initials;
            if (query.isEmpty() || haystack.contains(query)) entities.add(type);
        }
    }

    private String pinyin(String text) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            String syllable = pinyinOf(text.charAt(i));
            if (!syllable.isEmpty()) out.append(syllable).append(' ');
        }
        return out.toString().trim();
    }

    private String pinyinInitials(String text) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            String syllable = pinyinOf(text.charAt(i));
            if (!syllable.isEmpty()) out.append(syllable.charAt(0));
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
    public void render(PoseStack matrixStack, int mouseX, int mouseY, float partialTick) {
        renderBackground(matrixStack, (int) partialTick);
        GuiComponent.fill(matrixStack, left, top, left + PANEL_W, top + PANEL_H, 0xE012171A);
        GuiComponent.fill(matrixStack, left, top, left + PANEL_W, top + 1, 0xFF070B0E);
        GuiComponent.fill(matrixStack, left, top + PANEL_H - 1, left + PANEL_W, top + PANEL_H, 0xFF070B0E);
        font.draw(matrixStack, "生物掉落表编辑器", left + 8, top + 7, 0xFF7FD08A);
        font.draw(matrixStack, entities.size() + " mobs", left + PANEL_W - 48, top + 7, 0xFF7A8A92);
        font.draw(matrixStack, "double-click a row to edit drops", left + 8, top + 17, 0xFF7A8A92);

        int first = Math.min(scroll, Math.max(0, entities.size() - VISIBLE));
        for (int i = first; i < Math.min(entities.size(), first + VISIBLE); i++) {
            int y = top + 30 + (i - first) * ROW_H;
            if (i == selected) {
                GuiComponent.fill(matrixStack, left + 6, y, left + PANEL_W - 6, y + ROW_H - 2, 0xFF256B43);
            }
            EntityType<?> type = entities.get(i);
            Entity entity = type.create(Minecraft.getInstance().level);
            if (entity instanceof LivingEntity) {
                drawEntityClipped(left + 16, y + 22, previewScale((LivingEntity) entity, 11),
                        (float) (left + 16) - mouseX, (float) (y + 22) - mouseY, (LivingEntity) entity,
                        left + 2, y + 1, left + 32, y + ROW_H - 3);
            }
            font.draw(matrixStack, type.getDescription().getString(), left + 36, y + 4, 0xFFF0F5F7);
            ResourceLocation id = type.getRegistryName();
            font.draw(matrixStack, id == null ? "?" : id.toString(), left + 36, y + 15, 0xFF7A8A92);
        }
        super.render(matrixStack, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int index = rowAt(mouseX, mouseY);
        if (index >= 0) {
            long now = System.currentTimeMillis();
            if (index == lastClick && now - lastClickTime <= 500) {
                EntityType<?> type = entities.get(index);
                ResourceLocation table = LootStudioService.defaultLootTable(type);
                if (table != null) {
                    Minecraft.getInstance().setScreen(new LootStudioDetailScreen(type, table));
                }
            } else {
                selected = index;
                lastClick = index;
                lastClickTime = now;
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (!entities.isEmpty()) {
            scroll = Math.max(0, Math.min(entities.size() - VISIBLE,
                    scroll - (int) Math.signum(delta)));
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static int previewScale(LivingEntity entity, int base) {
        float height = Math.max(0.5F, entity.getBbHeight());
        float factor = Math.min(1.0F, 1.8F / height);
        return Math.max(2, Math.round(base * factor));
    }

    private static void drawEntityClipped(int x, int y, int scale,
                                          float mouseX, float mouseY, LivingEntity entity,
                                          int x1, int y1, int x2, int y2) {
        Minecraft mc = Minecraft.getInstance();
        int guiScale = (int) mc.getWindow().getGuiScale();
        int fbHeight = mc.getWindow().getHeight();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(x1 * guiScale, fbHeight - y2 * guiScale,
                (x2 - x1) * guiScale, (y2 - y1) * guiScale);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        InventoryScreen.renderEntityInInventory(x, y, scale, mouseX, mouseY, entity);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
