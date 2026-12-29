/*
 * TrafficCraft 1.20.1-DL3
 * Copyright (c) 2026 MrJulsen
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */

package de.mrjulsen.trafficcraft.client.screen;

import de.mrjulsen.mcdragonlib.DragonLib;
import de.mrjulsen.mcdragonlib.client.atlas.DLTextureSheetData;
import de.mrjulsen.mcdragonlib.client.gui.v2.*;
import de.mrjulsen.mcdragonlib.client.gui.v2.event.GuiEvents;
import de.mrjulsen.mcdragonlib.client.gui.v2.input.InputKind;
import de.mrjulsen.mcdragonlib.client.gui.v2.input.WheelScroll;
import de.mrjulsen.mcdragonlib.client.gui.v2.layout.BorderLayout;
import de.mrjulsen.mcdragonlib.client.gui.v2.layout.GridLayout;
import de.mrjulsen.mcdragonlib.client.gui.v2.layout.StackLayout;
import de.mrjulsen.mcdragonlib.client.gui.v2.render.DLGuiGraphics;
import de.mrjulsen.mcdragonlib.client.gui.v2.render.GuiUtils;
import de.mrjulsen.mcdragonlib.client.gui.v2.render.TextureFillMode;
import de.mrjulsen.mcdragonlib.client.gui.v2.text.style.TextStyle;
import de.mrjulsen.mcdragonlib.client.gui.v2.theme.WidgetRenderer;
import de.mrjulsen.mcdragonlib.client.gui.v2.theme.WidgetState;
import de.mrjulsen.mcdragonlib.client.gui.v2.widget.DLLabel;
import de.mrjulsen.mcdragonlib.client.gui.v2.widget.DLPanel;
import de.mrjulsen.mcdragonlib.client.gui.v2.widget.DLScrollBar;
import de.mrjulsen.mcdragonlib.client.gui.v2.widget.DLTextBox;
import de.mrjulsen.mcdragonlib.client.gui.v2.window.DLWindow;
import de.mrjulsen.mcdragonlib.client.gui.widgets.components.DLTooltip;
import de.mrjulsen.mcdragonlib.client.render.DLTextureSheet;
import de.mrjulsen.mcdragonlib.client.util.DLSprite;
import de.mrjulsen.mcdragonlib.data.ETextAlignment;
import de.mrjulsen.mcdragonlib.data.ITranslatableEnum;
import de.mrjulsen.mcdragonlib.util.DLColor;
import de.mrjulsen.mcdragonlib.util.DLUtils;
import de.mrjulsen.mcdragonlib.util.TextUtils;
import de.mrjulsen.mcdragonlib.util.properties.BooleanProperty;
import de.mrjulsen.trafficcraft.TrafficCraft;
import de.mrjulsen.trafficcraft.block.data.TrafficSignCategory;
import de.mrjulsen.trafficcraft.client.ModGuiIcons;
import de.mrjulsen.trafficcraft.data.texture.TextureAsset;
import de.mrjulsen.trafficcraft.data.texture.TextureId;
import de.mrjulsen.trafficcraft.data.texture.TextureRef;
import de.mrjulsen.trafficcraft.data.texture.TextureType;
import de.mrjulsen.trafficcraft.data.texture.client.TextureCache;
import de.mrjulsen.trafficcraft.data.texture.client.spec.DefinedSpec;
import de.mrjulsen.trafficcraft.registry.ModRegistries;
import de.mrjulsen.trafficcraft.util.NaturalOrderComparator;
import de.mrjulsen.trafficcraft.z.TrafficSignMeta;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.DyeColor;

import java.util.*;
import java.util.stream.Collectors;

public class PatternCatalogWindow extends DLWindow {

    private final DLTextureSheet TEXTURE = new DLTextureSheet(DLUtils.resourceLocation(TrafficCraft.MOD_ID, "textures/gui/pattern_catalog.png"));

