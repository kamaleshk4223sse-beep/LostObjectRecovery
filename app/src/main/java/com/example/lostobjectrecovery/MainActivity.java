package com.example.lostobjectrecovery;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Typeface;
import android.widget.*;
import org.json.JSONObject;
import org.json.JSONArray;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    // Emulator address. For a real phone, use your computer's local Wi-Fi IP.
    private static final String BASE_URL = "http://10.0.2.2:3000";
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private EditText title, description, location;
    private Spinner kind;
    private TextView status, matches;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(28, 28, 28, 28);
        page.setBackgroundColor(0xFFF5F7FB);

        TextView heading = new TextView(this);
        heading.setText("LostObjectRecovery");
        heading.setTextSize(26);
        heading.setTypeface(null, Typeface.BOLD);
        heading.setTextColor(0xFF14213D);
        page.addView(heading);

        TextView intro = new TextView(this);
        intro.setText("Report a lost or found item and check possible matches.");
        intro.setTextSize(15);
        intro.setPadding(0, 8, 0, 18);
        page.addView(intro);

        kind = new Spinner(this);
        kind.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"Lost item", "Found item"}));
        label(page, "Report type"); page.addView(kind);
        title = input(page, "Item name", "e.g. Black water bottle");
        description = input(page, "Description", "Colour, brand and distinguishing details");
        location = input(page, "Location", "Where was it lost or found?");

        Button submit = new Button(this);
        submit.setText("Submit report and find matches");
        page.addView(submit);
        status = new TextView(this); status.setPadding(0, 16, 0, 8); page.addView(status);
        TextView matchHeading = new TextView(this);
        matchHeading.setText("Possible matches"); matchHeading.setTextSize(20);
        matchHeading.setTypeface(null, Typeface.BOLD); page.addView(matchHeading);
        matches = new TextView(this); matches.setText("No search performed yet."); page.addView(matches);
        setContentView(page);

        submit.setOnClickListener(v -> submit());
        executor.execute(() -> {
            String r = call("GET", "/health", null);
            runOnUiThread(() -> status.setText(r == null
                    ? "Backend not connected. Start the Backend server."
                    : "Backend connected."));
        });
    }

    private void label(LinearLayout p, String text) {
        TextView t = new TextView(this); t.setText(text); t.setTypeface(null, Typeface.BOLD);
        t.setPadding(0, 12, 0, 4); p.addView(t);
    }
    private EditText input(LinearLayout p, String name, String hint) {
        label(p, name); EditText e = new EditText(this); e.setHint(hint); p.addView(e); return e;
    }

    private void submit() {
        String t = title.getText().toString().trim();
        String d = description.getText().toString().trim();
        String l = location.getText().toString().trim();
        if (t.isEmpty() || d.isEmpty() || l.isEmpty()) {
            Toast.makeText(this, "Enter item name, description and location.", Toast.LENGTH_LONG).show();
            return;
        }
        String type = kind.getSelectedItemPosition() == 0 ? "lost" : "found";
        status.setText("Submitting...");
        executor.execute(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("type", type); body.put("title", t);
                body.put("description", d); body.put("location", l);
                String response = call("POST", "/api/reports", body.toString());
                JSONObject created = new JSONObject(response == null ? "{}" : response);
                String id = created.optString("id", "");
                String found = id.isEmpty() ? null : call("GET", "/api/reports/" + id + "/matches", null);
                String display = "No possible matches yet.";
                if (found != null) {
                    JSONArray arr = new JSONObject(found).optJSONArray("matches");
                    if (arr != null && arr.length() > 0) {
                        StringBuilder b = new StringBuilder();
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject m = arr.getJSONObject(i);
                            b.append("• ").append(m.optString("title"))
                             .append("\\nLocation: ").append(m.optString("location"))
                             .append("\\nSimilarity: ").append(m.optInt("score")).append("%\\n\\n");
                        }
                        display = b.toString();
                    }
                }
                final String result = display;
                runOnUiThread(() -> {
                    status.setText(id.isEmpty() ? "Submission failed. Check backend." : "Report submitted.");
                    matches.setText(result);
                });
            } catch (Exception ex) {
                runOnUiThread(() -> status.setText("Error: " + ex.getMessage()));
            }
        });
    }

    private String call(String method, String path, String body) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(BASE_URL + path).openConnection();
            c.setRequestMethod(method); c.setConnectTimeout(5000); c.setReadTimeout(5000);
            if (body != null) {
                c.setDoOutput(true); c.setRequestProperty("Content-Type", "application/json");
                try (OutputStream out = c.getOutputStream()) {
                    out.write(body.getBytes(StandardCharsets.UTF_8));
                }
            }
            InputStream in = c.getResponseCode() < 400 ? c.getInputStream() : c.getErrorStream();
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buf = new byte[1024]; int n;
            while ((n = in.read(buf)) != -1) bytes.write(buf, 0, n);
            return bytes.toString("UTF-8");
        } catch (Exception e) { return null; }
        finally { if (c != null) c.disconnect(); }
    }
    @Override protected void onDestroy() { super.onDestroy(); executor.shutdown(); }
}
