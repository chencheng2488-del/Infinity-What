package com.bandybus.infwhat.client.screen;

import org.lwjgl.opengl.GL11;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.chat.TextComponent;
import static net.minecraft.client.gui.GuiComponent.fill;
import com.bandybus.infwhat.loot.LootStudioService;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Entity list; double-click a row to open the drop editor. */
public class LootStudioScreen extends Screen {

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

    private final List<EntityType<?>> entities = new ArrayList<>();
    private final List<EntityType<?>> allEntities = new ArrayList<>();
    private EditBox searchField;
    private final Map<EntityType<?>, LivingEntity> previews = new HashMap<>();
    private int left;
    private int top;
    private int scroll;
    private int selected = -1;
    private int lastClick = -1;
    private long lastClickTime;

    public LootStudioScreen() {
        super(new TranslatableComponent("screen.infwhat.mob_loot_editor"));
    }

    @Override
    protected void init() {
        entities.clear();
        for (EntityType<?> type : Registry.ENTITY_TYPE) {
            if (LootStudioService.defaultLootTable(type) != null && isBiological(type)) {
                entities.add(type);
            }
        }
        entities.sort((a, b) -> EntityType.getKey(a).toString().compareTo(EntityType.getKey(b).toString()));
        allEntities.clear();
        allEntities.addAll(entities);
        this.left = (this.width - PANEL_W) / 2;
        this.top = (this.height - PANEL_H) / 2;
        this.searchField = new EditBox(this.font, left + 6, top + PANEL_H + 4, PANEL_W - 12, 18,
                new TextComponent("搜索名称或 @ID"));
        this.searchField.setMaxLength(64);
        this.searchField.setResponder(value -> {
            scroll = 0;
            selected = -1;
            applyFilter();
        });
        addRenderableWidget(this.searchField);
    }

    private void applyFilter() {
        String query = searchField == null ? "" : searchField.getValue().trim().toLowerCase();
        entities.clear();
        for (EntityType<?> type : allEntities) {
            ResourceLocation id = EntityType.getKey(type);
            String name = type.getDescription().getString().toLowerCase();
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
    public void render(PoseStack graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        fill(graphics, left - 1, top - 1, left + PANEL_W + 1, top + PANEL_H + 1, PANEL_BORDER);
        fill(graphics, left, top, left + PANEL_W, top + PANEL_H, PANEL_BG);
        this.font.drawShadow(graphics, new TranslatableComponent("screen.infwhat.mob_loot_editor"), left + 8, top + 7, TEXT_ACCENT);
        this.font.drawShadow(graphics, new TextComponent("click a row to edit drops"), left + 8, top + 18, TEXT_MUTED);

        int first = Math.min(scroll, Math.max(0, entities.size() - VISIBLE_ROWS));
        int last = Math.min(entities.size(), first + VISIBLE_ROWS);
        for (int index = first; index < last; index++) {
            EntityType<?> type = entities.get(index);
            int rowY = top + 30 + (index - first) * ROW_H;
            boolean hovered = rowAt(mouseX, mouseY) == index;
            if (index == selected) {
                fill(graphics, left + 6, rowY, left + PANEL_W - 6, rowY + ROW_H - 2, ROW_SELECTED);
            } else if (hovered) {
                fill(graphics, left + 6, rowY, left + PANEL_W - 6, rowY + ROW_H - 2, ROW_HOVER);
            }

            LivingEntity preview = unstablePreview(type) ? null
                    : previews.computeIfAbsent(type, this::createPreview);
            if (preview != null) {
                stabilize(preview);
                int modelScale = previewScale(preview, 12);
                ;
                try {
                    drawEntityClipped(left + 18, rowY + ROW_H - 4, modelScale,
                        (float) (left + 16) - (float) mouseX, (float) (rowY + ROW_H - 4) - (float) mouseY,
                        preview, left + 2, rowY, left + 32, rowY + ROW_H - 2);
                } catch (RuntimeException ignored) {
                    // Skip renderers that need live block/entity data.
                } finally {
                    ;
                }
            }
            String name = type.getDescription().getString();
            ResourceLocation id = EntityType.getKey(type);
            this.font.drawShadow(graphics, name, left + 36, rowY + 4, TEXT);
            this.font.drawShadow(graphics, id.toString(), left + 36, rowY + 15, TEXT_MUTED);
            this.font.drawShadow(graphics, ">", left + PANEL_W - 12, rowY + 8, TEXT_MUTED);
        }

        if (entities.size() > VISIBLE_ROWS) {
            this.font.drawShadow(graphics, (first + 1) + "/" + entities.size(), left + PANEL_W - 48, top + 7, TEXT_MUTED);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private boolean isBiological(EntityType<?> type) {
        try {
            Entity entity = type.create(Minecraft.getInstance().level);
            return entity instanceof LivingEntity
                    && !(entity instanceof net.minecraft.world.entity.decoration.ArmorStand);
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    private boolean unstablePreview(EntityType<?> type) {
        ResourceLocation id = EntityType.getKey(type);
        return id.getPath().contains("animated");
    }

    private void stabilize(LivingEntity entity) {
        entity.tickCount = 0;
        entity.setDeltaMovement(0, 0, 0);
        entity.setYRot(0);
        entity.setXRot(0);
        entity.yHeadRot = 0;
        entity.yBodyRot = 0;
        entity.animationSpeed = 0.0F;
        entity.hurtTime = 0;
    }

    private int previewScale(LivingEntity entity, int base) {
        float height = Math.max(0.5F, entity.getBbHeight());
        float factor = Math.min(1.0F, 1.8F / height);
        return Math.max(2, Math.round(base * factor));
    }

    private LivingEntity createPreview(EntityType<?> type) {
        try {
            Entity entity = type.create(Minecraft.getInstance().level);
            return entity instanceof LivingEntity living ? living : null;
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int index = rowAt(mouseX, mouseY);
            if (index >= 0) {
                long now = System.currentTimeMillis();
                if (index == lastClick && now - lastClickTime <= 500) {
                    Minecraft.getInstance().setScreen(new LootStudioDetailScreen(entities.get(index)));
                } else {
                    selected = index;
                    lastClick = index;
                    lastClickTime = now;
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (entities.size() > VISIBLE_ROWS) {
            scroll = Math.max(0, Math.min(entities.size() - VISIBLE_ROWS,
                    scroll + (delta < 0 ? 1 : -1)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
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