    private final DLTextureSheetData.AbstractSprite spriteCatalog = TEXTURE.getSprite("background");
    private final DLTextureSheetData.AbstractSprite spriteBookmarkLeft = TEXTURE.getSprite("bookmark_left");
    private final DLTextureSheetData.AbstractSprite spriteBookmarkLeftSelected = TEXTURE.getSprite("bookmark_left_selected");
    private final DLTextureSheetData.AbstractSprite spriteBookmarkRight = TEXTURE.getSprite("bookmark_right");
    private final DLTextureSheetData.AbstractSprite spriteBookmarkRightSelected = TEXTURE.getSprite("bookmark_right_selected");
    private final DLTextureSheetData.AbstractSprite spriteSlot = TEXTURE.getSprite("slot");
    private final DLTextureSheetData.AbstractSprite spritePreviewSlot = TEXTURE.getSprite("preview");

    private static final int GAP = 10;
    private static final int SLOTS_ROWS = 6;
    private static final int SLOTS_COLUMNS = 5;
    private static final int PREVIEW_TEXTURE_SIZE = 64;


    private record BuiltInSign(TextureId.BuiltIn id, TrafficSignMeta meta, Component pack) {}
    private final TextureCache.Scope textures = new TextureCache.Scope();
    private final Map<TrafficSignCategory, List<BuiltInSign>> signsByCategory;
    private BuiltInSign selectedSign;

    private final DLPanel bookmarksLeftPnl;
    private final DLPanel bookmarksRightPnl;

    private final DLLabel titleLbl;
    private final DLLabel signNameLbl;
    private final DLPanel signsPnl;

    // Data
    private Optional<TrafficSignCategory> selectedCategory = Optional.empty();

    public PatternCatalogWindow() {
        super(1, 1);
        fullscreen.set(true);
        //GuiDebug.showComponentBounds.set(true);

        this.signsByCategory = new HashMap<>(TrafficSignCategory.values().length + 1);
        ModRegistries.TRAFFIC_SIGN.registry(Minecraft.getInstance().level.registryAccess()).ifPresent(reg -> {
            for (Map.Entry<ResourceKey<TextureAsset<TrafficSignMeta>>, TextureAsset<TrafficSignMeta>> e : reg.entrySet()) {
                TrafficSignCategory category = TrafficSignCategory.getByName(e.getValue().meta().category()).orElse(TrafficSignCategory.MISC);
                Component pack = TextUtils.empty();
                this.signsByCategory.computeIfAbsent(category, k -> new ArrayList<>()).add(new BuiltInSign(new TextureId.BuiltIn(e.getKey().location()), e.getValue().meta(), e.getValue().packName().orElse(TextUtils.empty())));
            }
        });
        for (List<BuiltInSign> asset : signsByCategory.values()) {
            asset.sort(Comparator.comparing(x -> x.id().location().getPath(), new NaturalOrderComparator()));
        }

        StackLayout layout = new StackLayout();
        layout.mainAlignment.set(Alignment.CENTER);
        layout.crossAlignment.set(Alignment.CENTER);
        this.layout.set(layout);

        titleLbl = new DLLabel(0, 0, 0);
        signNameLbl = new DLLabel(0, 0, 0);
        signsPnl = new DLPanel(0, 0, 0, 0);

        bookmarksLeftPnl = createBookmarkPanel();
        bookmarksRightPnl = createBookmarkPanel();
        DLPanel contentPanel = setupContentPanel();

        DLPanel catalogPnl = new DLPanel(0, 0, spriteCatalog.width() + bookmarksLeftPnl.width() + bookmarksRightPnl.width() - (GAP * 2), spriteCatalog.height());

        StackLayout rootLayout = new StackLayout();
        rootLayout.direction.set(StackLayout.Direction.HORIZONTAL);
        catalogPnl.layout.set(rootLayout);
        catalogPnl.addEventListener(GuiEvents.RenderEvent.class, (s, e) -> {
            spriteCatalog.render(e.graphics(), s.width() / 2 - spriteCatalog.width() / 2, s.height() / 2 - spriteCatalog.height() / 2);
        });

        catalogPnl.addComponent(bookmarksLeftPnl);
        catalogPnl.addComponent(contentPanel);
        catalogPnl.addComponent(bookmarksRightPnl);

        addComponent(catalogPnl);

        for (TrafficSignCategory category : TrafficSignCategory.values()) {
            bookmarksLeftPnl.addComponent(new Bookmark(this, true, Optional.of(category)))
                    .addEventListener(GuiEvents.ClickEvent.class, this::changeBookmark);
        }
        bookmarksRightPnl.addComponent(new Bookmark(this, false, Optional.empty()))
                .addEventListener(GuiEvents.ClickEvent.class, this::changeBookmark);

        changeCategory(Optional.empty());
    }

