package com.thecarlauncher.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.format.DateFormat;

/** Typed access to every user setting the launcher stores. */
public final class Prefs {
    public static final String ACCENT = "accent";
    public static final String WALLPAPER = "wallpaper";
    public static final String CLOCK_24 = "clock24";
    public static final String IMMERSIVE = "immersive";
    public static final String UNITS = "units";
    public static final String VEHICLE = "vehicle_name";
    public static final String NAV_PKG = "nav_pkg";
    /** The Navigation tile opens the chosen navigation app instead of the launcher's navigation. */
    public static final String NAV_USE_APP = "nav_use_app";
    public static final String PHONE_PKG = "phone_pkg";
    public static final String HOME_ADDR = "home_addr";
    public static final String WORK_ADDR = "work_addr";
    public static final String MAP_TILES = "map_tiles";
    public static final String MAP_ZOOM = "map_zoom";
    public static final String RESUME_MEDIA = "resume_media";
    public static final String FAVOURITES = "favourites";
    /** Apps in the Favourites folder on MENU page 2 ("key|key|"). */
    public static final String FOLDER = "fav_folder";
    /** App icons redrawn in the factory MIB style (true) or the apps' own icons. */
    public static final String MIB_ICONS = "mib_icons";
    public static final String LAST_QUEUE = "last_queue";
    public static final String LAST_TRACK = "last_track";
    public static final String LAST_POS = "last_pos";
    public static final String LAST_SOURCE = "last_source";
    public static final String LANGUAGE = "language";
    public static final String AMBIENT = "ambient_color";
    public static final String AMBIENT_LEVEL = "ambient_level";
    /**
     * Zone 2 of the LAMP&FRGN strip: its own colour and level, 0 = follows the main Ambient values. Zone 1 is the main
     * Ambient colour and level themselves (which also colour the screen).
     */
    public static final String AMBIENT_Z2 = "ambient_z2", AMBIENT_L2 = "ambient_l2";
    /** Sends the strip saturated colours (a pastel colour looks white on LEDs); default on. */
    public static final String AMBIENT_VIVID = "ambient_led_vivid";
    /** The strip follows the ignition and the headlights (default off): see AmbientAutoLogic. */
    public static final String AMBIENT_AUTO = "ambient_auto";
    /** With the automation: the strip goes dark some seconds after the ignition is switched off (default on). */
    public static final String AMBIENT_AUTO_OFF = "ambient_auto_off";
    /** Seconds the strip stays lit after the ignition is off (default 30). */
    public static final String AMBIENT_AUTO_DELAY = "ambient_auto_delay";
    /** Share of the strip's own level while the headlights are on / off, in percent; 0 = do not touch. */
    public static final String AMBIENT_AUTO_NIGHT = "ambient_auto_night", AMBIENT_AUTO_DAY = "ambient_auto_day";
    /** Zones of the strip that follow the headlights: 0 both, 1 or 2 only that one. The ignition switches both off. */
    public static final String AMBIENT_AUTO_ZONES = "ambient_auto_zones";
    public static final String SHOT_HIDE_STREET = "screenshot_hide_street";
    public static final String RADIO_PKG = "radio_pkg";
    public static final String RADIO_INTERNAL = "radio_internal";
    /** Trip summary when the ignition goes off and the battery warnings (default on). */
    public static final String CAR_EVENTS = "car_events";
    /** The clock screen after the ignition has been off for a few seconds (default on). */
    public static final String STANDBY_CLOCK = "standby_clock";
    /** The clock screen is shown dimmer while the headlights are on (default off, so it keeps the MIB look). */
    public static final String STANDBY_DIM = "standby_dim";
    /** On a TW unit: opening the Radio screen while another source plays switches the radio on (default on). */
    public static final String RADIO_AUTO = "radio_auto_activate";
    public static final String RADIO_LOC = "radio_loc";
    public static final String RADIO_RDS = "radio_rds";
    public static final String BT_PKG = "bt_pkg";
    /** MCU audio channel for Bluetooth music on QF units: -1 auto (learned), 0 off, n fixed. */
    public static final String BT_CHANNEL = "bt_channel";
    public static final String BT_SESSION_PKG = "bt_session_pkg";
    public static final String BT_WAKE_MS = "bt_wake_ms";
    public static final String BT_CHANNEL_LEARNED = "bt_channel_learned";
    public static final String BT_WAKE = "bt_wake";
    public static final String BT_OPEN_APP = "bt_open_app";
    /** Navigation map turns so the driving direction points up (default: north up). */
    public static final String NAV_HEADING_UP = "nav_heading_up";
    /** Phone connects over Bluetooth → BT audio becomes the source (default on). */
    public static final String BT_AUTO_SELECT = "bt_auto_select";
    public static final String ONLINE_COVER = "online_cover";
    public static final String BT_SYSTEM_KEYS = "bt_system_keys";
    /** Trip pages (Since start / refuelling / long-term) show OBD data in the original MIB 2 layout. */
    public static final String TRIP_OBD = "trip_from_obd";
    /** Lets the launcher send commands to the unit over TWUtil (tyre pressure reset, Bluetooth keys). */
    public static final String TW_COMMANDS = "allow_car_commands";
    /** Only messages the launcher is known to send go to the car box; the car's clock can not be set from here (default on). */
    public static final String CANBUS_LOCK = "canbus_lock";
    /** Banner for an open door or an unfastened driver belt while the car moves (default on). */
    public static final String CAR_WARNING = "car_warning";

