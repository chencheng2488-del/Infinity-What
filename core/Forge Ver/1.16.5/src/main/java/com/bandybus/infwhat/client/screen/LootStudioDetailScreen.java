package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.loot.LootStudioService;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.inventory.InventoryScreen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.StringTextComponent;
import org.lwjgl.opengl.GL11;

public class LootStudioDetailScreen extends Screen {
    private final EntityType<?> type;
    private final ResourceLocation table;
    private final LivingEntity preview;
    private final java.util.List<String> drops = new java.util.ArrayList<>();
    private TextFieldWidget itemField;
    private TextFieldWidget weightField;
    private TextFieldWidget minField;
    private TextFieldWidget maxField;
    private String status = "Loading...";
    private String rawJson = "{}";
    private int selected;
    private int panelW;
    private int panelH;
    private int panelLeft;
    private int panelTop;

    public LootStudioDetailScreen(EntityType<?> type, ResourceLocation table) {
        super(new StringTextComponent("Loot Studio · Drops"));
        this.type = type;
        this.table = table;
        Entity entity = type.create(Minecraft.getInstance().level);
        this.preview = entity instanceof LivingEntity ? (LivingEntity) entity : null;
    }

    @Override
    protected void init() {
        if (Minecraft.getInstance().getConnection() != null) {
            com.bandybus.infwhat.network.ModNetworking.sendLootStudioAction("read", entityId(), "", "", 0, 1, 1, 1);
        }

        panelW = Math.min(260, width - 8);
        panelH = Math.max(120, height - 8);
        panelLeft = (width - panelW) / 2;
        panelTop = (height - panelH) / 2;
        int left = panelLeft;
        int top = panelTop;
        int fieldY = top + panelH - 48;
        int buttonY = top + panelH - 26;
        itemField = new TextFieldWidget(font, left + 4, fieldY, 76, 18,
                new StringTextComponent("item"));
        itemField.setValue("minecraft:diamond");
        addButton(itemField);
        weightField = new TextFieldWidget(font, left + 84, fieldY, 26, 18, new StringTextComponent("weight"));
        weightField.setValue("1");
        addButton(weightField);
        minField = new TextFieldWidget(font, left + 112, fieldY, 26, 18, new StringTextComponent("min"));
        minField.setValue("1");
        addButton(minField);
        maxField = new TextFieldWidget(font, left + 140, fieldY, 26, 18, new StringTextComponent("max"));
        maxField.setValue("1");
        addButton(maxField);
        addButton(new Button(left + panelW - 82, fieldY, 78, 20, new StringTextComponent("Add"),
                button -> addDrop()));
        addButton(new Button(left + 4, buttonY, 38, 20, new StringTextComponent("Save"),
                button -> saveDrop()));
        addButton(new Button(left + 44, buttonY, 38, 20, new StringTextComponent("Del"),
                button -> deleteDrop()));
        addButton(new Button(left + 84, buttonY, 42, 20, new StringTextComponent("JSON"),
                button -> openJsonEditor(false)));
        addButton(new Button(left + 128, buttonY, 54, 20, new StringTextComponent("Complex"),
                button -> openJsonEditor(true)));
        addButton(new Button(left + 184, buttonY, 50, 20, new StringTextComponent("Back"),
                button -> Minecraft.getInstance().setScreen(new LootStudioScreen())));
    }

    public void acceptData(String table, String json) {
        if (!this.table.toString().equals(table)) return;
        rawJson = json;
        drops.clear();
        try {
            com.google.gson.JsonObject root = new com.google.gson.JsonParser().parse(json).getAsJsonObject();
            com.google.gson.JsonArray pools = root.has("pools") && root.get("pools").isJsonArray()
                    ? root.getAsJsonArray("pools") : new com.google.gson.JsonArray();
            for (int p = 0; p < pools.size(); p++) {
                com.google.gson.JsonObject pool = pools.get(p).getAsJsonObject();
                com.google.gson.JsonArray entries = pool.has("entries") && pool.get("entries").isJsonArray()
                        ? pool.getAsJsonArray("entries") : new com.google.gson.JsonArray();
                for (int i = 0; i < entries.size(); i++) {
                    com.google.gson.JsonElement element = entries.get(i);
                    String label = "complex";
                    if (element.isJsonObject()) {
                        com.google.gson.JsonObject entry = element.getAsJsonObject();
                        if (entry.has("type") && "minecraft:item".equals(entry.get("type").getAsString())
                                && entry.has("name")) {
                            label = entry.get("name").getAsString();
                        }
                    }
                    drops.add("p" + p + " " + label);
                }
            }
            status = drops.isEmpty() ? "No drops." : drops.size() + " drop(s)";
        } catch (RuntimeException error) {
            status = "Invalid loot table";
        }
    }