    private void changeBookmark(GuiComponent guiComponent, ClickEvent clickEvent) {
        for (GuiComponent c : bookmarksLeftPnl.getComponents()) {
            if (c != guiComponent && c instanceof Bookmark bookmark) {
                bookmark.checked.set(false);
            }
        }
        for (GuiComponent c : bookmarksRightPnl.getComponents()) {
            if (c != guiComponent && c instanceof Bookmark bookmark) {
                bookmark.checked.set(false);
            }
        }

        if (guiComponent instanceof Bookmark bookmark) {
            changeCategory(bookmark.getCategory());
        }
    }

    private void changeCategory(Optional<TrafficSignCategory> category) {
        textures.close();
        signsPnl.clearComponents();

        selectedCategory = category;
        titleLbl.text.set(category.map(ITranslatableEnum::getValueTranslation).orElse(TextUtils.translate("gui." + TrafficCraft.MOD_ID + ".traffic_sign_category.custom")).setStyle(Style.EMPTY.withColor(DragonLib.VANILLA_UI_FONT_COLOR.getAsARGB()).withBold(true)));

        List<BuiltInSign> signs = category.map(signsByCategory::get).orElse(List.of());
        for (int i = 0; /*i < SLOTS_ROWS * SLOTS_COLUMNS &&*/ i < signs.size(); i++) {
            signsPnl.addComponent(new Slot(this, spriteSlot, textures, signs.get(i)));
        }
    }

    private void changeSelectedSign(BuiltInSign sign) {
        this.selectedSign = sign;
        signNameLbl.text.set(sign == null ? TextUtils.empty() : TextUtils.empty().append(sign.meta().name()).setStyle(Style.EMPTY.withColor(DragonLib.VANILLA_UI_FONT_COLOR.getAsARGB())));
    }

    private DLPanel createBookmarkPanel() {
        int w = Math.max(spriteBookmarkLeft.width(), spriteBookmarkLeftSelected.width());
        DLPanel p = new DLPanel(0, 0, w, spriteCatalog.height());
        p.padding.set(Insets.of(15, 0));
        StackLayout layout = new StackLayout();
        layout.direction.set(StackLayout.Direction.VERTICAL);
        p.layout.set(layout);
        return p;
    }

    private DLPanel setupContentPanel() {
        DLPanel p = new DLPanel(0, 0, 0, 0);
        p.widthMode.set(SizeMode.FILL);
        p.heightMode.set(SizeMode.FILL);
        p.padding.set(Insets.of(10, 2));

        StackLayout layout = new StackLayout();
        layout.direction.set(StackLayout.Direction.HORIZONTAL);
        layout.gap.set(19D);
        layout.mainAlignment.set(Alignment.CENTER);
        p.layout.set(layout);

        p.addComponent(setupLeftPage());
        p.addComponent(setupRightPage());

        return p;
    }

