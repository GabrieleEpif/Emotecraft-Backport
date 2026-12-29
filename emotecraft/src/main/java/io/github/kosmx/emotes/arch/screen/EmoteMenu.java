package io.github.kosmx.emotes.arch.screen;

import com.zigythebird.playeranimcore.animation.Animation;
import io.github.kosmx.emotes.api.events.client.ClientEmoteAPI;
import io.github.kosmx.emotes.fabric.EmotecraftClientFabricMod;
import io.github.kosmx.emotes.main.network.ClientEmotePlay;
import io.github.kosmx.emotes.PlatformTools;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.*;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;
import java.util.*;
import static io.github.kosmx.emotes.fabric.EmotecraftClientFabricMod.config;
import static io.github.kosmx.emotes.arch.screen.FastMenuScreen.page;

public class EmoteMenu extends Screen {
    private final boolean quick;
    private static final net.minecraft.util.Identifier FOLDER = new net.minecraft.util.Identifier("emotecraft", "textures/folder.png");
    private static final net.minecraft.util.Identifier OPEN = new net.minecraft.util.Identifier("emotecraft", "textures/folder_open.png");
    private final Screen parent;
    private final EmoteVisuals visuals = new EmoteVisuals();
    private final List<Row> rows = new ArrayList<>();
    private static final boolean ADVANCED = PlatformTools.HAS_SEARCHABLES;
    private TextFieldWidget search;
    private Animation selected;
    private int scroll, split, visible, cx, cy, radius;

    // Store pixels so the wide list can advance by half a row as in build 176.
    // EmoteListWidget adds a 13px header *inside* the scrolled content.
    private int contentOffset() { return wide ? 18 : 0; }
    private int viewportTop() { return wide ? listTop-11 : listTop; }
    private int barX() { return split+(quick && wide ? 4 : -10); }
    private int windowHeight() { return height-viewportTop()-(wide ? 33 : 45); }
    private int contentHeight() { return ListScroll.content(rows.size(), rowHeight, wide); }
    private int thumbHeight() {
        return ListScroll.thumb(windowHeight(), contentHeight(), wide);
    }
    private boolean draggingBar;
    private int limit() { return Math.max(0,contentHeight()-windowHeight()); }
    private void scrollTo(int pixels) {
        int next = Math.max(0,Math.min(limit(),pixels));
        if (next != scroll) timing.moved(Util.getMeasuringTimeMs());
        scroll = next;
    }
    private boolean wide;
    private int left, rowHeight, listTop, keyY;
    private List<net.minecraft.text.OrderedText> keyHint, wheelHint;
    private int revision;
    private int cursor = -1;
    private boolean favorites, binding;
    private int bindTicks;
    private ButtonWidget resetButton, keyButton, backButton;
    private PageButton previousPage, nextPage;
    private int chooserX;
    private int lastResetCount = -1;
    private String query = "";
    private static String lastFolder = "";
    private String folder = lastFolder;
    private final ChooserTiles tiles = new ChooserTiles(false);
    private UUID missing;
    private Animation previewed;
    private final PreviewTiming timing = new PreviewTiming();
    private boolean fading;

    private void enter(String destination) {
        lastFolder = folder = destination;
        refresh();
    }
    private UUID selection() { return selected == null ? missing : selected.uuid(); }
    private void select(Row row) {
        missing = row.missing();
        selected = row.animation();
    }
    private void updateTiles() {
        int side = wide ? Math.round(Math.min(width/2.5f,height/2.3f)) : Math.min(height-102,width-split-16);
        tiles.layout.update(wide ? chooserX : cx,cy,Math.min(256, side),config().oldChooseWheel.get());
    }
    private record Row(Animation animation, Text name, Text description, List<Text> badges, String destination, UUID missing) {
        static Row directory(String label, String destination) {
            return new Row(null, Text.literal(label), Text.empty(), List.of(), destination,null);
        }
    }

    public EmoteMenu(Screen parent) { this(parent, false); }

    protected EmoteMenu(Screen parent, boolean quick) {
        super(Text.translatable("emotecraft.emotelist"));
        this.parent = parent;
        this.quick = quick;
    }

