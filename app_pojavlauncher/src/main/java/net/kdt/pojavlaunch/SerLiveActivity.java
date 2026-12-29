package net.kdt.pojavlaunch;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.view.*;
import android.widget.*;
import org.json.JSONObject;
import java.io.*;
import java.net.*;

public class SerLiveActivity extends Activity {
    private static final int BG = 0xFF0D0A1F, CARD = 0xFF1A1535, UNGU = 0xFF7C2CF5,
            PUTIH = 0xFFFFFFFF, ABU = 0xFFA9A4C4;
    private SharedPreferences p;
    private LinearLayout page;
    private boolean diBeranda;
    private final Handler handler = new Handler();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        p = getSharedPreferences("serlive", MODE_PRIVATE);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        layar(null, false);
        page.setGravity(Gravity.CENTER_HORIZONTAL);
        teks("\u25B6", 72, UNGU).setPadding(0, dp(160), 0, 0);
        teks("SerLive", 36, PUTIH);
        teks("Live Minecraft, lebih seru", 16, ABU);
        handler.postDelayed(() -> {
            if (p.getBoolean("kenal", false)) beranda(); else kenalan();
        }, 1200);
    }

    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override public void onBackPressed() {
        if (diBeranda) super.onBackPressed(); else beranda();
    }

    private void kenalan() {
        layar(null, false);
        teks("Selamat datang di SerLive!", 28, PUTIH).setPadding(0, dp(180), 0, dp(12));
        teks("Jalankan Minecraft Java dan siapkan siaran server kamu.", 16, ABU);
        tombol("Mulai sekarang", UNGU, v -> {
            p.edit().putBoolean("kenal", true).apply();
            beranda();
        });
    }

    private void beranda() {
        layar("SerLive", true);
        diBeranda = true;
        tombol("\u25B6  Buka Minecraft", UNGU, v ->
                startActivity(new Intent(this, TestStorageActivity.class)));
        baris("Pengaturan Server", v -> server(), "AI Host", v -> aiHost());
        baris("Kamera", v -> kamera(), "Pengaturan", v -> pengaturan());
        TextView status = kartu("Status server: belum dicek");
        cek(status);
    }

    private void server() {
        layar("Pengaturan Server", true);
        EditText host = isian("Alamat server", p.getString("host", ""));
        EditText port = isian("Port", p.getString("port", "25565"));
        Switch auto = new Switch(this);
        auto.setText("Masuk otomatis saat game dibuka (1.21.x)");
        auto.setTextColor(PUTIH);
        auto.setChecked(p.getBoolean("autojoin", false));
        auto.setOnCheckedChangeListener((x, on) -> p.edit().putBoolean("autojoin", on).apply());
        page.addView(auto, jarak(-1, -2, 0));
        TextView status = kartu("Belum dicek");
        tombol("Simpan dan cek", UNGU, v -> {
            p.edit().putString("host", host.getText().toString().trim())
                    .putString("port", port.getText().toString().trim()).apply();
            cek(status);
        });
    }

    private void cek(TextView status) {
        String h = p.getString("host", ""), s = p.getString("port", "25565");
        if (h.isEmpty()) { status.setText("Server belum diatur"); return; }
        status.setText("Menghubungi " + h + "...");
        new Thread(() -> {
            String hasil;
            try { hasil = ping(h, Integer.parseInt(s)); }
            catch (Exception e) { hasil = "Offline atau gagal: " + e.getClass().getSimpleName(); }
            String t = hasil;
            runOnUiThread(() -> status.setText(t));
        }).start();
    }

    private void kamera() {
        layar("Kamera & Mode", true);
        RadioGroup g = new RadioGroup(this);
        String[] mode = {"Manual", "Auto Tour", "Follow Player", "Cinematic"};
        for (int i = 0; i < mode.length; i++) {
            RadioButton r = new RadioButton(this);
            r.setId(i + 1);
            r.setText(mode[i]);
            r.setTextColor(PUTIH);
            g.addView(r);
        }
        g.check(p.getInt("kamera", 1));
        g.setOnCheckedChangeListener((x, id) -> p.edit().putInt("kamera", id).apply());
        page.addView(g);
        kartu("Pilihan disimpan. Gerak kamera belum aktif, menunggu mod Fabric.");
    }

    private void aiHost() {
        layar("AI Host", true);
        kartu("Belum aktif. Butuh sumber komentar live, API LLM, dan suara TTS.");
    }

    private void live() {
        layar("Live", true);
        kartu("Streaming belum tersedia. Menunggu capture game dan stream key TikTok.");
    }

    private void riwayat() {
        layar("Riwayat Live", true);
        kartu("Belum ada riwayat live.");
    }

    private void profil() {
        layar("Profil", true);
        kartu("Akun Minecraft diatur di dalam launcher.");
        tombol("Buka launcher", UNGU, v ->
                startActivity(new Intent(this, TestStorageActivity.class)));
    }

    private void pengaturan() {
        layar("Pengaturan", true);
        kartu("Tema: gelap\nBahasa: Indonesia\nTarget video: 720p 30 FPS (belum aktif)");
    }

    // ---- komponen ----
    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private void layar(String judul, boolean nav) {
        diBeranda = false;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setFitsSystemWindows(true);
        ScrollView sv = new ScrollView(this);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(20), dp(20), dp(20));
        sv.addView(page);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        if (nav) {
            LinearLayout bar = new LinearLayout(this);
            bar.setBackgroundColor(CARD);
            tab(bar, "Beranda", v -> beranda());
            tab(bar, "Live", v -> live());
            tab(bar, "Riwayat", v -> riwayat());
            tab(bar, "Profil", v -> profil());
            root.addView(bar);
        }
        setContentView(root);
        if (judul != null) teks(judul, 24, PUTIH).setPadding(0, 0, 0, dp(12));
    }

    private void tab(LinearLayout bar, String s, View.OnClickListener c) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(PUTIH);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(16), 0, dp(16));
        t.setOnClickListener(c);
        bar.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    }

    private TextView teks(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        page.addView(t, new LinearLayout.LayoutParams(-2, -2));
        return t;
    }

    private GradientDrawable bulat(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(12));
        return g;
    }

    private LinearLayout.LayoutParams jarak(int w, int h, float weight) {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(w, h, weight);
        l.setMargins(dp(4), dp(6), dp(4), dp(6));
        return l;
    }

    private TextView kartu(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(ABU);
        t.setTextSize(15);
        t.setPadding(dp(16), dp(16), dp(16), dp(16));
        t.setBackground(bulat(CARD));
        page.addView(t, jarak(-1, -2, 0));
        return t;
    }

    private Button buat(String s, int color, View.OnClickListener c) {
        Button x = new Button(this);
        x.setText(s);
        x.setAllCaps(false);
        x.setTextColor(PUTIH);
        x.setBackground(bulat(color));
        x.setOnClickListener(c);
        return x;
    }

    private void tombol(String s, int color, View.OnClickListener c) {
        page.addView(buat(s, color, c), jarak(-1, dp(56), 0));
    }

    private void baris(String a, View.OnClickListener ca, String b, View.OnClickListener cb) {
        LinearLayout r = new LinearLayout(this);
        r.addView(buat(a, CARD, ca), jarak(0, dp(80), 1));
        r.addView(buat(b, CARD, cb), jarak(0, dp(80), 1));
        page.addView(r);
    }

    private EditText isian(String label, String nilai) {
        teks(label, 14, ABU);
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setText(nilai);
        e.setTextColor(PUTIH);
        e.setPadding(dp(16), dp(14), dp(16), dp(14));
        e.setBackground(bulat(CARD));
        page.addView(e, jarak(-1, -2, 0));
        return e;
    }

    /** Server List Ping Minecraft Java (tanpa lookup SRV). */
    private static String ping(String host, int port) throws Exception {
        try (Socket s = new Socket()) {
            long t = System.currentTimeMillis();
            s.connect(new InetSocketAddress(host, port), 5000);
            s.setSoTimeout(5000);
            ByteArrayOutputStream hs = new ByteArrayOutputStream();
            varInt(hs, 0);
            varInt(hs, 767); // protokol 1.21.1
            byte[] name = host.getBytes("UTF-8");
            varInt(hs, name.length);
            hs.write(name);
            hs.write(port >> 8);
            hs.write(port);
            varInt(hs, 1);
            OutputStream out = s.getOutputStream();
            varInt(out, hs.size());
            out.write(hs.toByteArray());
            out.write(new byte[]{1, 0});
            DataInputStream in = new DataInputStream(s.getInputStream());
            readVarInt(in);
            readVarInt(in);
            int n = readVarInt(in);
            if (n < 0 || n > 1 << 20) throw new IOException("Balasan tidak valid");
            byte[] json = new byte[n];
            in.readFully(json);
            JSONObject o = new JSONObject(new String(json, "UTF-8"));
            JSONObject pl = o.optJSONObject("players");
            JSONObject v = o.optJSONObject("version");
            return "Online (" + (System.currentTimeMillis() - t) + " ms)"
                    + (pl == null ? "" : "\nPemain: " + pl.optInt("online") + "/" + pl.optInt("max"))
                    + (v == null ? "" : "\nVersi: " + v.optString("name"));
        }
    }

    private static void varInt(OutputStream o, int v) throws IOException {
        while ((v & ~0x7F) != 0) { o.write((v & 0x7F) | 0x80); v >>>= 7; }
        o.write(v);
    }

    private static int readVarInt(DataInputStream in) throws IOException {
        int r = 0;
        for (int i = 0; i < 35; i += 7) {
            int b = in.readUnsignedByte();
            r |= (b & 0x7F) << i;
            if ((b & 0x80) == 0) return r;
        }
        throw new IOException("VarInt terlalu panjang");
    }
}