    private DLPanel setupLeftPage() {
        final int slotsWidth = spriteSlot.width() * SLOTS_COLUMNS + SLOTS_COLUMNS - 1;
        final int slotsHeight = spriteSlot.height() * SLOTS_ROWS + SLOTS_ROWS - 1;

        DLPanel p = new DLPanel(0, 0, 0, 0);
        p.widthMode.set(SizeMode.FILL);
        p.heightMode.set(SizeMode.FILL);
        StackLayout pLayout = new StackLayout();
        pLayout.direction.set(StackLayout.Direction.VERTICAL);
        pLayout.crossAlignment.set(Alignment.CENTER);
        p.layout.set(pLayout);
        p.padding.set(Insets.of(10, 0));

        DLPanel pageContent = new DLPanel(0, 0, 0, 0);
        pageContent.widthMode.set(SizeMode.AUTO);
        pageContent.heightMode.set(SizeMode.FILL);
        StackLayout contentLayout = new StackLayout();
        contentLayout.direction.set(StackLayout.Direction.VERTICAL);
        contentLayout.gap.set(5D);
        contentLayout.crossAlignment.set(Alignment.STRETCH);
        pageContent.layout.set(contentLayout);
        p.addComponent(pageContent);

        titleLbl.drawFontShadow.set(false);
        pageContent.addComponent(titleLbl);

        DLTextBox searchBox = new DLTextBox(0, 0, 0, 14);
        searchBox.placeholderText.set(TextUtils.TEXT_SEARCH);
        searchBox.overrideThemeKey(DLTextBox.THEME_KEY_RENDERER, new SearchBoxTheme(TEXTURE));
        searchBox.padding.set(new Insets(0, 1, 1, 20));
        searchBox.baseStyle.set(TextStyle.DEFAULT.withColor(DragonLib.VANILLA_UI_FONT_COLOR.getAsARGB()));
        pageContent.addComponent(searchBox);

        DLPanel signsBasePnl = new DLPanel(0, 0, 0, 0);
        signsBasePnl.widthMode.set(SizeMode.AUTO);
        signsBasePnl.heightMode.set(SizeMode.AUTO);
        BorderLayout l = new BorderLayout();
        l.gap.set(1D);
        signsBasePnl.layout.set(l);
        pageContent.addComponent(signsBasePnl);

        signsPnl.setSize(slotsWidth, slotsHeight);
        signsPnl.widthMode.set(SizeMode.FIXED);
        signsPnl.heightMode.set(SizeMode.FIXED);
        GridLayout grid = new GridLayout();
        grid.columns.set(SLOTS_COLUMNS);
        grid.horizontalGap.set(1D);
        grid.verticalGap.set(1D);
        grid.uniformRowHeight.set(false);
        signsPnl.layout.set(grid);
        signsBasePnl.addComponent(signsPnl);

        DLScrollBar scrollBar = new DLScrollBar(0, 0, 5, 0, DLScrollBar.Orientation.VERTICAL);
        scrollBar.heightMode.set(SizeMode.FILL);
        scrollBar.layoutConstraint.set(BorderLayout.Region.RIGHT);
        scrollBar.screenSize.set(SLOTS_ROWS);
        scrollBar.stepSize.set(1);
        scrollBar.gridSize.set(1);
        scrollBar.addEventListener(DLScrollBar.ValueChangedEvent.class, (s, e) -> {
            signsPnl.setScrollY(e.value() * (Slot.SIZE + 1));
        });
        scrollBar.overrideThemeKey(DLScrollBar.THEME_KEY_RENDERER, new ScrollBarRenderer());
        signsBasePnl.addComponent(scrollBar);

        signsPnl.addEventListener(GuiEvents.ScrollEvent.class, (s, e) -> {
            scrollBar.value.set(scrollBar.value.get() - Math.signum(e.deltaY()));
        });
        signsPnl.addEventListener(GuiEvents.ComponentAddedEvent.class, (s, e) -> {
            scrollBar.max.set((int)Math.ceil((double)s.getComponentsCount() / SLOTS_COLUMNS));
        });


        return p;
    }

