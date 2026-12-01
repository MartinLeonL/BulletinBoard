package com.example.bulletinboard;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.fragment.app.Fragment;

import com.example.bulletinboard.models.Event;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase;
import org.osmdroid.tileprovider.tilesource.XYTileSource;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.CopyrightOverlay;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polygon;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MapScreen extends Fragment {

    private MapView map;
    private EditText etSearch;
    private ListenerRegistration eventsRegistration;
    private final Map<Marker, String> markerEventMap = new HashMap<>();
    private final List<Event> allEvents = new ArrayList<>();

    private MyLocationNewOverlay locationOverlay;
    private ActivityResultLauncher<String[]> locationPermissionLauncher;

    public MapScreen() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        locationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                result -> {
                    Boolean fineGranted = result.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false);
                    Boolean coarseGranted = result.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false);
                    if ((fineGranted != null && fineGranted) || (coarseGranted != null && coarseGranted)) {
                        enableUserLocation();
                    }
                }
        );
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_map_screen, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Configuration.getInstance().setUserAgentValue("UCFBulletinBoardApp/1.0 (Mobile App; contact: ucfbulletinboard@ucf.edu)");

        FloatingActionButton btnAddEvent = view.findViewById(R.id.btn_addEvent);
        FloatingActionButton btnFilter = view.findViewById(R.id.btn_filter);
        etSearch = view.findViewById(R.id.et_search);

        if (btnAddEvent != null) {
            btnAddEvent.setOnClickListener(v -> new AddEventPopup().show(getParentFragmentManager(), "AddEventPopup"));
        }

        if (btnFilter != null) {
            btnFilter.setOnClickListener(v -> new FilterPopup().show(getParentFragmentManager(), "FilterPopup"));
        }

        if (etSearch != null) {
            etSearch.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    renderMapPins();
                }

                @Override
                public void afterTextChanged(Editable s) {}
            });
        }

        map = view.findViewById(R.id.mapView);
        if (map != null) {
            OnlineTileSourceBase osmFrSource = new XYTileSource(
                    "OSMFR",
                    0, 19, 256, ".png",
                    new String[]{
                            "https://a.tile.openstreetmap.fr/osmfr/",
                            "https://b.tile.openstreetmap.fr/osmfr/",
                            "https://c.tile.openstreetmap.fr/osmfr/"
                    }
            );

            map.setTileSource(osmFrSource);
            map.setUseDataConnection(true);
            map.setMultiTouchControls(true);

            map.getOverlays().add(new CopyrightOverlay(requireContext()));
            map.getController().setZoom(16.0);
            map.getController().setCenter(new GeoPoint(28.6024, -81.2001));

            // User Location Overlay
            locationOverlay = new MyLocationNewOverlay(new GpsMyLocationProvider(requireContext()), map);
            map.getOverlays().add(locationOverlay);

            checkAndEnableLocation();
            loadEvents();
        }
    }

    public void refreshFilters() {
        renderMapPins();
    }

    private void checkAndEnableLocation() {
        if (getContext() == null) return;

        boolean finePerm = ContextCompat.checkSelfPermission(getContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean coarsePerm = ContextCompat.checkSelfPermission(getContext(), Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;

        if (finePerm || coarsePerm) {
            enableUserLocation();
        } else {
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    private void enableUserLocation() {
        if (locationOverlay != null && getContext() != null) {
            Bitmap blueDot = getBitmapFromVectorDrawable(requireContext(), R.drawable.ic_blue_dot, 22, 22);
            if (blueDot != null) {
                locationOverlay.setPersonIcon(blueDot);
                locationOverlay.setDirectionIcon(blueDot);
                locationOverlay.setPersonAnchor(0.5f, 0.5f);
                locationOverlay.setDirectionAnchor(0.5f, 0.5f);
            }

            locationOverlay.enableMyLocation();
        }
    }

    private Bitmap getBitmapFromVectorDrawable(Context context, int drawableId, int widthDp, int heightDp) {
        Drawable drawable = ContextCompat.getDrawable(context, drawableId);
        if (drawable == null) return null;

        DisplayMetrics metrics = context.getResources().getDisplayMetrics();
        int widthPx = Math.round(widthDp * metrics.density);
        int heightPx = Math.round(heightDp * metrics.density);

        Bitmap bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        drawable.setBounds(0, 0, canvas.getWidth(), canvas.getHeight());
        drawable.draw(canvas);
        return bitmap;
    }

    private void drawCampusGeofenceBoundary() {
        if (map == null || getContext() == null) return;

        Polygon campusPolygon = new Polygon(map);
        List<GeoPoint> pts = new ArrayList<>();
        pts.add(new GeoPoint(28.6130, -81.2130)); // NW
        pts.add(new GeoPoint(28.6130, -81.1880)); // NE
        pts.add(new GeoPoint(28.5900, -81.1880)); // SE
        pts.add(new GeoPoint(28.5900, -81.2130)); // SW
        pts.add(new GeoPoint(28.6130, -81.2130)); // Close loop

        campusPolygon.setPoints(pts);
        campusPolygon.getFillPaint().setColor(Color.parseColor("#12FFC904")); // Light translucent gold fill
        campusPolygon.getOutlinePaint().setColor(Color.parseColor("#FFC904")); // Solid bright yellow border line
        campusPolygon.getOutlinePaint().setStrokeWidth(6.0f);
        campusPolygon.setTitle("UCF Main Campus Event Geofence Area");

        map.getOverlays().add(campusPolygon);
    }

    private void addPin(double latitude, double longitude, String title, String snippet, String eventId, String category) {
        if (map == null || getContext() == null) return;

        Marker marker = new Marker(map);
        marker.setPosition(new GeoPoint(latitude, longitude));
        marker.setTitle(title != null ? title : "Event");
        marker.setSnippet(snippet != null ? snippet : "");
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);

        Drawable pinDrawable = getCategoryPinDrawable(requireContext(), category);
        if (pinDrawable != null) {
            marker.setIcon(pinDrawable);
        }

        if (eventId != null) {
            markerEventMap.put(marker, eventId);
        }

        marker.setOnMarkerClickListener((m, mapView) -> {
            String id = markerEventMap.get(m);
            if (id != null && !id.isEmpty()) {
                EventInfoPopup.newInstance(id).show(getParentFragmentManager(), "EventInfoPopup");
            } else {
                m.showInfoWindow();
            }
            return true;
        });

        map.getOverlays().add(marker);
    }

    private Drawable getCategoryPinDrawable(Context context, String category) {
        Drawable drawable = ContextCompat.getDrawable(context, R.drawable.ic_map_pin);
        if (drawable == null) return null;

        Drawable mutated = drawable.mutate();
        int color = getColorForCategory(category);
        DrawableCompat.setTint(mutated, color);
        return mutated;
    }

    private int getColorForCategory(String category) {
        if (category == null) return Color.parseColor("#616161");
        switch (category.toUpperCase()) {
            case "CLUB":
                return Color.parseColor("#8A2BE2");
            case "FOOD":
                return Color.parseColor("#D32F2F");
            case "SPORT":
                return Color.parseColor("#388E3C");
            case "SOCIAL":
                return Color.parseColor("#F57C00");
            case "STUDENT GOV":
                return Color.parseColor("#1976D2");
            default:
                return Color.parseColor("#616161");
        }
    }

    private void loadEvents() {
        eventsRegistration = FirebaseHelper.getDb().collection("events")
                .addSnapshotListener((result, error) -> {
                    if (error != null || result == null) return;

                    allEvents.clear();
                    for (DocumentSnapshot doc : result.getDocuments()) {
                        Event event = doc.toObject(Event.class);
                        if (event != null) {
                            event.setEventId(doc.getId());
                            allEvents.add(event);
                        }
                    }

                    renderMapPins();
                });
    }

    private void renderMapPins() {
        if (map == null || getContext() == null) return;

        map.getOverlays().clear();
        markerEventMap.clear();

        drawCampusGeofenceBoundary();

        map.getOverlays().add(new CopyrightOverlay(requireContext()));
        if (locationOverlay != null) {
            map.getOverlays().add(locationOverlay);
        }

        String searchQuery = etSearch != null ? etSearch.getText().toString().trim().toLowerCase() : "";
        long now = System.currentTimeMillis();
        Event singleMatch = null;
        int matchCount = 0;

        for (Event event : allEvents) {
            Boolean activeObj = event.isActive();
            boolean isActive = activeObj != null ? activeObj : true;

            Timestamp endTime = event.getEndTime();
            boolean notExpired = (endTime == null) || (endTime.toDate().getTime() >= (now - 300000));

            boolean matchesCategory = FilterManager.isCategoryActive(event.getCategory());

            boolean matchesSearch = searchQuery.isEmpty()
                    || (event.getName() != null && event.getName().toLowerCase().contains(searchQuery))
                    || (event.getPostedByName() != null && event.getPostedByName().toLowerCase().contains(searchQuery))
                    || (event.getLocationLabel() != null && event.getLocationLabel().toLowerCase().contains(searchQuery));

            if (isActive && notExpired && matchesCategory && matchesSearch) {
                String label = (event.getCategory() != null ? "[" + event.getCategory() + "] " : "")
                        + (event.getLocationLabel() != null ? event.getLocationLabel() : "");

                addPin(
                        event.getLatitude(),
                        event.getLongitude(),
                        event.getName(),
                        label,
                        event.getEventId(),
                        event.getCategory()
                );

                singleMatch = event;
                matchCount++;
            }
        }

        // If typing a specific search query returns exactly 1 matching event pin, center map on it
        if (!searchQuery.isEmpty() && matchCount == 1 && singleMatch != null) {
            map.getController().animateTo(new GeoPoint(singleMatch.getLatitude(), singleMatch.getLongitude()));
        }

        map.invalidate();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (map != null) {
            map.onResume();
        }
        enableUserLocation();
    }

    @Override
    public void onPause() {
        if (locationOverlay != null) {
            locationOverlay.disableMyLocation();
        }
        if (map != null) {
            map.onPause();
        }
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        if (eventsRegistration != null) {
            eventsRegistration.remove();
            eventsRegistration = null;
        }
        if (locationOverlay != null) {
            locationOverlay.disableMyLocation();
            locationOverlay = null;
        }
        markerEventMap.clear();
        allEvents.clear();
        if (map != null) {
            map.onDetach();
            map = null;
        }
        super.onDestroyView();
    }
}