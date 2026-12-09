package io.github.jo1hus.shopledger;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.util.Date;
import java.util.List;

public final class ShopLedgerActivity extends Activity {
    private static final int INK = 0xff132438;
    private static final int MUTED = 0xff47586a;
    private static final int SURFACE = 0xfff3f7f7;
    private static final int MINT = 0xffb8f1d8;
    private static final int NUMBER = InputType.TYPE_CLASS_NUMBER;
    private static final int EXPORT = 101;
    private LedgerDb db;
    private LinearLayout body;
    private boolean salesView;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        db = new LedgerDb(getApplicationContext());
        salesView = state != null && state.getBoolean("salesView");
        getWindow().setStatusBarColor(SURFACE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        render();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putBoolean("salesView", salesView);
        super.onSaveInstanceState(state);
    }

    @Override protected void onDestroy() {
        db.close();
        super.onDestroy();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable background(int color) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(16));
        return shape;
    }

    private LinearLayout column() {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    private LinearLayout row() {
        return new LinearLayout(this);
    }

    private TextView label(String text, int size, int color, boolean bold) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextSize(size);
        label.setTextColor(color);
        if (bold) label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return label;
    }

    private void card(LinearLayout card, int color) {
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.setBackground(background(color));
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(-1, -2);
        position.bottomMargin = dp(10);
        body.addView(card, position);
    }

    private Button button(String title, Runnable action) {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText(title);
        button.setMinHeight(dp(48));
        button.setTextColor(INK);
        button.setOnClickListener(view -> action.run());
        return button;
    }

    private void equalButton(LinearLayout row, Button button) {
        row.addView(button, new LinearLayout.LayoutParams(0, -2, 1));
    }

    private static String money(long paisa) {
        return "৳" + LedgerRules.decimal(paisa);
    }

    private void render() {
        LinearLayout screen = column();
        screen.setBackgroundColor(SURFACE);
        LinearLayout header = column();
        header.setPadding(dp(18), dp(14), dp(18), dp(4));
        header.addView(label("Shop Ledger", 30, INK, true));
        LinearLayout nav = row();
        Button inventory = button("Inventory", () -> switchView(false));
        Button sales = button("Sales", () -> switchView(true));
        Button selected = salesView ? sales : inventory;
        selected.setBackground(background(MINT));
        selected.setSelected(true);
        equalButton(nav, inventory);
        equalButton(nav, sales);
        header.addView(nav);
        screen.addView(header);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        body = column();
        body.setPadding(dp(18), dp(10), dp(18), dp(18));
        scroll.addView(body);
        screen.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(screen);
        if (salesView) renderSales();
        else renderInventory();
    }

    private void switchView(boolean sales) {
        salesView = sales;
        render();
    }

    private void renderInventory() {
        List<LedgerDb.Item> items = db.items();
        long low = 0;
        for (LedgerDb.Item item : items) if (item.stock <= 5) low++;
        LinearLayout summary = column();
        summary.addView(label(items.size() + " products", 22, INK, true));
        summary.addView(label(low + " with 5 units or fewer", 14, MUTED, false));
        summary.addView(button("Add product", () -> product(null)));
        card(summary, MINT);

        if (items.isEmpty()) {
            body.addView(label("Add a product to start tracking stock and sales.", 16, MUTED, false));
        }
        for (LedgerDb.Item item : items) {
            LinearLayout entry = column();
            entry.addView(label(item.name, 18, INK, true));
            entry.addView(label(item.stock + " in stock  ·  " + money(item.price) + " each", 14, MUTED, false));
            LinearLayout actions = row();
            equalButton(actions, button("Edit", () -> product(item)));
            equalButton(actions, button("Restock", () -> stock(item, false)));
            Button sell = button("Sell", () -> stock(item, true));
            sell.setEnabled(item.stock > 0);
            equalButton(actions, sell);
            entry.addView(actions);
            card(entry, 0xffffffff);
        }
    }

    private void renderSales() {
        List<LedgerDb.Sale> sales = db.recentSales();
        LinearLayout summary = column();
        summary.addView(label("Sales history", 22, INK, true));
        summary.addView(label("Shows up to 100 recent sales. CSV includes every sale.", 14, MUTED, false));
        summary.addView(button("Export sales CSV", this::chooseExport));
        card(summary, MINT);
        if (sales.isEmpty()) body.addView(label("Recorded sales will appear here.", 16, MUTED, false));
        DateFormat format = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
        for (LedgerDb.Sale sale : sales) {
            LinearLayout entry = column();
            entry.addView(label(sale.name, 18, INK, true));
            entry.addView(label(sale.quantity + " × " + money(sale.price) + "  ·  " + money(sale.total()), 15, INK, false));
            entry.addView(label(format.format(new Date(sale.timestamp)), 13, MUTED, false));
            card(entry, 0xffffffff);
        }
    }

    private EditText field(LinearLayout form, String title, String value, int type) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setInputType(type);
        input.setText(value);
        input.setHint(title);
        input.setId(View.generateViewId());
        TextView heading = label(title, 14, MUTED, true);
        heading.setLabelFor(input.getId());
        form.addView(heading);
        form.addView(input);
        return input;
    }

    private void product(LedgerDb.Item item) {
        LinearLayout form = column();
        EditText name = field(form, "Product name", item == null ? "" : item.name,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        EditText price = field(form, "Selling price (BDT)", item == null ? "" : LedgerRules.decimal(item.price),
                NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText opening = item == null ? field(form, "Opening stock", "0", NUMBER) : null;
        dialog(item == null ? "Add product" : "Edit product", "Save", form, () -> {
            db.save(item == null ? null : item.id, LedgerRules.name(name.getText().toString()),
                    LedgerRules.price(price.getText().toString()),
                    opening == null ? 0 : LedgerRules.quantity(opening.getText().toString(), true));
        });
    }

    private void stock(LedgerDb.Item item, boolean selling) {
        LinearLayout form = column();
        form.addView(label(item.name + "  ·  " + item.stock + " in stock", 16, INK, true));
        EditText quantity = field(form, "Quantity", "1", NUMBER);
        dialog(selling ? "Record sale" : "Restock product", selling ? "Record sale" : "Add stock", form, () -> {
            int units = LedgerRules.quantity(quantity.getText().toString(), false);
            if (selling) db.sell(item.id, units);
            else db.restock(item.id, units);
        });
    }

    private void dialog(String title, String action, LinearLayout form, Runnable save) {
        form.setPadding(dp(20), dp(8), dp(20), dp(8));
        TextView error = label("", 14, 0xffa12329, false);
        error.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        form.addView(error);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(form);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(title).setView(scroll).setNegativeButton("Cancel", null)
                .setPositiveButton(action, null).create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    try {
                        save.run();
                        dialog.dismiss();
                        render();
                        Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show();
                    } catch (IllegalArgumentException problem) {
                        error.setText(problem.getMessage());
                    } catch (android.database.SQLException problem) {
                        error.setText("Could not save. Check the available device storage.");
                    }
                }));
        dialog.show();
    }

    private void chooseExport() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/csv");
        intent.putExtra(Intent.EXTRA_TITLE, "shop-ledger-sales.csv");
        try {
            startActivityForResult(intent, EXPORT);
        } catch (android.content.ActivityNotFoundException missingPicker) {
            Toast.makeText(this, "No file picker is available.", Toast.LENGTH_LONG).show();
        }
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (code != EXPORT || result != RESULT_OK || data == null || data.getData() == null) return;
        Uri destination = data.getData();
        new Thread(() -> {
            String message;
            try (LedgerDb exportDb = new LedgerDb(getApplicationContext())) {
                OutputStream stream = getContentResolver().openOutputStream(destination);
                if (stream == null) throw new IOException("No destination");
                try (OutputStreamWriter output = new OutputStreamWriter(stream, StandardCharsets.UTF_8)) {
                    exportDb.export(output);
                }
                message = "Sales CSV exported.";
            } catch (IOException | RuntimeException problem) {
                message = "Could not export sales CSV.";
            }
            String response = message;
            runOnUiThread(() -> Toast.makeText(this, response, Toast.LENGTH_LONG).show());
        }, "sales-export").start();
    }
}
