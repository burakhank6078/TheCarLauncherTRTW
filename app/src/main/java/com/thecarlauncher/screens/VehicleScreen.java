package com.thecarlauncher.screens;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.thecarlauncher.LauncherActivity;
import com.thecarlauncher.R;
import com.thecarlauncher.car.CarData;
import com.thecarlauncher.car.ObdData;
import com.thecarlauncher.mib.CarTexts;
import com.thecarlauncher.mib.Mib;
import com.thecarlauncher.mib.MibBar;
import com.thecarlauncher.mib.MibPopup;
import com.thecarlauncher.nav.LocationTracker;
import com.thecarlauncher.nav.TripComputer;
import com.thecarlauncher.util.Prefs;
import com.thecarlauncher.util.Ui;

import java.util.List;
import java.util.Locale;

/**
 * MIB "CAR": paged with the < > boxes like the factory menu —
 * Status vozila, Od starta, Dugoročno, Od dopune, Gorivo, Servis.
 * Everything comes from GPS and what the driver enters (no diagnostic adapter).
 */
public class VehicleScreen extends Screen implements LocationTracker.Listener {
    private static final int STATUS = 0, TYRES = 1, START = 2, LONG = 3, REFUEL = 4, FUEL = 5, SERVICE = 6, HISTORY = 7, DASH = 8, BATT = 9, ENGINE = 10, CHECK = 11;

    /** The two Engine pages are there only with the OBD-II adapter switched on. */
    private int pages() { return com.thecarlauncher.car.Elm327Link.enabled(act) ? 12 : 10; }

    /** The Engine check page as last drawn (Elm327Link.checkVersion). */
    private int checkDrawn;