    private void refresh() {
        rows.clear();
        cursor = -1;
        scroll = 0;
        String filter = query.strip().toLowerCase(Locale.ROOT);
        java.util.function.Predicate<Animation> advanced = ADVANCED && !filter.isEmpty()
                ? AdvancedSearch.predicate(query) : null;
        boolean browse = filter.isEmpty() && !favorites;
        // A saved favourite may refer to a second UUID for the same animation.
        var library = favorites
                ? config().favorites.stream().map(ClientEmotePlay::find).filter(Objects::nonNull).toList()
                : ClientEmoteAPI.clientAnimations();
        if (browse && !folder.isEmpty() && !library.isEmpty()) {
            Set<String> paths = new HashSet<>();
            for (Animation clip : library) paths.add(Objects.toString(clip.data().getRaw("folderpath"), ""));
            while (!folder.isEmpty() && paths.stream().noneMatch(p -> p.equals(folder) || p.startsWith(folder+"/"))) {
                int slash = folder.lastIndexOf('/');
                folder = slash < 0 ? "" : folder.substring(0,slash);
            }
            lastFolder = folder;
        }
        String prefix = folder.isEmpty() ? "" : folder + "/";
        Set<String> children = new TreeSet<>();
        for (Animation anim : library) {
            String path = Objects.toString(anim.data().getRaw("folderpath"), "");
            if (browse && !path.equals(folder)) {
                if (path.startsWith(prefix)) {
                    String tail = path.substring(prefix.length());
                    int slash = tail.indexOf('/');
                    String child = slash < 0 ? tail : tail.substring(0, slash);
                    if (!child.isEmpty()) children.add(child);
                }
                continue;
            }
            var name = EmoteVisuals.label(anim, "name");
            var description = EmoteVisuals.label(anim,"description");
            String match = name.getString().toLowerCase(Locale.ROOT);
            boolean include = advanced != null ? advanced.test(anim) :
                    match.contains(filter) || description.getString().toLowerCase(Locale.ROOT).contains(filter)
                    || Objects.toString(anim.data().getRaw("fileName"), "").toLowerCase(Locale.ROOT).contains(filter)
                    || net.minecraft.util.Formatting.strip(EmoteVisuals.label(anim,"author").getString()).strip().equalsIgnoreCase(filter);
            if (include) rows.add(new Row(anim,name,description,EmoteVisuals.badges(anim),null,null));
        }
        if (!quick && !favorites && (!browse || folder.isEmpty())) {
            for (var pair : config().emoteKeyMap) {
                UUID id = pair.left();
                if (ClientEmotePlay.find(id) == null && ("invalid " + id).contains(filter)) {
                    rows.add(new Row(null,Text.literal("INVALID").formatted(net.minecraft.util.Formatting.RED),
                            keyLabel(pair.right()),List.of(),null,id));
                }
            }
        }
        rows.sort(Comparator.comparing(r -> r.name().getString()));
        if (missing != null && rows.stream().noneMatch(r -> missing.equals(r.missing()))) missing = null;
        if (missing == null && (selected == null || rows.stream().noneMatch(r -> r.animation() == selected))) {
            if (wide || rows.isEmpty()) selected = null;
            else select(rows.get(0));
        }
        if (backButton != null) backButton.active = browse && !folder.isEmpty();
        if (browse) {
            List<Row> directories = new ArrayList<>();
            if (!wide && !folder.isEmpty()) {
                int slash = folder.lastIndexOf('/');
                directories.add(Row.directory("..", slash < 0 ? "" : folder.substring(0, slash)));
            }
            for (String child : children) directories.add(Row.directory(child, prefix + child));
            rows.addAll(0, directories);
        }
    }

    private boolean added;

