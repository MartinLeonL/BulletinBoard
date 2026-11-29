package com.example.bulletinboard;

import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigationrail.NavigationRailView;

import org.osmdroid.config.Configuration;
import org.osmdroid.config.IConfigurationProvider;

import java.io.File;

public class MainActivity extends AppCompatActivity {

    private boolean isUpdatingBottomNav = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        configureOSMDroid();

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.cl_main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        setupNavSelectionListener();

        if (savedInstanceState == null) {
            Fragment initialFragment = new LoginScreen();
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fcv_fragmentContainer, initialFragment)
                    .commit();
            updateBottomNavForFragment(initialFragment);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.fcv_fragmentContainer);
        if (currentFragment != null) {
            updateBottomNavForFragment(currentFragment);
        }
    }

    private void setupNavSelectionListener() {
        View bnv = findViewById(R.id.bnv_bottomNavigation);
        if (bnv instanceof BottomNavigationView) {
            ((BottomNavigationView) bnv).setOnItemSelectedListener(item -> handleNavSelection(item.getItemId()));
        } else if (bnv instanceof NavigationRailView) {
            ((NavigationRailView) bnv).setOnItemSelectedListener(item -> handleNavSelection(item.getItemId()));
        }
    }

    private boolean handleNavSelection(int itemId) {
        if (isUpdatingBottomNav) {
            return true;
        }
        if (itemId == R.id.btn_events) {
            replaceFragment(new ListScreen());
            return true;
        } else if (itemId == R.id.btn_map) {
            replaceFragment(new MapScreen());
            return true;
        } else if (itemId == R.id.btn_account) {
            navigateToAccountScreen();
            return true;
        }
        return false;
    }

    public void navigateToAccountScreen() {
        String uid = FirebaseHelper.getCurrentUid();
        if (uid == null) {
            replaceFragment(new LoginScreen());
            return;
        }

        FirebaseHelper.getDb().collection("users").document(uid)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        String accountType = doc.getString("accountType");
                        if ("org".equalsIgnoreCase(accountType)) {
                            replaceFragment(new OrgAccountScreen());
                        } else {
                            replaceFragment(new StudentAccountScreen());
                        }
                    } else {
                        replaceFragment(new StudentAccountScreen());
                    }
                })
                .addOnFailureListener(e -> replaceFragment(new StudentAccountScreen()));
    }

    public void replaceFragment(Fragment fragment) {
        Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.fcv_fragmentContainer);
        if (currentFragment != null && currentFragment.getClass() == fragment.getClass()) {
            return;
        }

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fcv_fragmentContainer, fragment)
                .commit();

        updateBottomNavForFragment(fragment);
    }

    private void updateBottomNavForFragment(Fragment fragment) {
        View bnv = findViewById(R.id.bnv_bottomNavigation);
        if (bnv == null) return;

        if (fragment instanceof ListScreen
                || fragment instanceof MapScreen
                || fragment instanceof StudentAccountScreen
                || fragment instanceof OrgAccountScreen) {

            bnv.setVisibility(View.VISIBLE);

            isUpdatingBottomNav = true;
            int itemId = R.id.btn_events;
            if (fragment instanceof ListScreen) {
                itemId = R.id.btn_events;
            } else if (fragment instanceof MapScreen) {
                itemId = R.id.btn_map;
            } else {
                itemId = R.id.btn_account;
            }

            if (bnv instanceof BottomNavigationView) {
                ((BottomNavigationView) bnv).setSelectedItemId(itemId);
            } else if (bnv instanceof NavigationRailView) {
                ((NavigationRailView) bnv).setSelectedItemId(itemId);
            }
            isUpdatingBottomNav = false;

        } else {
            bnv.setVisibility(View.GONE);
        }
    }

    private void configureOSMDroid() {
        IConfigurationProvider config = Configuration.getInstance();

        config.load(
                getApplicationContext(),
                getSharedPreferences("osmdroid", MODE_PRIVATE)
        );

        config.setUserAgentValue("com.example.bulletinboard/1.0 (contact: ucfbulletinboard@ucf.edu)");

        File basePath = new File(getFilesDir(), "osmdroid");
        File tileCache = new File(basePath, "tiles");

        if (!basePath.exists()) {
            basePath.mkdirs();
        }
        if (!tileCache.exists()) {
            tileCache.mkdirs();
        }

        config.setOsmdroidBasePath(basePath);
        config.setOsmdroidTileCache(tileCache);

        config.setTileFileSystemCacheMaxBytes(100L * 1024 * 1024);
        config.setTileFileSystemCacheTrimBytes(80L * 1024 * 1024);

        config.setTileDownloadThreads((short) 2);
        config.setTileDownloadMaxQueueSize((short) 40);

        config.setDebugMode(false);
        config.setDebugMapTileDownloader(false);
    }
}