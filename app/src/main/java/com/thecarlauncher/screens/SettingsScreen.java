package com.thecarlauncher.screens;

import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.thecarlauncher.LauncherActivity;
import com.thecarlauncher.R;
import com.thecarlauncher.apps.AppRepository;
import com.thecarlauncher.car.CarSettings;
import com.thecarlauncher.media.BluetoothSource;
import com.thecarlauncher.media.MediaHub;
import com.thecarlauncher.media.MusicLibrary;
import com.thecarlauncher.mib.Mib;
import com.thecarlauncher.mib.MibMenu;
import com.thecarlauncher.nav.NavHelper;
import com.thecarlauncher.radio.RadioController;
import com.thecarlauncher.util.DisplayControl;
import com.thecarlauncher.media.UnitSound;
import com.thecarlauncher.util.UnitBacklight;
import com.thecarlauncher.util.HotspotControl;
import com.thecarlauncher.util.Prefs;
import com.thecarlauncher.util.WifiControl;
import com.thecarlauncher.util.Ui;
import com.thecarlauncher.util.Updater;

import java.util.ArrayList;
import java.util.List;

/** MIB "Podešavanje sistema": title, blue rule, light bars, nested pages. */
public class SettingsScreen extends Screen {
    public static final int PAGE_ROOT = 0, PAGE_NAV = 1, PAGE_MEDIA = 2, PAGE_RADIO = 3, PAGE_VEHICLE = 4, PAGE_WIFI = 5, PAGE_BLUETOOTH = 6, PAGE_AMBIENT = 7,
            PAGE_PICTURE_CAR = 8, PAGE_PICTURE_CABIN = 9,
            PAGE_BOOT = 10, PAGE_SCREEN = 11;

    private interface Page { void build(); }

    private static final class Entry {
        final String title;
        final Page page;

        Entry(String title, Page page) {
            this.title = title;
            this.page = page;
        }
    }

    private final List<Entry> stack = new ArrayList<>();
    private TextView title;
    private View back, thumb, track;
    private LinearLayout content;
    private ScrollView scroll;

    public SettingsScreen(LauncherActivity act) {
        super(act);
    }


    @Override
    public String title() { return s("Podešavanje sistema", "System settings"); }

    private String s(String sr, String en) { return Mib.t(act, sr, en); }