    @Override protected void init() {
        // EmoteSubScreen.reloadOnOpen applies to assignments, not the quick picker or resizes.
        if (!added && !quick && config().allowLocalEmotes.get()) ClientEmotePlay.reload();
        added = true;
        revision = ClientEmotePlay.revision();
        wide = width >= 540 && height >= 320;
        keyButton = backButton = null;
        // The original grid has two 120px buttons with four pixels of cell padding.
        left = wide ? (quick ? width/4-6 : (width-width/3-264)/2-6) : 0;
        split = wide ? left + (quick ? width/2 : width/3) + 10 : width/2;
        rowHeight = wide ? 36 : 21;
        listTop = ADVANCED ? 55 : 44;
        visible = Math.max(1,windowHeight()/rowHeight);
        cx = wide ? (quick ? 8+width/12 : split+132) : (width+split)/2;
        cy = wide ? height/2 : quick ? height/2 : (height-16)/2;
        radius = Math.max(29,Math.min((height-134)/2,(width-split-48)/2));
        int searchWidth = wide ? 198 : split-40;
        String placeholder = wide ? "§o" + Text.translatable("gui.recipebook.search_hint").getString()
                : Text.translatable("legacy.search").getString();
        int searchX = wide ? width/2-searchWidth/2 : 10;
        int searchY = wide ? 8 : 22;
        search = addDrawableChild(ADVANCED ? AdvancedSearch.create(textRenderer, searchX, searchY, searchWidth)
                : new TextFieldWidget(textRenderer,searchX,searchY,searchWidth,18,Text.translatable("legacy.search")));
        search.setText(query);
        search.setSuggestion(query.isEmpty() ? placeholder : "");
        search.setChangedListener(value -> {
            query = value;
            search.setSuggestion(value.isEmpty() ? placeholder : "");
            refresh();
        });
        addDrawableChild(new ButtonWidget(searchX+searchWidth+4,searchY-1,21,20,Text.literal(favorites ? "§e★" : "★"),b -> {
            favorites = !favorites;
            b.setMessage(Text.literal(favorites ? "§e★" : "★"));
            refresh();
        }));
        if (wide) {
            initWideControls();
            refresh();
            return;
        }
        if (quick) {
            int buttonWidth = width/2-12;
            addDrawableChild(new ButtonWidget(width/2-buttonWidth-4,height-24,buttonWidth,20,Text.translatable("gui.cancel"), b -> close()));
            addDrawableChild(new ButtonWidget(width/2+4,height-24,buttonWidth,20,Text.translatable("emotecraft.config"),
                    b -> client.setScreen(new EmoteMenu(this))));
            refresh();
            return;
        }
        addDrawableChild(new ButtonWidget(cx-55,19,21,18,Text.literal("<"),b -> page = (page+14)%15));
        addDrawableChild(new ButtonWidget(cx+34,19,21,18,Text.literal(">"),b -> page = (page+1)%15));
        String[] keys = {"legacy.play","legacy.bind","legacy.export","controls.reset","legacy.reload","emotecraft.folder","emotecraft.otherconfig","gui.done"};
        for (int i=0; i<keys.length; i++) {
            if (i == 5 && !config().allowLocalEmotes.get()) continue;
            int index = i==3 ? 7 : i>3 ? i-1 : i;
            int n = i >= 4 && !config().allowLocalEmotes.get() ? 3 : 4;
            int col = i%4 - (n == 3 && i > 5 ? 1 : 0);
            int size = (width-16)/n;
            var button = addDrawableChild(new ButtonWidget(8+col*size,height-(i<4?44:22),size-2,19,
                    Text.translatable(keys[i]), b -> action(index)));
            if (index == 7) {
                resetButton = button;
                lastResetCount = -1;
            }
        }
        refresh();
    }

