package edu.comp1786.events;

import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import org.json.*;
import java.util.*;

/** Parameterised SQL, a unique event key and cascading session ownership. */
public final class EventStore extends SQLiteOpenHelper {
    public EventStore(Context context, boolean persistent) { this(context, persistent ? "events.db" : null); }
    public EventStore(Context context, String databaseName) { super(context, databaseName, null, 1); }
    @Override public void onConfigure(SQLiteDatabase db) { db.setForeignKeyConstraintsEnabled(true); }
    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE events(id TEXT PRIMARY KEY, name_key TEXT NOT NULL, date TEXT NOT NULL, payload TEXT NOT NULL, UNIQUE(name_key,date))");
        db.execSQL("CREATE TABLE sessions(id TEXT PRIMARY KEY, event_id TEXT NOT NULL REFERENCES events(id) ON DELETE CASCADE, payload TEXT NOT NULL)");
        db.execSQL("CREATE INDEX sessions_event ON sessions(event_id)");
        db.execSQL("CREATE TABLE metadata(key TEXT PRIMARY KEY,value TEXT NOT NULL)");
        db.execSQL("INSERT INTO metadata VALUES('source',?)", new Object[]{UUID.randomUUID().toString()});
        db.execSQL("INSERT INTO metadata VALUES('revision','0')");
    }
    @Override public void onUpgrade(SQLiteDatabase db,int from,int to) { throw new IllegalStateException("Migration required"); }
    private void changed(SQLiteDatabase db) { db.execSQL("UPDATE metadata SET value=CAST(value AS INTEGER)+1 WHERE key='revision'"); }
    public synchronized List<JSONObject> events() {
        List<JSONObject> result=new ArrayList<>();
        try(Cursor c=getReadableDatabase().rawQuery("SELECT payload FROM events ORDER BY date,name_key",null)) {
            while(c.moveToNext()) result.add(new JSONObject(c.getString(0)));
        } catch(JSONException e) { throw new IllegalStateException(e); }
        return result;
    }
    public synchronized List<JSONObject> sessions(String eventId) {
        List<JSONObject> result=new ArrayList<>();
        try(Cursor c=getReadableDatabase().rawQuery("SELECT payload FROM sessions WHERE event_id=?",new String[]{eventId})) {
            while(c.moveToNext()) result.add(new JSONObject(c.getString(0)));
        } catch(JSONException e) { throw new IllegalStateException(e); }
        result.sort(Comparator.comparing(s->s.optString("time")));
        return result;
    }
    public synchronized void save(JSONObject item,String eventId) {
        SQLiteDatabase db=getWritableDatabase(); db.beginTransaction();
        try {
            ContentValues values=new ContentValues(); values.put("id",item.optString("id")); values.put("payload",item.toString());
            String table=eventId==null?"events":"sessions";
            if(eventId==null) {
                values.put("name_key",item.optString("name").trim().toLowerCase(Locale.ROOT)); values.put("date",item.optString("date"));
            } else values.put("event_id",eventId);
            // UPDATE instead of REPLACE: REPLACE deletes the parent and would cascade its sessions.
            if(db.update(table,values,"id=?",new String[]{item.optString("id")})==0) db.insertOrThrow(table,null,values);
            changed(db); db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
    }
    public synchronized void delete(String id,boolean session) {
        SQLiteDatabase db=getWritableDatabase(); db.beginTransaction();
        try { db.delete(session?"sessions":"events","id=?",new String[]{id}); changed(db); db.setTransactionSuccessful(); }
        finally { db.endTransaction(); }
    }
    private String meta(String key) {
        try(Cursor c=getReadableDatabase().rawQuery("SELECT value FROM metadata WHERE key=?",new String[]{key})) { c.moveToFirst(); return c.getString(0); }
    }
    public synchronized String source() { return meta("source"); }
    public synchronized JSONObject snapshot() throws JSONException {
        JSONArray items=new JSONArray();
        for(JSONObject e:events()) { e.put("sessions",new JSONArray(sessions(e.optString("id")))); items.put(e); }
        return new JSONObject().put("revision",Long.parseLong(meta("revision"))).put("events",items);
    }
}