    @Override
    protected View create(ViewGroup parent) {
        LinearLayout r = new LinearLayout(act);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setPadding(0, Mib.px(act, 14), 0, 0);

        LinearLayout head = new LinearLayout(act);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(Mib.px(act, 30), 0, Mib.px(act, 30), Mib.px(act, 10));
        FrameLayout backBox = new FrameLayout(act);
        backBox.setBackground(Mib.box(act));
        backBox.addView(Mib.icon(act, R.drawable.ui_ic_back, Mib.WHITE),
                new FrameLayout.LayoutParams(Mib.px(act, 30), Mib.px(act, 30), Gravity.CENTER));
        backBox.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!onBack()) act.goBack();
            }
        });
        back = backBox;
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(Mib.px(act, 62), Mib.px(act, 54));
        bl.rightMargin = Mib.px(act, 18);
        head.addView(backBox, bl);
        title = Mib.text(act, "", 40, Mib.semibold(act), Mib.WHITE);
        head.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(head);

        View rule = new View(act);
        rule.setBackgroundColor(Mib.BLUE); // factory title rule: a plain line
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                Math.max(2, Mib.px(act, 2.4f)));
        rl.leftMargin = Mib.px(act, 12);
        rl.rightMargin = Mib.px(act, 12);
        r.addView(rule, rl);

        FrameLayout body = new FrameLayout(act);
        scroll = new ScrollView(act);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        content = new LinearLayout(act);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, Mib.px(act, 12), 0, Mib.px(act, 12));
        scroll.addView(content);
        body.addView(scroll);
        // Factory scroll bar: a thin grey line with the white rounded thumb on it.
        track = new View(act);
        track.setBackground(Mib.skin(act, R.drawable.ui_skin_scroll_track, 0, 4));
        FrameLayout.LayoutParams kl = new FrameLayout.LayoutParams(Math.max(1, Mib.px(act, 1)),
                ViewGroup.LayoutParams.MATCH_PARENT, Gravity.RIGHT);
        thumb = new View(act);
        thumb.setBackground(Mib.skin(act, R.drawable.ui_skin_scroll, 5, 8));
        FrameLayout.LayoutParams tl = new FrameLayout.LayoutParams(Mib.px(act, 11), 0, Gravity.RIGHT);
        tl.rightMargin = Mib.px(act, 27);
        kl.rightMargin = Mib.px(act, 32);
        body.addView(track, kl);
        body.addView(thumb, tl);
        scroll.getViewTreeObserver().addOnScrollChangedListener(new ViewTreeObserver.OnScrollChangedListener() {
            @Override
            public void onScrollChanged() {
                updateThumb();
            }
        });
        r.addView(body, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        if (stack.isEmpty()) push(title(), new Page() {
            public void build() { buildRoot(); }
        });
        else render();
        return r;
    }

    // ---- Navigation between pages ------------------------------------------------------------

    private void push(String t, Page p) {
        final Entry e = new Entry(t, p);
        // Opened straight on a page (a tab's own Setup key): no swivel, the page is there at once
        // and back returns to that tab.
        if (stack.isEmpty() || content == null || opening) {
            stack.add(e);
            render();
            return;
        }
        swivel(false, new Runnable() {
            @Override
            public void run() {
                stack.add(e);
                render();
            }
        });
    }

    private void render() {
        if (content == null || stack.isEmpty()) return;
        Entry e = stack.get(stack.size() - 1);
        title.setText(e.title);
        // Always shown: on the first page it goes back to where Setup was opened from (MENU),
        // so the page can be left without a hardware MENU / back key.
        back.setVisibility(View.VISIBLE);
        act.updateBackArrow();
        content.removeAllViews();
        e.page.build();
        quietRender = false;
        scroll.scrollTo(0, 0);
        scroll.post(new Runnable() {
            @Override
            public void run() {
                updateThumb();
            }
        });
    }

    private void refresh() {
        quietRender = true;
        render();
    }

    @Override
    public boolean hasOwnBack() { return stack.size() > 1; }

    @Override
    public boolean onBack() {
        if (stack.size() <= 1) return false;
        // Opened straight on a page from another screen: back returns to that screen.
        if (jumped && stack.size() == 2) {
            jumped = false;
            stack.remove(stack.size() - 1);
            quietRender = true;
            render();
            return false;
        }
        swivel(true, new Runnable() {
            @Override
            public void run() {
                if (stack.size() > 1) stack.remove(stack.size() - 1);
                render();
            }
        });
        return true;
    }

    @Override
    public void onShow() {
        jumped = false;
        render();
    }

    /** True while the page was opened directly from another screen (Setup soft keys). */
    private boolean jumped;

    /** Jumps straight to a page (used by the Setup soft keys). */
    public void open(int page) {
        opening = true;
        try {
            openPage(page);
        } finally {
            opening = false;
        }
        jumped = stack.size() == 2;
    }

    /** True while open() builds the page stack (push adds without the swivel). */
    private boolean opening;

    private void openPage(int page) {
        while (stack.size() > 1) stack.remove(stack.size() - 1);
        if (stack.isEmpty()) stack.add(new Entry(title(), new Page() {
            public void build() { buildRoot(); }
        }));
        if (page == PAGE_NAV) push(s("Navigacija", "Navigation"), new Page() {
            public void build() { buildNav(); }
        });
        else if (page == PAGE_MEDIA) push(s("Mediji", "Media"), new Page() {
            public void build() { buildMedia(); }
        });
        else if (page == PAGE_RADIO) push("Radio", new Page() {
            public void build() { buildRadio(); }
        });
        else if (page == PAGE_VEHICLE) push(s("Vozilo", "Vehicle"), new Page() {
            public void build() { buildVehicle(); }
        });
        else if (page == PAGE_WIFI) push("Wi-Fi", new Page() {
            public void build() { buildWifi(); }
        });
        else if (page == PAGE_BLUETOOTH) push("Bluetooth audio", new Page() {
            public void build() { buildBluetooth(); }
        });
        else if (page == PAGE_AMBIENT) push(s("Ambijentalno osvetljenje", "Ambient lighting"), new Page() {
            public void build() { buildAmbient(); }
        });
        else if (page == PAGE_BOOT) push(s("Početni ekran pri pokretanju", "Boot screen"), new Page() {
            public void build() { buildBootScreen(); }
        });
        else if (page == PAGE_SCREEN) push(s("Ekran", "Screen"), new Page() {
            public void build() { buildDisplay(); }
        });
        else if (page == PAGE_PICTURE_CAR) pick(com.thecarlauncher.util.CarImages.EXTERIOR);
        else if (page == PAGE_PICTURE_CABIN) pick(com.thecarlauncher.util.CarImages.INTERIOR);
        else render();
    }

    private void updateThumb() {
        int h = scroll.getHeight(), ch = content.getHeight();
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) thumb.getLayoutParams();
        if (ch <= h || h == 0) {
            thumb.setVisibility(View.INVISIBLE);
            track.setVisibility(View.INVISIBLE);
            return;
        }
        thumb.setVisibility(View.VISIBLE);
        track.setVisibility(View.VISIBLE);
        int th = Math.max(Mib.px(act, 40), h * h / ch);
        int top = (int) ((h - th) * (scroll.getScrollY() / (float) (ch - h)));
        if (lp.height != th) {
            lp.height = th;
            thumb.setLayoutParams(lp);
        }
        thumb.setTranslationY(top);
    }

    // ---- Pages -------------------------------------------------------------------------------

    /** One plain list in the MIB's own order; the pages the MIB does not have come after it, at the bottom. */
    private void buildRoot() {
        sub(s("Ekran", "Screen"), new Page() { public void build() { buildDisplay(); } });
        LinearLayout amb = sub(s("Ambijentalno osvetljenje", "Ambient lighting"), new Page() { public void build() { buildAmbient(); } });
        // The factory-style page with the interior picture and colour slider replaces the list.
        amb.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                act.show(LauncherActivity.AMBIENT, true);
            }
        });
        sub(s("Vreme i datum", "Time and date"), new Page() { public void build() { buildTime(); } });
        LinearLayout lang = sub(Mib.isTr(act) ? "Dil/Language" : s("Jezik/Language", "Language/Jezik"), new Page() { public void build() { buildLanguage(); } });
        addLeading(lang, flag());
        sub(s("Jedinice", "Units"), new Page() { public void build() { buildUnits(); } });
        sub(s("Navigacija", "Navigation"), new Page() { public void build() { buildNav(); } });
        LinearLayout sound = sub(s("Zvuk", "Sound"), new Page() { public void build() { buildMedia(); } });
        sound.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                act.show(LauncherActivity.SOUND, true);
            }
        });
        sub(s("Mediji", "Media"), new Page() { public void build() { buildMedia(); } });
        sub("Radio", new Page() { public void build() { buildRadio(); } });
        sub("Bluetooth audio", new Page() { public void build() { buildBluetooth(); } });
        sub("App-Connect", new Page() { public void build() { buildAppConnect(); } });
        sub(s("Telefon i radio", "Phone and radio"), new Page() { public void build() { buildPhoneRadio(); } });
        sub(s("Vozilo", "Vehicle"), new Page() { public void build() { buildVehicle(); } });
        sub(s("Povezivanje pri pokretanju", "Start-up connections"), new Page() { public void build() { buildStartup(); } });
        sub("Wi-Fi", new Page() { public void build() { buildWifi(); } });
        sub(s("Hotspot", "Hotspot"), new Page() { public void build() { buildHotspot(); } });
        sub(s("Android sistem", "Android system"), new Page() { public void build() { buildAndroid(); } });
        sub(s("Informacije o sistemu", "System information"), new Page() { public void build() { buildAbout(); } });
        action(s("Ažuriranje softvera", "Software update"), Updater.isNewer(act, Updater.lastFound())
                ? s("dostupna ", "available: ") + Updater.lastFound().versionName : null, new Runnable() {
            public void run() { act.show(LauncherActivity.SOFTWARE, true); }
        });
        // This fork's own pages.
        sub(s("Podešavanja vozila (iz vozila)", "Car's own settings"), new Page() { public void build() { buildCarSettings(); } });
        sub(ambientBleTitle(), new Page() { public void build() { buildAmbientBle(); } });
        if (com.thecarlauncher.car.Elm327Link.AVAILABLE) sub(elmTitle(), new Page() { public void build() { buildElm(); } });
        sub(s("Rezervna kopija podešavanja", "Settings backup"), new Page() { public void build() { buildBackup(); } });
        sub(s("Snimanje dijagnostike", "Diagnostic recording"), new Page() { public void build() { buildRecording(); } });
    }

    // ---- OBD-II adapter (ELM327 over classic Bluetooth) ----------------------------------------------------

    private String elmTitle() { return s("OBD-II adapter (ELM327)", "OBD-II adapter (ELM327)"); }

    private boolean onElmPage() {
        return !stack.isEmpty() && stack.get(stack.size() - 1).title.equals(elmTitle());
    }

    private long elmRefreshedAt;

    private void buildElm() {
        final com.thecarlauncher.car.Elm327Link link = com.thecarlauncher.car.Elm327Link.get(act);
        link.setListener(new Runnable() {
            public void run() {
                // the link reports every round: the page is redrawn about once a second at most
                if (android.os.SystemClock.elapsedRealtime() - elmRefreshedAt < 1000) return;
                elmRefreshedAt = android.os.SystemClock.elapsedRealtime();
                act.runOnUiThread(new Runnable() {
                    public void run() {
                        if (onElmPage()) refreshKeep();
                    }
                });
            }
        });
        toggle(s("Koristi OBD-II adapter", "Use the OBD-II adapter"), com.thecarlauncher.car.Elm327Link.ON, false, new Runnable() {
            public void run() {
                if (Prefs.bool(act, com.thecarlauncher.car.Elm327Link.ON, false) && !com.thecarlauncher.util.AmbientBle.hasPermissions(act)) {
                    act.requestPermissions(com.thecarlauncher.util.AmbientBle.permissions(), 44);
                }
                link.sync();
                refreshKeep();
            }
        });
        com.thecarlauncher.car.Obd2Data od = com.thecarlauncher.car.Obd2Data.get();
        String st = od.status();
        info(s("Stanje", "Status"), st.isEmpty() ? "—" : Mib.t(act, st, st));
        String chosen = Prefs.str(act, com.thecarlauncher.car.Elm327Link.ADDR, "");
        info(s("Izabrani adapter", "Chosen adapter"), chosen.isEmpty() ? "—"
                : Prefs.str(act, com.thecarlauncher.car.Elm327Link.NAME, "") + "  " + chosen);
        section(s("Vrsta goriva", "Fuel type"));
        final int fuel = Prefs.integer(act, com.thecarlauncher.car.Elm327Link.FUEL, 0);
        int seen = Prefs.integer(act, com.thecarlauncher.car.Elm327Link.FUEL_SEEN, 0);
        String[] fuels = {s("Automatski", "Automatic"), s("Benzin", "Petrol"), s("Dizel", "Diesel")};
        if (seen > 0 && seen < fuels.length) fuels[0] += "  ·  " + fuels[seen];
        for (int i = 0; i < fuels.length; i++) {
            final int f = i;
            choice(fuels[i], fuel == i, new Runnable() {
                public void run() {
                    Prefs.put(act, com.thecarlauncher.car.Elm327Link.FUEL, f);
                    refreshKeep();
                }
            });
        }
        section(s("Upareni uređaji", "Paired devices"));
        for (final String[] d : link.paired()) {
            action(d[0].isEmpty() ? d[1] : d[0], d[1], new Runnable() {
                public void run() {
                    link.choose(d[0], d[1]);
                    refreshKeep();
                }
            });
        }
        action(s("Traži nove uređaje", "Search for new devices"), s("oko 12 sekundi", "about 12 seconds"), new Runnable() {
            public void run() {
                if (!com.thecarlauncher.util.AmbientBle.hasPermissions(act)) {
                    act.requestPermissions(com.thecarlauncher.util.AmbientBle.permissions(), 44);
                    return;
                }
                link.search();
                refreshKeep();
            }
        });
        for (final String[] d : link.found()) {
            action(d[0].isEmpty() ? d[1] : d[0], s("upari i izaberi", "pair and choose") + "  " + d[1], new Runnable() {
                public void run() {
                    link.stopSearch();
                    link.choose(d[0], d[1]);
                    refreshKeep();
                }
            });
        }
        if (od.alive()) {
            section(s("Vrednosti iz vozila", "Values from the car"));
            String[] names = {"Coolant temperature", "Oil temperature", "Outside temperature", "Intake air temperature", "Fuel level",
                    "Engine load", "Throttle", "Engine speed", "Speed"};
            int[] pids = {com.thecarlauncher.car.Elm327Protocol.COOLANT, com.thecarlauncher.car.Elm327Protocol.OIL,
                    com.thecarlauncher.car.Elm327Protocol.AMBIENT, com.thecarlauncher.car.Elm327Protocol.INTAKE,
                    com.thecarlauncher.car.Elm327Protocol.FUEL, com.thecarlauncher.car.Elm327Protocol.LOAD,
                    com.thecarlauncher.car.Elm327Protocol.THROTTLE, com.thecarlauncher.car.Elm327Protocol.RPM,
                    com.thecarlauncher.car.Elm327Protocol.SPEED};
            String[] units = {" °C", " °C", " °C", " °C", " %", " %", " %", " rpm", " km/h"};
            for (int i = 0; i < pids.length; i++) {
                double v = od.get(pids[i]);
                if (!Double.isNaN(v)) info(Mib.t(act, names[i], names[i]), String.format(java.util.Locale.US, "%.0f", v) + units[i]);
            }
            double volts = od.voltage();
            if (!Double.isNaN(volts)) info(Mib.t(act, "Battery", "Battery"), String.format(java.util.Locale.US, "%.1f V", volts));
        }
        note(s("Samo čitanje: launcher adapteru šalje samo njegove podesive komande i zahteve za trenutne vrednosti (Mode 01), a na vaš dodir na strani Provera motora i kodove grešaka i probu DPF upita; ništa se ne upisuje u vozilo. Kad je kontakt ugašen veza se prekida da adapter ne troši akumulator. Adapter treba prvo da se upari (PIN obično 1234 ili 0000); ako Android ne traži PIN, uparite ga u Bluetooth podešavanjima. Vrednosti koje vozilo ne daje se ne prikazuju.",
                "Read only: the launcher sends the adapter only its own set-up commands and requests for current values (Mode 01) and, when you press for them on the Engine check page, the fault codes and the DPF query test; nothing is written to the car. With the ignition off the link is closed so the adapter does not keep draining the battery. The adapter has to be paired first (the PIN is usually 1234 or 0000); if Android does not ask for a PIN, pair it in the Bluetooth settings. Values the car does not give are not shown."));
    }

    /**
     * The skins found (built in, in the app, on the unit or USB as MibDroid/skins/&lt;name&gt;);
     * choosing one redraws the launcher with its pictures.
     */
    private void buildSkins() {
        String cur = com.thecarlauncher.util.Prefs.str(act, com.thecarlauncher.mib.Skins.P_SKIN, com.thecarlauncher.mib.Skins.BUILT_IN);
        for (final com.thecarlauncher.mib.Skins.Skin k : com.thecarlauncher.mib.Skins.all(act)) {
            choice(k.name + "  ·  " + k.where, k.id.equals(cur), new Runnable() {
                public void run() {
                    com.thecarlauncher.mib.Skins.choose(act, k.id);
                    stack.clear();
                    act.restartUi();
                }
            });
        }
        note(s("Skin je skup fabričkih MIB slika iz jedne verzije softvera. Dodatni skinovi: fascikla MibDroid/skins/<ime> na uređaju ili USB-u.",
                "A skin is a set of the factory MIB pictures from one software train. More skins: a folder MibDroid/skins/<name> on the unit or a USB stick."));
    }

    private void buildDisplay() {
        final android.app.Activity a = act;
        action(s("Skin", "Skin"), com.thecarlauncher.mib.Skins.activeName(act), new Runnable() {
            public void run() {
                push(s("Skin", "Skin"), new Page() { public void build() { buildSkins(); } });
            }
        });
        UnitBacklight.ask(act);
        // Two values, as the car's own instruments have: the headlights pick the one in use.
        final boolean follow = com.thecarlauncher.util.ScreenDim.follows(act);
        if (!follow) {
            stepper(s("Osvetljenost", "Brightness"), UnitBacklight.get(act, false) + " %", new Runnable() {
                public void run() { UnitBacklight.setBoth(a, UnitBacklight.get(a, false) - 5); refreshKeep(); }
            }, new Runnable() {
                public void run() { UnitBacklight.setBoth(a, UnitBacklight.get(a, false) + 5); refreshKeep(); }
            });
        }
        for (int i = 0; follow && i < 2; i++) {
            final boolean on = i == 1;
            String label = on ? s("Osvetljenost, farovi upaljeni", "Brightness, headlights on") : s("Osvetljenost, farovi ugašeni", "Brightness, headlights off");
            stepper(label, UnitBacklight.get(act, on) + " %" + (UnitBacklight.nightNow(act) == on ? "  •" : ""), new Runnable() {
                public void run() { UnitBacklight.set(a, on, UnitBacklight.get(a, on) - 5); refreshKeep(); }
            }, new Runnable() {
                public void run() { UnitBacklight.set(a, on, UnitBacklight.get(a, on) + 5); refreshKeep(); }
            });
        }
        sub(s("Osvetljenost prema farovima", "Brightness by the headlights"), new Page() { public void build() { buildLightsBrightness(); } });
        UnitBacklight.setListener(new Runnable() {
            public void run() {
                if (!stack.isEmpty() && stack.get(stack.size() - 1).title.equals(s("Ekran", "Screen"))) refreshKeep();
            }
        });
        boolean backlight = UnitBacklight.active(act);
        if (UnitBacklight.known() && !UnitBacklight.refused()) {
            toggle(s("Koristi osvetljenje same jedinice", "Use the unit's own backlight"), UnitBacklight.P_USE, true, new Runnable() {
                public void run() {
                    if (!follow) UnitBacklight.setBoth(a, UnitBacklight.get(a, false)); // the unit's two values are made the same too
                    refreshKeep();
                }
            });
        }
        if (!backlight && !com.thecarlauncher.util.BringBack.canOverlay(act)) {
            action(s("Zatamni i druge aplikacije", "Dim the other apps too"), s("traži dozvolu", "needs a permission"), new Runnable() {
                public void run() { com.thecarlauncher.util.BringBack.requestOverlay(act); }
            });
        }
        if (!follow) note(s("Jedna osvetljenost, bez obzira na farove.", "One brightness, whatever the headlights do."));
        else if (backlight) note(s("Tačka označava vrednost koja se sada koristi. Ovo su dnevna i noćna osvetljenost same jedinice. Ako jedinica prihvati vrednost a ekran se ne menja, isključite \"Koristi osvetljenje same jedinice\": tada launcher zatamnjuje sliku.",
                "The dot marks the value in use now. These are the unit's own day and night brightness. If the values change but the screen does not, switch \"Use the unit's own backlight\" off: the launcher then darkens the picture."));
        else note(s("Tačka označava vrednost koja se sada koristi. 100 % je osvetljenost same jedinice; manje od toga zatamnjuje sliku. Za farove su potrebni podaci iz OBD-a.",
                "The dot marks the value in use now. 100 % is the unit's own backlight; less than that darkens the picture. The headlights need the OBD data."));
        int pi = DisplayControl.profile(act);
        action(s("Profil boja", "Colour profile"), pi < 0 ? s("Sopstveni", "Custom")
                : s((String) DisplayControl.PROFILES[pi][0], (String) DisplayControl.PROFILES[pi][1]), new Runnable() {
            public void run() {
                String[] names = new String[DisplayControl.PROFILES.length];
                for (int i = 0; i < names.length; i++) names[i] = s((String) DisplayControl.PROFILES[i][0], (String) DisplayControl.PROFILES[i][1]);
                Dialogs.choose(act, s("Profil boja", "Colour profile"), names, DisplayControl.profile(act), new Dialogs.Chosen() {
                    public void onChosen(int i) {
                        DisplayControl.setProfile(act, i);
                        act.applyDisplay();
                        refreshKeep();
                    }
                });
            }
        });
        colorStepper(s("Zasićenost", "Saturation"), 0, 10);
        colorStepper(s("Kontrast", "Contrast"), 1, 5);
        colorStepper(s("Toplina boja", "Warmth"), 2, 1);
        toggle(s("Ikone aplikacija u MIB stilu", "App icons in the MIB style"), Prefs.MIB_ICONS, true, new Runnable() {
            public void run() { com.thecarlauncher.apps.AppRepository.get(act).makeTiles(); }
        });
        toggle(s("Pun ekran (sakrij Android trake)", "Full screen (hide Android bars)"), Prefs.IMMERSIVE, false, true);
        note(s("Profil boja menja sliku launchera (sve njegove ekrane, i mapu). Boje drugih aplikacija mogu se menjati tek kada launcher postane sistemska aplikacija.",
                "The colour profile changes the launcher's picture (all its screens, the map too). Other apps' colours can only be changed once the launcher is a system app."));
        sub(s("Početni ekran pri pokretanju", "Boot screen"), new Page() { public void build() { buildBootScreen(); } });
    }

    /** Whether, after how long and how softly the headlights change the brightness. */
    private void buildLightsBrightness() {
        final android.app.Activity a = act;
        toggle(s("Menjaj osvetljenost prema farovima", "Change the brightness with the headlights"), com.thecarlauncher.util.ScreenDim.P_FOLLOW, true, new Runnable() {
            public void run() {
                UnitBacklight.follow(a, com.thecarlauncher.util.ScreenDim.follows(a));
                refreshKeep();
            }
        });
        int lights = com.thecarlauncher.util.ScreenDim.lights();
        info(s("Farovi sada", "Headlights now"), lights < 0 ? s("nije poznato", "not known") : lights == 1 ? s("upaljeni", "on") : s("ugašeni", "off"));
        if (!com.thecarlauncher.util.ScreenDim.follows(act)) {
            note(s("Jedna osvetljenost, bez obzira na farove.", "One brightness, whatever the headlights do."));
            return;
        }
        if (UnitBacklight.active(act)) {
            note(s("Jedinica sama menja svoje osvetljenje kad se farovi upale ili ugase, pa se čekanje i prelaz ne mogu podesiti. Za to isključite \"Koristi osvetljenje same jedinice\" na strani Ekran.",
                    "The unit changes its own backlight when the headlights go on or off, so the waiting time and the change cannot be set. For that, switch \"Use the unit's own backlight\" off on the Screen page."));
            return;
        }
        int[] wait = {0, 2, 4, 10, 20, 60};
        String[] waitText = new String[wait.length];
        for (int i = 0; i < wait.length; i++) waitText[i] = i == 0 ? s("Odmah", "At once") : wait[i] + " " + Mib.t(act, "s", "s", "sn");
        int def = com.thecarlauncher.util.ScreenDim.WAIT_DEFAULT;
        autoChoice(s("Čekaj kad se farovi upale", "Wait when the headlights come on"), com.thecarlauncher.util.ScreenDim.P_WAIT_ON, def, wait, waitText);
        autoChoice(s("Čekaj kad se farovi ugase", "Wait when the headlights go off"), com.thecarlauncher.util.ScreenDim.P_WAIT_OFF, def, wait, waitText);
        int[] fade = {0, 1, 3, 5};
        String[] fadeText = new String[fade.length];
        for (int i = 0; i < fade.length; i++) fadeText[i] = i == 0 ? s("Odmah", "At once") : fade[i] + " " + Mib.t(act, "s", "s", "sn");
        autoChoice(s("Trajanje prelaza", "Length of the change"), com.thecarlauncher.util.ScreenDim.P_FADE, 0, fade, fadeText);
        note(s("Duže čekanje sprečava da tunel ili kratko paljenje farova menja sliku. Za farove su potrebni podaci iz OBD-a.",
                "A longer wait keeps a tunnel or a short flash of the headlights from changing the picture. The headlights need the OBD data."));
    }

    /** Optional start picture (off by default). */
    private void buildBootScreen() {
        final boolean has = com.thecarlauncher.util.BootScreen.hasPicture(act);
        final boolean video = com.thecarlauncher.util.BootScreen.isVideo(act);
        checkRowWithAction(s("Prikaži sliku ili video pri pokretanju", "Show a picture or video at start"),
                com.thecarlauncher.util.BootScreen.on(act), new Runnable() {
                    public void run() {
                        if (!com.thecarlauncher.util.BootScreen.hasPicture(act)) {
                            Ui.toast(act, s("Prvo izaberi sliku ili video", "Choose a picture or video first"));
                            return;
                        }
                        Prefs.put(act, com.thecarlauncher.util.BootScreen.P_ON, !com.thecarlauncher.util.BootScreen.on(act));
                        refreshKeep();
                    }
                });
        action(s("Izaberi sliku ili video", "Choose a picture or video"),
                !has ? s("nije izabrana", "none") : video ? s("video", "video") : s("slika", "picture"), new Runnable() {
            public void run() {
                act.pickImage(LauncherActivity.PICK_BOOT_SCREEN, true, new LauncherActivity.ImagePicked() {
                    public void onPicked(android.net.Uri uri) {
                        Ui.toast(act, s("Čuvanje…", "Saving…"));
                        com.thecarlauncher.util.BootScreen.set(act, uri, new com.thecarlauncher.util.BootScreen.Done() {
                            public void onDone(boolean ok) {
                                if (!ok) Ui.toast(act, s("Datoteka ne može da se otvori", "The file cannot be opened"));
                                refreshKeep();
                            }
                        });
                    }
                });
            }
        });
        if (video) {
            toggle(s("Pusti zvuk videa", "Play the video's sound"), com.thecarlauncher.util.BootScreen.P_SOUND, false, (Runnable) null);
        } else {
            stepper(s("Trajanje", "Duration"), com.thecarlauncher.util.BootScreen.seconds(act) + " s", new Runnable() {
                public void run() {
                    com.thecarlauncher.util.BootScreen.setSeconds(act, com.thecarlauncher.util.BootScreen.seconds(act) - 1);
                    refreshKeep();
                }
            }, new Runnable() {
                public void run() {
                    com.thecarlauncher.util.BootScreen.setSeconds(act, com.thecarlauncher.util.BootScreen.seconds(act) + 1);
                    refreshKeep();
                }
            });
        }
        if (has) {
            action(s("Ukloni sliku ili video", "Remove the picture or video"), null, new Runnable() {
                public void run() {
                    com.thecarlauncher.util.BootScreen.clear(act);
                    refreshKeep();
                }
            });
        }
        note(s("Slika ili video se prikazuje kada se launcher pokrene posle paljenja uređaja: slika ostaje izabrano vreme, video se pušta do kraja, pa nestaje (dodir ih odmah sklanja). Fabrička Android animacija pri paljenju se ne menja.",
                "The picture or video shows when the launcher starts after the unit powers on: a picture stays for the chosen time, a video plays to its end, then it fades away (a touch removes it at once). The unit's own Android boot animation is not changed."));
    }

    /** Saturation (0), contrast (1) or warmth (2) with − / + keys. */
    private void colorStepper(String label, final int which, final int step) {
        int[] v = {DisplayControl.saturation(act), DisplayControl.contrast(act), DisplayControl.warmth(act)};
        String text = which == 2 ? (v[2] > 0 ? "+" + v[2] : String.valueOf(v[2])) : v[which] + " %";
        stepper(label, text, new Runnable() {
            public void run() { bumpColor(which, -step); }
        }, new Runnable() {
            public void run() { bumpColor(which, step); }
        });
    }

    private void bumpColor(int which, int d) {
        int sat = DisplayControl.saturation(act), con = DisplayControl.contrast(act), warm = DisplayControl.warmth(act);
        if (which == 0) sat += d;
        else if (which == 1) con += d;
        else warm += d;
        DisplayControl.set(act, sat, con, warm);
        act.applyDisplay();
        refreshKeep();
    }

    /** A settings bar with − and + keys on the right. */
    private void stepper(String text, String value, final Runnable minus, final Runnable plus) {
        LinearLayout row = bar(text, value);
        row.setClickable(false);
        for (int i = 0; i < 2; i++) {
            final Runnable r = i == 0 ? minus : plus;
            TextView k = Mib.text(act, i == 0 ? "−" : "+", 34, Mib.semibold(act), Mib.BAR_TEXT);
            k.setGravity(Gravity.CENTER);
            k.setBackground(Mib.lightKey(act));
            LinearLayout.LayoutParams kl = new LinearLayout.LayoutParams(Mib.px(act, 58), Mib.px(act, 54));
            kl.leftMargin = Mib.px(act, 12);
            row.addView(k, kl);
            k.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) { r.run(); }
            });
        }
    }

    /** Grey explanatory text between bars. */
    private void note(String text) {
        TextView t = Mib.text(act, text, 22, Mib.regular(act), Mib.GREY);
        t.setSingleLine(false);
        t.setMaxLines(4);
        t.setLineSpacing(0, 1.15f);
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        l.leftMargin = Mib.px(act, 30);
        l.rightMargin = Mib.px(act, 58);
        l.topMargin = Mib.px(act, 6);
        l.bottomMargin = Mib.px(act, 12);
        content.addView(t, l);
    }

    // ---- Wi-Fi --------------------------------------------------------------------------------

    private final WifiControl.Listener wifiListener = new WifiControl.Listener() {
        public void onWifiChanged() { if (onPage("Wi-Fi")) refreshKeep(); }
    };

    private boolean onPage(String title) {
        return !stack.isEmpty() && stack.get(stack.size() - 1).title.equals(title);
    }

    private void buildWifi() {
        final WifiControl w = WifiControl.get(act);
        w.addListener(wifiListener);
        if (!w.available()) {
            info(s("Wi-Fi nije dostupan", "Wi-Fi not available"), null);
            return;
        }
        final boolean on = w.isOn();
        checkRowWithAction("Wi-Fi", on, new Runnable() {
            public void run() {
                if (!w.setOn(!on)) Ui.start(act, w.systemPanel()); // Android 10+: only the system may switch it
                ui.postDelayed(new Runnable() { public void run() { if (onPage("Wi-Fi")) refreshKeep(); } }, 1500);
            }
        });
        if (!on) {
            note(s("Wi-Fi je isključen.", "Wi-Fi is off."));
            return;
        }
        String cur = w.connectedSsid();
        if (cur != null) {
            LinearLayout row = bar(cur, s("Povezano", "Connected") + (w.connectionDetails() != null ? " · " + w.connectionDetails() : ""));
            row.setClickable(false);
            addLeading(row, wifiIcon(w.connectedLevel(), false, true));
        }
        action(s("Traži mreže", "Search for networks"), null, new Runnable() {
            public void run() {
                w.scan();
                com.thecarlauncher.mib.LoadingBanner.flash("wifi-scan", s("Traženje Wi-Fi mreža…", "Searching for Wi-Fi networks…"), 3000);
            }
        });
        List<WifiControl.Network> nets = w.networks();
        if (nets.isEmpty()) {
            if (cur == null) w.scan();
            note(s("Nema pronađenih mreža (potrebna je dozvola za lokaciju).", "No networks found (location permission is needed)."));
        }
        for (final WifiControl.Network n : nets) {
            if (n.connected) continue;
            LinearLayout row = bar(n.ssid, n.secure ? s("zaštićena", "secured") : s("otvorena", "open"));
            addLeading(row, wifiIcon(n.level, n.secure, false));
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (!n.secure) joinWifi(n, null);
                    else Dialogs.text(act, n.ssid, s("Lozinka", "Password"), "", new Dialogs.TextEntered() {
                        public void onText(String text) { if (text != null && !text.isEmpty()) joinWifi(n, text); }
                    });
                }
            });
        }
        action(s("Sistemska Wi-Fi podešavanja", "System Wi-Fi settings"), s("zaboravi mrežu, napredno", "forget a network, advanced"),
                intent(Settings.ACTION_WIFI_SETTINGS));
    }

    private void joinWifi(WifiControl.Network n, String password) {
        WifiControl w = WifiControl.get(act);
        WifiControl.Join j = w.join(n, password);
        if (j == WifiControl.Join.ASKS_SYSTEM) {
            // Android 11+: the system saves the network after one confirmation.
            android.content.Intent i = w.addNetworksIntent(n, password);
            if (i == null || !Ui.start(act, i)) j = WifiControl.Join.FAILED;
            else {
                com.thecarlauncher.mib.LoadingBanner.flash("wifi-join", s("Potvrdi mrežu u sistemskom prozoru", "Confirm the network in the system window"), 3000);
                return;
            }
        }
        if (j == WifiControl.Join.CONNECTING) {
            com.thecarlauncher.mib.LoadingBanner.flash("wifi-join", s("Povezivanje sa ", "Connecting to ") + n.ssid + "…", 4000);
        } else {
            com.thecarlauncher.mib.LoadingBanner.flash("wifi-join", s("Povezivanje nije uspelo", "Could not connect"), 3000);
        }
    }

    /** Wi-Fi fan with level 0..4 (lock dot when secured), drawn so it needs no artwork. */
    private View wifiIcon(final int level, final boolean secure, final boolean connected) {
        return new View(act) {
            final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

            @Override
            protected void onDraw(android.graphics.Canvas c) {
                float w = getWidth(), h = getHeight(), cx = w / 2f, by = h * 0.92f;
                p.setStyle(android.graphics.Paint.Style.STROKE);
                p.setStrokeWidth(h * 0.1f);
                p.setStrokeCap(android.graphics.Paint.Cap.ROUND);
                for (int i = 1; i <= 3; i++) {
                    p.setColor(level >= i + 1 ? Mib.BAR_TEXT : 0x55303038);
                    float r = h * 0.28f * i;
                    c.drawArc(new android.graphics.RectF(cx - r, by - r, cx + r, by + r), 225, 90, false, p);
                }
                p.setStyle(android.graphics.Paint.Style.FILL);
                p.setColor(level >= 1 ? Mib.BAR_TEXT : 0x55303038);
                c.drawCircle(cx, by - h * 0.04f, h * 0.08f, p);
                if (secure) {
                    p.setColor(Mib.BAR_VALUE);
                    c.drawRect(w * 0.78f, h * 0.55f, w * 0.98f, h * 0.85f, p);
                }
            }
        };
    }

    // ---- Hotspot ------------------------------------------------------------------------------

    private void buildHotspot() {
        Boolean on = HotspotControl.isOn(act);
        info(s("Hotspot", "Hotspot"), on == null ? s("stanje nepoznato", "state unknown") : on ? s("Uključen", "On") : s("Isključen", "Off"));
        action(s("Uključi / isključi hotspot", "Turn the hotspot on / off"), null, new Runnable() {
            public void run() {
                if (!HotspotControl.openSystem(act)) Ui.toast(act, s("Podešavanje hotspota nije pronađeno", "Hotspot settings not found"));
            }
        });
        note(s("Android ne dozvoljava običnoj aplikaciji da sama pali hotspot: otvara se sistemski ekran za hotspot (naziv, lozinka, uključivanje). Kada launcher postane sistemska aplikacija, ovo ide direktno odavde.",
                "Android does not let an ordinary app switch the hotspot itself: the system hotspot page opens (name, password, on/off). Once the launcher is a system app this works right here."));
    }

    /** 30 colours for the UI accent ("ambient lighting"); the whole UI follows the choice. */
    private void buildAmbient() {
        int cur = Prefs.integer(act, Prefs.AMBIENT, Mib.DEFAULT_AMBIENT);
        for (Object[] a : Mib.AMBIENT) {
            final int color = (Integer) a[2];
            LinearLayout row = choice(s((String) a[0], (String) a[1]), color == cur, new Runnable() {
                public void run() {
                    Prefs.put(act, Prefs.AMBIENT, color);
                    com.thecarlauncher.util.AmbientBle.get(act).syncFromPrefs();
                    act.restartUi();
                }
            });
            View sw = new View(act);
            GradientDrawable d = new GradientDrawable();
            d.setColor(color);
            d.setCornerRadius(Mib.px(act, 3));
            d.setStroke(Math.max(1, Mib.px(act, 1)), 0xFF3A3B44);
            sw.setBackground(d);
            addLeading(row, sw);
        }
    }

    private void buildTime() {
        boolean h24 = Prefs.use24h(act);
        LinearLayout row = bar(s("Format 24 časa", "24-hour format"), null);
        final View box = checkbox(row, h24);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean on = !Prefs.use24h(act);
                Prefs.put(act, Prefs.CLOCK_24, on);
                setChecked(box, on);
            }
        });
        action(s("Datum i vreme (Android)", "Date and time (Android)"), null, intent(Settings.ACTION_DATE_SETTINGS));
    }

    /** Bluetooth / Wi-Fi / CarPlay when the launcher starts or the unit wakes up. */
    private void buildStartup() {
        section(s("Profil", "Profile"));
        int pre = com.thecarlauncher.util.StartupConnect.preset(act);
        for (int i = 0; i < com.thecarlauncher.util.StartupConnect.PRESETS.length; i++) {
            final int idx = i;
            Object[] p = com.thecarlauncher.util.StartupConnect.PRESETS[i];
            choice(s((String) p[0], (String) p[1]), pre == i, new Runnable() {
                public void run() {
                    com.thecarlauncher.util.StartupConnect.applyPreset(act, idx);
                    refresh();
                }
            });
        }
        if (pre < 0) info(s("Prilagođeno", "Custom"), s("vaš izbor ispod", "your choice below"));

        Runnable again = new Runnable() { public void run() { refresh(); } };
        section("Bluetooth");
        toggle(s("Uključi Bluetooth", "Turn Bluetooth on"), com.thecarlauncher.util.StartupConnect.P_BT_ON, false, again);
        toggle(s("Poveži telefon", "Connect the phone"), com.thecarlauncher.util.StartupConnect.P_BT_CONNECT, false, again);
        String[] t = com.thecarlauncher.util.StartupConnect.target(act);
        boolean chosen = Prefs.str(act, com.thecarlauncher.util.StartupConnect.P_BT_DEVICE, null) != null;
        sub(s("Telefon", "Phone"), new Page() { public void build() { buildStartupPhone(); } });
        info(s("Povezuje se", "Connects to"), t == null ? s("poslednji povezani (još nijedan)", "the last connected (none yet)")
                : (t[1] != null && t[1].length() > 0 ? t[1] : t[0]) + (chosen ? "" : s(" (poslednji povezani)", " (last connected)")));

        section("Wi-Fi");
        toggle(s("Uključi Wi-Fi", "Turn Wi-Fi on"), com.thecarlauncher.util.StartupConnect.P_WIFI_ON, false, again);
        String ssid = Prefs.str(act, com.thecarlauncher.util.StartupConnect.P_WIFI_SSID, null);
        sub(s("Mreža", "Network"), new Page() { public void build() { buildStartupWifi(); } });
        info(s("Povezuje se", "Connects to"), ssid == null ? s("bilo koja sačuvana mreža", "any saved network") : ssid);

        section("CarPlay / Android Auto");
        toggle(s("Pokreni aplikaciju za telefon (ZLink…)", "Start the phone app (ZLink…)"),
                com.thecarlauncher.util.StartupConnect.P_PROJECTION, false, again);
        String proj = com.thecarlauncher.util.StartupConnect.projectionPackage(act);
        info(s("Aplikacija", "App"), proj == null ? s("nije pronađena", "none found") : appLabel(proj));

        action(s("Probaj sada", "Try now"), null, new Runnable() {
            public void run() {
                com.thecarlauncher.util.StartupConnect.runNow(act);
                Ui.toast(act, s("Pokrenuto", "Started"));
            }
        });
        note(s("Radi kada se launcher pokrene i kada se uređaj probudi (paljenje). Telefon mora biti već uparen sa uređajem; "
                        + "povezivanje se pokušava dve minute. Od Androida 10 samo sistemska aplikacija (Magisk modul) sme da uključi "
                        + "Wi-Fi; tada se Android sam poveže na sačuvane mreže. Za bežični CarPlay telefon mora jednom biti povezan "
                        + "kroz aplikaciju za telefon.",
                "Runs when the launcher starts and when the unit wakes up (ignition on). The phone must already be paired "
                        + "with the unit; connecting is retried for two minutes. From Android 10 only a system app (Magisk module) "
                        + "may switch Wi-Fi on; Android then joins saved networks itself. For wireless CarPlay the phone must have "
                        + "been connected through the phone app once."));
    }

    private void buildStartupPhone() {
        final String cur = Prefs.str(act, com.thecarlauncher.util.StartupConnect.P_BT_DEVICE, null);
        choice(s("Poslednji povezani telefon", "The last connected phone"), cur == null, new Runnable() {
            public void run() {
                com.thecarlauncher.util.StartupConnect.choose(act, null, null);
                onBack();
            }
        });
        for (final String[] p : com.thecarlauncher.util.StartupConnect.knownPhones(act)) {
            boolean sel = cur != null && cur.startsWith(p[0] + "|");
            choice(p[1] != null && p[1].length() > 0 ? p[1] : p[0], sel, new Runnable() {
                public void run() {
                    com.thecarlauncher.util.StartupConnect.choose(act, p[0], p[1]);
                    onBack();
                }
            });
        }
    }

    private void buildStartupWifi() {
        final String cur = Prefs.str(act, com.thecarlauncher.util.StartupConnect.P_WIFI_SSID, null);
        choice(s("Bilo koja sačuvana mreža", "Any saved network"), cur == null, new Runnable() {
            public void run() {
                Prefs.put(act, com.thecarlauncher.util.StartupConnect.P_WIFI_SSID, (String) null);
                onBack();
            }
        });
        java.util.List<String> names = new java.util.ArrayList<>();
        if (cur != null) names.add(cur);
        for (WifiControl.Network n : WifiControl.get(act).networks()) if (!names.contains(n.ssid)) names.add(n.ssid);
        for (final String n : names) {
            choice(n, n.equals(cur), new Runnable() {
                public void run() {
                    Prefs.put(act, com.thecarlauncher.util.StartupConnect.P_WIFI_SSID, n);
                    onBack();
                }
            });
        }
    }

    private void buildLanguage() {
        boolean auto = com.thecarlauncher.util.Lang.automatic(act);
        String cur = com.thecarlauncher.util.Lang.current(act);
        String detected = "";
        for (String[] l : com.thecarlauncher.util.Lang.CHOICES) if (l[0].equals(cur)) detected = l[1];
        choice(s("Automatski (po regionu)", "Automatic (by region)") + (auto ? " · " + detected : ""), auto, new Runnable() {
            public void run() { setLanguage(com.thecarlauncher.util.Lang.AUTO); }
        });
        for (final String[] l : com.thecarlauncher.util.Lang.CHOICES) {
            LinearLayout row = choice(l[1], !auto && l[0].equals(cur), new Runnable() {
                public void run() { setLanguage(l[0]); }
            });
            addLeading(row, flag(l[0]));
        }
    }

    private void setLanguage(String l) {
        Prefs.put(act, Prefs.LANGUAGE, l);
        stack.clear();
        act.restartUi();
    }

    private void buildUnits() {
        final boolean metric = Prefs.metric(act);
        choice(s("Kilometri (km/h)", "Kilometres (km/h)"), metric, new Runnable() {
            public void run() {
                Prefs.put(act, Prefs.UNITS, "kmh");
                refresh();
            }
        });
        choice(s("Milje (mph)", "Miles (mph)"), !metric, new Runnable() {
            public void run() {
                Prefs.put(act, Prefs.UNITS, "mph");
                refresh();
            }
        });
    }

    private void buildNav() {
        // What the Navigation tile opens: this launcher's navigation or the chosen app.
        String chosen = NavHelper.chosenApp(act);
        action(s("Navigacija otvara", "Navigation opens"), chosen == null ? s("Navigacija launchera", "Launcher navigation")
                : appLabel(chosen), new Runnable() {
            public void run() {
                push(s("Navigacija otvara", "Navigation opens"), new Page() {
                    public void build() { buildNavOpens(); }
                });
            }
        });
        String pkg = NavHelper.preferred(act);
        action(s("Aplikacija za navigaciju", "Navigation app"), pkg == null ? s("Nije pronađena", "None found")
                : appLabel(pkg), new Runnable() {
            public void run() {
                appChoice(s("Aplikacija za navigaciju", "Navigation app"), NavHelper.navApps(act), Prefs.NAV_PKG, false);
            }
        });
        toggle(s("Mapa okrenuta u smeru vožnje", "Map turns with the driving direction"), Prefs.NAV_HEADING_UP, false, false);
        final com.thecarlauncher.nav.OfflineMaps om = com.thecarlauncher.nav.OfflineMaps.get(act);
        int nMaps = om.files().size();
        action(s("Offline mape", "Offline maps"), nMaps == 0 ? s("Nijedna preuzeta", "None downloaded")
                : nMaps + s(" preuzeto", " downloaded"), new Runnable() {
            public void run() {
                push(s("Offline mape", "Offline maps"), new Page() {
                    public void build() { buildOfflineMaps(); }
                });
            }
        });
        address(s("Kuća", "Home"), Prefs.HOME_ADDR);
        address(s("Posao", "Work"), Prefs.WORK_ADDR);
        toggle(s("Glasovne poruke navigacije", "Voice guidance"), com.thecarlauncher.nav.Guidance.P_VOICE, true, false);
        action(s("Obriši poslednja odredišta", "Clear recent destinations"), null, new Runnable() {
            public void run() {
                Prefs.put(act, com.thecarlauncher.nav.Guidance.P_RECENT, "");
                Ui.toast(act, s("Obrisano", "Cleared"));
            }
        });
        String ck = Prefs.str(act, Prefs.CARTO_KEY, null);
        action(s("CARTO ključ za online mapu", "CARTO key for the online map"),
                ck == null || ck.trim().isEmpty() ? s("Nije unet – koristi se OpenStreetMap", "Not set – OpenStreetMap is used")
                        : s("Unet", "Set"), new Runnable() {
            public void run() {
                Dialogs.text(act, s("CARTO API ključ (besplatan: carto.com/basemaps/apikey)", "CARTO API key (free: carto.com/basemaps/apikey)"),
                        "key", Prefs.str(act, Prefs.CARTO_KEY, ""), new Dialogs.TextEntered() {
                            public void onText(String text) {
                                Prefs.put(act, Prefs.CARTO_KEY, text == null ? "" : text.trim());
                                act.restartUi();
                            }
                        });
            }
        });
        toggle(s("Automatska noćna mapa (po farovima)", "Automatic night map (by the headlights)"), Prefs.AUTO_NIGHT, false, new Runnable() {
            public void run() { act.restartUi(); }
        });
        note(s("Mapa prelazi na noćni izgled kada se upale farovi, a vraća se na dnevni kada se ugase. Radi uz \"Podaci putnog računara iz OBD-a\". Svetlina ekrana se ne menja.",
                "The map switches to its night style when the headlights come on and back to day when they go off. Needs \"Take trip data from OBD\". Screen brightness is not touched."));
        if (Prefs.bool(act, Prefs.AUTO_NIGHT, false) && !Prefs.bool(act, Prefs.TRIP_OBD, false)) {
            // Without the car's data the lights are never known, so the map would stay on the day style.
            info(s("Automatska noćna mapa", "Automatic night map"),
                    s("ne radi: uključite \"Podaci putnog računara iz OBD-a\" u Vozilo", "not working: switch on \"Take trip data from OBD\" under Vehicle"));
        }
        final String[] names = {s("Dan", "Day"), s("Noć", "Night"), s("OpenStreetMap (zatamnjena)", "OpenStreetMap (dimmed)"),
                s("Isključena (bez interneta)", "Off (no internet)")};
        final String[] keys = {Prefs.TILES_DAY, Prefs.TILES_DARK, Prefs.TILES_OSM, Prefs.TILES_OFF};
        action(s("Izgled mape", "Map style"), names[indexOf(keys, Prefs.str(act, Prefs.MAP_TILES, Prefs.TILES_DAY))], new Runnable() {
            public void run() {
                push(s("Izgled mape", "Map style"), new Page() {
                    public void build() {
                        for (int i = 0; i < keys.length; i++) {
                            final int idx = i;
                            choice(names[i], keys[i].equals(Prefs.str(act, Prefs.MAP_TILES, Prefs.TILES_DAY)), new Runnable() {
                                public void run() {
                                    Prefs.put(act, Prefs.MAP_TILES, keys[idx]);
                                    act.restartUi();
                                }
                            });
                        }
                    }
                });
            }
        });
    }

    // ---- Offline maps ------------------------------------------------------------------------

    private final android.os.Handler ui = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable offlineTick = new Runnable() {
        public void run() {
            // Refresh download progress while the offline-maps page is open.
            if (stack.isEmpty() || !s("Offline mape", "Offline maps").equals(stack.get(stack.size() - 1).title)) return;
            refreshKeep();
        }
    };

    private void buildOfflineMaps() {
        final com.thecarlauncher.nav.OfflineMaps om = com.thecarlauncher.nav.OfflineMaps.get(act);
        info(s("Mape rade bez interneta i crtaju se na uređaju.", "Maps work without internet and are drawn on the unit."), null);
        toggle(s("Koristi offline mapu", "Use offline map"), com.thecarlauncher.nav.OfflineMaps.P_ON, true, new Runnable() {
            public void run() { com.thecarlauncher.views.TileCache.get(act).clearOffline(); }
        });
        for (String p : om.progress()) info(s("Preuzimanje: ", "Downloading: ") + p, null);
        if (om.downloading()) {
            ui.removeCallbacks(offlineTick);
            ui.postDelayed(offlineTick, 2000);
        }
        for (final java.io.File f : om.files()) {
            String name = f.getName().replace(".map", "").replace('-', ' ');
            action(name.substring(0, 1).toUpperCase() + name.substring(1), com.thecarlauncher.nav.OfflineMaps.size(f)
                    + s(" · dodirni za brisanje", " · tap to delete"), new Runnable() {
                public void run() {
                    Dialogs.choose(act, s("Obriši mapu?", "Delete map?"),
                            new String[]{s("Obriši", "Delete"), s("Otkaži", "Cancel")}, -1, new Dialogs.Chosen() {
                                public void onChosen(int i) {
                                    if (i != 0) return;
                                    om.delete(f);
                                    com.thecarlauncher.views.TileCache.get(act).clearOffline();
                                    refreshKeep();
                                }
                            });
                }
            });
        }
        action(s("Preuzmi mapu", "Download a map"), s("Države i regioni", "Countries and regions"), new Runnable() {
            public void run() { pushRegions(""); }
        });
        info(s("Podaci: © OpenStreetMap saradnici (ODbL), datoteke: mapsforge.org", "Data: © OpenStreetMap contributors (ODbL), files: mapsforge.org"), null);
    }

    private boolean quietRender;

    private void refreshKeep() {
        int y = scroll.getScrollY();
        quietRender = true;
        render();
        scroll.scrollTo(0, y);
    }

    /** Browses the map server: continents, then countries (and regions of big countries). */
    private void pushRegions(final String path) {
        String t = path.isEmpty() ? s("Preuzmi mapu", "Download a map")
                : path.substring(0, path.length() - 1).replace('/', ' ').replace('-', ' ');
        final java.util.List<com.thecarlauncher.nav.OfflineMaps.Region>[] got = new java.util.List[1];
        final String[] err = new String[1];
        push(t, new Page() {
            public void build() {
                if (got[0] == null && err[0] == null) {
                    info(s("Učitavanje liste…", "Loading the list…"), null);
                    return;
                }
                if (err[0] != null) {
                    info(s("Lista nije dostupna (potreban je internet): ", "List not available (needs internet): ") + err[0], null);
                    return;
                }
                for (final com.thecarlauncher.nav.OfflineMaps.Region r : got[0]) {
                    action(r.name, r.folder ? "›" : r.size, new Runnable() {
                        public void run() {
                            if (r.folder) {
                                pushRegions(r.path);
                            } else {
                                com.thecarlauncher.nav.OfflineMaps.get(act).download(r);
                                Ui.toast(act, s("Preuzimanje počelo: ", "Download started: ") + r.name);
                                // Back to the offline-maps page to watch the progress.
                                while (stack.size() > 1 && !s("Offline mape", "Offline maps").equals(stack.get(stack.size() - 1).title)) {
                                    stack.remove(stack.size() - 1);
                                }
                                render();
                            }
                        }
                    });
                }
            }
        });
        com.thecarlauncher.nav.OfflineMaps.get(act).list(path, new com.thecarlauncher.nav.OfflineMaps.Listed() {
            public void onListed(java.util.List<com.thecarlauncher.nav.OfflineMaps.Region> regions, String error) {
                got[0] = regions;
                err[0] = error;
                if (regions != null && regions.isEmpty() && error == null) err[0] = s("prazno", "empty");
                refreshKeep();
            }
        });
    }

    /** Reads the library again now and says what it found. */
    private void rescanLibrary() {
        MusicLibrary.invalidate();
        new Thread(new Runnable() {
            public void run() {
                java.util.List<com.thecarlauncher.media.Track> all = MusicLibrary.all(act);
                int vids = 0;
                for (com.thecarlauncher.media.Track t : all) if (t.video) vids++;
                final int songs = all.size() - vids, v = vids;
                ui.post(new Runnable() {
                    public void run() {
                        com.thecarlauncher.mib.LoadingBanner.flash("library-done", s("Pronađeno: ", "Found: ") + songs
                                + s(" pesama", " songs") + (v > 0 ? ", " + v + s(" spotova", " videos") : ""), 3500);
                        act.onLibraryChanged();
                    }
                });
            }
        }, "library-rescan").start();
    }

    private void buildMusicFolders() {
        final java.util.List<String> mf = MusicLibrary.musicFolders(act);
        choice(s("Automatski (memorija i USB)", "Automatic (storage and USB)"), mf.isEmpty(), new Runnable() {
            public void run() {
                MusicLibrary.setFolders(act, new java.util.ArrayList<String>());
                refreshKeep();
                rescanLibrary();
            }
        });
        for (final String f : mf) {
            action(f, s("ukloni", "remove"), new Runnable() {
                public void run() {
                    java.util.List<String> l = new java.util.ArrayList<>(MusicLibrary.musicFolders(act));
                    l.remove(f);
                    MusicLibrary.setFolders(act, l);
                    refreshKeep();
                    rescanLibrary();
                }
            });
        }
        action("+ " + s("Dodaj folder", "Add a folder"), null, new Runnable() {
            public void run() {
                browseDir = null;
                push(s("Izaberi folder", "Choose a folder"), new Page() {
                    public void build() { buildFolderBrowser(); }
                });
            }
        });
        note(s("Sa izabranim folderima launcher čita samo njih (i podfoldere), kao obične fajlove. Bez njih sam traži muziku u memoriji i na USB-u.",
                "With folders chosen, the launcher reads only those (and their subfolders) as plain files. Without, it finds music in storage and on USB itself."));
    }

    private java.io.File browseDir;

    /** Folder browser: storage roots first, then into folders; "Use this folder" adds it. */
    private void buildFolderBrowser() {
        if (browseDir == null) {
            java.util.LinkedHashSet<String> roots = new java.util.LinkedHashSet<>();
            for (java.io.File r : com.thecarlauncher.util.Storage.removableRoots(act)) roots.add(r.getPath());
            roots.add(android.os.Environment.getExternalStorageDirectory().getPath());
            for (String base : new String[]{"/storage", "/mnt", "/mnt/media_rw", "/mnt/usbhost", "/udisk"}) {
                java.io.File[] fs = new java.io.File(base).listFiles();
                if (fs == null) continue;
                for (java.io.File f : fs) {
                    String n = f.getName();
                    if (!f.isDirectory() || !f.canRead() || n.equals("self") || n.equals("emulated") || n.equals("runtime")
                            || n.equals("secure") || n.equals("asec") || n.equals("obb") || n.equals("user") || n.equals("appfuse")) continue;
                    roots.add(f.getPath());
                }
            }
            for (final String r : roots) {
                action(r, s("otvori", "open"), new Runnable() {
                    public void run() {
                        browseDir = new java.io.File(r);
                        refreshKeep();
                    }
                });
            }
            note(s("USB je obično u /storage/… ili /mnt/… (npr. usbhost, udisk).", "USB is usually under /storage/… or /mnt/… (e.g. usbhost, udisk)."));
            return;
        }
        final java.io.File dir = browseDir;
        action(s("✓ Koristi ovaj folder", "✓ Use this folder"), dir.getPath(), new Runnable() {
            public void run() {
                java.util.List<String> l = new java.util.ArrayList<>(MusicLibrary.musicFolders(act));
                if (!l.contains(dir.getPath())) l.add(dir.getPath());
                MusicLibrary.setFolders(act, l);
                onBack();
                refreshKeep();
                rescanLibrary();
            }
        });
        action("..", s("nazad", "up"), new Runnable() {
            public void run() {
                java.io.File p = dir.getParentFile();
                browseDir = p == null || !p.canRead() ? null : p;
                refreshKeep();
            }
        });
        java.io.File[] fs = dir.listFiles();
        int files = 0;
        java.util.List<java.io.File> subs = new java.util.ArrayList<>();
        if (fs != null) {
            for (java.io.File f : fs) {
                if (f.getName().startsWith(".")) continue;
                if (f.isDirectory()) subs.add(f);
                else if (f.getName().matches("(?i).+\\.(mp3|m4a|aac|flac|ogg|opus|wav|wma|mp4|m4v|mkv|avi|mov|webm)$")) files++;
            }
        }
        java.util.Collections.sort(subs);
        if (files > 0) note(files + s(" muzičkih / video fajlova u ovom folderu", " music / video files in this folder"));
        for (final java.io.File f : subs) {
            action(f.getName(), null, new Runnable() {
                public void run() {
                    browseDir = f;
                    refreshKeep();
                }
            });
        }
        if (fs == null) note(s("Folder nije čitljiv (dozvola za pristup fajlovima?)", "Folder not readable (file access permission?)"));
    }

    private void buildMedia() {
        toggle(s("Nastavi reprodukciju pri pokretanju", "Resume playback on start"), Prefs.RESUME_MEDIA, true, false);
        if (com.thecarlauncher.unit.Unit.CAR) {
            // android.car units: their factory music / video player would otherwise show up here.
            toggle(s("Sakrij fabrički plejer (muzika / video)", "Hide the factory player (music / video)"),
                    MediaHub.P_HIDE_FACTORY_PLAYER, true, new Runnable() {
                        public void run() { MediaHub.get(act).rescanSessions(); }
                    });
        }
        action(s("Duboki - Srednji - Visoki", "Bass - Mid - Treble"), toneSummary(), new Runnable() {
            public void run() { act.show(LauncherActivity.SOUND, true); }
        });
        if (UnitSound.possible()) {
            sub(s("Zvučni procesor jedinice", "The unit's sound processor"), new Page() {
                private boolean asked;
                public void build() {
                    if (!asked) UnitSound.get(act).ask();
                    asked = true; // the answer redraws the page: ask only when it opens
                    buildUnitSound();
                }
            });
        }
        java.util.List<String> mf = MusicLibrary.musicFolders(act);
        action(s("Folderi za muziku", "Music folders"), mf.isEmpty() ? s("Automatski (memorija i USB)", "Automatic (storage and USB)")
                : mf.size() == 1 ? mf.get(0) : mf.size() + s(" foldera", " folders"), new Runnable() {
            public void run() {
                push(s("Folderi za muziku", "Music folders"), new Page() {
                    public void build() { buildMusicFolders(); }
                });
            }
        });
        toggle(s("Spotovi (MP4 i drugi video fajlovi)", "Music videos (MP4 and other video files)"), MusicLibrary.P_VIDEOS, true,
                new Runnable() { public void run() { rescanLibrary(); } });
        action(s("Muzička biblioteka", "Music library"), MusicLibrary.hasPermission(act)
                ? s("Ponovo skeniraj", "Rescan") : s("Dozvoli pristup", "Allow access"), new Runnable() {
            public void run() {
                if (MusicLibrary.hasPermission(act)) rescanLibrary();
                else act.requestMissingPermissions(true);
            }
        });
        if (com.thecarlauncher.util.Storage.needsAllFiles()) {
            boolean files = com.thecarlauncher.util.Storage.hasAllFiles();
            action(s("Pristup svim fajlovima (USB)", "All files access (USB)"),
                    files ? s("Dozvoljeno", "Allowed") : s("Nije dozvoljeno – dodirni", "Not allowed – tap"), new Runnable() {
                        public void run() { com.thecarlauncher.util.Storage.requestAllFiles(act); }
                    });
        }
        action(s("Druge aplikacije za medije", "Other media apps"), MediaHub.get(act).hasNotificationAccess()
                        ? s("Povezano", "Connected") : s("Nije povezano", "Not connected"),
                intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
    }

    private static final String[][] SOUND_PRESETS = {{"Sopstveni", "Custom"}, {"Normalno", "Normal"}, {"Džez", "Jazz"}, {"Pop", "Pop"},
            {"Klasika", "Classical"}, {"Rok", "Rock"}, {"Vesti", "News"}, {"Urban", "Urban"}, {"Tehno", "Techno"}};

    /** The factory equalizer's values: preset, balance, fader and loudness for every source. */
    private void buildUnitSound() {
        final String page = s("Zvučni procesor jedinice", "The unit's sound processor");
        final UnitSound u = UnitSound.get(act);
        final Runnable again = new Runnable() {
            public void run() {
                if (!stack.isEmpty() && stack.get(stack.size() - 1).title.equals(page)) refreshKeep();
            }
        };
        u.setListener(again);
        toggle(s("Koristi zvučni procesor jedinice", "Use the unit's sound processor"), UnitSound.P_USE, false, new Runnable() {
            public void run() {
                u.switched();
                refreshKeep();
            }
        });
        if (!Prefs.bool(act, UnitSound.P_USE, false)) {
            note(s("Isključeno: tonove podešava Android, samo za zvuk koji on pušta. Uključeno: launcher podešava zvučni procesor same jedinice, kao fabrički ekvilajzer, za sve izvore (radio, Bluetooth, USB).",
                    "Off: Android does the tone, only for the sound it plays itself. On: the launcher sets the unit's own sound processor, as the factory equalizer does, for every source (radio, Bluetooth, USB)."));
            return;
        }
        if (!Prefs.bool(act, Prefs.TW_COMMANDS, false)) {
            note(s("Uključite \"Dozvoli slanje komandi jedinici\" u Podešavanja → Vozilo", "Switch on \"Allow sending commands to the unit\" in Setup → Vehicle"));
            return;
        }
        if (!u.active()) {
            note(u.unavailable() ? s("Jedinica nije odgovorila ili ima drugi zvučni čip. Tonove i dalje podešava Android.",
                    "The unit did not answer or has another sound chip. Android goes on doing the tone.")
                    : s("Čeka se jedinica…", "Waiting for the unit…"));
            return;
        }
        final String[] names = new String[SOUND_PRESETS.length];
        for (int i = 0; i < names.length; i++) names[i] = s(SOUND_PRESETS[i][0], SOUND_PRESETS[i][1]);
        final int preset = u.get(UnitSound.PRESET);
        action(s("Zvučni profil", "Sound preset"), preset >= 0 && preset < names.length ? names[preset] : "–", new Runnable() {
            public void run() {
                Dialogs.choose(act, s("Zvučni profil", "Sound preset"), names, preset, new Dialogs.Chosen() {
                    public void onChosen(int i) {
                        u.setPreset(i);
                        refreshKeep();
                    }
                });
            }
        });
        action(s("Duboki - Srednji - Visoki", "Bass - Mid - Treble"), toneSummary(), new Runnable() {
            public void run() { act.show(LauncherActivity.SOUND, true); }
        });
        placeRow(s("Balans", "Balance"), UnitSound.BALANCE, s("levo", "left"), s("desno", "right"));
        placeRow(s("Fejder", "Fader"), UnitSound.FADER, s("napred", "front"), s("pozadi", "rear"));
        checkRowWithAction("Loudness", u.loudness(), new Runnable() {
            public void run() {
                u.setLoudness(!u.loudness());
                refreshKeep();
            }
        });
        note(s("Važi za sve izvore; jedinica sama pamti vrednosti. Pomeranje klizača tona prebacuje na sopstveni profil.",
                "For every source; the unit keeps the values itself. Moving a tone slider changes to the custom preset."));
    }

    private void placeRow(String name, final int what, String less, String more) {
        final UnitSound u = UnitSound.get(act);
        int v = u.place(what);
        stepper(name, v == 0 ? "0" : (v < 0 ? less : more) + " " + Math.abs(v), new Runnable() {
            public void run() { u.setPlace(what, u.place(what) - 1); refreshKeep(); }
        }, new Runnable() {
            public void run() { u.setPlace(what, u.place(what) + 1); refreshKeep(); }
        });
    }

    private String toneSummary() {
        UnitSound u = UnitSound.get(act);
        if (u.active()) return sign(u.tone(0)) + " / " + sign(u.tone(1)) + " / " + sign(u.tone(2));
        com.thecarlauncher.media.Tone t = com.thecarlauncher.media.Tone.get(act);
        return sign(t.bass()) + " / " + sign(t.mid()) + " / " + sign(t.treble());
    }

    private static String sign(int v) { return v > 0 ? "+" + v : String.valueOf(v); }

    private void buildBluetooth() {
        boolean qf = com.thecarlauncher.util.FactoryBt.qfUnit(act);
        boolean twUnit = "tw".equals(com.thecarlauncher.unit.Unit.ID);
        // hzbhd, TopWay: the launcher's own device screen through the unit's Bluetooth module.
        boolean nforce = !qf && com.thecarlauncher.media.BtDevices.get(act).nforce();
        if (qf || nforce) {
            action(s("Bluetooth uređaji", "Bluetooth devices"), s("poveži / novi uređaj", "connect / new device"), new Runnable() {
                public void run() { act.show(LauncherActivity.BTDEVICES, true); }
            });
        }
        if (twUnit) {
            // The unit's own Bluetooth app stays one tap away (calls, phone book, and pairing while commands are off).
            action(s("Fabrička Bluetooth aplikacija", "Factory Bluetooth app"), s("upari / poveži telefone", "pair / connect phones"), new Runnable() {
                public void run() {
                    if (!com.thecarlauncher.util.FactoryBt.open(act)) {
                        Ui.toast(act, s("Aplikacija nije pronađena", "App not found"));
                    }
                }
            });
        }
        if (qf || twUnit) toggle(s("BT audio čim se telefon poveže", "BT audio as soon as the phone connects"),
                Prefs.BT_AUTO_SELECT, true, false);
        if (!qf && !nforce && !twUnit) {
            // Other units: the factory BT music app plays the sound; the launcher opens it briefly.
            AppRepository.App screen = MediaHub.get(act).bluetooth().appScreen();
            String pkg = MediaHub.get(act).bluetooth().appPackage();
            action(s("Aplikacija za BT muziku", "BT music app"), screen != null ? screen.label
                    : pkg == null ? s("Nije pronađena", "Not found") : appLabel(pkg), new Runnable() {
                public void run() {
                    push(s("Aplikacija za BT muziku", "BT music app"), new Page() {
                        public void build() { buildBtAppChoice(); }
                    });
                }
            });
            toggle(s("Otvori BT aplikaciju na trenutak (pušta zvuk)", "Open the BT app briefly (plays the sound)"),
                    Prefs.BT_OPEN_APP, MediaHub.get(act).btOpenAppDefault(), false);
            if (!com.thecarlauncher.util.BringBack.canOverlay(act)) {
                action(s("Dozvoli povratak iz BT aplikacije", "Allow returning from the BT app"),
                        s("Prikaz preko drugih aplikacija: isključeno", "Display over other apps: off"), new Runnable() {
                            public void run() { com.thecarlauncher.util.BringBack.requestOverlay(act); }
                        });
            }
        }
        toggle(s("Omot pesme sa interneta", "Cover art from the internet"), Prefs.ONLINE_COVER, true, new Runnable() {
            public void run() { MediaHub.get(act).radioChanged(); }
        });
        note(s("Izvođač i naslov pesme se šalju servisima Deezer i iTunes da nađu omot.",
                "The artist and title of the song are sent to Deezer and iTunes to find the cover."));
        if (!qf) return; // the QF diagnostics read the QF module; the recorder covers the TW platform
        action(s("Dijagnostika (QF / Bluetooth)", "Diagnostics (QF / Bluetooth)"), null, new Runnable() {
            public void run() {
                push(s("Dijagnostika", "Diagnostics"), new Page() {
                    public void build() { buildBtDiagnostics(); }
                });
            }
        });
    }

    /**
     * BT audio app: exactly the entries shown in Aplikacije (same names and icons, hidden
     * factory screens included), Bluetooth-looking ones first. Stored as "package/class".
     */
    private void buildBtAppChoice() {
        final String cur = Prefs.str(act, Prefs.BT_PKG, null);
        choice(s("Automatski (prepoznaj iz media sesije)", "Automatic (detect from media session)"), cur == null,
                new Runnable() {
                    public void run() {
                        Prefs.put(act, Prefs.BT_PKG, (String) null);
                        onBack();
                    }
                });
        BluetoothSource bt = MediaHub.get(act).bluetooth();
        List<AppRepository.App> first = new ArrayList<>(), rest = new ArrayList<>();
        for (AppRepository.App a : AppRepository.get(act).all()) {
            if (a.pkg.startsWith("@")) continue;
            String hay = (a.pkg + " " + a.label + " " + a.cls).toLowerCase(java.util.Locale.ROOT);
            boolean btLike = a.hidden || bt.looksLikeBluetooth(a.pkg) || hay.contains("bluetooth") || hay.contains("btmusic")
                    || hay.matches(".*\\bbt\\b.*") || hay.contains("a2dp");
            (btLike ? first : rest).add(a);
        }
        first.addAll(rest);
        for (final AppRepository.App a : first) {
            boolean sel = cur != null && (cur.equals(a.key()) || (!cur.contains("/") && cur.equals(a.pkg) && !a.hidden));
            LinearLayout row = choice(a.label, sel, new Runnable() {
                public void run() {
                    Prefs.put(act, Prefs.BT_PKG, a.key());
                    onBack();
                }
            });
            if (a.icon != null) {
                ImageView iv = new ImageView(act);
                iv.setImageDrawable(a.icon);
                addLeading(row, iv);
            }
        }
    }

    /** What this unit exposes for Bluetooth music: QF packages, hidden screens, QF broadcasts. */
    private String reportText;

    /** Builds the device report, saves it and shows it. */
    private void deviceReport() {
        if (android.os.Build.VERSION.SDK_INT >= 23 && android.os.Build.VERSION.SDK_INT <= 28
                && act.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            act.requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE}, 43);
        }
        com.thecarlauncher.mib.LoadingBanner.start("report", s("Pravljenje izveštaja o uređaju…", "Building the device report…"));
        new Thread(new Runnable() {
            public void run() {
                final String text = com.thecarlauncher.util.DeviceReport.build(act);
                final String path = com.thecarlauncher.util.DeviceReport.save(act, text);
                ui.post(new Runnable() {
                    public void run() {
                        com.thecarlauncher.mib.LoadingBanner.stop("report");
                        com.thecarlauncher.mib.LoadingBanner.flash("report-ok", path != null ? s("Sačuvano: ", "Saved: ") + path
                                : s("Izveštaj nije sačuvan", "Report not saved"), 5000);
                        reportText = (path != null ? path + "\n\n" : "") + text;
                        push(s("Izveštaj o uređaju", "Device report"), new Page() {
                            public void build() {
                                if (com.thecarlauncher.util.Compat.canSend(act)) {
                                    int left = com.thecarlauncher.util.Compat.DAILY_LIMIT - com.thecarlauncher.util.Compat.sentToday(act);
                                    boolean apps = com.thecarlauncher.util.ApkUpload.canSend(act);
                                    String limit = left > 0 ? s("danas još: ", "left today: ") + left : s("danas više ne", "no more today");
                                    action(apps ? s("Pošalji sa fabričkim aplikacijama", "Send with the factory apps") : s("Pošalji programeru", "Send to the developer"),
                                            limit, new Runnable() {
                                        public void run() { sendReport(true); }
                                    });
                                    if (apps) {
                                        action(s("Pošalji samo izveštaj", "Send the report only"), limit, new Runnable() {
                                            public void run() { sendReport(false); }
                                        });
                                    }
                                }
                                if (com.thecarlauncher.util.ApkUpload.canSend(act)) {
                                    action(s("Slanje fabričkih aplikacija", "Factory app upload"),
                                            com.thecarlauncher.util.ApkUpload.running() ? s("u toku", "in progress")
                                                    : com.thecarlauncher.util.ApkUpload.waiting(act) ? s("čeka", "waiting") : s("prikaži", "show"),
                                            new Runnable() {
                                                public void run() { act.show(LauncherActivity.UPLOAD, true); }
                                            });
                                }
                                TextView t = Mib.text(act, reportText, 18, Mib.regular(act), Mib.WHITE);
                                t.setSingleLine(false);
                                t.setMaxLines(Integer.MAX_VALUE);
                                t.setEllipsize(null);
                                t.setTypeface(android.graphics.Typeface.MONOSPACE);
                                t.setTextIsSelectable(true);
                                t.setPadding(Mib.px(act, 30), Mib.px(act, 6), Mib.px(act, 40), Mib.px(act, 20));
                                content.addView(t);
                            }
                        });
                    }
                });
            }
        }, "device-report").start();
    }

    /** Sends the device report as a GitHub issue (at most Compat.DAILY_LIMIT a day). */
    private void sendReport(final boolean withApps) {
        com.thecarlauncher.mib.LoadingBanner.start("report-send", s("Slanje izveštaja o uređaju…", "Sending the device report…"));
        com.thecarlauncher.util.Compat.Sent sent = new com.thecarlauncher.util.Compat.Sent() {
            public void onSent(String url, String savedPath, String error) {
                com.thecarlauncher.mib.LoadingBanner.stop("report-send");
                String msg = url != null ? s("Izveštaj o uređaju je poslat programeru.", "The device report was sent to the developer.")
                        : "daily limit".equals(error) ? s("Danas je već poslato dovoljno izveštaja; ovaj je sačuvan ovde: ", "Enough reports were sent today; this one is saved here: ") + savedPath
                        : "offline".equals(error) ? s("Izveštaj o uređaju biće poslat čim uređaj dobije internet. Sačuvan je i ovde: ", "The device report will be sent as soon as the unit is online. It is also saved here: ") + savedPath
                        : s("Izveštaj o uređaju je sačuvan; pošalji ga programeru: ", "The device report was saved; send it to the developer: ") + savedPath;
                com.thecarlauncher.mib.LoadingBanner.flash("report-sent", msg, 6000);
                if (withApps && com.thecarlauncher.util.ApkUpload.waiting(act)) act.show(LauncherActivity.UPLOAD, true);
                refreshKeep();
            }
        };
        if (withApps) com.thecarlauncher.util.Compat.sendReport(act, sent);
        else com.thecarlauncher.util.Compat.sendReportOnly(act, sent);
    }

    /** Copies the factory radio / BT / MCU apps to Download for a build made for this unit. */
    private void exportApks() {
        if (android.os.Build.VERSION.SDK_INT >= 23 && android.os.Build.VERSION.SDK_INT <= 28
                && act.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            act.requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE}, 43);
            return;
        }
        com.thecarlauncher.mib.LoadingBanner.start("apks", s("Kopiranje fabričkih aplikacija…", "Copying the factory apps…"));
        new Thread(new Runnable() {
            public void run() {
                final String where = com.thecarlauncher.util.DeviceReport.exportApks(act);
                ui.post(new Runnable() {
                    public void run() {
                        com.thecarlauncher.mib.LoadingBanner.stop("apks");
                        com.thecarlauncher.mib.LoadingBanner.flash("apks-ok", where != null ? s("Sačuvano: ", "Saved: ") + where
                                : s("Kopiranje nije uspelo", "Copying failed"), 6000);
                    }
                });
            }
        }, "export-apks").start();
    }

    private void buildBtDiagnostics() {
        action(s("Izveštaj o uređaju", "Device report"), s("sačuvaj i prikaži", "save and show"), new Runnable() {
            public void run() { deviceReport(); }
        });
        action(s("Izvezi fabričke aplikacije (APK)", "Export the factory apps (APK)"), s("u Download", "to Download"), new Runnable() {
            public void run() { exportApks(); }
        });
        info(s("— TW platforma (vozilo) —", "— TW platform (vehicle) —"), null);
        final com.thecarlauncher.car.TwProbe tw = com.thecarlauncher.car.TwProbe.get();
        action(s("Slušaj TW poruke (samo čitanje)", "Listen to TW messages (read-only)"), tw.status(), new Runnable() {
            public void run() {
                tw.start(act);
                refresh();
            }
        });
        for (String l : tw.summary()) info(l, null);
        StringBuilder twApi = new StringBuilder();
        for (String m : tw.api()) twApi.append(m).append(' ');
        if (twApi.length() > 0) info("TWUtil", twApi.length() > 150 ? twApi.substring(0, 150) : twApi.toString());
        final com.thecarlauncher.media.GocBluetooth gocBt = com.thecarlauncher.media.GocBluetooth.get(act);
        checkRowWithAction(s("Čitaj BT modul direktno (samo bez fabričke BT aplikacije)", "Read the BT module directly (only without the factory BT app)"),
                gocBt.enabled(), new Runnable() {
                    public void run() {
                        Prefs.put(act, com.thecarlauncher.media.GocBluetooth.PREF, !gocBt.enabled());
                        gocBt.start();
                        refreshKeep();
                    }
                });
        MediaHub hub0 = MediaHub.get(act);
        info(s("Pristup medijima", "Media access"), hub0.hasNotificationAccess() ? s("Da", "Yes") : s("Ne", "No"));
        StringBuilder srcs = new StringBuilder();
        for (String k : hub0.sources()) {
            if (srcs.length() > 0) srcs.append(", ");
            srcs.append(k.equals(MediaHub.BLUETOOTH) ? "BT" : k);
        }
        info(s("Izvori", "Sources"), srcs.toString());
        com.thecarlauncher.media.QfMediaBridge qf = com.thecarlauncher.media.QfMediaBridge.get(act);
        AppRepository.App screen = MediaHub.get(act).bluetooth().appScreen();
        info(s("BT ekran", "BT screen"), screen == null ? "—" : screen.key());
        info(s("BT_STATE", "BT_STATE"), qf.btState() < 0 ? "—" : String.valueOf(qf.btState()));
        final RadioController rc = RadioController.get(act);
        int ch = rc.mcuChannel();
        info(s("MCU audio kanal sada", "MCU audio channel now"), ch < 0 ? s("nedostupan", "unavailable") + " (" + rc.error() + ")"
                : ch + (ch == 2 ? " (FM)" : ch == 4 ? " (Android)" : ""));
        info(s("Naučen BT kanal", "Learned BT channel"), String.valueOf(Prefs.integer(act, Prefs.BT_CHANNEL_LEARNED, 0)));
        // Try each input of the audio switch while the phone plays music; the one with sound is BT.
        for (final int n : new int[]{1, 3, 5, 6, 7, 8, 4}) {
            action(s("Testiraj kanal ", "Test channel ") + n + (n == 4 ? s(" (vrati Android)", " (back to Android)") : ""),
                    s("dodirni i slušaj", "tap and listen"), new Runnable() {
                        public void run() {
                            boolean ok = rc.routeChannel(n);
                            Ui.toast(act, ok ? s("MCU kanal → ", "MCU channel → ") + n
                                    : s("MCU nije dostupan", "MCU not available"));
                            refresh();
                        }
                    });
        }
        com.thecarlauncher.media.PhoneStatus ps = com.thecarlauncher.media.PhoneStatus.get(act);
        info(s("Telefon (baterija / signal)", "Phone (battery / signal)"), (ps.connected() ? "BT ✓  " : "BT ✗  ")
                + ps.battery() + " / " + ps.signal());
        String last = qf.lastBroadcast();
        if (last == null) {
            info(s("Poslednja QF poruka", "Last QF broadcast"), s("još nijedna — pusti BT muziku", "none yet — play BT music"));
        } else {
            for (String line : last.split("\n")) info(line.trim(), null);
        }
        MediaHub hub = MediaHub.get(act);
        if (hub.hasNotificationAccess()) {
            info(s("Pristup obaveštenjima", "Notification access"), "✓");
        } else {
            final MediaHub h = hub;
            action(s("Pristup obaveštenjima", "Notification access"), s("✗ — dodirni da uključiš", "✗ — tap to enable"),
                    new Runnable() {
                        public void run() { h.openNotificationAccess(); }
                    });
        }
        info(s("BT paket (iz media sesije)", "BT package (from media session)"), Prefs.str(act, Prefs.BT_SESSION_PKG, "—"));
        for (String p : hub.sessionPackages()) info(s("Media sesija", "Media session"), p);
        String ni = hub.notificationInfo();
        info(s("Media obaveštenje", "Media notification"), ni == null ? "—" : (ni.length() > 60 ? ni.substring(0, 60) + "…" : ni));
        info(s("Trenutni izvor / naslov", "Current source / title"), hub.packageName() + " / " + hub.title());
        for (AppRepository.App a : AppRepository.get(act).all()) {
            if (a.hidden) info((a.label.length() > 28 ? a.label.substring(0, 28) : a.label), a.key());
        }
        // ---- Direct sources: MCU packets, system services, BT app components ----
        final com.thecarlauncher.media.GocBluetooth goc = com.thecarlauncher.media.GocBluetooth.get(act);
        info(s("GOC Bluetooth servis", "GOC Bluetooth daemon"), goc.status());
        info("/dev/goc_serial", goc.serialInfo());
        String tr = goc.traffic();
        for (int i = 0; i < tr.length(); i += 56) info((i == 0 ? s("GOC primljeno: ", "GOC received: ") : "") + tr.substring(i, Math.min(tr.length(), i + 56)), null);
        info(s("GOC pesma", "GOC song"), goc.hasSong() ? goc.title() + " — " + goc.artist() : "—");
        action(s("GOC: zatraži podatke o pesmi", "GOC: ask for song info"), "AT#MK", new Runnable() {
            public void run() {
                goc.start();
                boolean ok = goc.send("MK") & goc.send("VI");
                Ui.toast(act, ok ? s("Poslato — osveži za 2 s", "Sent — refresh in 2 s")
                        : s("GOC nije povezan: ", "GOC not connected: ") + goc.status());
            }
        });
        String fed = goc.appSongInfo();
        info(s("Pesma od BT aplikacije (broadcast)", "Song from BT app (broadcast)"), fed != null ? fed : s("ništa nije stiglo", "nothing received"));
        String cp = goc.connectProp();
        info("sys.qf.bt.is.connect", cp == null ? s("nečitljivo", "unreadable") : cp.isEmpty() ? s("prazno", "empty") : cp);
        String pp = goc.progressProp();
        info("sys.qf.bt.music.progress", pp == null ? s("nečitljivo", "unreadable") : pp.isEmpty() ? s("prazno", "empty") : pp);
        info(s("GOC brojevi uz pesmu (MI)", "GOC song numbers (MI)"), goc.lastMi() != null ? goc.lastMi() : "—");
        info(s("GOC pozicija (MP)", "GOC position (MP)"), goc.lastMp() != null ? goc.lastMp() : "—");
        info(s("GOC trajanje / pozicija", "GOC length / position"), Ui.time(Math.max(0, goc.lengthMs())) + " / " + Ui.time(Math.max(0, goc.positionMs())));
        for (String l : goc.lastLines()) info("GOC ← " + l, null);
        action(s("Proba BT servisa (pusti muziku)", "Probe BT daemon (play music)"), s("traje ~10 s", "takes ~10 s"), new Runnable() {
            public void run() {
                Ui.toast(act, s("Proba traje desetak sekundi…", "Probing for about ten seconds…"));
                new Thread(new Runnable() {
                    public void run() {
                        final java.util.List<String> res = com.thecarlauncher.media.BtProbe.run();
                        act.runOnUiThread(new Runnable() {
                            public void run() {
                                push(s("Proba BT servisa", "BT daemon probe"), new Page() {
                                    public void build() {
                                        if (res.isEmpty()) info(s("Ništa nije pronađeno", "Nothing found"), null);
                                        for (String l : res) {
                                            // Long results are split over several rows.
                                            for (int i = 0; i < l.length(); i += 56) info(l.substring(i, Math.min(l.length(), i + 56)), null);
                                        }
                                    }
                                });
                            }
                        });
                    }
                }, "bt-probe").start();
            }
        });
        info(s("— MCU poruke (ne-radio) —", "— MCU packets (non-radio) —"), null);
        java.util.List<String> sum = com.thecarlauncher.radio.McuSniffer.get().summary();
        if (sum.isEmpty()) info(s("nijedna još", "none yet"), null);
        for (String l : sum) info(l, null);
        for (String t : com.thecarlauncher.radio.McuSniffer.get().texts()) info(s("Tekst ", "Text ") + t, null);
        info(s("— Sistemski servisi (BT / QF) —", "— System services (BT / QF) —"), null);
        try {
            String[] services = (String[]) Class.forName("android.os.ServiceManager").getMethod("listServices").invoke(null);
            if (services != null) {
                for (String sv : services) {
                    String l = sv.toLowerCase(java.util.Locale.ROOT);
                    if (l.contains("bt") || l.contains("blue") || l.contains("qf") || l.contains("music") || l.contains("avrcp")
                            || l.contains("a2dp") || l.contains("mcu") || l.contains("car")) info(sv, null);
                }
            }
        } catch (Throwable t) {
            info(s("lista servisa nedostupna", "service list unavailable"), t.getClass().getSimpleName());
        }
        String btPkg = Prefs.str(act, Prefs.BT_PKG, null);
        if (btPkg != null && btPkg.contains("/")) btPkg = btPkg.substring(0, btPkg.indexOf('/'));
        if (btPkg != null) {
            info(s("— Delovi BT aplikacije —", "— BT app components —"), btPkg);
            try {
                android.content.pm.PackageInfo pi = act.getPackageManager().getPackageInfo(btPkg,
                        android.content.pm.PackageManager.GET_SERVICES | android.content.pm.PackageManager.GET_PROVIDERS
                                | android.content.pm.PackageManager.GET_RECEIVERS);
                if (pi.services != null) for (android.content.pm.ServiceInfo si : pi.services)
                    info("S " + si.name.replace(btPkg, ""), si.exported ? "exported" : "—");
                if (pi.providers != null) for (android.content.pm.ProviderInfo pr : pi.providers)
                    info("P " + pr.authority, pr.exported ? "exported" : "—");
                if (pi.receivers != null) for (android.content.pm.ActivityInfo ri : pi.receivers)
                    info("R " + ri.name.replace(btPkg, ""), ri.exported ? "exported" : "—");
            } catch (Exception e) {
                info(s("nedostupno", "unavailable"), e.getClass().getSimpleName());
            }
        }
        java.util.List<String> qfPkgs = new ArrayList<>();
        try {
            for (android.content.pm.ApplicationInfo ai : act.getPackageManager().getInstalledApplications(0)) {
                if (ai.packageName.startsWith("com.qf") || ai.packageName.contains("bluetooth")) qfPkgs.add(ai.packageName);
            }
        } catch (Exception ignored) {
        }
        java.util.Collections.sort(qfPkgs);
        for (String p : qfPkgs) info(p, appLabel(p));
    }

    private void buildAppConnect() {
        String pkg = Projection.find(act);
        action(s("Aplikacija (ZLink, CarPlay…)", "App (ZLink, CarPlay…)"), pkg == null ? s("Nije pronađena", "Not found")
                : appLabel(pkg), new Runnable() {
            public void run() {
                appChoice("App-Connect", Projection.candidates(act), Prefs.PROJECTION_PKG, true);
            }
        });
    }

    private void buildPhoneRadio() {
        String phone = Prefs.str(act, Prefs.PHONE_PKG, null);
        action(s("Aplikacija za telefon", "Phone app"), phone == null ? s("Sistemski telefon", "System dialer") : appLabel(phone),
                new Runnable() {
                    public void run() {
                        appChoice(s("Aplikacija za telefon", "Phone app"), new ArrayList<String>(), Prefs.PHONE_PKG, true);
                    }
                });
        String radio = LauncherActivity.radioPackage(act);
        action(s("Aplikacija za radio", "Radio app"), radio == null ? s("Nije pronađena", "Not found") : appLabel(radio),
                new Runnable() {
                    public void run() {
                        appChoice(s("Aplikacija za radio", "Radio app"), LauncherActivity.radioCandidates(act), Prefs.RADIO_PKG, true);
                    }
                });
    }

    private void buildRadio() {
        final RadioController radio = RadioController.get(act);
        section(s("Izvor radija", "Radio source"));
        choice(s("FM radio", "FM radio"), !radio.online(), new Runnable() {
            public void run() {
                radio.setOnline(false);
                refresh();
            }
        });
        choice(s("Internet radio", "Online radio"), radio.online(), new Runnable() {
            public void run() {
                radio.setOnline(true);
                refresh();
            }
        });
        note(s("Internet radio pušta stanice preko interneta (Radio Browser), na istom radio ekranu: u listi stanica birate "
                        + "zemlju i pretragu, a stanice dodajete na trake memorija. Troši oko 60–120 MB po satu slušanja.",
                "Online radio plays stations over the internet (Radio Browser) on the same radio screen: in the station list "
                        + "you choose the country and search, and add stations to the preset bar. Uses about 60–120 MB per hour of listening."));
        section(s("FM radio", "FM radio"));
        boolean ok = radio.fmAvailable();
        info(s("FM tjuner", "FM tuner"), ok ? "K706 / QuickFish MCU" : radio.error());
        toggle(s("Ugrađeni radio u launcheru", "Built-in launcher radio"), Prefs.RADIO_INTERNAL, true, new Runnable() {
            public void run() {
                if (!Prefs.bool(act, Prefs.RADIO_INTERNAL, true)) radio.stop();
                refresh();
            }
        });
        toggle(s("Automatski uključi radio", "Switch the radio on automatically"), Prefs.RADIO_AUTO, true, false);
        note(s("Na TW jedinici: kad otvorite Radio, a drugi izvor svira, pokreće se fabrička radio aplikacija da jedinica pređe na radio, pa se launcher vraća na ekran.",
                "On a TW unit: when you open Radio while another source plays, the factory radio app is started so the unit switches to the radio, and the launcher comes back to the front."));
        toggle(s("Samo jake stanice (LOC)", "Strong stations only (LOC)"), Prefs.RADIO_LOC, false, new Runnable() {
            public void run() { radio.setLocal(Prefs.bool(act, Prefs.RADIO_LOC, false)); }
        });
        toggle("RDS", Prefs.RADIO_RDS, true, new Runnable() {
            public void run() { radio.setRds(Prefs.bool(act, Prefs.RADIO_RDS, true)); }
        });
        final com.thecarlauncher.radio.RadioLogos logos = com.thecarlauncher.radio.RadioLogos.get(act);
        toggle(s("Logotipi stanica sa interneta", "Station logos from the internet"), com.thecarlauncher.radio.RadioLogos.P_ON, true, null);
        action(s("Preuzmi logotipe pronađenih stanica", "Download logos for found stations"),
                logos.count() + s(" sačuvano", " saved"), new Runnable() {
                    public void run() {
                        logos.downloadAll(radio, new Runnable() {
                            public void run() { refreshKeep(); }
                        });
                    }
                });
        action(s("Obriši memorisane stanice", "Clear presets"), null, new Runnable() {
            public void run() {
                radio.clearPresets();
                Ui.toast(act, s("Memorisane stanice obrisane", "Presets cleared"));
            }
        });
        if (radio.isActive()) action(s("Isključi radio", "Turn radio off"), null, new Runnable() {
            public void run() {
                radio.stop();
                refresh();
            }
        });
        String app = LauncherActivity.radioPackage(act);
        action(s("Fabrička radio aplikacija", "Factory radio app"), app == null ? s("Nije pronađena", "Not found") : appLabel(app),
                new Runnable() {
                    public void run() {
                        appChoice(s("Aplikacija za radio", "Radio app"), LauncherActivity.radioCandidates(act), Prefs.RADIO_PKG, true);
                    }
                });
    }


    // ---- Ambient strip over Bluetooth LE ----------------------------------------------------

    private String ambientBleTitle() { return s("Ambijentalna traka (Bluetooth LE)", "Ambient strip (Bluetooth LE)"); }

    private boolean onAmbientBlePage() {
        return !stack.isEmpty() && stack.get(stack.size() - 1).title.equals(ambientBleTitle());
    }

    /** The launcher's Ambient colour and level also set a Raise LAMP&FRGN strip, as the phone app does. */
    /** A row showing the chosen value of a setting; a tap opens a menu of the values (texts and values in the same order). */
    private void autoChoice(String label, final String key, final int def, final int[] values, final String[] texts) {
        int cur = Prefs.integer(act, key, def);
        String shown = String.valueOf(cur);
        for (int i = 0; i < values.length; i++) if (values[i] == cur) shown = texts[i];
        final String title = label;
        LinearLayout row = bar(label, shown);
        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                MibMenu m = new MibMenu(act, title);
                for (int i = 0; i < values.length; i++) {
                    final int value = values[i];
                    m.add(texts[i], new Runnable() {
                        public void run() {
                            Prefs.put(act, key, value);
                            refreshKeep();
                        }
                    });
                }
                m.show(v);
            }
        });
    }

    private void buildAmbientBle() {
        final com.thecarlauncher.util.AmbientBle ble = com.thecarlauncher.util.AmbientBle.get(act);
        ble.setListener(new Runnable() {
            public void run() {
                if (onAmbientBlePage()) refreshKeep();
            }
        });
        toggle(s("Upravljanje trakom preko Bluetooth LE", "Control the ambient strip over Bluetooth LE"),
                com.thecarlauncher.util.AmbientBle.ON, false, new Runnable() {
                    public void run() {
                        ble.setEnabled(Prefs.bool(act, com.thecarlauncher.util.AmbientBle.ON, false));
                        refreshKeep();
                    }
                });
        toggle(s("Žive boje za traku", "Vivid colours for the strip"), Prefs.AMBIENT_VIVID, true, new Runnable() {
            public void run() { ble.syncFromPrefs(); }
        });
        note(s("Svaka boja se šalje traci pojačana do pune zasićenosti: pastelne boje na LED traci izgledaju bele i pobele kad se zatamne. Toplo i hladno bela ostaju kakve jesu.",
                "Each colour is sent to the strip at full saturation: pastel colours look white on an LED strip and go white when dimmed. Warm and cool white stay as they are."));
        section(s("Automatika (kontakt i farovi)", "Automation (ignition and headlights)"));
        toggle(s("Veži traku za kontakt i farove", "Tie the strip to the ignition and the headlights"), Prefs.AMBIENT_AUTO, false, new Runnable() {
            public void run() { refreshKeep(); }
        });
        if (Prefs.bool(act, Prefs.AMBIENT_AUTO, false)) {
            toggle(s("Ugasi traku kad se kontakt ugasi", "Switch the strip off when the ignition goes off"), Prefs.AMBIENT_AUTO_OFF, true, new Runnable() {
                public void run() { refreshKeep(); }
            });
            if (Prefs.bool(act, Prefs.AMBIENT_AUTO_OFF, true)) {
                autoChoice(s("Ugasi posle", "Switch off after"), Prefs.AMBIENT_AUTO_DELAY, 30, new int[]{0, 30, 60, 180},
                        new String[]{s("Odmah", "Immediately"), "30 s", "1 min", "3 min"});
            }
            String[] shares = new String[12];
            int[] shareValues = {0, 5, 10, 20, 30, 40, 50, 60, 70, 80, 90, 100};
            for (int i = 0; i < shares.length; i++) shares[i] = shareValues[i] == 0 ? s("Ne diraj", "Leave as it is") : shareValues[i] + " %";
            autoChoice(s("Kad su farovi upaljeni", "While the headlights are on"), Prefs.AMBIENT_AUTO_NIGHT, 40, shareValues, shares);
            autoChoice(s("Kad su farovi ugašeni", "While the headlights are off"), Prefs.AMBIENT_AUTO_DAY, 100, shareValues, shares);
        }
        note(s("Traka dobija deo nivoa koji ste sami podesili (100 % je nepromenjeno). Parking svetla, oborena i dugačka svetla kola javlja jednom zastavicom, pa se još ne razlikuju. Radi uz podatke iz OBD-a i Bluetooth LE vezu sa trakom, i dok je druga aplikacija ispred.",
                "The strip gets a share of the level you set yourself (100 % is unchanged). The car gives one flag for parking lights, low beam and high beam alike, so they cannot be told apart yet. Needs the OBD data and the Bluetooth LE link to the strip, and works while another app is in front."));
        info(s("Stanje", "Status"), ble.status().isEmpty() ? "—" : bleStatus(ble.status()));
        String saved = Prefs.str(act, com.thecarlauncher.util.AmbientBle.ADDR, "");
        info(s("Izabrani uređaj", "Chosen device"), saved.isEmpty() ? "—" : saved);
        action(s("Traži uređaje", "Search for BLE devices"), null, new Runnable() {
            public void run() {
                if (!com.thecarlauncher.util.AmbientBle.hasPermissions(act)) {
                    act.requestPermissions(com.thecarlauncher.util.AmbientBle.permissions(), 44);
                    return;
                }
                ble.startScan();
            }
        });
        for (final com.thecarlauncher.util.AmbientBle.Found f : ble.found()) {
            action((f.name.isEmpty() ? f.address : f.name) + "  (" + f.rssi + " dBm)", f.address, new Runnable() {
                public void run() {
                    Prefs.put(act, com.thecarlauncher.util.AmbientBle.ON, true);
                    ble.connect(f.address);
                }
            });
        }
        action(s("Pošalji trenutnu boju", "Send the current colour"), null, new Runnable() {
            public void run() { ble.syncFromPrefs(); }
        });
        action(s("Zaboravi uređaj", "Forget the device"), null, new Runnable() {
            public void run() {
                ble.forget();
                refreshKeep();
            }
        });
        note(s("Zatvorite aplikaciju na telefonu i isključite Bluetooth telefona: traka prihvata jednu vezu i dok je povezana sa telefonom ne može se naći. Boja i nivo iz Ambijentalnog osvetljenja se šalju traci.",
                "Close the phone app and switch the phone's Bluetooth off first: the strip accepts one connection and cannot be found while the phone is connected. The colour and level of Ambient lighting are sent to the strip."));
    }

    // ---- The car's own settings (the factory "Araç ayarı" pages) -------------------------------------------

    /** Set once the user has agreed, in this run of the launcher, that a change goes to the car. */
    private static boolean carWriteOk;

    private String carPageTitle(CarSettings.Page p) { return Mib.t(act, p.en, p.en); }

    private boolean onCarPage(CarSettings.Page p) {
        return !stack.isEmpty() && stack.get(stack.size() - 1).title.equals(carPageTitle(p));
    }

    private void buildCarSettings() {
        CarSettings.get().resetAttempts(); // each visit to the list of car pages asks the car afresh
        for (final CarSettings.Page p : CarSettings.pages()) {
            sub(carPageTitle(p), new Page() { public void build() { buildCarPage(p); } });
        }
        note(s("Vrednosti se čitaju iz vozila preko Canbus-a, kao u fabričkoj aplikaciji \"Araç ayarı\". Promena se šalje vozilu kao u toj aplikaciji, samo uz uključenu dozvolu za komande (Podešavanja → Vozilo). Ostala podešavanja iz fabričke aplikacije stižu postepeno.",
                "The values are read from the car over the Canbus, as the factory \"Araç ayarı\" app does. A change is sent to the car the way that app sends it, and only while commands are allowed (Setup → Vehicle). The other settings of the factory app come step by step."));
    }

    /**
     * Asks the car for the frames of a page one after the other, 60 ms apart (the factory app waits between them; sent in
     * one go only the first was answered), and once more for what is still missing after a second and a half. Only once per
     * visit to the page (the list above resets it): a refresh of the page, or a frame that arrives later, never starts a new round.
     */
    private void requestCarPage(final CarSettings.Page p) {
        final CarSettings cs = CarSettings.get();
        if (cs.attempted(p)) return;
        cs.asked(p);
        final android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
        int n = 0;
        for (final int frame : p.frames) {
            h.postDelayed(new Runnable() {
                public void run() { com.thecarlauncher.car.TwProbe.get().requestFrameAsync(act, frame, p.extRequest); }
            }, 60L * n++);
        }
        h.postDelayed(new Runnable() {
            public void run() {
                int k = 0;
                for (final int frame : cs.missing(p)) {
                    h.postDelayed(new Runnable() {
                        public void run() { com.thecarlauncher.car.TwProbe.get().requestFrameAsync(act, frame, p.extRequest); }
                    }, 60L * k++);
                }
            }
        }, 1500);
        // the page says what is missing once the car has had time to answer
        h.postDelayed(new Runnable() {
            public void run() {
                if (onCarPage(p)) refreshKeep();
            }
        }, 4500);
    }

    /** One page of the car's settings: every setting with the value the car reports; the ones this car lacks are faded. */
    private void buildCarPage(final CarSettings.Page p) {
        final CarSettings cs = CarSettings.get();
        cs.setListener(new Runnable() {
            public void run() {
                act.runOnUiThread(new Runnable() {
                    public void run() {
                        if (onCarPage(p)) refreshKeep();
                    }
                });
            }
        });
        final CarSettings.Translator t = new CarSettings.Translator() {
            public String tr(String en) { return Mib.t(act, en, en); }
        };
        final boolean usable = com.thecarlauncher.car.TwProbe.get().usable(act);
        if (!usable) {
            info(s("Stanje", "Status"), s("Uključite komande u Podešavanja → Vozilo", "Allow commands in Setup → Vehicle"));
        } else {
            requestCarPage(p); // once per visit (a refresh of the page does not ask again)
            if (!cs.have(p)) {
                // after a few seconds say it plainly: the car may simply not have the rest (no ambient lighting, for example)
                info(s("Stanje", "Status"), cs.sinceAsked(p) > 4000
                        ? s("Vozilo nije poslalo sve podatke (možda nema ova podešavanja)",
                        "The car did not send all of it (it may not have these settings)")
                        : s("Čekam podatke iz vozila…", "Waiting for car data…"));
            }
        }
        for (final CarSettings.Section sec : p.sections) {
            section(t.tr(sec.en));
            for (final CarSettings.Item it : sec.items) {
                final CarSettings.Reading r = cs.read(it);
                final boolean change = usable && it.editable() && r.known && r.available;
                // As in the rest of Setup (and the MIB): a light bar, the name on the left, a tick box for an on/off
                // setting, the value on the right for a list; the ones this car lacks are faded.
                final LinearLayout row;
                if (it.isCheck() && r.known) {
                    row = bar(t.tr(it.en), null);
                    checkbox(row, r.value != 0);
                } else {
                    String value = cs.text(it, t);
                    if (r.known && !r.available) value += "  (" + s("nije na ovom vozilu", "not on this car") + ")";
                    row = bar(t.tr(it.en), value);
                }
                if (change && it.isCheck()) {
                    row.setOnClickListener(new View.OnClickListener() {
                        public void onClick(View v) { sendCarSetting(p, sec, it, r.value != 0 ? 0 : 1); }
                    });
                } else if (change) {
                    row.setOnClickListener(new View.OnClickListener() {
                        public void onClick(View v) {
                            MibMenu m = new MibMenu(act, t.tr(it.en));
                            for (int i = 0; i < it.optionCount(); i++) {
                                final int value = it.optionValue(i);
                                m.add(it.optionLabel(i, t), new Runnable() {
                                    public void run() { sendCarSetting(p, sec, it, value); }
                                });
                            }
                            m.show(v);
                        }
                    });
                } else {
                    row.setClickable(false);
                }
                if (r.known && !r.available) row.setAlpha(0.45f);
            }
        }
        action(s("Osveži", "Refresh"), null, new Runnable() {
            public void run() {
                cs.forget(p); // ask again from scratch (the values show "—" until the car answers)
                requestCarPage(p);
                Ui.toast(act, s("Tražim podatke iz vozila…", "Asking the car…"));
            }
        });
    }

    /**
     * Sends one change to the car the way the factory page does (message sec.cmd with the setting's key and the value), after
     * one question per run of the launcher, and asks for the page's frame again a moment later so the screen shows what the car
     * really did.
     */
    private void sendCarSetting(final CarSettings.Page p, final CarSettings.Section sec, final CarSettings.Item it, final int value) {
        if (!carWriteOk) {
            new android.app.AlertDialog.Builder(act)
                    .setTitle(s("Promena podešavanja u vozilu", "Change a setting in the car"))
                    .setMessage(s("Promena se šalje vozilu, isto kao iz fabričke aplikacije \"Araç ayarı\". Nastaviti?",
                            "The change is sent to the car, the same as from the factory \"Araç ayarı\" app. Continue?"))
                    .setPositiveButton(s("Nastavi", "Continue"), new android.content.DialogInterface.OnClickListener() {
                        public void onClick(android.content.DialogInterface d, int w) {
                            carWriteOk = true;
                            sendCarSetting(p, sec, it, value);
                        }
                    })
                    .setNegativeButton(s("Otkaži", "Cancel"), null)
                    .show();
            return;
        }
        com.thecarlauncher.car.TwProbe.get().writeAsync(act, 0x501, sec.cmd, 2,
                new byte[]{(byte) it.writeKey, (byte) value}, new com.thecarlauncher.car.TwProbe.Result() {
                    public void done(boolean ok, String error) {
                        if (!ok) {
                            Ui.toast(act, s("Nije poslato: ", "Not sent: ") + error);
                            return;
                        }
                        Ui.toast(act, s("Poslato vozilu", "Sent to the car"));
                        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() {
                            public void run() { com.thecarlauncher.car.TwProbe.get().requestFrameAsync(act, it.frame, p.extRequest); }
                        }, 500);
                    }
                });
    }

    /** The status texts of AmbientBle are English; Tr.java has the Turkish ones, dynamic ones are handled here. */
    private String bleStatus(String st) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("^(\\d+) device\\(s\\) found$").matcher(st);
        if (m.matches()) return Mib.t(act, st, st, m.group(1) + " cihaz bulundu");
        String[][] dyn = {{"connecting to ", "bağlanılıyor: "}, {"disconnected (", "bağlantı kesildi ("},
                {"ready (service ", "hazır (servis "}};
        for (String[] d : dyn) {
            if (st.startsWith(d[0])) return Mib.t(act, st, st, d[1] + st.substring(d[0].length()));
        }
        return Mib.t(act, st, st);
    }

    /** What the unit says about the instrument display: the active source and whether the car box takes song text. Read only. */
    private void buildDisplayCheck() {
        com.thecarlauncher.radio.TwRadio r = com.thecarlauncher.radio.TwRadio.get(act);
        if (!Prefs.bool(act, Prefs.TW_COMMANDS, false)) {
            note(s("Uključite \"Dozvoli slanje komandi jedinici\" na strani Vozilo: bez toga jedinica ne može da se pita.",
                    "Switch \"Allow sending commands to the unit\" on on the Vehicle page: without it the unit cannot be asked."));
            return;
        }
        if (!r.isOpen()) info(s("Kanal jedinice", "Unit channel"), r.error() != null ? r.error() : s("nije otvoren", "not open"));
        info(s("Aktivan izvor", "Active source"), sourceName(r.source()));
        int t = r.carText();
        String kinds = (t & 1) != 0 ? "UTF-8" : (t & 2) != 0 ? "Unicode" : (t & 4) != 0 ? "GBK" : "GB2312";
        info(s("Naziv pesme u vozilu", "Song name in the car"), t < 0 ? s("nema odgovora", "no answer")
                : (t & 15) == 0 ? s("nije podržan", "not supported") + " (" + t + ")" : s("podržan", "supported") + " (" + kinds + ", " + t + ")");
        action(s("Pitaj ponovo", "Ask again"), s("dodirnite", "tap here"), new Runnable() {
            public void run() { askDisplay(); }
        });
        java.util.List<long[]> list = r.sourceChanges();
        if (!list.isEmpty()) section(s("Poslednje promene izvora", "Last changes of the source"));
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US);
        for (int i = list.size() - 1; i >= 0; i--) info(f.format(new java.util.Date(list.get(i)[0])), sourceName((int) list.get(i)[1]));
        note(s("Samo čitanje. Pustite muziku iz aplikacije, pogledajte šta piše na instrument tabli, pa se vratite ovde: izvor koji je jedinica tada prijavila ostaje na listi.",
                "Read only. Play music from an app, look at what the instrument display says, then come back here: the source the unit reported then stays in the list."));
    }

    private String sourceName(int n) {
        String name = n < 0 ? s("nije poznato", "not known") : n == 0 ? s("nijedan", "none") : n == 1 ? s("Radio", "Radio")
                : n == 8 ? "Bluetooth" : n == 9 ? "Video" : s("drugi", "other");
        return n < 0 ? name : name + " (" + n + ")";
    }

    /** Asks the unit and shows the answers a moment later, if the page is still there. */
    private void askDisplay() {
        final com.thecarlauncher.radio.TwRadio r = com.thecarlauncher.radio.TwRadio.get(act);
        if (Prefs.bool(act, Prefs.TW_COMMANDS, false)) r.listen();
        final android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
        h.postDelayed(new Runnable() { // the channel may still be opening
            public void run() { r.askDisplay(); }
        }, r.isOpen() ? 0 : 1500);
        h.postDelayed(new Runnable() {
            public void run() {
                if (!stack.isEmpty() && stack.get(stack.size() - 1).title.equals(s("Provera prikaza na instrument tabli", "Instrument display check"))) refreshKeep();
            }
        }, r.isOpen() ? 700 : 2200);
    }

    // ---- Canbus test scenario ----------------------------------------------------------------

    /** When each step of the scenario was tapped (this run only); the recorder has the same marks. */
    private static final java.util.Map<String, String> TEST_DONE = new java.util.LinkedHashMap<>();

    /**
     * The step list is in assets/canbus-test.txt ("# Group X|title" lines and "no|English|Türkçe" steps).
     * Tapping a step writes a MARK line with the time to the diagnostic recording; the action is done
     * right after the tap. Afterwards the recording shows which frame changed at which mark.
     */
    private void buildCanTest() {
        if (!com.thecarlauncher.util.AppLog.enabled(act)) {
            action(s("Prvo uključite snimanje", "Switch the recording on first"), s("dodirnite", "tap here"), new Runnable() {
                public void run() {
                    com.thecarlauncher.util.AppLog.setEnabled(act, true);
                    refreshKeep();
                }
            });
        } else {
            info(s("Snimanje", "Recording"), s("uključeno", "on"));
            // The phone steps (group P) need the Bluetooth ids, which are only opened at start-up with the recorder on.
            int extra = com.thecarlauncher.car.TwProbe.get().extraState();
            if (extra == com.thecarlauncher.car.TwProbe.EXTRA_OFF) {
                info(s("Telefonske i radio poruke", "Phone and radio messages"),
                        s("ne slušaju se - restartujte aplikaciju", "not listened to - restart the app"));
            } else if (extra == com.thecarlauncher.car.TwProbe.EXTRA_UNAVAILABLE) {
                info(s("Telefonske i radio poruke", "Phone and radio messages"),
                        s("nisu dostupne na ovoj jedinici", "not available on this unit"));
            } else if (extra == com.thecarlauncher.car.TwProbe.EXTRA_PARTIAL) {
                info(s("Telefonske i radio poruke", "Phone and radio messages"),
                        s("samo delimično (pogledajte zapis)", "only partly (see the recording)"));
            } else if (!Prefs.bool(act, Prefs.REC_PHONE, false)) {
                info(s("Telefonske i radio poruke", "Phone and radio messages"),
                        s("samo radio (telefonski kanal je isključen)", "radio only (phone channel is off)"));
            }
        }
        toggle(s("Slušaj telefonski kanal (može smetati Bluetooth aplikaciji)", "Listen to the phone channel (may disturb the Bluetooth app)"),
                Prefs.REC_PHONE, false, null);
        note(s("Samo za test telefona (grupa P): uključite, restartujte aplikaciju i ne očekujte poziv u međuvremenu. Ako Bluetooth prestane da radi, restartujte jedinicu.",
                "Only for the phone test (group P): switch on, restart the app and do not expect a call meanwhile. If Bluetooth stops working, restart the unit."));
        java.util.List<String> lines = new java.util.ArrayList<>();
        try {
            java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(
                    act.getAssets().open("canbus-test.txt"), "UTF-8"));
            String l;
            while ((l = r.readLine()) != null) lines.add(l.trim());
            r.close();
        } catch (java.io.IOException e) {
            info(s("Greška", "Error"), String.valueOf(e.getMessage()));
            return;
        }
        final boolean tr = Mib.isTr(act);
        for (String line : lines) {
            if (line.startsWith("# Group ")) {
                String[] g = line.substring(8).split("\\|", 2);
                info("— " + (tr && g.length > 1 ? g[1] : g[0]) + " —", null);
            } else if (!line.startsWith("#") && line.contains("|")) {
                String[] p = line.split("\\|", 3);
                if (p.length < 3) continue;
                final String id = p[0], en = p[1];
                String done = TEST_DONE.get(id);
                action(id + "  " + (tr ? p[2] : en), done == null ? "" : "✓ " + done, new Runnable() {
                    public void run() {
                        if (!com.thecarlauncher.util.AppLog.enabled(act)) {
                            Ui.toast(act, s("Prvo uključite snimanje", "Switch the recording on first"));
                            return;
                        }
                        com.thecarlauncher.util.AppLog.d(act, "MARK", id + " " + en);
                        TEST_DONE.put(id, new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(new java.util.Date()));
                        Ui.toast(act, "✓ " + id);
                        refreshKeep();
                    }
                });
            }
        }
        action(s("Obriši oznake", "Clear the marks"), null, new Runnable() {
            public void run() {
                TEST_DONE.clear();
                refreshKeep();
            }
        });
        note(s("Dodirnite korak, pa uradite radnju. Na kraju izvezite zapis na USB (Snimanje dijagnostike).",
                "Tap a step, then do the action. At the end export the recording to USB (Diagnostic recording)."));
    }

    // ---- Diagnostic recording ----------------------------------------------------------------

    /** Records what is needed to understand this unit into one file that can be exported to USB. */
    private void buildRecording() {
        toggle(s("Snimanje dijagnostike", "Diagnostic recording"), com.thecarlauncher.util.AppLog.LOG_ENABLED, false, new Runnable() {
            public void run() {
                com.thecarlauncher.util.AppLog.setEnabled(act, Prefs.bool(act, com.thecarlauncher.util.AppLog.LOG_ENABLED, false));
                refresh();
            }
        });
        long kb = com.thecarlauncher.util.AppLog.size(act) / 1024;
        info(s("Veličina zapisa", "Recorded size"), kb + " KB");
        info(s("Folder", "Folder"), com.thecarlauncher.util.AppLog.folder(act));
        action(s("Izvezi zapis na USB", "Export the record to USB"), s("USB / preuzimanja", "USB / Downloads"), new Runnable() {
            public void run() {
                new Thread(new Runnable() {
                    public void run() {
                        final String path = com.thecarlauncher.util.AppLog.export(act);
                        act.runOnUiThread(new Runnable() {
                            public void run() {
                                Ui.toast(act, path != null ? s("Sačuvano: ", "Saved: ") + path
                                        : s("Izvoz nije uspeo", "Export failed"));
                            }
                        });
                    }
                }, "log-export").start();
            }
        });
        action(s("Provera prikaza na instrument tabli", "Instrument display check"), s("izvor i naziv pesme", "source and song name"), new Runnable() {
            public void run() {
                push(s("Provera prikaza na instrument tabli", "Instrument display check"), new Page() {
                    public void build() { buildDisplayCheck(); }
                });
                askDisplay();
            }
        });
        action(s("Canbus test senaryosu", "Canbus test scenario"), s("koraci sa vremenskim oznakama", "steps with time marks"), new Runnable() {
            public void run() {
                push(s("Canbus test senaryosu", "Canbus test scenario"), new Page() {
                    public void build() { buildCanTest(); }
                });
            }
        });
        toggle(s("Sakrij naziv ulice na slikama ekrana", "Hide the street name in screenshots"),
                Prefs.SHOT_HIDE_STREET, true, false);
        action(s("Slika ekrana za 10 sekundi", "Screenshot in 10 seconds"), s("USB / preuzimanja", "USB / Downloads"), new Runnable() {
            public void run() {
                Ui.toast(act, s("Slika ekrana za 10 sekundi: otvorite željeni ekran", "Screenshot in 10 seconds: open the screen you want"));
                com.thecarlauncher.util.ScreenShot.later(act, 10);
            }
        });
        action(s("Obriši zapis", "Clear the record"), null, new Runnable() {
            public void run() {
                com.thecarlauncher.util.AppLog.clear(act);
                Ui.toast(act, s("Obrisano", "Cleared"));
                refresh();
            }
        });
        note(s("Beleži sistemske podatke, greške, Canbus poruke i Bluetooth komande, bez lokacije. Vozite normalno, pa izvezite zapis.",
                "Records system details, errors, Canbus messages and Bluetooth commands, without positions. Drive as usual, then export the record."));
    }
    private void buildVehicle() {
        textRow(s("Marka", "Brand"), Prefs.VEHICLE_BRAND, "Opel");
        textRow(s("Model", "Model"), Prefs.VEHICLE_MODEL, "Corsa C");
        pictureRow(s("Slika vozila (Status vozila)", "Car picture (Vehicle status)"), com.thecarlauncher.util.CarImages.EXTERIOR);
        pictureRow(s("Slika unutrašnjosti (Ambijentalno)", "Interior picture (Ambient lighting)"), com.thecarlauncher.util.CarImages.INTERIOR);
        pictureRow(s("Slika za gume (Pritisak u gumama)", "Tyre picture (Tyre pressure)"), com.thecarlauncher.util.CarImages.TYRES);
        pictureRow(s("Slika za potrošnju (Putni računar, 1024×444 px)", "Fuel consumption picture (Trip pages, 1024×444 px)"), com.thecarlauncher.util.CarImages.TRIPS);
        toggle(s("Podaci putnog računara iz OBD-a", "Take trip data from OBD"), Prefs.TRIP_OBD, false, new Runnable() {
            public void run() {
                com.thecarlauncher.car.CarInfoClient.get(act).setEnabled(Prefs.bool(act, Prefs.TRIP_OBD, false));
            }
        });
        note(s("Uključeno: putni računar kao originalni MIB 2 sa podacima iz vozila. Isključeno: dosadašnji prikaz.",
                "On: the trip pages look like the original MIB 2 and show data from the car. Off: the current view."));
        toggle(s("Istorija vožnji (GPS u pozadini)", "Trip history (GPS in the background)"), Prefs.TRIP_HISTORY, true, new Runnable() {
            public void run() { com.thecarlauncher.car.TripGps.get(act).sync(); }
        });
        note(s("Beleži vožnje (put, vreme, potrošnja) iz GPS brzine, i dok je druga aplikacija ispred. Radi samo ako jedinica daje GPS aplikacijama u pozadini. Prikaz: Vozilo → Istorija vožnji.",
                "Records trips (distance, time, consumption) from the GPS speed, also while another app is in front. Only works if the unit gives the GPS to background apps. See Vehicle → Trip history."));
        toggle(s("Upozorenje za vrata i pojas u vožnji", "Door and belt warning while driving"), Prefs.CAR_WARNING, true, null);
        action(s("Isprobaj upozorenje", "Try the warning"), s("dodirnite", "tap here"), new Runnable() {
            public void run() { act.previewCarWarning(); }
        });
        note(s("Iskačući prozor kada su vrata otvorena ili pojas vozača nije vezan dok vozilo ide. Radi uz podatke iz OBD-a i GPS brzinu, i samo dok je launcher na ekranu.",
                "A pop-up in the MIB style when a door is open or the driver belt is off while the car moves. Needs the OBD data and the GPS speed, and only shows while the launcher is on screen."));
        toggle(s("Obaveštenja o vozilu (kraj vožnje, akumulator)", "Car notices (trip summary, battery)"), Prefs.CAR_EVENTS, true, null);
        note(s("Kad se kontakt ugasi: sažetak vožnje sa ocenom. Upozorenje za slab akumulator ili punjenje. Radi uz podatke iz OBD-a. Vožnja se zatvara i akumulator beleži u pozadini; poruka nastala dok je druga aplikacija ispred prikazuje se kad se launcher vrati (u roku od pola sata).",
                "When the ignition goes off: a trip summary with a driving score. A warning for a weak battery or a charging fault. Needs the OBD data. The trip is closed and the battery noted in the background; a notice made while another app is in front appears when the launcher is back (within half an hour)."));
        autoChoice(s("Podsetnik za telefon", "Phone reminder"), Prefs.PHONE_REMINDER, com.thecarlauncher.car.CarEventsLogic.PHONE_ALWAYS,
                new int[]{com.thecarlauncher.car.CarEventsLogic.PHONE_ALWAYS, com.thecarlauncher.car.CarEventsLogic.PHONE_CONNECTED, com.thecarlauncher.car.CarEventsLogic.PHONE_OFF},
                new String[]{s("Uvek", "Always"), s("Ako je telefon povezan", "If a phone is connected"), s("Isključeno", "Off")});
        note(s("Kad se kontakt ugasi: \"Ne zaboravite telefon\", zajedno sa sažetkom vožnje. Prikazuje se samo dok je launcher na ekranu.",
                "When the ignition goes off: \"Don't forget your phone\", together with the trip summary. Only shows while the launcher is on screen."));
        toggle(s("Ekran sa satom kad je kontakt ugašen", "Clock screen when the ignition is off"), Prefs.STANDBY_CLOCK, true, null);
        note(s("Kao stanje mirovanja MIB jedinica: crn ekran sa velikim satom nekoliko sekundi nakon gašenja kontakta. Dodir vraća launcher. Svetlina se ne menja.",
                "Like the standby of a MIB unit: a black screen with a big clock a few seconds after the ignition goes off. A touch brings the launcher back. The brightness is not changed."));
        action(s("Prikaži ekran sa satom sada", "Show the clock screen now"), s("dodirnite", "tap here"), new Runnable() {
            public void run() { act.showStandbyNow(); }
        });
        String keyNow = com.thecarlauncher.util.StandbyKey.describe(act);
        action(s("Taster za ekran sa satom", "Standby key"),
                com.thecarlauncher.util.StandbyKey.isLearning() ? s("pritisnite taster…", "press the key now…")
                        : keyNow.isEmpty() ? s("nije podešen – dodirnite", "not set – tap here") : keyNow,
                new Runnable() {
                    public void run() {
                        com.thecarlauncher.util.StandbyKey.learn(new com.thecarlauncher.util.StandbyKey.Learn() {
                            public void done(String description, boolean refused) {
                                if (description != null) Ui.toast(act, s("Taster sačuvan: ", "Standby key saved: ") + description);
                                else if (refused) Ui.toast(act, s("Taj taster već ima svoju ulogu (zvuk, mediji, poziv). Izaberite drugi.",
                                        "That key already has a job (volume, media, call). Choose another one."));
                                else Ui.toast(act, s("Nijedan taster nije stigao. Jedinica možda sama uzima taj taster (taster napajanja obično).",
                                        "No key arrived. The unit may take that key itself (the power key usually does)."));
                                refreshKeep();
                            }
                        });
                        refreshKeep();
                    }
                });
        if (!keyNow.isEmpty()) {
            action(s("Obriši taster za ekran sa satom", "Remove the standby key"), null, new Runnable() {
                public void run() {
                    com.thecarlauncher.util.StandbyKey.clear(act);
                    refreshKeep();
                }
            });
        }
        toggle(s("Ekran sa satom slabiji noću", "Dimmer clock screen at night"), Prefs.STANDBY_DIM, false, null);
        note(s("Taster se uči: dodirnite red i pritisnite taster jedinice ili volana. Radi i kad je druga aplikacija ispred (launcher se vraća). Taster napajanja obično uzima sam sistem pa do aplikacije ne stiže. Dugi pritisak na sat u statusnoj traci takođe otvara ekran sa satom. Svetlina ekrana se ne menja (jedinica to ne dozvoljava), pa \"slabiji noću\" samo zatamni sam sat kad su farovi upaljeni; podrazumevano je isključeno da izgled ostane kao na MIB-u.",
                "The key is learned: tap the row and press a key of the unit or the steering wheel. It also works while another app is in front (the launcher comes back). The power key is usually taken by the system itself and never reaches an app. A long press on the clock in the status bar brings up the clock screen too. The screen's brightness is not changed (this unit does not allow it), so \"dimmer at night\" only dims the clock itself while the headlights are on; it is off by default so the picture stays as on a MIB."));
        toggle(s("Dozvoli slanje komandi jedinici (reset guma, Bluetooth tasteri)", "Allow sending commands to the unit (tyre reset, Bluetooth keys)"),
                Prefs.TW_COMMANDS, false, new Runnable() {
                    public void run() {
                        // Switching it on lets TWUtil try again after an earlier native crash (the user is told).
                        if (Prefs.bool(act, Prefs.TW_COMMANDS, false)) {
                            com.thecarlauncher.car.TwProbe probe = com.thecarlauncher.car.TwProbe.get();
                            if (probe.hadCrash(act)) {
                                Ui.toast(act, s("TWUtil je ranije srušio launcher; pokušava se ponovo", "TWUtil crashed the launcher earlier; trying again"));
                            }
                            probe.clearCrash(act);
                        }
                    }
                });
        note(s("Isključeno: ništa se ne šalje jedinici ni vozilu.",
                "Off: nothing is sent to the unit or the car."));
        toggle(s("Ne diraj sat vozila (samo poznate komande)", "Leave the car's clock alone (only known commands)"), Prefs.CANBUS_LOCK, true, null);
        note(s("Uključeno: vozilu se šalju samo komande koje launcher zna (zahtevi podataka, podešavanja vozila, reset guma, Bluetooth tasteri). Sat vozila se nikad ne postavlja odavde. Sat u vozilu eventualno menja sama jedinica, ne launcher.",
                "On: only the commands the launcher knows go to the car (data requests, the car's settings pages, tyre reset, Bluetooth keys). The car's clock is never set from here. If the clock in the car changes, it is the unit itself that does it, not the launcher."));
        action(s("Fabrička podešavanja vozila", "Factory car settings"), s("otvara aplikaciju jedinice", "opens the unit's app"), new Runnable() {
            public void run() {
                // The unit's own car app (TW platform); it is only opened, nothing of it is copied.
                if (!com.thecarlauncher.util.FactoryCar.open(act)) {
                    Ui.toast(act, s("Aplikacija nije pronađena", "App not found"));
                }
            }
        });
    }

    private void textRow(final String label, final String key, String hint) {
        String v = Prefs.str(act, key, "");
        final String h = hint;
        action(label, v.isEmpty() ? "—" : v, new Runnable() {
            public void run() {
                Dialogs.text(act, label, h, Prefs.str(act, key, ""), new Dialogs.TextEntered() {
                    public void onText(String text) {
                        Prefs.put(act, key, text == null ? "" : text.trim());
                        refresh();
                    }
                });
            }
        });
    }

    /** Opens the picture page: built-in Corsa C, no picture, or one imported from storage. */
    private void pictureRow(String label, final int which) {
        action(label, com.thecarlauncher.util.CarImages.label(act, which), new Runnable() {
            public void run() { pick(which); }
        });
    }

    // ---- Picture chooser (inside the launcher: unit pickers often never return a result) ------

    private java.util.List<com.thecarlauncher.util.ImageFinder.Image> pictures;
    private boolean picturesLoading;
    private int pictureFor;
    private final android.util.LruCache<String, android.graphics.Bitmap> thumbs = new android.util.LruCache<>(60);
    private final java.util.concurrent.ExecutorService thumbPool = java.util.concurrent.Executors.newFixedThreadPool(2);

    private void pick(final int which) {
        pictureFor = which;
        pictures = null;
        push(s("Izaberi sliku", "Choose a picture"), new Page() {
            public void build() { buildPictures(); }
        });
        loadPictures();
    }

    private void loadPictures() {
        if (picturesLoading) return;
        picturesLoading = true;
        com.thecarlauncher.mib.LoadingBanner.start("pictures", s("Traženje slika…", "Looking for pictures…"));
        new Thread(new Runnable() {
            public void run() {
                final java.util.List<com.thecarlauncher.util.ImageFinder.Image> found = com.thecarlauncher.util.ImageFinder.find(act);
                ui.post(new Runnable() {
                    public void run() {
                        picturesLoading = false;
                        pictures = found;
                        com.thecarlauncher.mib.LoadingBanner.stop("pictures");
                        if (onPicturePage()) refreshKeep();
                    }
                });
            }
        }, "pictures").start();
    }

    private boolean onPicturePage() {
        return !stack.isEmpty() && stack.get(stack.size() - 1).title.equals(s("Izaberi sliku", "Choose a picture"));
    }

    @Override
    public void onPermissionsChanged() {
        if (onPicturePage()) loadPictures();
        if (onAmbientBlePage() && com.thecarlauncher.util.AmbientBle.hasPermissions(act)) {
            com.thecarlauncher.util.AmbientBle.get(act).startScan();
        }
    }

    private void buildPictures() {
        final int which = pictureFor;
        if (which == com.thecarlauncher.util.CarImages.TRIPS) {
            note(s("Cela stranica: preporučeno 1024×444 px (PNG, do 1600 px). Auto, put i linije idu u sliku.",
                    "Whole page: 1024×444 px recommended (PNG, up to 1600 px). The car, road and lines go in the picture."));
        }
        if (!com.thecarlauncher.util.ImageFinder.hasPermission(act)) {
            action(s("Dozvoli pristup slikama", "Allow access to pictures"), s("potrebno", "needed"), new Runnable() {
                public void run() {
                    act.requestPermissions(new String[]{com.thecarlauncher.util.ImageFinder.permission()}, 42);
                    if (com.thecarlauncher.util.Storage.needsAllFiles()) com.thecarlauncher.util.Storage.requestAllFiles(act);
                }
            });
        }
        final String mode = com.thecarlauncher.util.CarImages.mode(act, which);
        // Built-in set, then "none", then importing.
        LinearLayout corsa = choice(s("Corsa C (ugrađena)", "Corsa C (built-in)"),
                com.thecarlauncher.util.CarImages.BUILTIN.equals(mode), new Runnable() {
                    public void run() {
                        com.thecarlauncher.util.CarImages.useBuiltin(act, which);
                        pictureApplied();
                    }
                });
        ImageView ct = new ImageView(act);
        ct.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ct.setBackgroundColor(0xFF2A2A30);
        ct.setImageBitmap(builtinThumb(which));
        LinearLayout.LayoutParams ctl = new LinearLayout.LayoutParams(Mib.px(act, 88), Mib.px(act, 62));
        ctl.rightMargin = Mib.px(act, 18);
        corsa.addView(ct, 0, ctl);
        choice(s("Bez slike", "No picture"), com.thecarlauncher.util.CarImages.NONE.equals(mode), new Runnable() {
            public void run() {
                com.thecarlauncher.util.CarImages.reset(act, which);
                pictureApplied();
            }
        });
        TextView imp = Mib.text(act, s("Uvezi sliku sa uređaja ili USB-a:", "Import a picture from the unit or USB:"),
                24, Mib.regular(act), Mib.GREY);
        LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        il.leftMargin = Mib.px(act, 30);
        il.topMargin = Mib.px(act, 10);
        il.bottomMargin = Mib.px(act, 10);
        content.addView(imp, il);
        action(s("Druga aplikacija (galerija, fajl menadžer)", "Another app (gallery, file manager)"), null, new Runnable() {
            public void run() {
                act.pickImage(which, new LauncherActivity.ImagePicked() {
                    public void onPicked(android.net.Uri uri) { usePicture(which, uri); }
                });
            }
        });
        if (pictures == null) {
            info(s("Učitavanje…", "Loading…"), null);
            return;
        }
        if (pictures.isEmpty()) {
            info(s("Nema slika na uređaju ni na USB-u", "No pictures on the unit or on USB"), null);
            return;
        }
        for (final com.thecarlauncher.util.ImageFinder.Image im : pictures) {
            LinearLayout row = bar(im.name, im.folder);
            final ImageView th = new ImageView(act);
            th.setScaleType(ImageView.ScaleType.CENTER_CROP);
            th.setBackgroundColor(0xFF2A2A30);
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(Mib.px(act, 88), Mib.px(act, 62));
            tl.rightMargin = Mib.px(act, 18);
            row.addView(th, 0, tl);
            final String key = im.uri.toString();
            android.graphics.Bitmap cached = thumbs.get(key);
            if (cached != null) th.setImageBitmap(cached);
            else {
                th.setTag(key);
                thumbPool.execute(new Runnable() {
                    public void run() {
                        final android.graphics.Bitmap b = com.thecarlauncher.util.ImageFinder.thumb(act, im.uri, 176);
                        if (b == null) return;
                        thumbs.put(key, b);
                        ui.post(new Runnable() {
                            public void run() { if (key.equals(th.getTag())) th.setImageBitmap(b); }
                        });
                    }
                });
            }
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) { usePicture(which, im.uri); }
            });
        }
    }

    private final android.util.SparseArray<android.graphics.Bitmap> builtinThumbs = new android.util.SparseArray<>();

    private android.graphics.Bitmap builtinThumb(int which) {
        android.graphics.Bitmap b = builtinThumbs.get(which);
        if (b == null) {
            android.graphics.Bitmap full = com.thecarlauncher.util.CarImages.builtin(act, which);
            b = android.graphics.Bitmap.createScaledBitmap(full, 176, Math.max(1, 176 * full.getHeight() / full.getWidth()), true);
            builtinThumbs.put(which, b);
        }
        return b;
    }

    /** A choice was made: say so, go back to the vehicle page, rebuild the screens showing it. */
    private void pictureApplied() {
        com.thecarlauncher.mib.LoadingBanner.flash("picture-ok", s("Slika je postavljena", "Picture set"), 2000);
        onBack();
        act.carPicturesChanged();
    }

    private void usePicture(final int which, final android.net.Uri uri) {
        com.thecarlauncher.mib.LoadingBanner.start("picture-save", s("Čuvanje slike…", "Saving the picture…"));
        new Thread(new Runnable() {
            public void run() {
                final boolean ok = com.thecarlauncher.util.CarImages.set(act, which, uri);
                ui.post(new Runnable() {
                    public void run() {
                        com.thecarlauncher.mib.LoadingBanner.stop("picture-save");
                        if (!ok) {
                            com.thecarlauncher.mib.LoadingBanner.flash("picture-fail", s("Slika ne može da se otvori", "The picture can't be opened"), 2500);
                            return;
                        }
                        pictureApplied();
                    }
                });
            }
        }, "picture-save").start();
    }

    private java.io.File backupFound;
    private long backupCheckedAt;

    /** Saves the settings to a file on the USB stick and puts them back after a reinstall. All USB work runs off the UI thread. */
    private void buildBackup() {
        if (System.currentTimeMillis() - backupCheckedAt > 5000) {
            // Looking for the file touches the USB stick, so it is done in the background and the page refreshed.
            backupCheckedAt = System.currentTimeMillis();
            new Thread(new Runnable() {
                public void run() {
                    final java.io.File f = com.thecarlauncher.util.SettingsBackup.find(act);
                    ui.post(new Runnable() {
                        public void run() {
                            backupFound = f;
                            refreshKeep();
                        }
                    });
                }
            }, "backup-find").start();
        }
        final java.io.File found = backupFound;
        info(s("Fajl", "File"), com.thecarlauncher.util.SettingsBackup.FILE);
        info(s("Pronađena kopija", "Backup found"), found == null ? s("nema", "none") : found.getParent());
        action(s("Sačuvaj podešavanja na USB", "Save the settings to USB"), s("USB / preuzimanja", "USB / Downloads"), new Runnable() {
            public void run() {
                new Thread(new Runnable() {
                    public void run() {
                        final String path = com.thecarlauncher.util.SettingsBackup.export(act);
                        act.runOnUiThread(new Runnable() {
                            public void run() {
                                Ui.toast(act, path != null ? s("Sačuvano: ", "Saved: ") + path : s("Nije uspelo", "Could not save"));
                                backupCheckedAt = 0; // look again: the file is there now
                                refreshKeep();
                            }
                        });
                    }
                }, "backup-save").start();
            }
        });
        action(s("Vrati podešavanja sa USB-a", "Restore the settings from USB"), found == null ? s("nema kopije", "no backup") : "", new Runnable() {
            public void run() {
                if (backupFound == null) {
                    Ui.toast(act, s("Nema kopije na USB-u", "No backup found on the USB stick"));
                    return;
                }
                // Own dialog so the buttons are translated.
                new android.app.AlertDialog.Builder(act)
                        .setTitle(s("Vrati podešavanja", "Restore the settings"))
                        .setMessage(s("Trenutna podešavanja će biti zamenjena sačuvanim. Nastaviti?",
                                "The current settings will be replaced by the saved ones. Continue?"))
                        .setPositiveButton(s("Vrati", "Restore"), new android.content.DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(android.content.DialogInterface d, int w) {
                                new Thread(new Runnable() {
                                    public void run() {
                                        final int n = com.thecarlauncher.util.SettingsBackup.restore(act);
                                        act.runOnUiThread(new Runnable() {
                                            public void run() {
                                                if (n < 0) {
                                                    Ui.toast(act, s("Kopija se ne može pročitati", "The backup could not be read"));
                                                } else {
                                                    Ui.toast(act, n + s(" podešavanja vraćeno", " settings restored"));
                                                    act.restartUi();
                                                }
                                            }
                                        });
                                    }
                                }, "backup-restore").start();
                            }
                        })
                        .setNegativeButton(s("Otkaži", "Cancel"), null)
                        .show();
            }
        });
        note(s("Čuva podešavanja (jezik, izgled, vozilo, preferencije). Ne uključuje slike, offline mape, istoriju vožnji, podatke o vozilu, dozvolu za slanje komandi ni ključ za mapu (njih ponovo podesite ručno).",
                "Saves the settings (language, look, vehicle, preferences). Not included: pictures, offline maps, trip history, the car's own data, the permission to send commands and the map key (set those again by hand)."));
    }

    private void buildAndroid() {
        action(s("Izveštaj o uređaju", "Device report"), s("za podršku novih uređaja", "to support new units"), new Runnable() {
            public void run() { deviceReport(); }
        });
        action(s("Izvezi fabričke aplikacije (APK)", "Export the factory apps (APK)"), s("u Download", "to Download"), new Runnable() {
            public void run() { exportApks(); }
        });
        action(s("Zvuk", "Sound"), null, intent(Settings.ACTION_SOUND_SETTINGS));
        action(s("Podrazumevani pokretač", "Default launcher"), null, new Runnable() {
            public void run() {
                if (!Ui.start(act, new Intent(Settings.ACTION_HOME_SETTINGS))) Ui.start(act, new Intent(Settings.ACTION_SETTINGS));
            }
        });
        action(s("Dozvole", "Permissions"), null, new Runnable() {
            public void run() { act.requestMissingPermissions(true); }
        });
        action(s("Sva Android podešavanja", "All Android settings"), null, intent(Settings.ACTION_SETTINGS));
    }

    /** Like the factory "Versions" page: a label, its value right-aligned under it. */
    private void buildAbout() {
        String version = "", built = "";
        long code = 0;
        try {
            PackageInfo pi = act.getPackageManager().getPackageInfo(act.getPackageName(), 0);
            version = pi.versionName;
            code = Build.VERSION.SDK_INT >= 28 ? pi.getLongVersionCode() : pi.versionCode;
            built = new java.text.SimpleDateFormat("yyyyMMddHHmm", java.util.Locale.US).format(new java.util.Date(pi.lastUpdateTime));
        } catch (Exception ignored) {
        }
        section(s("Softver", "Software"));
        versionRow(s("Verzija softvera", "Software version"), "TCL_" + version + "_" + (s("SR", "EN")));
        versionRow(s("Osnova softvera", "Software base"), "TCL" + version + "-" + built);
        versionRow(s("Broj izdanja", "Build number"), String.valueOf(code));
        section(s("Uređaj", "Head unit"));
        versionRow(s("Model", "Model"), Build.MANUFACTURER + " " + Build.MODEL);
        String platform = sysProp("ro.qf.platform");
        String board = sysProp("ro.board.platform");
        versionRow(s("Hardver", "Hardware"), Build.HARDWARE + (board != null ? " / " + board : "")
                + (platform != null ? " / " + platform : ""));
        versionRow("Android", Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")");
        versionRow(s("Verzija sistema", "System version"), Build.DISPLAY);
        versionRow(s("Datum sistema", "System date"),
                new java.text.SimpleDateFormat("yyyyMMddHHmm", java.util.Locale.US).format(new java.util.Date(Build.TIME)));
        String mcu = firstProp("persist.sys.qf.mcu.version", "sys.qf.mcu.version", "ro.qf.mcu.version", "persist.sys.mcu.version",
                "sys.mcu.version", "ro.mcu.version", "persist.mcu.version");
        if (mcu != null) versionRow(s("MCU verzija", "MCU version"), mcu);
        String fw = firstProp("ro.qf.version", "ro.qf.sw.version", "persist.sys.qf.version", "ro.build.version.incremental");
        if (fw != null) versionRow(s("Verzija fabričkog softvera", "Factory software version"), fw);
        versionRow("Kernel", System.getProperty("os.version", "—"));
        String btName = sysProp("persist.sys.qf.bt.local.name"), btAddr = sysProp("persist.sys.qf.bt.local.addr");
        if (btName != null || btAddr != null) {
            versionRow("Bluetooth", (btName != null ? btName : "") + (btAddr != null ? (btName != null ? " · " : "") + btAddr : ""));
        }
        android.util.DisplayMetrics dm = act.getResources().getDisplayMetrics();
        versionRow(s("Ekran", "Screen"), dm.widthPixels + "×" + dm.heightPixels + " · " + dm.densityDpi + " dpi");
        try {
            android.app.ActivityManager am = (android.app.ActivityManager) act.getSystemService(android.content.Context.ACTIVITY_SERVICE);
            android.app.ActivityManager.MemoryInfo mi = new android.app.ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            android.os.StatFs st = new android.os.StatFs(android.os.Environment.getDataDirectory().getPath());
            versionRow(s("Memorija", "Memory"), String.format(java.util.Locale.US, "RAM %.1f GB · %s %.1f / %.1f GB",
                    mi.totalMem / 1e9, s("slobodno", "free"), st.getAvailableBytes() / 1e9, st.getTotalBytes() / 1e9));
        } catch (Exception ignored) {
        }
        String proj = Projection.find(act);
        if (proj != null) versionRow("App-Connect", proj);
        versionRow(s("Podaci mape", "Map data"), "© OpenStreetMap, © CARTO");
        action(s("Pokreni asistenta za podešavanje", "Run the setup assistant"), null, new Runnable() {
            public void run() {
                Prefs.put(act, com.thecarlauncher.screens.WelcomeScreen.P_DONE, false);
                Prefs.put(act, com.thecarlauncher.screens.WelcomeScreen.P_STEP, -1);
                act.restartWelcome();
            }
        });
    }

    private void section(String text) {
        TextView t = Mib.text(act, text, 24, Mib.semibold(act), Mib.GREY);
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        l.leftMargin = Mib.px(act, 30);
        l.topMargin = Mib.px(act, 10);
        l.bottomMargin = Mib.px(act, 4);
        content.addView(t, l);
    }

    /** Factory "Versions" row: white label, the value right-aligned below, a thin rule. */
    private void versionRow(String label, String value) {
        LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Mib.px(act, 30), Mib.px(act, 10), Mib.px(act, 60), Mib.px(act, 10));
        box.addView(Mib.text(act, label, 28, Mib.regular(act), Mib.WHITE));
        TextView v = Mib.text(act, value == null || value.isEmpty() ? "—" : value, 28, Mib.regular(act), Mib.WHITE);
        v.setSingleLine(false);
        v.setMaxLines(3);
        v.setGravity(Gravity.RIGHT);
        LinearLayout.LayoutParams vl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        vl.topMargin = Mib.px(act, 6);
        box.addView(v, vl);
        content.addView(box, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        View rule = new View(act);
        rule.setBackgroundColor(0xFF3A3B42);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Mib.px(act, 1)));
        rl.leftMargin = Mib.px(act, 26);
        rl.rightMargin = Mib.px(act, 58);
        content.addView(rule, rl);
    }

    private static String sysProp(String key) {
        try {
            Class<?> sp = Class.forName("android.os.SystemProperties");
            String v = (String) sp.getMethod("get", String.class).invoke(null, key);
            return v == null || v.trim().isEmpty() ? null : v.trim();
        } catch (Throwable e) {
            return null;
        }
    }

    private static String firstProp(String... keys) {
        for (String k : keys) {
            String v = sysProp(k);
            if (v != null) return v;
        }
        return null;
    }

    // ---- Choice helpers ----------------------------------------------------------------------

    private void appChoice(String t, final List<String> preferred, final String prefKey, final boolean allApps) {
        push(t, new Page() {
            public void build() {
                List<String> pkgs = new ArrayList<>(preferred);
                if (allApps || pkgs.isEmpty()) {
                    for (AppRepository.App a : AppRepository.get(act).all()) {
                        if (!a.hidden && !pkgs.contains(a.pkg)) pkgs.add(a.pkg);
                    }
                }
                String cur = Prefs.str(act, prefKey, null);
                if (Prefs.PHONE_PKG.equals(prefKey)) {
                    choice(s("Sistemski telefon", "System dialer"), cur == null, new Runnable() {
                        public void run() {
                            Prefs.put(act, prefKey, (String) null);
                            onBack();
                        }
                    });
                }
                for (final String p : pkgs) {
                    // Entries are packages, or "package/class" for hidden factory screens.
                    AppRepository.App screen = p.contains("/") ? AppRepository.get(act).find(p) : null;
                    if (p.contains("/") && screen == null) continue;
                    LinearLayout row = choice(screen != null ? screen.label + "  (" + appLabel(screen.pkg) + ")" : appLabel(p),
                            p.equals(cur), new Runnable() {
                        public void run() {
                            Prefs.put(act, prefKey, p);
                            onBack();
                        }
                    });
                    AppRepository.App a = screen != null ? screen : AppRepository.get(act).findPackage(p);
                    Drawable d = a != null ? a.icon : null;
                    if (d == null) {
                        try {
                            d = act.getPackageManager().getApplicationIcon(p);
                        } catch (Exception ignored) {
                        }
                    }
                    if (d != null) {
                        ImageView iv = new ImageView(act);
                        iv.setImageDrawable(d);
                        addLeading(row, iv);
                    }
                }
            }
        });
    }

    private void buildNavOpens() {
        String chosen = NavHelper.chosenApp(act);
        choice(s("Navigacija launchera", "Launcher navigation"), chosen == null, new Runnable() {
            public void run() {
                Prefs.put(act, Prefs.NAV_USE_APP, false);
                onBack();
            }
        });
        for (final String p : NavHelper.navApps(act)) {
            LinearLayout row = choice(appLabel(p), p.equals(chosen), new Runnable() {
                public void run() {
                    Prefs.put(act, Prefs.NAV_PKG, p);
                    Prefs.put(act, Prefs.NAV_USE_APP, true);
                    onBack();
                }
            });
            try {
                ImageView iv = new ImageView(act);
                iv.setImageDrawable(act.getPackageManager().getApplicationIcon(p));
                addLeading(row, iv);
            } catch (Exception ignored) {
            }
        }
    }

    private void address(final String name, final String key) {
        String addr = Prefs.str(act, key, null);
        // Stored as "name|lat|lon" once picked from a search; show just the name.
        final String shown = addr == null ? null : addr.split("\\|")[0];
        action(name, Ui.isEmpty(shown) ? s("Nije podešeno", "Not set") : shown, new Runnable() {
            public void run() {
                Dialogs.text(act, name, s("Ulica, grad", "Street, city"), shown == null ? "" : shown, new Dialogs.TextEntered() {
                    public void onText(String text) {
                        Prefs.put(act, key, Ui.isEmpty(text) ? null : text);
                        refresh();
                    }
                });
            }
        });
    }

    // ---- Bar builders ------------------------------------------------------------------------

    private LinearLayout bar(String text, String value) {
        LinearLayout row = new LinearLayout(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(Mib.settingsBar(act));
        row.setPadding(Mib.px(act, 26), 0, Mib.px(act, 22), 0);
        TextView t = Mib.text(act, text, 30, Mib.regular(act), Mib.BAR_TEXT);
        row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (value != null) {
            TextView v = Mib.text(act, value, 24, Mib.regular(act), Mib.BAR_VALUE);
            v.setGravity(Gravity.RIGHT);
            LinearLayout.LayoutParams vl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            vl.leftMargin = Mib.px(act, 16);
            v.setMaxWidth(Mib.px(act, 380));
            row.addView(v, vl);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Mib.px(act, 78));
        lp.leftMargin = Mib.px(act, 26);
        lp.rightMargin = Mib.px(act, 58);
        lp.bottomMargin = Mib.px(act, 8);
        content.addView(row, lp);
        return row;
    }

    private LinearLayout sub(String text, final Page p) {
        final String t = text;
        LinearLayout row = bar(text, null);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                push(t, p);
            }
        });
        return row;
    }

    private void action(String text, String value, final Runnable r) {
        LinearLayout row = bar(text, value);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                r.run();
            }
        });
    }

    private void info(String text, String value) {
        LinearLayout row = bar(text, value == null || value.length() == 0 ? "—" : value);
        row.setClickable(false);
    }

    private LinearLayout choice(String text, boolean selected, final Runnable r) {
        LinearLayout row = bar(text, null);
        checkbox(row, selected);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                r.run();
            }
        });
        return row;
    }

    private void checkRowWithAction(String text, boolean on, final Runnable r) {
        LinearLayout row = bar(text, null);
        checkbox(row, on);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                r.run();
            }
        });
    }

    private void toggle(String text, final String key, final boolean def, final Runnable after) {
        LinearLayout row = bar(text, null);
        final View box = checkbox(row, Prefs.bool(act, key, def));
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean on = !Prefs.bool(act, key, def);
                Prefs.put(act, key, on);
                setChecked(box, on);
                if (after != null) after.run();
            }
        });
    }

    private void toggle(String text, final String key, final boolean def, final boolean restart) {
        LinearLayout row = bar(text, null);
        final View box = checkbox(row, Prefs.bool(act, key, def));
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean on = !Prefs.bool(act, key, def);
                Prefs.put(act, key, on);
                setChecked(box, on);
                if (restart) act.restartUi();
            }
        });
    }

    /** Factory checkbox glyph, drawn dark on the light bars. */
    private View checkbox(LinearLayout row, boolean on) {
        ImageView box = Mib.icon(act, R.drawable.ui_ic_check_off, 0xFF1C1C22);
        row.addView(box, new LinearLayout.LayoutParams(Mib.px(act, 46), Mib.px(act, 46)));
        setChecked(box, on);
        return box;
    }

    private static void setChecked(View box, boolean on) {
        ((ImageView) box).setImageResource(on ? R.drawable.ui_ic_check_on : R.drawable.ui_ic_check_off);
    }

    private void addLeading(LinearLayout row, View v) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Mib.px(act, 44), Mib.px(act, 30));
        lp.rightMargin = Mib.px(act, 18);
        row.addView(v, 0, lp);
    }

    /** The language's flag, as the factory language bar shows the country flag. */
    private View flag() { return flag(com.thecarlauncher.util.Lang.current(act)); }

    private View flag(String l) { return com.thecarlauncher.mib.FlagDrawable.view(act, l); }

    private String appLabel(String pkg) {
        AppRepository.App a = AppRepository.get(act).findPackage(pkg);
        return a != null ? a.label : NavHelper.label(act, pkg);
    }

    private Runnable intent(final String action) {
        return new Runnable() {
            public void run() {
                if (!Ui.start(act, new Intent(action))) Ui.start(act, new Intent(Settings.ACTION_SETTINGS));
            }
        };
    }

    private static int indexOf(String[] arr, String v) {
        for (int i = 0; i < arr.length; i++) if (arr[i].equals(v)) return i;
        return 0;
    }
}