    private void initWideControls() {
        boolean local = config().allowLocalEmotes.get();
        int y = height-26;
        int x = (width-(quick ? 336 : local ? 404 : 276))/2;
        backButton = addDrawableChild(new PageButton(x,y,true,true,b -> {
            int slash = folder.lastIndexOf('/');
            enter(slash < 0 ? "" : folder.substring(0, slash));
        }));
        x += 28;
        if (quick) {
            addDrawableChild(new ButtonWidget(x,y,150,20,Text.translatable("gui.cancel"),b -> close()));
            addDrawableChild(new ButtonWidget(x+158,y,150,20,Text.translatable("emotecraft.config"),
                    b -> client.setScreen(new EmoteMenu(this))));
            return;
        }
        keyHint = textRenderer.wrapLines(Text.translatable("emotecraft.options.keybind"),240);
        wheelHint = textRenderer.wrapLines(Text.translatable("emotecraft.options.fastmenu").append(" ")
                .append(Text.translatable("emotecraft.options.fastmenu2")).append(" ")
                .append(Text.translatable("emotecraft.options.fastmenu3")),240);
        keyY = listTop-7+9*keyHint.size();
        int size = Math.min(256, Math.round(Math.min(width/2.5f,height/2.3f)));
        chooserX = cx - (size & 1);
        cy = ChooserLayout.assignmentY(keyY,wheelHint.size(),size/2,height);
        keyButton = addDrawableChild(new ButtonWidget(cx-124,keyY,120,20,keyLabel(null),b -> action(1)));
        resetButton = addDrawableChild(new ButtonWidget(cx+4,keyY,120,20,Text.translatable("controls.reset"),b -> action(7)));
        lastResetCount = -1;
        previousPage = addDrawableChild(new PageButton(0,cy-8,true,false,b -> page=(page+14)%15));
        nextPage = addDrawableChild(new PageButton(0,cy-8,false,false,b -> page=(page+1)%15));
        if (local) {
            addDrawableChild(new ButtonWidget(x,y,120,20,Text.translatable("emotecraft.openFolder"),b -> action(4)));
            x += 128;
        }
        addDrawableChild(new ButtonWidget(x,y,120,20,Text.translatable("gui.done"),b -> action(6)));
        addDrawableChild(new ButtonWidget(x+128,y,120,20,Text.translatable("emotecraft.options.options"),b -> action(5)));
    }

    private void action(int index) {
        binding = false;
        switch (index) {
            case 0 -> { if (selected != null && ClientEmotePlay.playFromInput(selected)) client.setScreen(null); }
            case 1 -> { binding = selected != null; bindTicks = 200; }
            case 7 -> resetKeys();
            case 2 -> { if (missing == null) client.setScreen(new ExportMenu(this, selected)); }
            case 3 -> ClientEmotePlay.reload();
            case 4 -> PlatformTools.openExternalEmotesDir();
            case 5 -> client.setScreen(new ConfigScreen(this));
            case 6 -> close();
        }
    }

    private void resetKeys() {
        var map = config().emoteKeyMap;
        if (selection() != null && map.containsL(selection())) {
            map.removeL(selection());
            if (missing != null) { missing = null; refresh(); }
            EmotecraftClientFabricMod.save();
        } else if (!map.isEmpty()) {
            client.setScreen(new net.minecraft.client.gui.screen.ConfirmScreen(yes -> {
                if (yes) {
                    map.clear();
                    EmotecraftClientFabricMod.save();
                }
                client.setScreen(this);
            }, Text.translatable("emotecraft.resetAllKeys.title"),
                    Text.translatable("emotecraft.resetAllKeys.message").append(" (" + map.size() + ")")));
        }
    }

    private static Text keyLabel(InputUtil.Key key) {
        // GLFW cannot translate a scancode of -1 on 1.19.2.
        return key == null || InputUtil.UNKNOWN_KEY.equals(key)
                ? Text.translatable(InputUtil.UNKNOWN_KEY.getTranslationKey()) : key.getLocalizedText();
    }

