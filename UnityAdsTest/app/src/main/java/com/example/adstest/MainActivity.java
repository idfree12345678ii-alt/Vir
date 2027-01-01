package com.example.adstest;

import android.app.Activity;
import android.os.Bundle;
import android.widget.*;
import com.unity3d.ads.*;

public class MainActivity extends Activity {
    // Hamesha true: yeh sirf testing app hai
    private static final boolean TEST_MODE = false;
    private TextView log;
    private Button init, load, show;
    private EditText gameId, unitId;
    private InterstitialAd ad;
    private RewardedAd rewardedAd;
    private CheckBox rewarded;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(40, 120, 40, 40);

        gameId = field(box, "Unity Game ID (Android)", "800565705");
        unitId = field(box, "Ad Unit ID", "BP_Interstitial_Android");
        rewarded = new CheckBox(this);
        rewarded.setText("Rewarded ad");
        box.addView(rewarded);
        rewarded.setOnCheckedChangeListener((v, on) -> {
            unitId.setText(on ? "BP_Rewarded_Android" : "BP_Interstitial_Android");
            ad = null;
            rewardedAd = null;
            show.setEnabled(false);
            load.setEnabled(UnityAds.isInitialized());
        });
        init = button(box, "Initialize", true);
        load = button(box, "Load Ad", false);
        show = button(box, "Show Ad", false);
        log = new TextView(this);
        box.addView(log);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        setContentView(scroll);

        init.setOnClickListener(v -> initAds());
        load.setOnClickListener(v -> loadAd());
        show.setOnClickListener(v -> showAd());
    }

    private void initAds() {
        String id = gameId.getText().toString().trim();
        if (id.isEmpty()) { say("Game ID daalein"); return; }
        init.setEnabled(false);
        say("Initializing (test mode)...");
        InitializationConfiguration config = new InitializationConfiguration.Builder(id)
                .withTestMode(TEST_MODE)
                .build();
        UnityAds.initialize(config, error -> runOnUiThread(() -> {
            if (error == null) {
                say("Init OK, SDK " + UnityAds.getVersion());
                load.setEnabled(true);
            } else {
                say("Init fail: " + error.getMessage());
                init.setEnabled(true);
            }
        }));
    }

    private void loadAd() {
        load.setEnabled(false);
        say("Loading...");
        LoadConfiguration config = new LoadConfiguration.Builder(unitId.getText().toString().trim()).build();
        if (rewarded.isChecked()) {
            rewarded.setEnabled(false);
            RewardedAd.load(config, (loaded, error) -> runOnUiThread(() -> {
                rewarded.setEnabled(true);
                if (loaded != null) {
                    rewardedAd = loaded;
                    say("Rewarded ad loaded");
                    show.setEnabled(true);
                } else {
                    say("Load fail: " + error.getMessage());
                    load.setEnabled(true);
                }
            }));
            return;
        }
        rewarded.setEnabled(false);
        InterstitialAd.load(config, (loaded, error) -> runOnUiThread(() -> {
            rewarded.setEnabled(true);
            if (loaded != null) {
                ad = loaded;
                loaded.setOnAdExpired(old -> runOnUiThread(() -> {
                    ad = null;
                    say("Ad expire ho gayi");
                    show.setEnabled(false);
                    load.setEnabled(true);
                }));
                say("Ad loaded");
                show.setEnabled(true);
            } else {
                say("Load fail: " + error.getMessage());
                load.setEnabled(true);
            }
        }));
    }

    private void showAd() {
        show.setEnabled(false);
        if (rewarded.isChecked()) {
            if (rewardedAd == null) return;
            rewardedAd.show(this, new ShowConfiguration.Builder().build(), new RewardedShowListener() {
                @Override
                public void onStarted(RewardedAd a) { say("Ad shuru"); }
                @Override
                public void onClicked(RewardedAd a) { say("Ad click"); }
                @Override
                public void onRewarded(RewardedAd a) { say("Reward mila (test)"); }
                @Override
                public void onCompleted(RewardedAd a, ShowFinishState state) { done("Ad khatam: " + state); }
                @Override
                public void onFailed(RewardedAd a, UnityAdsError error) { done("Show fail: " + error.getMessage()); }
            });
            rewardedAd = null;
            return;
        }
        if (ad == null) return;
        ad.show(this, new ShowConfiguration.Builder().build(), new InterstitialShowListener() {
            @Override
            public void onStarted(InterstitialAd a) { say("Ad shuru"); }
            @Override
            public void onClicked(InterstitialAd a) { say("Ad click"); }
            @Override
            public void onCompleted(InterstitialAd a, ShowFinishState state) { done("Ad khatam: " + state); }
            @Override
            public void onFailed(InterstitialAd a, UnityAdsError error) { done("Show fail: " + error.getMessage()); }
        });
        ad = null;
    }

    private void done(String message) {
        say(message);
        runOnUiThread(() -> load.setEnabled(true));
    }

    private EditText field(LinearLayout box, String hint, String text) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(text);
        e.setSingleLine(true);
        box.addView(e);
        return e;
    }

    private Button button(LinearLayout box, String text, boolean enabled) {
        Button x = new Button(this);
        x.setText(text);
        x.setEnabled(enabled);
        box.addView(x);
        return x;
    }

    private void say(String s) { runOnUiThread(() -> log.append(s + "\n")); }
}