    public void testAdd() {
        addDrop();
    }

    public void testSave() {
        saveDrop();
    }

    public void testDelete() {
        deleteDrop();
    }

    private String entityId() {
        return type.getRegistryName() == null ? "minecraft:pig" : type.getRegistryName().toString();
    }

    private void openJsonEditor(boolean complexForm) {
        Minecraft.getInstance().setScreen(new LootStudioJsonEditorScreen(
                type, table, rawJson, complexForm));
    }

    private void addDrop() {
        com.bandybus.infwhat.network.ModNetworking.sendLootStudioAction("add", entityId(),
                itemField.getValue(), "", 0, 1, 1, 1);
        status = "Adding...";
    }

    private void saveDrop() {
        com.bandybus.infwhat.network.ModNetworking.sendLootStudioAction("update", entityId(),
                itemField.getValue(), "", Math.max(0, selected), 1, 1, 1);
        status = "Saving...";
    }

    private void deleteDrop() {
        com.bandybus.infwhat.network.ModNetworking.sendLootStudioAction("delete", entityId(),
                "", "", Math.max(0, selected), 1, 1, 1);
        status = "Deleting...";
    }

    private String clip(String text, int maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text;
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            if (font.width(out.toString() + text.charAt(i)) > maxWidth - font.width("...")) {
                break;
            }
            out.append(text.charAt(i));
        }
        return out.append("...").toString();
    }

    @Override
    public void render(MatrixStack matrixStack, int mouseX, int mouseY, float partialTick) {
        renderBackground(matrixStack, (int) partialTick);
        int left = panelLeft;
        int top = panelTop;
        AbstractGui.fill(matrixStack, left, top, left + panelW, top + panelH, 0xE012171A);
        font.draw(matrixStack, "Loot Studio · Drops", left + 8, top + 8, 0xFF7FD08A);
        font.draw(matrixStack, type.getDescription().getString(), left + 8, top + 24, 0xFFF0F5F7);
        font.draw(matrixStack, table.toString(), left + 8, top + 35, 0xFF7A8A92);
        if (preview != null) {
            drawEntityClipped(matrixStack, left + 45, top + 105, previewScale(preview, 24),
                    (float) (left + 45) - mouseX, (float) (top + 105) - mouseY, preview,
                    left + 4, top + 42, left + 92, top + 140);
        }
        font.draw(matrixStack, status, left + 8, top + panelH - 66, 0xFF7A8A92);
        for (int i = 0; i < Math.min(drops.size(), 3); i++) {
            font.draw(matrixStack, clip(drops.get(i), 158), left + 88, top + 54 + i * 12, 0xFFF0F5F7);
        }
        super.render(matrixStack, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static int previewScale(LivingEntity entity, int base) {
        float height = entity.getBbHeight();
        if (height <= 0.0F) {
            return base;
        }
        return (int) (base * Math.max(0.5F, Math.min(1.5F, 1.8F / height)));
    }

    private static void drawEntityClipped(MatrixStack pose, int x, int y, int scale,
                                          float mouseX, float mouseY, LivingEntity entity,
                                          int x1, int y1, int x2, int y2) {
        Minecraft mc = Minecraft.getInstance();
        int guiScale = (int) mc.getWindow().getGuiScale();
        int fbHeight = mc.getWindow().getHeight();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(x1 * guiScale, fbHeight - y2 * guiScale,
                (x2 - x1) * guiScale, (y2 - y1) * guiScale);
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        InventoryScreen.renderEntityInInventory(x, y, scale, mouseX, mouseY, entity);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