    private void bind(InputUtil.Key key) {
        binding = false;
        UUID id = selected.uuid();
        var map = config().emoteKeyMap;
        Runnable apply = () -> {
            map.removeL(id);
            if (!key.equals(InputUtil.UNKNOWN_KEY)) {
                if (map.containsR(key)) map.removeR(key);
                map.put(id, key);
            }
            EmotecraftClientFabricMod.save();
        };
        if (map.containsR(key) && !id.equals(map.getL(key))) {
            client.setScreen(new net.minecraft.client.gui.screen.ConfirmScreen(yes -> {
                if (yes) apply.run();
                client.setScreen(this);
            }, Text.translatable("emotecraft.sure"), Text.translatable("emotecraft.sure2")));
        } else apply.run();
    }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (binding && selected != null) {
            bind((key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_DELETE) ? InputUtil.UNKNOWN_KEY : InputUtil.fromKeyCode(key,scan));
            return true;
        }
        if (getFocused() instanceof ButtonWidget && cursor == -1) return super.keyPressed(key,scan,mods);
        if (key == GLFW.GLFW_KEY_TAB) cursor = -1;
        if (!rows.isEmpty() && (key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_UP ||
                key == GLFW.GLFW_KEY_PAGE_UP || key == GLFW.GLFW_KEY_PAGE_DOWN)) {
            int step = key == GLFW.GLFW_KEY_DOWN ? 1 : key == GLFW.GLFW_KEY_UP ? -1 :
                    key == GLFW.GLFW_KEY_PAGE_UP ? -visible : visible;
            cursor = cursor < 0 ? (step > 0 ? 0 : rows.size()-1) : Math.max(0, Math.min(cursor+step,rows.size()-1));
            int top = contentOffset()+cursor*rowHeight;
            if (top < scroll) scrollTo(cursor == 0 ? 0 : top);
            else if (top+rowHeight > scroll+windowHeight()) scrollTo(top+rowHeight-windowHeight());
            var item = rows.get(cursor);
            if (item.destination() == null) select(item);
            client.getNarratorManager().narrate(Text.literal((cursor+1)+" / "+rows.size()+" ").append(item.name())
                    .append(" ").append(item.description()));
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            if (cursor >= 0 && rows.get(cursor).destination() != null) {
                enter(rows.get(cursor).destination());
            } else action(0);
            return true;
        }
        return super.keyPressed(key,scan,mods);
    }

    private int row(double x,double y) {
        double pixel = y-viewportTop()+scroll-contentOffset();
        int i = (int)(pixel/rowHeight);
        return pixel>=0 && x>=left+7 && x<(wide ? Math.min(split-4,barX()) : split-4)
                && y>=viewportTop() && y<viewportTop()+windowHeight() && i<rows.size() ? i : -1;
    }
    @Override public void mouseMoved(double x,double y) {
        cursor = -1;
        super.mouseMoved(x,y);
    }
    @Override public boolean mouseClicked(double x,double y,int button) {
        if (binding && selected != null) {
            bind(InputUtil.Type.MOUSE.createFromCode(button));
            return true;
        }
        if (ADVANCED && search.isFocused() && AdvancedSearch.click(search, x, y, button)) return true;
        cursor = -1;
        draggingBar = wide && button==0 && limit()>0 && x>=barX() && x<barX()+6
                && y>=viewportTop() && y<viewportTop()+windowHeight();
        if (draggingBar) return true;
        int row = row(x,y);
        if (row >= 0) {
            binding = false;
            search.setTextFieldFocused(false);
            Row entry = rows.get(row);
            if (entry.destination() != null) {
                enter(entry.destination());
                return true;
            }
            select(entry);
            if (missing != null) return true;
            if (button == 1 || x>split-24) {
                var set = config().favorites;
                if (!set.add(selected.uuid())) set.remove(selected.uuid());
                EmotecraftClientFabricMod.save();
                if (favorites) refresh();
            } else if (quick && button == 0) action(0);
            return true;
        }
        if (!quick && (button == 0 || button == 1)) {
            updateTiles();
            int i = tiles.layout.hit(x,y);
            if (i >= 0) {
                if (button==1) config().fastMenuEmotes[page][i]=null;
                else if (selected != null) config().fastMenuEmotes[page][i]=selected.uuid();
                else return false;
                EmotecraftClientFabricMod.save();
                return true;
            }
        }
        return super.mouseClicked(x,y,button);
    }
    @Override public boolean mouseReleased(double x,double y,int button) {
        draggingBar = false;
        return super.mouseReleased(x,y,button);
    }

    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy) {
        if (!draggingBar || button!=0) return super.mouseDragged(x,y,button,dx,dy);
        scrollTo(y<viewportTop() ? 0 : y>=viewportTop()+windowHeight() ? limit()
                : scroll+(int)Math.round(dy*Math.max(1d,(double)limit()/Math.max(1,windowHeight()-thumbHeight()))));
        return true;
    }

    @Override public boolean mouseScrolled(double x,double y,double amount) {
        if (ADVANCED && search.isFocused() && AdvancedSearch.scroll(search,x,y,amount)) return true;
        if (!quick && x>=split) page = Math.floorMod(page-(int)Math.signum(amount),15);
        else {
            int previous = scroll;
            scrollTo(scroll - (int)Math.round(amount * (wide ? rowHeight/2 : rowHeight)));
            if (previous != scroll) cursor = -1;
        }
        return true;
    }

    @Override public void render(MatrixStack m,int x,int y,float delta) {
        if (!quick) updateTiles();
        if (!wide || client.world == null) renderBackground(m);
        else {
            int start = quick ? 0 : left+6;
            int end = quick ? width : split-4;
            int top = viewportTop();
            fill(m,start,top,end,height-33,ChooserTiles.BACKGROUND);
            fill(m,start,top-2,end,top-1,ChooserTiles.LIGHT);
            fill(m,start,top-1,end,top,ChooserTiles.DARK);
            fill(m,start,height-33,end,height-32,ChooserTiles.DARK);
            fill(m,start,height-32,end,height-31,ChooserTiles.LIGHT);
        }
        if (wide) {
            if (!quick) {
                int lineY = listTop-9;
                for (var line : keyHint) {
                    textRenderer.drawWithShadow(m,line,cx-124,lineY,0xffffff);
                    lineY+=9;
                }
                lineY = keyY+28;
                for (var line : wheelHint) {
                    if (lineY+9 > cy-Math.min(128,height/5)) break;
                    textRenderer.drawWithShadow(m,line,cx-124,lineY,0xffffff);
                    lineY+=9;
                }
                String number = Integer.toString(page+1);
                int offset = ChooserLayout.pagePadding(tiles.layout.half(),textRenderer.getWidth(number));
                previousPage.x = chooserX-6-offset;
                nextPage.x = chooserX-6+offset;
                drawCenteredText(m,textRenderer,number,chooserX,cy-4,0xffffff);
            }
        } else {
            if (folder.isEmpty() || favorites || !query.isBlank())
                drawCenteredText(m,textRenderer,title,split/2,7,0xffffff);
            else drawCenteredText(m,textRenderer,textRenderer.trimToWidth(folder,split-14,true),split/2,7,0xffffff);
            drawCenteredText(m,textRenderer,"Emotecraft Backport",cx,7,0x88defa);
            if (!quick) drawCenteredText(m,textRenderer,(page+1)+" / 15",cx,24,0xffffff);
        }
        if (!wide) fill(m,left+7,listTop-1,split-4,height-46,0x90000000);
        int hovered = ADVANCED && search.isFocused() && AdvancedSearch.over(search,x,y) ? -1 : row(x,y);
        var window = client.getWindow();
        double scale = window.getScaleFactor();
        int bottom = window.getFramebufferHeight() - (int)Math.round((viewportTop()+windowHeight())*scale);
        com.mojang.blaze3d.systems.RenderSystem.enableScissor(0,bottom,window.getFramebufferWidth(),
                (int)Math.round(windowHeight()*scale));
        try {
            drawRows(m,hovered);
        } finally {
            com.mojang.blaze3d.systems.RenderSystem.disableScissor();
        }
        if (limit()>0) {
            int thumb = thumbHeight();
            int top = viewportTop() + (int)((long)(windowHeight()-thumb)*scroll/limit());
            if (wide) {
                fill(m,barX(),viewportTop(),barX()+6,viewportTop()+windowHeight(),0xff000000);
                fill(m,barX(),top,barX()+6,top+thumb,0xff808080);
                fill(m,barX(),top,barX()+5,top+thumb-1,0xffc0c0c0);
            } else fill(m,split-7,top,split-5,top+thumb,0xff87cbfc);
        }
        Animation preview = cursor >= 0 ? rows.get(cursor).animation() :
                hovered >= 0 ? rows.get(hovered).animation() : wide && quick ? previewed : selected;
        boolean stopped = preview == null || timing.scrolling(Util.getMeasuringTimeMs());
        if (!stopped) {
            if (previewed != preview || fading) visuals.clearPlayers();
            previewed = preview;
            timing.playing();
        }
        fading = stopped;
        if (wide && quick && previewed != null && timing.alpha() > 0) {
            int size = height/2, span = width/6;
            int opacity = Math.round(127 * timing.alpha());
            ChooserTiles.panel(m,cx-span/2,cy-size/2,span,size,opacity);
            visuals.listPreview(m,previewed,cx,cy,span,size,x,y,timing.alpha());
        } else if (!wide && !stopped) {
            visuals.preview(m, preview, cx, cy, quick ? Math.max(24,(radius-16)*5/3) : tiles.layout.half()*2,false);
            if (quick) visuals.drawAuthor(m, preview, cx, height-41, width-split-16);
        }
        Text tip = quick ? null : tiles.draw(m,textRenderer,x,y,page,binding);
        if (!quick) {
            var key = selection()==null ? null : config().emoteKeyMap.getR(selection());
            int count = key == null ? config().emoteKeyMap.size() : 0;
            if (count != lastResetCount) {
                resetButton.setMessage(count > 0 ? Text.translatable("controls.resetAll").append(" ("+count+")")
                        : Text.translatable("controls.reset"));
                lastResetCount = count;
            }
            resetButton.active = key != null || count > 0;
            if (wide) {
                keyButton.active = selected != null;
                keyButton.setMessage(binding ? Text.translatable("legacy.press") :
                        keyLabel(key));
            } else if (binding) drawCenteredText(m,textRenderer,Text.translatable("legacy.press"),cx,height-55,0xffdb60);
            else if (key!=null) drawCenteredText(m,textRenderer,keyLabel(key),cx,height-55,0xffffff);
            else if (selected!=null && cy+tiles.layout.half()*4 < height-55)
                visuals.drawAuthor(m, selected, cx, height-55, width-split-16);
        }
        super.render(m,x,y,delta);
        if (tip!=null) renderTooltip(m,tip,x,y);
        if (ADVANCED && search.isFocused()) AdvancedSearch.render(search,m,x,y,delta);
        if (hovered>=0 && rows.get(hovered).missing() != null)
            renderTooltip(m,Text.literal(rows.get(hovered).missing().toString()),x,y);
        if (!wide && hovered>=0 && rows.get(hovered).animation() != null) {
            var anim=rows.get(hovered).animation();
            List<Text> lines = new ArrayList<>();
            for (String field : List.of("name","author","description")) {
                var value=EmoteVisuals.label(anim,field).getString();
                if (!value.isBlank()) lines.add(Text.literal(textRenderer.trimToWidth(value,Math.max(120,width/2))));
            }
            if (!lines.isEmpty()) renderTooltip(m,lines,x,y);
        }
    }
    private void drawRows(MatrixStack m, int hovered) {
        if (wide && scroll<contentOffset()) {
            String root = Text.translatable("emotecraft.folder.main").getString();
            String trail = "/ " + (folder.isEmpty() ? root : root+" / "+folder.replace("/"," / "));
            String shown = textRenderer.trimToWidth(trail,split-left-24,true);
            int last = shown.contains("/ ") ? shown.lastIndexOf("/ ")+2 : 0;
            Text path = Text.literal(shown.substring(0,last)).append(Text.literal(shown.substring(last))
                    .formatted(net.minecraft.util.Formatting.BOLD));
            int y = viewportTop()+5-scroll;
            if (quick) drawCenteredText(m,textRenderer,path,width/2,y,0xffffff);
            else textRenderer.drawWithShadow(m,path,left+8,y,0xffffff);
        }
        int firstPixel = scroll-contentOffset();
        for (int i=Math.max(0,firstPixel/rowHeight); i<rows.size() && i*rowHeight<firstPixel+windowHeight(); i++) {
            var row = rows.get(i);
            var anim = row.animation();
            int top = viewportTop()+i*rowHeight-firstPixel;
            if (row.destination() != null) {
                if (i == hovered || i == cursor) fill(m,left+8,top,split-6,top+rowHeight-1,0x75485865);
                com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(0, i == hovered ? OPEN : FOLDER);
                drawTexture(m,left+10,top+2,16,16,0,0,16,16,16,16);
                textRenderer.drawWithShadow(m, textRenderer.trimToWidth(row.name().getString(), split-left-40),
                        left+32, top+6, 0xffdb60);
                continue;
            }
            if (row.missing() != null) {
                if (row.missing().equals(missing) || i==hovered) fill(m,left+8,top,split-6,top+rowHeight-1,0xb4427093);
                textRenderer.drawWithShadow(m,row.name(),left+(wide ? 39 : 32),top+(wide ? 0 : 1),0xff5555);
                if (!wide) textRenderer.draw(m,row.description(),left+32,top+11,0xdddddd);
                continue;
            }
            boolean chosen = anim==selected && (!quick || cursor>=0);
            if (wide && chosen) {
                fill(m,left+6,top-2,split-12,top+34,0xff808080);
                fill(m,left+7,top-1,split-13,top+33,0xff000000);
            }
            if (wide && i==hovered) fill(m,left+7,top-2,split-(quick ? 6 : 13),top+32,0x80424242);
            else if (!wide && (chosen || i==hovered))
                fill(m,left+8,top,split-6,top+rowHeight-1,chosen ? 0xb4427093 : 0x75485865);
            visuals.icon(m,anim,left+(wide ? 8 : 10),top+(wide ? 0 : 1),wide ? 32 : 18);
            int right = split-27;
            int reserve = Math.min(textRenderer.getWidth(row.name()), Math.max(0,(split-left)/3-32));
            for (Text badge : row.badges()) {
                int width = textRenderer.getWidth(badge)+6;
                if (right-width-3 <= left+40+reserve) continue;
                var color = badge.getStyle().getColor();
                int rgb = color == null ? 0xffffff : color.getRgb();
                int x = right-width-3;
                int edge = 0xff000000|rgb;
                fill(m,x+1,top-1,x+width,top,edge);
                fill(m,x,top,x+1,top+9,edge);
                fill(m,x+width,top,x+width+1,top+9,edge);
                fill(m,x+1,top+9,x+width,top+10,edge);
                fill(m,x+1,top,x+width,top+9,0xff000000|((rgb&0xfcfcfc)>>2));
                textRenderer.draw(m,badge,x+4,top+1,0xffffff);
                right -= width+3;
            }
            int textX = left+(wide ? 39 : 32);
            var language = net.minecraft.util.Language.getInstance();
            textRenderer.drawWithShadow(m,language.reorder(textRenderer.trimToWidth(row.name(),right-textX)),
                    textX,top+(wide ? 0 : 1),0xffffff);
            int detailWidth = split-textX-(wide ? 13 : 26);
            var description = language.reorder(textRenderer.trimToWidth(row.description(),detailWidth));
            if (wide) {
                textRenderer.drawWithShadow(m,description,textX,top+11,0x808080);
                visuals.rowAuthor(m,anim,textX,top+22,detailWidth);
            } else textRenderer.draw(m,description,textX,top+11,0x90959f);
            textRenderer.draw(m,"★",split-20,top+(wide ? 0 : 6),config().favorites.contains(anim.uuid())?0xffdb60:0x84919b);
        }
    }

    @Override public void filesDragged(List<java.nio.file.Path> paths) {
        io.github.kosmx.emotes.main.network.LibraryIO.drop(paths);
    }

    @Override public void tick() {
        if (revision != ClientEmotePlay.revision()) {
            revision = ClientEmotePlay.revision();
            int previous = scroll;
            visuals.close();
            previewed = null;
            tiles.close();
            if (selection() != null) {
                selected = ClientEmotePlay.find(selection());
                if (selected != null) missing = null;
            }
            refresh();
            scroll = Math.min(previous,limit());
        }
        if (binding && --bindTicks <= 0) binding = false;
        search.tick();
        if (fading) timing.tickStopped();
        visuals.tick(!fading);
        if (!quick) tiles.tick();
    }
    @Override public void removed() {
        added = false;
        visuals.close();
        tiles.close();
        previewed = null;
    }
    @Override public void close() { client.setScreen(parent); }
    @Override public boolean shouldPause() { return false; }
}
