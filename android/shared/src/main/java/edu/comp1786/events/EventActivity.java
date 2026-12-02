package edu.comp1786.events;

import android.app.*;
import android.os.Bundle;
import android.content.*;
import android.database.sqlite.SQLiteConstraintException;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.*;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;

/** Shared progression: basic memory list, persistent CRUD, then the complete admin. */
public class EventActivity extends Activity {
    private EventStore store;
    private LinearLayout page,results;
    private EditText query,date,organiser;
    private boolean uploading=false;
    private final ExecutorService executor=Executors.newSingleThreadExecutor();
    private static final String[] TYPES={"Conference","Workshop","Seminar","Social","Other"};
    private static final String[] STATES={"Upcoming","Completed","Cancelled"};
    private static final String[] SESSION_TYPES={"Workshop","Presentation","Panel Discussion","Networking","Keynote","Others"};
    protected int level() { return getIntent().getIntExtra("unused",4); }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        store=new EventStore(this,level()>=3); home();
    }
    private int dp(int n) { return Math.round(n*getResources().getDisplayMetrics().density); }
    private LinearLayout vertical() { LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); return box; }
    private void screen(String title) {
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); page=vertical(); page.setPadding(dp(20),dp(20),dp(20),dp(28));
        page.setBackgroundColor(Color.rgb(245,247,252)); scroll.addView(page); setContentView(scroll); heading(page,title);
    }
    private void heading(LinearLayout target,String text) { TextView view=label(target,text); view.setTextSize(25); view.setTypeface(null,Typeface.BOLD); view.setPadding(0,dp(8),0,dp(12)); }
    private TextView label(LinearLayout target,String text) { TextView v=new TextView(this); v.setText(text); v.setTextSize(16); v.setTextColor(Color.rgb(23,39,64)); v.setPadding(0,dp(5),0,dp(5)); target.addView(v); return v; }
    private Button button(LinearLayout target,String text,Runnable action) { Button b=new Button(this); b.setText(text); b.setAllCaps(false); b.setMinHeight(dp(48)); target.addView(b,new LinearLayout.LayoutParams(-1,-2)); b.setOnClickListener(v->action.run()); return b; }
    private EditText input(LinearLayout target,String caption,String value) {
        label(target,caption); EditText v=new EditText(this); v.setSingleLine(true); v.setText(value); v.setContentDescription(caption); v.setMinHeight(dp(48)); target.addView(v,new LinearLayout.LayoutParams(-1,-2)); return v;
    }
    private Spinner choice(LinearLayout target,String caption,String[] values,String selected) {
        label(target,caption); Spinner spinner=new Spinner(this); ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,values); spinner.setAdapter(adapter); spinner.setMinimumHeight(dp(48)); target.addView(spinner);
        for(int i=0;i<values.length;i++) if(values[i].equals(selected)) spinner.setSelection(i); return spinner;
    }
    private void message(String text) { new AlertDialog.Builder(this).setMessage(text).setPositiveButton("OK",null).show(); }
    private void home() {
        screen(level()==4?"Event Manager Admin":"Event Manager Exercise "+(level()==2?"2":"3"));
        label(page,level()==2?"Events are kept in memory for this exercise.":"Your events are saved on this device.");
        button(page,"+ Add event",()->editEvent(null));
        if(level()==4) { button(page,"Upload all events",this::sync); button(page,"Cloud settings",this::settings); }
        query=input(page,level()==4?"Search name or description":"Search event name","");
        if(level()==4) {
            date=input(page,"Filter date DD/MM/YYYY (optional)",""); date.setInputType(InputType.TYPE_CLASS_DATETIME);
            organiser=input(page,"Filter organiser (optional)","");
        } else { date=null; organiser=null; }
        results=vertical(); page.addView(results);
        TextWatcher watcher=new TextWatcher() { public void beforeTextChanged(CharSequence s,int a,int c,int f){} public void onTextChanged(CharSequence s,int st,int before,int count){refresh();} public void afterTextChanged(Editable e){} };
        query.addTextChangedListener(watcher); if(date!=null) date.addTextChangedListener(watcher); if(organiser!=null) organiser.addTextChangedListener(watcher); refresh();
    }
    private void refresh() {
        results.removeAllViews(); String q=query.getText().toString().trim().toLowerCase(Locale.ROOT), iso="";
        if(date!=null && !date.getText().toString().trim().isEmpty()) {
            try { iso=Validation.isoDate(date.getText().toString().trim()); date.setError(null); }
            catch(Exception e) { date.setError("Use a valid DD/MM/YYYY date"); label(results,"Enter a complete valid date to filter."); return; }
        }
        int count=0;
        for(JSONObject event:store.events()) {
            String hay=event.optString("name")+(level()==4?" "+event.optString("description"):"");
            if(!hay.toLowerCase(Locale.ROOT).contains(q) || (!iso.isEmpty()&&!iso.equals(event.optString("date")))) continue;
            if(organiser!=null && !event.optString("organiser").toLowerCase(Locale.ROOT).contains(organiser.getText().toString().trim().toLowerCase(Locale.ROOT))) continue;
            count++; LinearLayout card=vertical(); card.setPadding(dp(12),dp(8),dp(12),dp(12)); results.addView(card);
            label(card,event.optString("name")+" • "+Validation.displayDate(event.optString("date")));
            label(card,event.optString("location")+" | "+event.optString("organiser")+" | "+event.optString("type"));
            if(level()>=3) label(card,event.optString("status"));
            if(level()==4) label(card,store.sessions(event.optString("id")).size()+" sessions");
            button(card,"View details",()->detail(event));
        }
        if(count==0) label(results,"No events found. Add an event or change your search.");
    }
    private void detail(JSONObject event) {
        screen(event.optString("name")); label(page,eventText(event));
        button(page,"Back to events",this::home);
        if(level()>=3) {
            button(page,"Edit event",()->editEvent(event));
            button(page,"Delete event",()->new AlertDialog.Builder(this).setTitle("Delete event?").setMessage("The event and all its sessions will be deleted. Upload again to remove it from the cloud.").setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->{store.delete(event.optString("id"),false);home();}).show());
        }
        if(level()!=4) return;
        button(page,"Export schedule",()->export(event)); button(page,"+ Add session",()->editSession(event,null));
        EditText search=input(page,"Search sessions by name or description",""); LinearLayout list=vertical(); page.addView(list);
        Runnable render=()->{
            list.removeAllViews(); List<JSONObject> sessions=store.sessions(event.optString("id")); label(list,"Total sessions: "+sessions.size()); int count=0;
            for(JSONObject session:sessions) {
                String needle=search.getText().toString().trim().toLowerCase(Locale.ROOT);
                if(!(session.optString("name")+" "+session.optString("description")).toLowerCase(Locale.ROOT).contains(needle))continue;
                count++; label(list,sessionText(session)); button(list,"Edit "+session.optString("name"),()->editSession(event,session));
                button(list,"Delete "+session.optString("name"),()->new AlertDialog.Builder(this).setMessage("Delete this session?").setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->{store.delete(session.optString("id"),true);detail(event);}).show());
            }
            if(count==0) label(list,"No matching sessions.");
        };
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){} public void onTextChanged(CharSequence s,int st,int b,int c){render.run();} public void afterTextChanged(Editable e){}}); render.run();
    }
    private String eventText(JSONObject e) {
        String result="Date: "+Validation.displayDate(e.optString("date"))+"\nLocation: "+e.optString("location")+"\nOrganiser: "+e.optString("organiser")+"\nType: "+e.optString("type");
        if(level()>=3)result+="\nStatus: "+e.optString("status");
        if(level()==4)result+="\nDescription: "+e.optString("description")+"\nEmail: "+e.optString("email")+"\nPhone: "+e.optString("phone"); return result;
    }
    private String sessionText(JSONObject s) { return s.optString("time")+"  "+s.optString("name")+"\n"+s.optString("type")+" | "+s.optString("speaker")+" | "+s.optString("room")+"\n"+s.optString("description")+"\nID: "+s.optString("id"); }
    private void datePicker(EditText field) {
        field.setFocusable(false); field.setOnClickListener(v->{LocalDate now=LocalDate.now(); try{now=LocalDate.parse(Validation.isoDate(field.getText().toString()));}catch(Exception ignored){}
            new DatePickerDialog(this,(view,y,m,d)->field.setText(String.format(Locale.ROOT,"%02d/%02d/%04d",d,m+1,y)),now.getYear(),now.getMonthValue()-1,now.getDayOfMonth()).show();});
    }
    private boolean required(EditText field,String caption) { if(field.getText().toString().trim().isEmpty()) {field.setError("Please enter "+caption);field.requestFocus();return false;} return true; }
    private void editEvent(JSONObject original) {
        JSONObject e=original==null?new JSONObject():original; screen(original==null?"Add event":"Edit event"); label(page,"Fields marked * are required.");
        EditText name=input(page,"Event name *",e.optString("name"));
        EditText when=input(page,"Date DD/MM/YYYY *",e.has("date")?Validation.displayDate(e.optString("date")):"");datePicker(when);
        EditText location=input(page,"Location *",e.optString("location")); EditText org=input(page,"Organiser *",e.optString("organiser"));
        Spinner type=choice(page,"Event type *",TYPES,e.optString("type","Conference"));
        Spinner status=level()>=3?choice(page,"Event status *",STATES,e.optString("status","Upcoming")):null;
        EditText description=level()==4?input(page,"Description (optional)",e.optString("description")):null;
        if(description!=null){description.setSingleLine(false);description.setMinLines(3);}
        EditText email=level()==4?input(page,"Contact email (optional)",e.optString("email")):null;
        EditText phone=level()==4?input(page,"Contact phone (optional)",e.optString("phone")):null;
        if(email!=null)email.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        if(phone!=null)phone.setInputType(InputType.TYPE_CLASS_PHONE);
        button(page,"Review details",()->{
            for(EditText field:new EditText[]{name,when,location,org,email,phone})if(field!=null)field.setError(null);
            if(!required(name,"the event name")||!required(when,"the event date")||!required(location,"the location")||!required(org,"the organiser"))return;
            String iso;try{iso=Validation.isoDate(when.getText().toString().trim());}catch(Exception error){when.setError("Use a valid DD/MM/YYYY date");return;}
            if(email!=null&&!email.getText().toString().trim().isEmpty()&&!android.util.Patterns.EMAIL_ADDRESS.matcher(email.getText().toString().trim()).matches()){email.setError("Enter a valid email address");return;}
            if(phone!=null&&!phone.getText().toString().trim().isEmpty()&&!Validation.phone(phone.getText().toString().trim())){phone.setError("Enter a valid phone number with 7 to 15 digits");return;}
            try {
                JSONObject edited=new JSONObject().put("id",e.optString("id",UUID.randomUUID().toString())).put("name",name.getText().toString().trim()).put("date",iso).put("location",location.getText().toString().trim()).put("organiser",org.getText().toString().trim()).put("type",type.getSelectedItem()).put("status",status==null?"Upcoming":status.getSelectedItem()).put("description",description==null?"":description.getText().toString().trim()).put("email",email==null?"":email.getText().toString().trim()).put("phone",phone==null?"":phone.getText().toString().trim());
                for(JSONObject existing:store.events())if(!existing.optString("id").equals(edited.optString("id"))&&existing.optString("name").equalsIgnoreCase(edited.optString("name"))&&existing.optString("date").equals(iso)){name.setError("An event with this name and date already exists");return;}
                new AlertDialog.Builder(this).setTitle("Confirm event").setMessage(eventText(edited)).setNegativeButton("Back to edit",null).setPositiveButton("Save",(d,w)->{try{store.save(edited,null);detail(edited);}catch(SQLiteConstraintException error){message("This event already exists. Change the name or date.");}}).show();
            } catch(JSONException error){message("Could not prepare event: "+error.getMessage());}
        });
        button(page,"Cancel",()->{if(original==null)home();else detail(original);});
    }
    private void editSession(JSONObject event,JSONObject original) {
        JSONObject s=original==null?new JSONObject():original; screen(original==null?"Add session":"Edit session");
        label(page,"Event: "+event.optString("name")+". Session ID is generated automatically.");
        EditText name=input(page,"Session name *",s.optString("name")); EditText time=input(page,"Time HH:mm *",s.optString("time","09:00"));time.setFocusable(false);
        time.setOnClickListener(v->{LocalTime current=LocalTime.parse(time.getText().toString());new TimePickerDialog(this,(view,h,m)->time.setText(String.format(Locale.ROOT,"%02d:%02d",h,m)),current.getHour(),current.getMinute(),true).show();});
        EditText speaker=input(page,"Speaker (optional)",s.optString("speaker"));EditText room=input(page,"Room (optional)",s.optString("room"));
        Spinner type=choice(page,"Session type *",SESSION_TYPES,s.optString("type","Workshop"));EditText description=input(page,"Description (optional)",s.optString("description"));description.setSingleLine(false);description.setMinLines(3);
        button(page,"Save session",()->{
            if(!required(name,"the session name")||!Validation.time(time.getText().toString())){time.setError("Use HH:mm");return;}
            try {JSONObject edited=new JSONObject().put("id",s.optString("id",UUID.randomUUID().toString())).put("name",name.getText().toString().trim()).put("time",time.getText().toString()).put("speaker",speaker.getText().toString().trim()).put("room",room.getText().toString().trim()).put("type",type.getSelectedItem()).put("description",description.getText().toString().trim());store.save(edited,event.optString("id"));detail(event);}
            catch(JSONException error){message(error.getMessage());}
        });button(page,"Cancel",()->detail(event));
    }
    private void settings() {
        screen("Cloud settings"); label(page,"Firebase uploads use your administrator email and password. The password is requested for each upload and is never saved. Event contact details are stored privately.");
        EditText url=input(page,"Server address",getPreferences(0).getString("url",FirebaseConfig.DATABASE_URL));
        android.content.SharedPreferences firebase=getSharedPreferences("firebase",MODE_PRIVATE);
        EditText email=input(page,"Firebase admin email",firebase.getString("email",FirebaseConfig.ADMIN_EMAIL));email.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText key=input(page,"Firebase Web API key",firebase.getString("apiKey",FirebaseConfig.API_KEY));
        button(page,"Use coursework Firebase",()->{url.setText(FirebaseConfig.DATABASE_URL);email.setText(FirebaseConfig.ADMIN_EMAIL);key.setText(FirebaseConfig.API_KEY);});
        button(page,"Save server address",()->{getPreferences(0).edit().putString("url",url.getText().toString().trim()).apply();firebase.edit().putString("email",email.getText().toString().trim()).putString("apiKey",key.getText().toString().trim()).apply();home();});button(page,"Cancel",this::home);
    }
    private void sync() {
        if(uploading){message("An upload is already running.");return;}
        boolean firebase=FirebaseConfig.isDatabase(getPreferences(0).getString("url",FirebaseConfig.DATABASE_URL));
        EditText token=new EditText(this);token.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);token.setHint(firebase?"Firebase admin password":"Admin token");token.setContentDescription(firebase?"Firebase admin password":"Admin token");
        new AlertDialog.Builder(this).setTitle("Upload all events and sessions").setMessage("This replaces this device's cloud snapshot, including deletions. Other devices are preserved.").setView(token).setNegativeButton("Cancel",null).setPositiveButton("Upload",(d,w)->{
            String secret=token.getText().toString();if(secret.isEmpty()){message(firebase?"Enter your Firebase admin password.":"Enter the server admin token.");return;}
            try {
                JSONObject snapshot=store.snapshot();String source=store.source();String url=getPreferences(0).getString("url",FirebaseConfig.DATABASE_URL);uploading=true;Toast.makeText(this,"Uploading snapshot…",Toast.LENGTH_SHORT).show();
                executor.execute(()->{String outcome;try{CloudSync.upload(this,url,secret,source,snapshot);outcome="Uploaded revision "+snapshot.optLong("revision")+". Upload again if you edited data during this upload.";}catch(Exception error){outcome=error.getMessage();}String result=outcome;runOnUiThread(()->{uploading=false;if(!isFinishing()&&!isDestroyed())message(result);});});
            }catch(JSONException error){message(error.getMessage());}
        }).show();
    }
    private void export(JSONObject event) {
        StringBuilder schedule=new StringBuilder(event.optString("name")).append('\n').append(eventText(event)).append("\n\nSchedule\n");
        for(JSONObject session:store.sessions(event.optString("id")))schedule.append(sessionText(session)).append("\n\n");
        Intent send=new Intent(Intent.ACTION_SEND);send.setType("text/plain");send.putExtra(Intent.EXTRA_SUBJECT,event.optString("name")+" schedule");send.putExtra(Intent.EXTRA_TEXT,schedule.toString());startActivity(Intent.createChooser(send,"Export event schedule"));
    }
    @Override public void onBackPressed(){home();}
    @Override protected void onDestroy(){super.onDestroy();executor.shutdown();store.close();}
}
