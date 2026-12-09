package io.github.jo1hus.shopledger;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.io.IOException;
import java.io.Writer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

final class LedgerDb extends SQLiteOpenHelper {
    static final class Item {
        final long id;
        final String name;
        final int stock;
        final long price;

        Item(Cursor row) {
            id = row.getLong(0);
            name = row.getString(1);
            stock = row.getInt(2);
            price = row.getLong(3);
        }
    }

    static final class Sale {
        final String name;
        final int quantity;
        final long price;
        final long timestamp;

        Sale(Cursor row) {
            name = row.getString(0);
            quantity = row.getInt(1);
            price = row.getLong(2);
            timestamp = row.getLong(3);
        }

        long total() {
            return price * quantity;
        }
    }

    LedgerDb(Context context) {
        super(context, "shop-ledger.db", null, 1);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE items(id INTEGER PRIMARY KEY, name TEXT NOT NULL,"
                + " stock INTEGER NOT NULL CHECK(stock BETWEEN 0 AND 1000000),"
                + " price INTEGER NOT NULL CHECK(price >= 0))");
        db.execSQL("CREATE TABLE sales(id INTEGER PRIMARY KEY, item_name TEXT NOT NULL,"
                + " quantity INTEGER NOT NULL CHECK(quantity > 0),"
                + " unit_price INTEGER NOT NULL CHECK(unit_price >= 0), sold_at INTEGER NOT NULL)");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        throw new IllegalStateException("No migration exists for this database version.");
    }

    List<Item> items() {
        List<Item> result = new ArrayList<>();
        try (Cursor rows = getReadableDatabase().rawQuery(
                "SELECT id, name, stock, price FROM items ORDER BY name COLLATE NOCASE, id", null)) {
            while (rows.moveToNext()) result.add(new Item(rows));
        }
        return result;
    }

    List<Sale> recentSales() {
        List<Sale> result = new ArrayList<>();
        try (Cursor rows = sales(" LIMIT 100")) {
            while (rows.moveToNext()) result.add(new Sale(rows));
        }
        return result;
    }

    private Cursor sales(String limit) {
        return getReadableDatabase().rawQuery(
                "SELECT item_name, quantity, unit_price, sold_at FROM sales ORDER BY id DESC" + limit, null);
    }

    private static Item item(SQLiteDatabase db, long id) {
        try (Cursor row = db.rawQuery("SELECT id, name, stock, price FROM items WHERE id = ?",
                new String[]{Long.toString(id)})) {
            if (!row.moveToFirst()) throw new IllegalArgumentException("Product is unavailable.");
            return new Item(row);
        }
    }

    void save(Long id, String name, long price, int stock) {
        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("price", price);
        SQLiteDatabase db = getWritableDatabase();
        if (id == null) {
            values.put("stock", stock);
            db.insertOrThrow("items", null, values);
        } else if (db.update("items", values, "id = ?", new String[]{id.toString()}) != 1) {
            throw new IllegalArgumentException("Product is unavailable.");
        }
    }

    private static void setStock(SQLiteDatabase db, long id, int stock) {
        ContentValues values = new ContentValues();
        values.put("stock", stock);
        db.update("items", values, "id = ?", new String[]{Long.toString(id)});
    }

    void restock(long id, int quantity) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            setStock(db, id, LedgerRules.restocked(item(db, id).stock, quantity));
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    void sell(long id, int quantity) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            Item item = item(db, id);
            setStock(db, id, LedgerRules.remaining(item.stock, quantity));
            ContentValues sale = new ContentValues();
            sale.put("item_name", item.name);
            sale.put("quantity", quantity);
            sale.put("unit_price", item.price);
            sale.put("sold_at", System.currentTimeMillis());
            db.insertOrThrow("sales", null, sale);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    void export(Writer output) throws IOException {
        output.write("sold_at_utc,product,quantity,unit_price_bdt,total_bdt\r\n");
        try (Cursor rows = sales("")) {
            while (rows.moveToNext()) {
                Sale sale = new Sale(rows);
                output.write(Instant.ofEpochMilli(sale.timestamp) + "," + LedgerRules.csvText(sale.name)
                        + "," + sale.quantity + "," + LedgerRules.decimal(sale.price) + ","
                        + LedgerRules.decimal(sale.total()) + "\r\n");
            }
        }
    }
}