    private final Handler main = new Handler(Looper.getMainLooper());
    private TextView title;
    private FrameLayout body;
    private MibBar.Key izbor, actionKey;
    private int page;
    /** Value cells of the data pages, refreshed every second. */
    private TextView[] cells = new TextView[9];
    /** Values of the OBD-style trip layout (distance, time, speed, consumption, range), or null. */
    private TextView[] trip;
    private int tripPage;
    /** The page area (behind title and arrows) and the full-page background picture of the trip pages. */
    private FrameLayout pageRoot;
    private ImageView tripBg;
    /** Live lines of the status page (doors, belt, battery, chassis number) and what they currently show. */
    private LinearLayout liveBox;
    private String liveSig;
    private static final long ASK_EVERY_MS = 30000;
    private static long lastAsk;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            update();
            main.postDelayed(this, 1000);
        }
    };

    public VehicleScreen(LauncherActivity act) {
        super(act);
    }

    @Override
    public String title() { return s("Vozilo", "Vehicle"); }

    private String s(String sr, String en) { return Mib.t(act, sr, en); }

    private String pageTitle(int p) {
        switch (p) {
            case STATUS: return s("Status vozila", "Vehicle status");
            case START: return s("Od starta", "Since start");
            case LONG: return s("Dugoročno", "Long-term");
            case REFUEL: return s("Od dopune", "Since refuelling");
            case FUEL: return s("Gorivo", "Fuel");
            case TYRES: return s("Pritisak u gumama", "Tyre pressure");
            case HISTORY: return s("Istorija vožnji", "Trip history");
            case DASH: return s("Tabla", "Dashboard");
            case BATT: return s("Istorija akumulatora", "Battery history");
            case ENGINE: return s("Motor", "Engine");
            case CHECK: return s("Provera motora", "Engine check");
            default: return s("Servis", "Service");
        }
    }

    @Override
    protected View create(ViewGroup parent) {
        TripComputer.get(act);
        LinearLayout r = new LinearLayout(act);
        r.setOrientation(LinearLayout.VERTICAL);
        FrameLayout content = new FrameLayout(act);
        pageRoot = content;
        r.addView(content, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        int arrow = Mib.px(act, 76), side = Mib.px(act, 18), top = Mib.px(act, 14);
        body = new FrameLayout(act);
        FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT);
        bl.topMargin = top + arrow + Mib.px(act, 6);
        content.addView(body, bl);

        content.addView(arrowBox(R.drawable.ui_key_prev, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setPage((page + pages() - 1) % pages());
            }
        }), boxParams(arrow, side, top, Gravity.LEFT));
        content.addView(arrowBox(R.drawable.ui_key_next, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setPage((page + 1) % pages());
            }
        }), boxParams(arrow, side, top, Gravity.RIGHT));
        title = Mib.text(act, "", 40, Mib.regular(act), Mib.WHITE);
        title.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams tl = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, arrow);
        tl.topMargin = top;
        tl.leftMargin = tl.rightMargin = arrow + side * 2;
        content.addView(title, tl);

        MibBar bar = new MibBar(act);
        izbor = bar.add(s("Izbor", "Select"), R.drawable.ui_ic_car_s, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showPages(v);
            }
        });
        bar.add(s("Mediji", "Media"), R.drawable.ui_key_music, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                act.show(LauncherActivity.MEDIA, true);
            }
        });
        actionKey = bar.add("", R.drawable.ui_ic_refresh, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onAction();
            }
        });
        addBackKey(bar);
        bar.gap(2);
        bar.add("Setup", R.drawable.ui_key_setup, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setPage(SERVICE);
            }
        });
        r.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, MibBar.height(act)));
        setPage(STATUS);
        return r;
    }

    private View arrowBox(int icon, View.OnClickListener l) {
        FrameLayout b = new FrameLayout(act);
        b.setBackground(Mib.box(act));
        b.addView(Mib.icon(act, icon, Mib.WHITE), new FrameLayout.LayoutParams(Mib.px(act, 54), Mib.px(act, 36), Gravity.CENTER));
        b.setOnClickListener(l);
        return b;
    }

    private FrameLayout.LayoutParams boxParams(int size, int side, int top, int gravity) {
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(size, size, Gravity.TOP | gravity);
        p.topMargin = top;
        p.leftMargin = p.rightMargin = side;
        return p;
    }

    private void showPages(View key) {
        MibPopup p = new MibPopup(act).columns(1);
        int[] icons = {R.drawable.ui_ic_car_s, R.drawable.ui_ic_car_s, R.drawable.ui_ic_clock, R.drawable.ui_ic_route,
                R.drawable.ui_ic_speedo, R.drawable.ui_ic_speedo, R.drawable.ui_ic_eq, R.drawable.ui_ic_route, R.drawable.ui_ic_speedo, R.drawable.ui_ic_eq,
                R.drawable.ui_ic_speedo, R.drawable.ui_ic_car_s};
        for (int i = 0; i < pages(); i++) {
            final int idx = i;
            p.add(pageTitle(i), icons[i], i == page, new Runnable() {
                @Override
                public void run() {
                    setPage(idx);
                }
            });
        }
        // Shortcut to the Ambient lighting screen (colours and level, also sent to the BLE strip).
        p.add(s("Ambijentalno osvetljenje", "Ambient lighting"), R.drawable.ui_ic_eq, false, new Runnable() {
            @Override
            public void run() {
                act.show(LauncherActivity.AMBIENT, true);
            }
        });
        p.show(act.getWindow().getDecorView(), key);
    }

    private void setPage(int p) {
        page = p;
        engineView(p == ENGINE || p == CHECK);
        title.setText(pageTitle(p));
        body.removeAllViews();
        cells = new TextView[9];
        trip = null;
        liveBox = null;
        liveSig = null;
        if (tripBg != null) {
            pageRoot.removeView(tripBg);
            tripBg = null;
        }
        boolean obd = Prefs.bool(act, Prefs.TRIP_OBD, false);
        if (obd && (p == START || p == LONG || p == REFUEL)) buildTrip(p);
        else switch (p) {
            case STATUS: buildStatus(); break;
            case START:
                buildCells(new int[]{R.drawable.ui_ic_clock, R.drawable.ui_ic_route, R.drawable.ui_ic_speedo,
                                R.drawable.ui_ic_car_s, R.drawable.ui_ic_compass, R.drawable.ui_ic_mountain},
                        new String[]{s("Vreme vožnje", "Driving time"), s("Pređeni put", "Distance"),
                                s("Prosečna brzina", "Average speed"), s("Trenutna brzina", "Current speed"),
                                s("Smer", "Heading"), s("Nadmorska visina", "Altitude")});
                break;
            case LONG:
                buildCells(new int[]{R.drawable.ui_ic_clock, R.drawable.ui_ic_route, R.drawable.ui_ic_speedo,
                                R.drawable.ui_ic_car_s},
                        new String[]{s("Vreme vožnje", "Driving time"), s("Pređeni put", "Distance"),
                                s("Prosečna brzina", "Average speed"), s("Kilometraža", "Odometer")});
                break;
            case REFUEL:
                buildCells(new int[]{R.drawable.ui_ic_route, R.drawable.ui_ic_speedo, R.drawable.ui_ic_nav,
                                R.drawable.ui_ic_clock, R.drawable.ui_ic_eq, R.drawable.ui_ic_speedo},
                        new String[]{s("Pređeni put", "Distance"), s("Prosečna potrošnja", "Avg. consumption"),
                                s("Domet", "Range"), s("Poslednje točenje", "Last fill-up"),
                                s("Cena na 100 km", "Cost per 100 km"), s("Prosečna cena goriva", "Avg. fuel price")});
                break;
            case FUEL: buildFuel(); break;
            case TYRES: buildTyres(); break;
            case HISTORY: buildHistory(); break;
            case BATT: buildBattery(); break;
            case ENGINE:
                buildCells(new int[]{R.drawable.ui_ic_car_s, R.drawable.ui_ic_car_s, R.drawable.ui_ic_eq,
                                R.drawable.ui_ic_speedo, R.drawable.ui_ic_eq, R.drawable.ui_ic_speedo,
                                R.drawable.ui_ic_globe, R.drawable.ui_ic_nav, R.drawable.ui_ic_car_s},
                        new String[]{s("Stanje motora", "Engine state"), s("Temperatura rashladne tečnosti", "Coolant temperature"),
                                s("Temperatura ulja", "Oil temperature"), s("Pritisak turbine", "Boost pressure"),
                                s("Temperatura izduva", "Exhaust temperature"), s("Opterećenje motora", "Engine load"),
                                s("Temperatura usisnog vazduha", "Intake air temperature"), s("Nivo goriva", "Fuel level"),
                                s("Lampica motora", "Engine warning lamp")});
                break;
            case CHECK: buildCheck(); break;
            case DASH:
                if (com.thecarlauncher.car.Elm327Link.enabled(act)) {
                    // with the OBD-II adapter on, a third row: what only the adapter can tell
                    buildCells(new int[]{R.drawable.ui_ic_speedo, R.drawable.ui_ic_eq, R.drawable.ui_ic_car_s,
                                    R.drawable.ui_ic_route, R.drawable.ui_ic_nav, R.drawable.ui_ic_clock,
                                    R.drawable.ui_ic_car_s, R.drawable.ui_ic_eq, R.drawable.ui_ic_globe},
                            new String[]{s("Brzina", "Speed"), s("Broj obrtaja", "Engine speed"), s("Akumulator", "Battery"),
                                    s("Ova vožnja", "This trip"), s("Ocena vožnje", "Driving score"),
                                    s("Akumulator u mirovanju", "Resting battery"),
                                    Mib.t(act, "Coolant temperature", "Coolant temperature"), Mib.t(act, "Oil temperature", "Oil temperature"),
                                    Mib.t(act, "Outside temperature", "Outside temperature")});
                } else {
                    buildCells(new int[]{R.drawable.ui_ic_speedo, R.drawable.ui_ic_eq, R.drawable.ui_ic_car_s,
                                    R.drawable.ui_ic_route, R.drawable.ui_ic_nav, R.drawable.ui_ic_clock},
                            new String[]{s("Brzina", "Speed"), s("Broj obrtaja", "Engine speed"), s("Akumulator", "Battery"),
                                    s("Ova vožnja", "This trip"), s("Ocena vožnje", "Driving score"),
                                    s("Akumulator u mirovanju", "Resting battery")});
                }
                break;
            default: buildService(); break;
        }
        boolean action = p == FUEL || p == ENGINE || (!obd && (p == START || p == LONG || p == REFUEL));
        actionKey.setVisibility(action ? View.VISIBLE : View.INVISIBLE);
        if (p == START || p == LONG) actionKey.setLabel(s("Resetuj", "Reset")).setIcon(R.drawable.ui_ic_refresh);
        else if (p == ENGINE) actionKey.setLabel(s("Provera", "Check")).setIcon(R.drawable.ui_ic_car_s);
        else actionKey.setLabel(s("Točenje", "Fill-up")).setIcon(R.drawable.ui_ic_plus);
        update();
    }

    private void onAction() {
        if (page == START) {
            TripComputer.get(act).reset();
        } else if (page == LONG) {
            TripComputer.get(act).resetLongTerm();
        } else if (page == ENGINE) {
            setPage(CHECK);
            return;
        } else {
            addRefuel();
            return;
        }
        update();
    }

    // ---- Status vozila -----------------------------------------------------------------------

    private void buildStatus() {
        final ImageView car = new ImageView(act);
        car.setImageBitmap(com.thecarlauncher.util.CarImages.get(act, com.thecarlauncher.util.CarImages.EXTERIOR));
        car.setScaleType(ImageView.ScaleType.FIT_END);
        car.setAdjustViewBounds(false);
        FrameLayout.LayoutParams cl = new FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.RIGHT | Gravity.BOTTOM);
        body.addView(car, cl);
        // Size the picture after layout: right half of the page, bottom aligned like the factory one.
        body.post(new Runnable() {
            @Override
            public void run() {
                FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) car.getLayoutParams();
                lp.width = (int) (body.getWidth() * 0.6f);
                lp.height = body.getHeight() + Mib.px(act, 40);
                lp.rightMargin = Mib.px(act, 10);
                lp.topMargin = -Mib.px(act, 40);
                car.setLayoutParams(lp);
            }
        });

        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Mib.px(act, 44), Mib.px(act, 6), 0, 0);
        List<CarData.Notice> notices = CarData.get(act).notices();
        if (notices.isEmpty()) {
            col.addView(statusLine(R.drawable.ui_lamp_ok, s("Ne postoje unosi.", "No entries.")));
        } else {
            for (CarData.Notice n : notices) col.addView(statusLine(lamp(n), n.text));
        }
        // What the car says right now; filled and kept up to date by refreshLive().
        liveBox = new LinearLayout(act);
        liveBox.setOrientation(LinearLayout.VERTICAL);
        col.addView(liveBox);
        com.thecarlauncher.car.TwProbe probe = com.thecarlauncher.car.TwProbe.get();
        long now = System.currentTimeMillis();
        if (probe.usable(act) && now - lastAsk > ASK_EVERY_MS) {
            // Ask for the current door / belt state (read-only, like the factory app), not on every visit to the page.
            lastAsk = now;
            if (Prefs.bool(act, Prefs.TRIP_OBD, false)) {
                probe.requestFrameAsync(act, 18);
                probe.requestFrameAsync(act, 26);
            }
        }
        refreshLive();
        // The list ends above the buttons and scrolls when several warnings make it longer than that.
        ScrollView list = new ScrollView(act);
        list.setOverScrollMode(View.OVER_SCROLL_NEVER);
        list.addView(col);
        FrameLayout.LayoutParams ll = new FrameLayout.LayoutParams(Mib.px(act, 470),
                ViewGroup.LayoutParams.MATCH_PARENT);
        ll.bottomMargin = Mib.px(act, 34 + 60 + 8);
        body.addView(list, ll);

        // Framed buttons like the factory "Start-stop" one, in a row along the bottom: Service, the digital data page
        // and the Ambient lighting screen, so they are one touch away from the status page.
        LinearLayout row = new LinearLayout(act);
        row.addView(statusButton(R.drawable.ui_ic_eq, s("Servis", "Service"), new Runnable() {
            public void run() { setPage(SERVICE); }
        }));
        row.addView(statusButton(R.drawable.ui_ic_speedo, s("Podaci", "Live data"), new Runnable() {
            public void run() { setPage(DASH); }
        }));
        row.addView(statusButton(R.drawable.ui_ic_car_s, s("Ambijent", "Ambient"), new Runnable() {
            public void run() { act.show(LauncherActivity.AMBIENT, true); }
        }));
        FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Mib.px(act, 60),
                Gravity.BOTTOM | Gravity.LEFT);
        bl.leftMargin = Mib.px(act, 30);
        bl.bottomMargin = Mib.px(act, 34);
        body.addView(row, bl);
    }

    private View statusButton(int icon, String label, final Runnable click) {
        LinearLayout btn = new LinearLayout(act);
        btn.setGravity(Gravity.CENTER_VERTICAL);
        btn.setBackground(Mib.box(act));
        btn.setPadding(Mib.px(act, 14), 0, Mib.px(act, 22), 0);
        btn.addView(Mib.icon(act, icon, Mib.WHITE), new LinearLayout.LayoutParams(Mib.px(act, 40), Mib.px(act, 40)));
        TextView bt = Mib.text(act, label, 28, Mib.regular(act), Mib.WHITE);
        bt.setPadding(Mib.px(act, 12), 0, 0, 0);
        btn.addView(bt);
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                click.run();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT);
        lp.rightMargin = Mib.px(act, 12);
        btn.setLayoutParams(lp);
        return btn;
    }

    // ---- Pritisak u gumama -------------------------------------------------------------------

    /**
     * Tyre pressure page: the car picture on the right (the one chosen under Setup > Vehicle), a hint
     * and one button on the left that opens the unit's own car settings, where the tyre pressure
     * monitor is reset. No pressure is shown and nothing is sent to the car from here.
     */
    private void buildTyres() {
        final ImageView car = new ImageView(act);
        car.setImageBitmap(com.thecarlauncher.util.CarImages.get(act, com.thecarlauncher.util.CarImages.TYRES));
        car.setScaleType(ImageView.ScaleType.FIT_CENTER);
        body.addView(car, new FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.RIGHT | Gravity.BOTTOM));
        body.post(new Runnable() {
            @Override
            public void run() {
                FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) car.getLayoutParams();
                lp.width = (int) (body.getWidth() * 0.5f);
                lp.rightMargin = Mib.px(act, 30);
                lp.bottomMargin = Mib.px(act, 20);
                car.setLayoutParams(lp);
            }
        });

        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Mib.px(act, 44), Mib.px(act, 10), 0, 0);
        TextView hint = Mib.text(act, s("Nakon podešavanja pritiska pritisnite Resetuj pritisak u gumama.",
                "After adjusting the pressure, press Reset tyre pressure."), 31, Mib.regular(act), Mib.WHITE);
        hint.setSingleLine(false);
        col.addView(hint);
        body.addView(col, new FrameLayout.LayoutParams(Mib.px(act, 470), ViewGroup.LayoutParams.WRAP_CONTENT));

        // Framed button like the factory one on the status page.
        LinearLayout btn = new LinearLayout(act);
        btn.setGravity(Gravity.CENTER_VERTICAL);
        btn.setBackground(Mib.box(act));
        btn.setPadding(Mib.px(act, 14), 0, Mib.px(act, 30), 0);
        btn.addView(Mib.icon(act, R.drawable.ui_ic_car_s, Mib.WHITE), new LinearLayout.LayoutParams(Mib.px(act, 44), Mib.px(act, 44)));
        TextView bt = Mib.text(act, s("Podešavanja guma", "Tyre pressure settings"), 30, Mib.regular(act), Mib.WHITE);
        bt.setPadding(Mib.px(act, 14), 0, 0, 0);
        btn.addView(bt);
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!com.thecarlauncher.util.FactoryCar.open(act)) {
                    Ui.toast(act, s("Aplikacija nije pronađena", "App not found"));
                }
            }
        });
        FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(Mib.px(act, 440), Mib.px(act, 60),
                Gravity.BOTTOM | Gravity.LEFT);
        bl.leftMargin = Mib.px(act, 30);
        bl.bottomMargin = Mib.px(act, 34);
        body.addView(btn, bl);

        // Reset button: sends the tyre pressure monitor reset the unit's own car app sends (frame 75),
        // after a confirmation, and only while "Take trip data from OBD" is on in Setup > Vehicle.
        LinearLayout reset = new LinearLayout(act);
        reset.setGravity(Gravity.CENTER_VERTICAL);
        reset.setBackground(Mib.box(act));
        reset.setPadding(Mib.px(act, 14), 0, Mib.px(act, 30), 0);
        reset.addView(Mib.icon(act, R.drawable.ui_ic_refresh, Mib.WHITE), new LinearLayout.LayoutParams(Mib.px(act, 44), Mib.px(act, 44)));
        TextView rt = Mib.text(act, s("Resetuj pritisak u gumama", "Reset tyre pressure"), 30, Mib.regular(act), Mib.WHITE);
        rt.setPadding(Mib.px(act, 14), 0, 0, 0);
        reset.addView(rt);
        reset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmTyreReset();
            }
        });
        FrameLayout.LayoutParams rl2 = new FrameLayout.LayoutParams(Mib.px(act, 440), Mib.px(act, 60),
                Gravity.BOTTOM | Gravity.LEFT);
        rl2.leftMargin = Mib.px(act, 30);
        rl2.bottomMargin = Mib.px(act, 34 + 60 + 14);
        body.addView(reset, rl2);
    }

    // ---- Trip pages in the original MIB 2 layout (OBD data) ------------------------------------

    private TextView tripText(LinearLayout parent) {
        TextView t = Mib.text(act, "", 36, Mib.regular(act), Mib.WHITE);
        t.setPadding(0, Mib.px(act, 6), 0, Mib.px(act, 6));
        parent.addView(t);
        return t;
    }

    /**
     * Like the factory page: distance and time on the left, average speed and consumption on the
     * right and the range with a fuel pump at the bottom right, on the amoled black page. The
     * chosen "Fuel consumption picture" is the whole page background, also behind the title and arrows (car, road and lines drawn in
     * the picture itself); with no picture chosen the page stays plain black.
     * The values come from {@link ObdData}; "---" shows until they are known.
     */
    private void buildTrip(int p) {
        tripPage = p;
        trip = new TextView[5];
        if (!com.thecarlauncher.util.CarImages.NONE.equals(
                com.thecarlauncher.util.CarImages.mode(act, com.thecarlauncher.util.CarImages.TRIPS))) {
            tripBg = new ImageView(act);
            tripBg.setImageBitmap(com.thecarlauncher.util.CarImages.get(act, com.thecarlauncher.util.CarImages.TRIPS));
            tripBg.setScaleType(ImageView.ScaleType.FIT_CENTER);
            pageRoot.addView(tripBg, 0, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
        }

        // Left values end at about 30 % of the width, right values start at 50 % (as on the factory page).
        LinearLayout top = new LinearLayout(act);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setWeightSum(1f);
        top.setPadding(0, Mib.px(act, 10), 0, 0);
        LinearLayout left = new LinearLayout(act);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setGravity(Gravity.RIGHT);
        LinearLayout right = new LinearLayout(act);
        right.setOrientation(LinearLayout.VERTICAL);
        trip[0] = tripText(left);
        trip[1] = tripText(left);
        trip[2] = tripText(right);
        trip[3] = tripText(right);
        for (int i = 0; i < 2; i++) trip[i].setGravity(Gravity.RIGHT);
        top.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.30f));
        top.addView(new View(act), new LinearLayout.LayoutParams(0, 1, 0.20f));
        top.addView(right, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.50f));
        body.addView(top, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        LinearLayout range = new LinearLayout(act);
        range.setGravity(Gravity.CENTER_VERTICAL);
        trip[4] = Mib.text(act, "", 36, Mib.regular(act), Mib.WHITE);
        range.addView(trip[4]);
        ImageView pump = new ImageView(act);
        pump.setImageDrawable(new FuelIcon());
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(Mib.px(act, 44), Mib.px(act, 44));
        pl.leftMargin = Mib.px(act, 22);
        range.addView(pump, pl);
        FrameLayout.LayoutParams rg = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.RIGHT);
        rg.rightMargin = Mib.px(act, 44);
        rg.bottomMargin = Mib.px(act, 34);
        body.addView(range, rg);
    }

    private void updateTrip() {
        int src = tripPage == START ? ObdData.START : tripPage == REFUEL ? ObdData.REFUEL : ObdData.LONG;
        ObdData d = ObdData.get();
        boolean metric = Prefs.metric(act);
        double f = metric ? 1 : 0.621371;
        String du = metric ? "km" : "mi", su = LocationTracker.unit(act);
        double dist = d.get(src, ObdData.DIST), ms = d.get(src, ObdData.TIME), spd = d.get(src, ObdData.SPEED);
        double cons = d.get(src, ObdData.CONS), range = d.get(src, ObdData.RANGE);
        trip[0].setText(Double.isNaN(dist) ? "--- " + du : String.format(Locale.US, "%.0f %s", dist * f, du));
        trip[1].setText(Double.isNaN(ms) ? "--:-- h" : hm((long) ms));
        trip[2].setText("Ø " + (Double.isNaN(spd) ? "---" : String.format(Locale.US, "%.0f", spd * f)) + " " + su);
        trip[3].setText("Ø " + (Double.isNaN(cons) ? "--.-" : String.format(Locale.US, "%.1f", cons)) + " l/100km");
        trip[4].setText(Double.isNaN(range) ? "--- " + du : String.format(Locale.US, "%.0f %s", range * f, du));
    }

    /** A small white fuel pump, drawn crisp at any size. */
    private static final class FuelIcon extends Drawable {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        FuelIcon() {
            p.setColor(0xFFFFFFFF);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override
        public void draw(Canvas c) {
            android.graphics.Rect b = getBounds();
            float w = b.width(), h = b.height();
            p.setStrokeWidth(Math.max(2f, w * 0.07f));
            float l = b.left + w * 0.12f, t = b.top + h * 0.08f, r = b.left + w * 0.58f, bt = b.top + h * 0.92f;
            c.drawRect(l, t, r, bt, p);
            c.drawRect(l + w * 0.08f, t + h * 0.10f, r - w * 0.08f, t + h * 0.38f, p);
            Path hose = new Path();
            hose.moveTo(r, t + h * 0.26f);
            hose.lineTo(b.left + w * 0.84f, t + h * 0.26f);
            hose.lineTo(b.left + w * 0.84f, t + h * 0.66f);
            c.drawPath(hose, p);
            c.drawLine(l - w * 0.06f, bt, r + w * 0.06f, bt, p);
        }

        @Override public void setAlpha(int a) { p.setAlpha(a); }
        @Override public void setColorFilter(android.graphics.ColorFilter f) { p.setColorFilter(f); }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    private long lastTyreReset;

    /** The reasons TwProbe gives are English; Tr.java has the Turkish ones, others show as they are. */
    private String reason(String r) {
        String answered = "TWUtil answered ";
        if (r.startsWith(answered)) return Mib.t(act, r, r, "TWUtil şu yanıtı verdi: " + r.substring(answered.length()));
        return Mib.t(act, r, r);
    }

    private void confirmTyreReset() {
        if (!Prefs.bool(act, Prefs.TW_COMMANDS, false)) {
            Ui.toast(act, s("Uključite \"Dozvoli slanje komandi jedinici\" u Podešavanja → Vozilo",
                    "Switch on \"Allow sending commands to the unit\" in Setup → Vehicle"));
            return;
        }
        Dialogs.choose(act, s("Resetovati pritisak u gumama? Pritisak mora biti podešen.",
                "Reset the tyre pressure monitor? The pressure must be set."),
                new String[]{s("Resetuj", "Reset"), s("Otkaži", "Cancel")}, -1, new Dialogs.Chosen() {
                    public void onChosen(int i) {
                        if (i != 0) return;
                        long now = android.os.SystemClock.elapsedRealtime();
                        if (now - lastTyreReset < 10000) return; // never twice in a row
                        lastTyreReset = now;
                        // Same message as the factory car app: frame 75, bytes (1, 1).
                        com.thecarlauncher.car.TwProbe.get().writeAsync(act, 1281, 75, 2, new byte[]{1, 1},
                                new com.thecarlauncher.car.TwProbe.Result() {
                                    public void done(boolean ok, String error) {
                                        Ui.toast(act, ok ? s("Komanda poslata", "Command sent")
                                                : s("Slanje nije uspelo", "Could not send") + ": " + reason(error));
                                    }
                                });
                    }
                });
    }

    /** One live line: a mark (Mark.OK / WARN / ALERT, or -1 for none) and a text. */
    private View liveLine(int mark, String text) {
        LinearLayout row = new LinearLayout(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Mib.px(act, 3), 0, Mib.px(act, 3));
        if (mark >= 0) {
            ImageView iv = new ImageView(act);
            iv.setImageDrawable(new Mark(mark));
            row.addView(iv, new LinearLayout.LayoutParams(Mib.px(act, 28), Mib.px(act, 28)));
        }
        TextView t = Mib.text(act, text, mark >= 0 ? 27 : 22, Mib.regular(act), mark >= 0 ? Mib.WHITE : Mib.GREY);
        t.setSingleLine(false);
        t.setPadding(Mib.px(act, mark >= 0 ? 20 : 0), 0, 0, 0);
        row.addView(t);
        return row;
    }

    /** Rebuilds the live lines of the status page when something they show has changed. */
    private void refreshLive() {
        if (liveBox == null) return;
        com.thecarlauncher.car.VehicleState vs = com.thecarlauncher.car.VehicleState.get();
        java.util.ArrayList<Object[]> lines = new java.util.ArrayList<>();
        if (!Prefs.bool(act, Prefs.TRIP_OBD, false)) {
            lines.add(new Object[]{-1, s("Uključite \"Podaci putnog računara iz OBD-a\" u Podešavanja → Vozilo za podatke uživo.",
                    "Turn on \"Take trip data from OBD\" in Setup → Vehicle for live car data.")});
        } else if (!vs.alive()) {
            lines.add(new Object[]{-1, s("Čekam podatke iz vozila…", "Waiting for car data…")});
        } else {
            // The belt warning only makes sense with the engine running (VehicleState checks the voltage too).
            float v = vs.voltage();
            boolean running = vs.engineRunning();
            boolean beltOff = vs.belt() == 0 && running;
            int doors = vs.doors();
            if (doors >= 0) {
                boolean any = false;
                for (int i = 0; i < com.thecarlauncher.car.VehicleState.DOOR_ORDER.length; i++) {
                    if ((doors & com.thecarlauncher.car.VehicleState.DOOR_ORDER[i]) != 0) {
                        lines.add(new Object[]{Mark.WARN, CarTexts.doorName(act, i)});
                        any = true;
                    }
                }
                if (!any) lines.add(new Object[]{Mark.OK, s("Sva vrata zatvorena", "Doors closed")});
            } else {
                // The car reports doors only when one changes; until then there is nothing true to show.
                lines.add(new Object[]{-1, s("Stanje vrata se prikazuje pri promeni.", "Door state shows after a change.")});
            }
            if (beltOff) lines.add(new Object[]{Mark.WARN, CarTexts.beltText(act)});
            if (!Float.isNaN(v)) {
                int m = Mark.OK;
                String note = "";
                if (running && v > 15.0f) { m = Mark.ALERT; note = s("visok", "high"); }
                else if (v < 11.0f) { m = Mark.ALERT; note = s("nizak", "low"); }
                else if (v < (running ? 13.0f : 11.8f)) { m = Mark.WARN; note = s("nizak", "low"); }
                lines.add(new Object[]{m, s("Akumulator", "Battery") + String.format(Locale.US, " %.1f V", v)
                        + (note.isEmpty() ? "" : " – " + note)});
            }
            if (vs.lights() == 1) lines.add(new Object[]{Mark.OK, s("Svetla uključena", "Lights on")});
        }
        StringBuilder sig = new StringBuilder();
        for (Object[] l : lines) {
            for (Object o : l) sig.append(o).append('|');
            sig.append('\n');
        }
        if (sig.toString().equals(liveSig)) return;
        liveSig = sig.toString();
        liveBox.removeAllViews();
        for (Object[] l : lines) liveBox.addView(liveLine((Integer) l[0], (String) l[1]));
    }

    /** The factory warning light for a notice (yellow when due soon, red when due now). */
    public static int lamp(CarData.Notice n) {
        switch (n.kind) {
            case CarData.Notice.OIL: return n.urgent ? R.drawable.ui_lamp_oil_alert : R.drawable.ui_lamp_oil;
            case CarData.Notice.SERVICE: return n.urgent ? R.drawable.ui_lamp_alert : R.drawable.ui_lamp_service;
            case CarData.Notice.REGISTRATION: return n.urgent ? R.drawable.ui_lamp_alert : R.drawable.ui_lamp_registration;
            case CarData.Notice.TYRES: return R.drawable.ui_lamp_tyres;
            case CarData.Notice.FUEL: return R.drawable.ui_lamp_fuel;
            default: return n.urgent ? R.drawable.ui_lamp_alert : R.drawable.ui_lamp_warn;
        }
    }

    private View statusLine(int lamp, String text) {
        LinearLayout row = new LinearLayout(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Mib.px(act, 6), 0, Mib.px(act, 6));
        ImageView iv = new ImageView(act);
        iv.setImageResource(lamp);
        row.addView(iv, new LinearLayout.LayoutParams(Mib.px(act, 46), Mib.px(act, 46)));
        TextView t = Mib.text(act, text, 31, Mib.regular(act), Mib.WHITE);
        t.setSingleLine(false);
        t.setPadding(Mib.px(act, 22), 0, 0, 0);
        row.addView(t);
        return row;
    }

    /** Green tick / amber or red warning triangle, drawn crisp at any size. */
    public static final class Mark extends Drawable {
        public static final int OK = 0, WARN = 1, ALERT = 2;
        private final int type;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        public Mark(int type) { this.type = type; }

        @Override
        public void draw(Canvas c) {
            float w = getBounds().width(), h = getBounds().height();
            c.save();
            c.translate(getBounds().left, getBounds().top);
            Path path = new Path();
            if (type == OK) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(w * 0.14f);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeJoin(Paint.Join.ROUND);
                p.setColor(0xFF3CC24A);
                path.moveTo(w * 0.12f, h * 0.55f);
                path.lineTo(w * 0.40f, h * 0.82f);
                path.lineTo(w * 0.88f, h * 0.18f);
                c.drawPath(path, p);
            } else {
                p.setStyle(Paint.Style.FILL);
                p.setColor(type == ALERT ? 0xFFE23B2E : 0xFFF2B01E);
                path.moveTo(w * 0.5f, h * 0.06f);
                path.lineTo(w * 0.96f, h * 0.92f);
                path.lineTo(w * 0.04f, h * 0.92f);
                path.close();
                c.drawPath(path, p);
                p.setColor(0xFF000000);
                c.drawRect(w * 0.45f, h * 0.34f, w * 0.55f, h * 0.66f, p);
                c.drawCircle(w * 0.5f, h * 0.78f, w * 0.06f, p);
            }
            c.restore();
        }

        @Override public void setAlpha(int a) { p.setAlpha(a); }
        @Override public void setColorFilter(ColorFilter f) { p.setColorFilter(f); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    // ---- Data cells (Od starta / Dugoročno / Od dopune) --------------------------------------

    private void buildCells(int[] icons, String[] labels) {
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Mib.px(act, 44), 0, Mib.px(act, 44), Mib.px(act, 14));
        LinearLayout row = null;
        for (int i = 0; i < labels.length; i++) {
            if (i % 3 == 0) {
                if (row != null) {
                    View mid = new View(act);
                    mid.setBackgroundColor(0xFF4C4D57);
                    col.addView(mid, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Mib.px(act, 1))));
                }
                row = new LinearLayout(act);
                row.setGravity(Gravity.CENTER_VERTICAL);
                col.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            }
            cells[i] = cell(row, icons[i], labels[i]);
        }
        if (labels.length % 3 != 0) {
            for (int i = labels.length % 3; i < 3; i++) row.addView(new View(act), new LinearLayout.LayoutParams(0, 1, 1f));
        }
        body.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private TextView cell(LinearLayout row, int icon, String label) {
        LinearLayout c = new LinearLayout(act);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER);
        LinearLayout cap = new LinearLayout(act);
        cap.setGravity(Gravity.CENTER);
        cap.addView(Mib.icon(act, icon, Mib.GREY), new LinearLayout.LayoutParams(Mib.px(act, 32), Mib.px(act, 32)));
        TextView l = Mib.text(act, label, 24, Mib.regular(act), Mib.GREY);
        l.setPadding(Mib.px(act, 8), 0, 0, 0);
        cap.addView(l);
        c.addView(cap);
        TextView v = Mib.text(act, "–", 50, Mib.semibold(act), Mib.WHITE);
        v.setGravity(Gravity.CENTER);
        v.setPadding(0, Mib.px(act, 8), 0, 0);
        c.addView(v);
        row.addView(c, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return v;
    }

    // ---- Gorivo (fuel log) / Servis lists ----------------------------------------------------

    private LinearLayout list() {
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(true);
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Mib.px(act, 40), 0, Mib.px(act, 40), Mib.px(act, 10));
        sv.addView(col);
        body.addView(sv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        View rule = new View(act);
        rule.setBackgroundColor(Mib.BLUE);
        LinearLayout.LayoutParams rul = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(2, Mib.px(act, 2)));
        rul.bottomMargin = Mib.px(act, 12);
        col.addView(rule, rul);
        return col;
    }

    /** A light bar as on the Setup pages (dark text, value on the right). */
    private TextView row(LinearLayout col, int icon, String label, String value, final Runnable click) {
        LinearLayout row = new LinearLayout(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        Mib.lightRow(row);
        if (click != null) {
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    click.run();
                }
            });
        } else {
            row.setClickable(false);
        }
        if (icon != 0) row.addView(Mib.icon(act, icon, Mib.BAR_TEXT), new LinearLayout.LayoutParams(Mib.px(act, 34), Mib.px(act, 34)));
        TextView t = Mib.text(act, label, 28, Mib.regular(act), Mib.BAR_TEXT);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tl.leftMargin = Mib.px(act, icon != 0 ? 18 : 8);
        row.addView(t, tl);
        TextView v = Mib.text(act, value == null ? "" : value, 26, Mib.regular(act), Mib.BAR_VALUE);
        row.addView(v);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        rl.bottomMargin = Mib.px(act, 8);
        col.addView(row, rl);
        return v;
    }

    private void checkRow(LinearLayout col, String label, boolean on, Runnable click) {
        TextView v = row(col, 0, label, null, click);
        LinearLayout row = (LinearLayout) v.getParent();
        ImageView box = Mib.icon(act, on ? R.drawable.ui_ic_check_on : R.drawable.ui_ic_check_off, 0xFF1C1C22);
        row.addView(box, new LinearLayout.LayoutParams(Mib.px(act, 46), Mib.px(act, 46)));
    }

    private String months(int m) {
        return m + (m == 1 ? s(" mesec", " month") : s(" meseci", " months"));
    }

    /** Trip history: this and last month added up, then the latest trips. Text only. */
    private void buildHistory() {
        final com.thecarlauncher.car.TripLog log = com.thecarlauncher.car.TripLog.get(act);
        LinearLayout col = list();
        List<com.thecarlauncher.car.TripCore.Trip> trips = log.trips();
        if (!Prefs.bool(act, Prefs.TRIP_HISTORY, true)) {
            row(col, 0, s("Istorija vožnji je isključena", "Trip history is switched off"), s("Podešavanja → Vozilo", "Setup → Vehicle"), null);
        }
        if (log.driving()) {
            row(col, R.drawable.ui_ic_route, s("Vožnja u toku", "Trip in progress"), String.format(Locale.US, "%.1f km", log.currentKm()), null);
        }
        if (trips.isEmpty()) {
            row(col, 0, s("Još nema zabeleženih vožnji", "No trips recorded yet"), null, null);
            TextView hint = Mib.text(act, s("Vožnja se beleži kada brzina pređe 5 km/h (GPS) i završava posle 5 minuta mirovanja.",
                    "A trip is recorded once the speed passes 5 km/h (GPS) and ends after 5 minutes standing still."), 22, Mib.regular(act), Mib.GREY);
            hint.setSingleLine(false);
            hint.setPadding(Mib.px(act, 10), Mib.px(act, 6), Mib.px(act, 10), Mib.px(act, 6));
            col.addView(hint);
            return;
        }
        // the last ten trips added up, then this and last month, then the trips themselves
        com.thecarlauncher.car.TripLog.Recent rc = com.thecarlauncher.car.TripLog.recent(trips, 10);
        row(col, R.drawable.ui_ic_route, s("Poslednjih 10 vožnji", "Last 10 trips"),
                String.format(Locale.US, "%.0f km  ·  %s", rc.km, hm(rc.durationMs)), null);
        if (rc.consumption >= 0) {
            String v = String.format(Locale.US, "%.1f l/100 km", rc.consumption);
            if (rc.withConsumption > 1) v += String.format(Locale.US, "  (%.1f – %.1f)", rc.best, rc.worst);
            row(col, 0, s("Prosečna potrošnja", "Average consumption"), v, null);
        }
        if (rc.score >= 0) row(col, 0, s("Ocena vožnje", "Driving score"), String.valueOf(rc.score), null);
        double price = CarData.get(act).averagePrice();
        List<com.thecarlauncher.car.TripLog.Month> months = com.thecarlauncher.car.TripLog.months(trips, price);
        for (int i = 0; i < Math.min(2, months.size()); i++) {
            com.thecarlauncher.car.TripLog.Month m = months.get(i);
            row(col, R.drawable.ui_ic_clock, m.label() + "  ·  " + m.count + " " + s("vožnji", "trips"),
                    String.format(Locale.US, "%.0f km  ·  %s", m.km, hm(m.durationMs)), null);
            if (m.consumption >= 0) {
                row(col, 0, s("Prosečna potrošnja", "Average consumption"), String.format(Locale.US, "%.1f l/100 km", m.consumption), null);
            }
            if (m.cost >= 0) {
                // The price is the one entered under Fuel, in whatever currency it was typed; no unit is invented here.
                row(col, 0, s("Trošak goriva (po unetoj ceni)", "Fuel cost (at your entered price)"), String.format(Locale.US, "%.0f", m.cost), null);
            }
        }
        java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat("dd.MM  HH:mm", Locale.US);
        for (int i = 0; i < Math.min(10, trips.size()); i++) {
            com.thecarlauncher.car.TripCore.Trip t = trips.get(i);
            String value = String.format(Locale.US, "%.1f km", t.km);
            value += t.consumption >= 0 ? String.format(Locale.US, "  ·  %.1f l/100", t.consumption) : "  ·  – l/100";
            if (t.score() >= 0) value += "  ·  " + t.score();
            row(col, R.drawable.ui_ic_route, fmt.format(new java.util.Date(t.start)) + "  ·  " + hm(t.durationMs()), value, null);
        }
        row(col, R.drawable.ui_ic_folder, s("Izvezi vožnje (CSV)", "Export the trips (CSV)"), s("USB / preuzimanja", "USB / Downloads"), new Runnable() {
            public void run() {
                new Thread(new Runnable() {
                    public void run() {
                        final String path = com.thecarlauncher.util.TripExport.export(act);
                        act.runOnUiThread(new Runnable() {
                            public void run() {
                                Ui.toast(act, path != null ? s("Sačuvano: ", "Saved: ") + path : s("Nije uspelo", "Could not save"));
                            }
                        });
                    }
                }, "trip-export").start();
            }
        });
        row(col, R.drawable.ui_ic_refresh, s("Obriši istoriju vožnji", "Delete the trip history"), null, new Runnable() {
            public void run() {
                new android.app.AlertDialog.Builder(act)
                        .setTitle(s("Obriši istoriju vožnji", "Delete the trip history"))
                        .setMessage(s("Sve zabeležene vožnje biće obrisane.", "All recorded trips will be deleted."))
                        .setPositiveButton(s("Obriši", "Delete"), new android.content.DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(android.content.DialogInterface d, int w) {
                                log.clear();
                                setPage(HISTORY);
                            }
                        })
                        .setNegativeButton(s("Otkaži", "Cancel"), null)
                        .show();
            }
        });
    }

    /** The resting voltage of the battery, one reading per ignition cycle, with a verdict and the trend. Text only. */
    private void buildBattery() {
        LinearLayout col = list();
        List<com.thecarlauncher.car.BatteryHistory.Reading> l = com.thecarlauncher.car.BatteryHistory.all(act);
        float live = com.thecarlauncher.car.VehicleState.get().voltage();
        if (!Float.isNaN(live)) row(col, R.drawable.ui_ic_car_s, s("Napon sada", "Voltage now"), String.format(Locale.US, "%.1f V", live), null);
        if (l.isEmpty()) {
            row(col, 0, s("Još nema merenja", "No readings yet"), null, null);
        } else {
            String verdict = com.thecarlauncher.car.BatteryHistory.verdict(l);
            String word = verdict.equals("good") ? s("dobro", "good") : verdict.equals("ok") ? s("u redu", "fair")
                    : verdict.equals("low") ? s("nisko", "low") : s("slabo", "weak");
            row(col, R.drawable.ui_ic_eq, s("Stanje akumulatora", "Battery condition"), word, null);
            row(col, 0, s("Prosek poslednjih 5 merenja", "Average of the last 5 readings"),
                    String.format(Locale.US, "%.2f V", com.thecarlauncher.car.BatteryHistory.average(l, 5)), null);
            float trend = com.thecarlauncher.car.BatteryHistory.trend(l);
            if (!Float.isNaN(trend)) {
                String t = trend < -0.2f ? s("pada", "falling") : trend > 0.2f ? s("raste", "rising") : s("stabilan", "steady");
                row(col, 0, s("U odnosu na prethodnih 5", "Against the 5 before"), String.format(Locale.US, "%+.2f V  ·  %s", trend, t), null);
            }
            java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat("dd.MM  HH:mm", Locale.US);
            for (int i = l.size() - 1; i >= 0; i--) {
                row(col, R.drawable.ui_ic_clock, fmt.format(new java.util.Date(l.get(i).at)), String.format(Locale.US, "%.1f V", l.get(i).volts), null);
            }
            row(col, R.drawable.ui_ic_refresh, s("Obriši istoriju akumulatora", "Delete the battery history"), null, new Runnable() {
                public void run() {
                    new android.app.AlertDialog.Builder(act)
                            .setTitle(s("Obriši istoriju akumulatora", "Delete the battery history"))
                            .setMessage(s("Sva zabeležena merenja biće obrisana.", "All recorded readings will be deleted."))
                            .setPositiveButton(s("Obriši", "Delete"), new android.content.DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(android.content.DialogInterface d, int w) {
                                    com.thecarlauncher.car.BatteryHistory.clear(act);
                                    setPage(BATT);
                                }
                            })
                            .setNegativeButton(s("Otkaži", "Cancel"), null)
                            .show();
                }
            });
        }
        TextView hint = Mib.text(act, s("Napon u mirovanju se meri nekoliko sekundi posle uključenja kontakta, pre pokretanja motora. Zdrav akumulator miruje na 12,4–12,7 V. Čuva se poslednjih 30 merenja.",
                "The resting voltage is measured a few seconds after the ignition goes on, before the engine starts. A healthy battery rests at 12.4–12.7 V. The last 30 readings are kept."), 22, Mib.regular(act), Mib.GREY);
        hint.setSingleLine(false);
        hint.setPadding(Mib.px(act, 10), Mib.px(act, 6), Mib.px(act, 10), Mib.px(act, 6));
        col.addView(hint);
    }

    // ---- Motor (OBD-II adapter) ----------------------------------------------------------------

    /** The adapter is asked for the engine's extra values only while they are on the screen. */
    private void engineView(boolean on) {
        if (com.thecarlauncher.car.Elm327Link.enabled(act)) com.thecarlauncher.car.Elm327Link.get(act).setEngineView(on);
    }

    private void updateEngine() {
        com.thecarlauncher.car.Obd2Data od = com.thecarlauncher.car.Obd2Data.get();
        double coolant = od.get(com.thecarlauncher.car.Elm327Protocol.COOLANT), oil = od.get(com.thecarlauncher.car.Elm327Protocol.OIL);
        int w = com.thecarlauncher.car.EngineQueries.warmth(oil, coolant);
        cells[0].setText(w == 0 ? s("hladan", "cold") : w == 1 ? s("zagreva se", "warming up") : w == 2 ? s("zagrejan", "warm") : "–");
        cells[1].setText(temperature(coolant));
        cells[2].setText(temperature(oil));
        double map = od.get(com.thecarlauncher.car.Elm327Protocol.MANIFOLD);
        cells[3].setText(Double.isNaN(map) ? "–" : String.format(Locale.US, "%.2f bar",
                com.thecarlauncher.car.EngineQueries.boost(map, od.get(com.thecarlauncher.car.Elm327Protocol.AIR))));
        double ex = od.get(com.thecarlauncher.car.Elm327Protocol.EXHAUST);
        cells[4].setText(temperature(Double.isNaN(ex) ? od.get(com.thecarlauncher.car.Elm327Protocol.CATALYST) : ex));
        cells[5].setText(percent(od.get(com.thecarlauncher.car.Elm327Protocol.LOAD)));
        cells[6].setText(temperature(od.get(com.thecarlauncher.car.Elm327Protocol.INTAKE)));
        cells[7].setText(percent(od.get(com.thecarlauncher.car.Elm327Protocol.FUEL)));
        double lamp = od.get(com.thecarlauncher.car.Elm327Protocol.LAMP);
        cells[8].setText(Double.isNaN(lamp) ? "–" : lamp >= 128 ? s("uključena", "on") : s("isključena", "off"));
    }

    private static String percent(double v) { return Double.isNaN(v) ? "–" : String.format(Locale.US, "%.0f %%", v); }

    /** Stored fault codes and, for a diesel, the trial of the particulate filter requests. Everything here only reads. */
    private void buildCheck() {
        final com.thecarlauncher.car.Elm327Link link = com.thecarlauncher.car.Elm327Link.get(act);
        checkDrawn = link.checkVersion();
        LinearLayout col = list();
        String state = link.checkState();
        if (!state.isEmpty()) row(col, 0, s("Stanje", "Status"), Mib.t(act, state, state), null);
        for (String[] h : link.heard()) row(col, 0, s("Odgovor adaptera", "Adapter's reply") + "  ·  " + h[0], h[1].isEmpty() ? "—" : h[1], null);
        List<String> faults = link.faults();
        row(col, R.drawable.ui_ic_car_s, s("Pročitaj kodove grešaka", "Read the fault codes"),
                faults == null ? "" : faults.isEmpty() ? s("nema grešaka", "no faults") : String.valueOf(faults.size()), new Runnable() {
                    public void run() { link.readFaults(); update(); }
                });
        if (faults != null) for (String f : faults) row(col, 0, f, null, null);
        if (com.thecarlauncher.car.Elm327Link.diesel(act)) {
            if (!com.thecarlauncher.util.AppLog.enabled(act)) {
                row(col, 0, s("Prvo uključite snimanje", "Switch the recording on first"), s("dodirnite", "tap here"), new Runnable() {
                    public void run() {
                        com.thecarlauncher.util.AppLog.setEnabled(act, true);
                        setPage(CHECK);
                    }
                });
            }
            row(col, R.drawable.ui_ic_eq, s("Proba DPF upita", "Particulate filter (DPF) query test"), null, new Runnable() {
                public void run() { link.tryDpf(); update(); }
            });
            for (String[] d : link.dpf()) {
                String v = d[2].equals("ok") ? d[3] : d[2].equals("refused") ? s("odbijeno", "refused") + " " + d[3] : s("bez odgovora", "no answer");
                row(col, 0, Mib.t(act, d[0], d[0]) + "  ·  " + d[1], v, null);
            }
        }
        TextView hint = Mib.text(act, s("Samo čitanje: ništa se ne briše i ne pokreće. DPF upiti su iz drugih VAG dizela i nisu potvrđeni za ovo vozilo, zato se odgovori prikazuju neobrađeni i upisuju u snimanje dijagnostike.",
                "Read only: nothing is cleared or started. The DPF queries come from other VAG diesels and are not confirmed for this car, so the answers are shown as they are and written to the diagnostic recording."), 22, Mib.regular(act), Mib.GREY);
        hint.setSingleLine(false);
        hint.setPadding(Mib.px(act, 10), Mib.px(act, 6), Mib.px(act, 10), Mib.px(act, 6));
        col.addView(hint);
    }

    /** A temperature given in degrees C, in the unit chosen under Setup (C or F); "–" when it is not known. */
    private String temperature(double c) {
        if (Double.isNaN(c)) return "–";
        return Prefs.metric(act) ? String.format(Locale.US, "%.0f °C", c) : String.format(Locale.US, "%.0f °F", c * 9 / 5 + 32);
    }

    private String km(double v) {
        return v < 0 ? "–" : String.format(Locale.US, "%,.0f km", v).replace(',', '.');
    }

    private void buildFuel() {
        final CarData cd = CarData.get(act);
        LinearLayout col = list();
        row(col, R.drawable.ui_ic_plus, s("Dodaj točenje", "Add fill-up"), null, new Runnable() {
            public void run() { addRefuel(); }
        });
        double avg = cd.averageConsumption();
        row(col, R.drawable.ui_ic_speedo, s("Prosečna potrošnja", "Average consumption"),
                avg < 0 ? s("potrebna 2 puna rezervoara", "needs 2 full tanks") : String.format(Locale.US, "%.1f l/100 km", avg), null);
        List<CarData.Refuel> l = cd.refuels();
        for (int i = l.size() - 1; i >= 0; i--) {
            CarData.Refuel r = l.get(i);
            String v = String.format(Locale.US, "%.1f l", r.litres) + (r.price > 0 ? String.format(Locale.US, "  ·  %.2f din/l", r.price) : "")
                    + "  ·  " + km(r.odoKm);
            row(col, R.drawable.ui_ic_clock, CarData.date(r.time) + (r.full ? "" : s("  (delimično)", "  (partial)")), v, null);
        }
        if (!l.isEmpty()) {
            row(col, R.drawable.ui_ic_back, s("Obriši poslednje točenje", "Delete last fill-up"), null, new Runnable() {
                public void run() {
                    cd.removeLastRefuel();
                    setPage(FUEL);
                }
            });
        }
    }

    private void addRefuel() {
        final CarData cd = CarData.get(act);
        double last = cd.averagePrice();
        Dialogs.refuel(act, s("Točenje goriva", "Fill-up"), s("Litara", "Litres"), s("Cena po litru", "Price per litre"),
                s("Pun rezervoar", "Full tank"), last > 0 ? String.format(Locale.US, "%.2f", last) : null,
                new Dialogs.RefuelEntered() {
                    public void onRefuel(double litres, double price, boolean full) {
                        cd.addRefuel(litres, price, full);
                        Ui.toast(act, s("Točenje sačuvano", "Fill-up saved"));
                        setPage(page);
                    }
                });
    }

    /** Shows the service page again once the car has answered (it takes a moment). */
    private final Runnable refreshService = new Runnable() {
        @Override
        public void run() {
            if (page == SERVICE) setPage(SERVICE);
        }
    };

    private String duePart(com.thecarlauncher.car.ServiceData sd, int which, String unit) {
        int st = sd.state(which);
        if (st == 0) return null;
        return (st == 2 ? s("kasni ", "overdue ") : "") + sd.value(which) + " " + unit;
    }

    /** "in 90 days · 4,200 km" style text for one of the car's own service reminders. */
    private String carDue(com.thecarlauncher.car.ServiceData sd, boolean asked, int days, int dist) {
        if (!sd.known()) return asked ? "…" : "–";
        String d = duePart(sd, days, s("dana", "days"));
        String k = duePart(sd, dist, sd.miles() ? "mi" : "km");
        if (d == null && k == null) return "–";
        return d == null ? k : k == null ? d : d + " · " + k;
    }

    private void buildService() {
        final CarData cd = CarData.get(act);
        LinearLayout col = list();
        // What the car itself says (read-only; asked for like the factory car app does). The entries
        // below are the owner's own and stay as they are.
        com.thecarlauncher.car.ServiceData sd = com.thecarlauncher.car.ServiceData.get();
        boolean asked = com.thecarlauncher.car.TwProbe.get().usable(act);
        if (asked) {
            com.thecarlauncher.car.TwProbe.get().requestFrameAsync(act, 30);
            main.removeCallbacks(refreshService);
            if (!sd.known()) main.postDelayed(refreshService, 3000);
        }
        row(col, R.drawable.ui_ic_clock, s("Servis (iz vozila)", "Service (from the car)"),
                carDue(sd, asked, com.thecarlauncher.car.ServiceData.INSPECTION_DAYS, com.thecarlauncher.car.ServiceData.INSPECTION_DIST), null);
        row(col, R.drawable.ui_ic_eq, s("Servis ulja (iz vozila)", "Oil change service (from the car)"),
                carDue(sd, asked, com.thecarlauncher.car.ServiceData.OIL_DAYS, com.thecarlauncher.car.ServiceData.OIL_DIST), null);
        if (!asked) {
            TextView hint = Mib.text(act, s("Za podatke iz vozila uključite \"Dozvoli slanje komandi jedinici\" u Podešavanja → Vozilo.",
                    "To read these from the car, switch on \"Allow sending commands to the unit\" in Setup → Vehicle."), 22, Mib.regular(act), Mib.GREY);
            hint.setSingleLine(false);
            hint.setPadding(Mib.px(act, 10), Mib.px(act, 6), Mib.px(act, 10), Mib.px(act, 12));
            col.addView(hint);
        }
        row(col, R.drawable.ui_ic_car_s, s("Kilometraža", "Odometer"),
                cd.hasOdometer() ? km(cd.odometer()) : s("unesite", "enter"), new Runnable() {
                    public void run() {
                        Dialogs.number(act, s("Trenutna kilometraža (km)", "Current odometer (km)"), "150000",
                                cd.hasOdometer() ? String.valueOf(Math.round(cd.odometer())) : null, new Dialogs.NumberEntered() {
                                    public void onNumber(double v) {
                                        cd.setOdometer(v);
                                        setPage(SERVICE);
                                    }
                                });
                    }
                });
        row(col, R.drawable.ui_ic_eq, s("Sledeća zamena ulja", "Next oil change"),
                cd.oilDueKm() > 0 ? km(cd.oilDueKm()) : "–", new Runnable() {
                    public void run() {
                        Dialogs.number(act, s("Zamena ulja na (km)", "Oil change at (km)"), "165000",
                                cd.oilDueKm() > 0 ? String.valueOf(Math.round(cd.oilDueKm())) : null, new Dialogs.NumberEntered() {
                                    public void onNumber(double v) {
                                        cd.setOilDueKm(v);
                                        setPage(SERVICE);
                                    }
                                });
                    }
                });
        row(col, R.drawable.ui_ic_clock, s("Godišnji servis", "Annual service"),
                cd.oilDueDate() > 0 ? CarData.date(cd.oilDueDate()) : "–", new Runnable() {
                    public void run() {
                        Dialogs.date(act, cd.oilDueDate(), new Dialogs.DatePicked() {
                            public void onDate(long t) {
                                cd.setOilDueDate(t);
                                setPage(SERVICE);
                            }
                        });
                    }
                });
        row(col, R.drawable.ui_ic_eq, s("Zamena ulja na svakih", "Oil change every"),
                km(cd.serviceEveryKm()), new Runnable() {
                    public void run() {
                        Dialogs.number(act, s("Interval zamene ulja (km)", "Oil change interval (km)"), "15000",
                                String.valueOf(Math.round(cd.serviceEveryKm())), new Dialogs.NumberEntered() {
                                    public void onNumber(double v) {
                                        cd.setServiceEveryKm(v);
                                        setPage(SERVICE);
                                    }
                                });
                    }
                });
        row(col, R.drawable.ui_ic_clock, s("Servis na svakih", "Service every"),
                months(cd.serviceEveryMonths()), new Runnable() {
                    public void run() {
                        Dialogs.number(act, s("Interval servisa (meseci)", "Service interval (months)"), "12",
                                String.valueOf(cd.serviceEveryMonths()), new Dialogs.NumberEntered() {
                                    public void onNumber(double v) {
                                        cd.setServiceEveryMonths(v);
                                        setPage(SERVICE);
                                    }
                                });
                    }
                });
        row(col, R.drawable.ui_ic_refresh, s("Servis obavljen danas", "Service done today"),
                "+" + km(cd.serviceEveryKm()) + " / +" + months(cd.serviceEveryMonths()), new Runnable() {
                    public void run() {
                        cd.oilServiceDone();
                        Ui.toast(act, s("Sledeći servis zakazan", "Next service scheduled"));
                        setPage(SERVICE);
                    }
                });
        String battery = cd.batteryDate() > 0 ? CarData.date(cd.batteryDate()) : s("unesite", "enter");
        if (cd.batteryMonths() > 0) battery += "  ·  " + months(cd.batteryMonths());
        row(col, R.drawable.ui_ic_clock, s("Akumulator zamenjen", "Battery replaced on"), battery, new Runnable() {
            public void run() {
                Dialogs.date(act, cd.batteryDate(), new Dialogs.DatePicked() {
                    public void onDate(long t) {
                        cd.setBatteryDate(t);
                        setPage(SERVICE);
                    }
                });
            }
        });
        String belt = cd.beltKm() > 0 ? km(cd.beltKm()) : s("unesite", "enter");
        if (cd.beltKm() > 0 && cd.hasOdometer() && cd.odometer() >= cd.beltKm()) {
            belt += "  ·  +" + km(cd.odometer() - cd.beltKm()); // driven since
        }
        row(col, R.drawable.ui_ic_eq, s("Zupčasti kaiš zamenjen na", "Timing belt replaced at"), belt, new Runnable() {
            public void run() {
                Dialogs.number(act, s("Zupčasti kaiš zamenjen na (km)", "Timing belt replaced at (km)"), "120000",
                        cd.beltKm() > 0 ? String.valueOf(cd.beltKm()) : null, new Dialogs.NumberEntered() {
                            public void onNumber(double v) {
                                cd.setBeltKm(v);
                                setPage(SERVICE);
                            }
                        });
            }
        });
        row(col, R.drawable.ui_ic_flag, s("Registracija ističe", "Registration expires"),
                cd.registrationDate() > 0 ? CarData.date(cd.registrationDate()) : "–", new Runnable() {
                    public void run() {
                        Dialogs.date(act, cd.registrationDate(), new Dialogs.DatePicked() {
                            public void onDate(long t) {
                                cd.setRegistrationDate(t);
                                setPage(SERVICE);
                            }
                        });
                    }
                });
        checkRow(col, s("Zimske gume su montirane", "Winter tyres fitted"), cd.winterTyres(), new Runnable() {
            public void run() {
                cd.setWinterTyres(!cd.winterTyres());
                setPage(SERVICE);
            }
        });
        checkRow(col, s("Podsetnik za zimske gume (1.11. – 1.4.)", "Winter tyre reminder (1 Nov – 1 Apr)"), cd.tyreReminder(),
                new Runnable() {
                    public void run() {
                        cd.setTyreReminder(!cd.tyreReminder());
                        setPage(SERVICE);
                    }
                });
        row(col, R.drawable.ui_ic_speedo, s("Zapremina rezervoara", "Fuel tank"),
                String.format(Locale.US, "%.0f l", cd.tank()), new Runnable() {
                    public void run() {
                        Dialogs.number(act, s("Zapremina rezervoara (l)", "Fuel tank (l)"), "44",
                                String.format(Locale.US, "%.0f", cd.tank()), new Dialogs.NumberEntered() {
                                    public void onNumber(double v) {
                                        if (v > 5) cd.setTank(v);
                                        setPage(SERVICE);
                                    }
                                });
                    }
                });
        row(col, R.drawable.ui_ic_car_s, s("Vozilo i slike", "Vehicle and pictures"), Prefs.vehicle(act), new Runnable() {
            public void run() { act.showSettings(SettingsScreen.PAGE_VEHICLE); }
        });
    }

    // ---- Live values -------------------------------------------------------------------------

    @Override
    public void onShow() {
        LocationTracker.get(act).addListener(this);
        setPage(STATUS); // the car key always opens the status page first
        main.post(ticker);
    }

    @Override
    public void onHide() {
        LocationTracker.get(act).removeListener(this);
        main.removeCallbacks(ticker);
        engineView(false);
    }

    @Override
    public boolean onBack() {
        if (page == STATUS) return false;
        setPage(STATUS);
        return true;
    }

    @Override
    public void onLocationUpdate(LocationTracker t) {
        if (page != START || cells[3] == null) return;
        String unit = LocationTracker.unit(act);
        cells[3].setText(Math.round(t.speed(act)) + " " + unit);
        cells[4].setText(t.hasFix() ? LocationTracker.heading(t.bearing()) + String.format(Locale.US, "  %.0f°", t.bearing()) : "–");
        Location l = t.location();
        if (l != null && l.hasAltitude() && t.hasFix()) {
            cells[5].setText(Prefs.metric(act) ? String.format(Locale.US, "%.0f m", l.getAltitude())
                    : String.format(Locale.US, "%.0f ft", l.getAltitude() * 3.28084));
        } else {
            cells[5].setText("–");
        }
    }

    private static String hm(long ms) {
        long m = ms / 60000;
        return String.format(Locale.US, "%d:%02d h", m / 60, m % 60);
    }

    private void update() {
        if (page == STATUS) {
            refreshLive();
            return;
        }
        if (page == CHECK) {
            if (com.thecarlauncher.car.Elm327Link.get(act).checkVersion() != checkDrawn) setPage(CHECK);
            return;
        }
        if (trip != null) {
            updateTrip();
            return;
        }
        if (cells[0] == null) return;
        TripComputer tc = TripComputer.get(act);
        boolean metric = Prefs.metric(act);
        String du = metric ? "km" : "mi";
        double f = metric ? 1 : 0.621371;
        if (page == DASH) {
            com.thecarlauncher.car.VehicleState vs = com.thecarlauncher.car.VehicleState.get();
            LocationTracker lt = LocationTracker.get(act);
            com.thecarlauncher.car.TripLog log = com.thecarlauncher.car.TripLog.get(act);
            cells[0].setText(lt.hasFix() ? Math.round(lt.speed(act)) + " " + LocationTracker.unit(act) : "–");
            cells[1].setText(vs.rpm() > 0 ? vs.rpm() + " rpm" : "–");
            float v = vs.voltage();
            cells[2].setText(Float.isNaN(v) ? "–" : String.format(Locale.US, "%.1f V", v));
            cells[3].setText(log.driving() ? String.format(Locale.US, "%.1f km", log.currentKm() * f) : "–");
            int score = log.currentScore();
            cells[4].setText(score >= 0 ? String.valueOf(score) : "–");
            float rest = com.thecarlauncher.car.BatteryHistory.average(com.thecarlauncher.car.BatteryHistory.all(act), 5);
            cells[5].setText(Float.isNaN(rest) ? "–" : String.format(Locale.US, "%.1f V", rest));
            if (cells[8] != null) {
                com.thecarlauncher.car.Obd2Data od = com.thecarlauncher.car.Obd2Data.get();
                cells[6].setText(temperature(od.get(com.thecarlauncher.car.Elm327Protocol.COOLANT)));
                cells[7].setText(temperature(od.get(com.thecarlauncher.car.Elm327Protocol.OIL)));
                cells[8].setText(temperature(od.outsideC()));
            }
        } else if (page == ENGINE) {
            updateEngine();
        } else if (page == START) {
            cells[0].setText(hm(tc.elapsedMs()));
            cells[1].setText(String.format(Locale.US, "%.1f %s", tc.distance(), du));
            cells[2].setText(String.format(Locale.US, "%.0f %s", tc.averageSpeed(), LocationTracker.unit(act)));
        } else if (page == LONG) {
            cells[0].setText(hm(tc.longTermMs()));
            cells[1].setText(String.format(Locale.US, "%.0f %s", tc.longTermKm() * f, du));
            double h = tc.longTermMs() / 3600000.0;
            cells[2].setText(h < 0.01 ? "–" : String.format(Locale.US, "%.0f %s", tc.longTermKm() * f / h, LocationTracker.unit(act)));
            CarData cd = CarData.get(act);
            cells[3].setText(cd.hasOdometer() ? km(cd.odometer()) : "–");
        } else if (page == REFUEL) {
            CarData cd = CarData.get(act);
            double since = cd.kmSinceRefuel(), avg = cd.averageConsumption(), range = cd.range(), price = cd.averagePrice();
            cells[0].setText(since < 0 ? "–" : String.format(Locale.US, "%.0f km", since));
            cells[1].setText(avg < 0 ? "–" : String.format(Locale.US, "%.1f l/100", avg));
            cells[2].setText(range < 0 ? "–" : String.format(Locale.US, "%.0f km", range));
            List<CarData.Refuel> l = cd.refuels();
            cells[3].setText(l.isEmpty() ? "–" : CarData.date(l.get(l.size() - 1).time));
            cells[4].setText(avg < 0 || price < 0 ? "–" : String.format(Locale.US, "%.0f din", avg * price));
            cells[5].setText(price < 0 ? "–" : String.format(Locale.US, "%.1f din", price));
        }
    }
}