    /** The map follows the headlights: night style while they are on, day style while they are off (default off). */
    public static final String AUTO_NIGHT = "auto_night_map";
    /** Record trips (distance, time, consumption) from the GPS speed, also while another app is in front (default on). */
    public static final String TRIP_HISTORY = "trip_history";
    /** The recorder also listens to the Bluetooth module's own channel (may disturb the factory Bluetooth app); default off. */
    public static final String REC_PHONE = "rec_phone_channel";
    public static final String PROJECTION_PKG = "projection_pkg";
    public static final String SHUFFLE = "shuffle";
    public static final String REPEAT = "repeat";
    public static final String EQ_LEVELS = "eq_levels";
    public static final String EQ_ENABLED = "eq_enabled";
    public static final String ASKED_PERMS = "asked_perms";
    public static final String LAST_LAT = "last_lat";
    public static final String LAST_LON = "last_lon";

    public static final String WALL_AURORA = "aurora";
    public static final String WALL_BLACK = "black";
    public static final String WALL_CARBON = "carbon";

    public static final String TILES_DAY = "mib_day";
    public static final String TILES_DARK = "carto_dark";
    public static final String TILES_OSM = "osm_dark";
    public static final String TILES_OFF = "off";
    public static final String CARTO_KEY = "carto_key";

    private Prefs() {}

    public static SharedPreferences of(Context c) {
        return c.getApplicationContext().getSharedPreferences("launcher", Context.MODE_PRIVATE);
    }

    public static String str(Context c, String key, String def) {
        return of(c).getString(key, def);
    }

    public static void put(Context c, String key, String value) {
        of(c).edit().putString(key, value).apply();
    }

    public static boolean bool(Context c, String key, boolean def) {
        return of(c).getBoolean(key, def);
    }

    public static void put(Context c, String key, boolean value) {
        of(c).edit().putBoolean(key, value).apply();
    }

    public static int integer(Context c, String key, int def) {
        return of(c).getInt(key, def);
    }

    public static void put(Context c, String key, int value) {
        of(c).edit().putInt(key, value).apply();
    }

    public static long longVal(Context c, String key, long def) {
        try {
            return of(c).getLong(key, def);
        } catch (ClassCastException e) {
            return def;
        }
    }

    public static void put(Context c, String key, long value) {
        of(c).edit().putLong(key, value).apply();
    }

    public static boolean use24h(Context c) {
        return of(c).getBoolean(CLOCK_24, DateFormat.is24HourFormat(c));
    }

    public static boolean metric(Context c) {
        return !"mph".equals(str(c, UNITS, "kmh"));
    }

    public static final String VEHICLE_BRAND = "vehicle_brand", VEHICLE_MODEL = "vehicle_model";

    /** "Brand Model" when set in Setup, else the older free-text name. */
    public static String vehicle(Context c) {
        String b = str(c, VEHICLE_BRAND, ""), m = str(c, VEHICLE_MODEL, "");
        String bm = (b.trim() + " " + m.trim()).trim();
        return bm.isEmpty() ? str(c, VEHICLE, "Opel Corsa C") : bm;
    }

    public static String tiles(Context c) {
        String t = str(c, MAP_TILES, TILES_DAY);
        // "Automatic night map": the headlights choose between the day and the night style (a map switched off stays off).
        if (bool(c, AUTO_NIGHT, false) && !TILES_OFF.equals(t)) t = DayNight.get(c).night() ? TILES_DARK : TILES_DAY;
        // The night style needs a CARTO key; without one, use the dimmed OpenStreetMap map.
        String k = str(c, CARTO_KEY, null);
        if (TILES_DARK.equals(t) && (k == null || k.trim().isEmpty())) return TILES_OSM;
        return t;
    }
}