    private DLPanel setupRightPage() {
        DLPanel p = new DLPanel(0, 0, 0, 0);
        p.widthMode.set(SizeMode.FILL);
        p.heightMode.set(SizeMode.FILL);
        StackLayout contentLayout = new StackLayout();
        contentLayout.direction.set(StackLayout.Direction.VERTICAL);
        contentLayout.gap.set(20D);
        contentLayout.crossAlignment.set(Alignment.CENTER);
        contentLayout.mainAlignment.set(Alignment.CENTER);
        p.layout.set(contentLayout);
        p.padding.set(Insets.of(10, 10));

        DLPanel previewPanel = new DLPanel(0, 0, 80, 80);
        previewPanel.widthMode.set(SizeMode.FIXED);
        previewPanel.heightMode.set(SizeMode.FIXED);
        p.addComponent(previewPanel);
        previewPanel.addEventListener(GuiEvents.RenderEvent.class, (s, e) -> {
            spritePreviewSlot.render(e.graphics(), 0, 0, s.width(), s.height());
            if (selectedSign == null) {
                return;
            }
            TextureCache.Handle texture = textures.get(new DefinedSpec(new TextureRef<>(ModRegistries.TRAFFIC_SIGN, selectedSign.id())));
            if (texture.state() == TextureCache.State.READY) {
                GuiUtils.texture(e.graphics(), texture.location(), (s.width() - PREVIEW_TEXTURE_SIZE) / 2D, (s.height() - PREVIEW_TEXTURE_SIZE) / 2D, PREVIEW_TEXTURE_SIZE, PREVIEW_TEXTURE_SIZE);
            }
        });

        signNameLbl.widthMode.set(SizeMode.FILL);
        signNameLbl.align.set(ETextAlignment.CENTER);
        signNameLbl.drawFontShadow.set(false);
        p.addComponent(signNameLbl);

        return p;
    }

    @Override
    public void close() {
        textures.close();
    }

    private static class Slot extends GuiComponent {

        public static final int SIZE = 18;

        private final DLTextureSheetData.AbstractSprite sprite;
        private final BuiltInSign sign;
        private final TextureCache.Scope textureScope;


        public Slot(PatternCatalogWindow win, DLTextureSheetData.AbstractSprite sprite, TextureCache.Scope textureScope, BuiltInSign sign) {
            super(0, 0, SIZE, SIZE);
            this.sprite = sprite;
            this.sign = sign;
            this.textureScope = textureScope;
            this.acceptedInput.set(InputKind.allExcept(InputKind.SCROLL));

            List<Component> lines = new ArrayList<>();
            lines.add(sign.meta().name());
            if (sign.meta().description() != null) {
                lines.add(sign.meta().description().copy().withStyle(ChatFormatting.GRAY));
            }
            lines.add(sign.pack().copy().withStyle(ChatFormatting.BLUE));
            if (Minecraft.getInstance().options.advancedItemTooltips) {
                lines.add(TextUtils.text(sign.id().location().toString()).withStyle(ChatFormatting.DARK_GRAY));
            }
            Tooltip.attach(this, new Tooltip(lines, Integer.MAX_VALUE));

            addEventListener(GuiEvents.ClickEvent.class, (s, e) -> {
                win.changeSelectedSign(sign);
            });
        }

        @Override
        protected void render(DLGuiGraphics g, double mouseX, double mouseY) {
            sprite.render(g, 0, 0);
            TextureCache.Handle texture = textureScope.get(new DefinedSpec(new TextureRef<>(ModRegistries.TRAFFIC_SIGN, sign.id())));
            if (texture.state() == TextureCache.State.READY) {
                GuiUtils.texture(g, texture.location(), 1, 1, 16, 16);
            }
            if (isHovered()) {
                GuiUtils.fill(g, 0, 0, width(), height(), DLColor.fromInt(0x50FFFFFF));
            }
        }
    }

    private static class Bookmark extends GuiComponent {

        private static final String KEY_CUSTOM = "gui." + TrafficCraft.MOD_ID + ".traffic_sign_category.custom";
        private static final int SPACE = 8;
        private static final int SELECTION_OFFSET = 8;
        private static final int ICON_Y_OFFSET = 8;

        private final boolean isLeft;
        private final DLSprite icon;
        private final DLTextureSheetData.AbstractSprite spriteUnselected;
        private final DLTextureSheetData.AbstractSprite spriteSelected;
        private final Optional<TrafficSignCategory> category;

        public final BooleanProperty checked = new BooleanProperty(false);

        public Bookmark(PatternCatalogWindow parent, boolean isLeft, Optional<TrafficSignCategory> category) {
            super(0, 0, 0, 0);
            this.category = category;
            this.isLeft = isLeft;
            this.icon = category.map(s -> new DLSprite(s.getTexture(), 16, 16)).orElse(ModGuiIcons.EDIT.getAsSprite(16, 16));
            this.spriteUnselected = isLeft ? parent.spriteBookmarkLeft : parent.spriteBookmarkRight;
            this.spriteSelected = isLeft ? parent.spriteBookmarkLeftSelected : parent.spriteBookmarkRightSelected;

            int w = Math.max(spriteUnselected.width(), spriteSelected.width());
            int h = Math.max(spriteUnselected.height(), spriteSelected.height());
            setSize(w, h);
            Tooltip.attach(this, category.map(ITranslatableEnum::getValueTranslation).orElse(TextUtils.translate(KEY_CUSTOM)));

            addEventListener(GuiEvents.ClickEvent.class, (s, e) -> {
                checked.set(true);
            });
        }

        @Override
        protected void render(DLGuiGraphics g, double mouseX, double mouseY) {
            int d = 0;
            if (checked.get()) {
                spriteSelected.render(g, 0, 0);
            } else {
                spriteUnselected.render(g, 0, 0);
                d = SELECTION_OFFSET;
            }
            icon.render(g, isLeft ? d + SPACE : width() - d - SPACE - icon.getWidth(), ICON_Y_OFFSET);
        }

        public Optional<TrafficSignCategory> getCategory() {
            return category;
        }
    }

    private static class SearchBoxTheme implements WidgetRenderer<GuiComponent> {

        private final DLTextureSheetData.AbstractSprite spriteTextbox;
        private final DLTextureSheetData.AbstractSprite spriteTextboxSelected;
        private final DLTextureSheetData.AbstractSprite spriteSearch;

        public SearchBoxTheme(DLTextureSheet sheet) {
            this.spriteTextbox = sheet.getSprite("textbox");
            this.spriteTextboxSelected = sheet.getSprite("textbox_selected");
            this.spriteSearch = sheet.getSprite("search");
        }

        @Override
        public void render(DLGuiGraphics g, GuiComponent component, double x, double y, double width, double height) {
            if (component.isFocused()) {
                spriteTextboxSelected.render(g, 0, 0, (int)width, (int)height);
            } else {
                spriteTextbox.render(g, 0, (int)(height - spriteTextbox.height()), (int)width, (int)height);
            }
            spriteSearch.render(g, 3, (int)(height / 2 - (double) spriteSearch.height() / 2));
        }
    }


    public static class ScrollBarRenderer implements DLScrollBar.ScrollBarWidgetRenderer {

        @Override
        public Insets getThumbBorder(DLScrollBar component) {
            return Insets.ZERO;
        }

        @Override
        public void render(DLGuiGraphics g, DLScrollBar component, double x, double y, double width, double height) {
            if (!component.canScroll()) {
                return;
            }
            double thumbSize = component.calcAutoThumbSize();
            double offset = component.getThumbOffset();
            if (component.isHovered()) {
                GuiUtils.fill(g, x, y, width, height, DLColor.fromInt(0xFFDBDBDB));
                if (component.isPressed()) {
                    GuiUtils.fill(g, x, y + offset, width, thumbSize, DLColor.fromInt(0xFF646464));
                } else {
                    GuiUtils.fill(g, x, y + offset, width, thumbSize, DLColor.fromInt(0xFF808080));
                }
            } else {
                GuiUtils.fill(g, x + 2, y + offset + 2, width - 4, thumbSize - 4, DLColor.fromInt(0x80808080));
            }
        }
    }
}
