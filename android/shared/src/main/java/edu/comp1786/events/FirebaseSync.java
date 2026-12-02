package edu.comp1786.events;

import android.content.Context;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Authenticated, atomic multi-location Firebase upload. No service-account key in the APK. */
public final class FirebaseSync {
    private FirebaseSync() { }
    private static final class Response {
        int status;String body;
        Response(int status,String body){this.status=status;this.body=body;}
        JSONObject object() throws JSONException {return "null".equals(body.trim())?null:new JSONObject(body);}
    }
    private static Response request(String method,String address,JSONObject data) throws IOException {
        HttpURLConnection connection=(HttpURLConnection)new URL(address).openConnection();
        try {
            connection.setConnectTimeout(15000);connection.setReadTimeout(20000);connection.setInstanceFollowRedirects(false);
            connection.setRequestMethod("PATCH".equals(method)?"POST":method);
            if("PATCH".equals(method))connection.setRequestProperty("X-HTTP-Method-Override","PATCH");
            if(data!=null){
                byte[] bytes=data.toString().getBytes(StandardCharsets.UTF_8);
                if(bytes.length>2*1024*1024)throw new IOException("Upload exceeds 2 MB. Reduce the number of events or description sizes.");
                connection.setRequestProperty("Content-Type","application/json");connection.setDoOutput(true);
                try(OutputStream out=connection.getOutputStream()){out.write(bytes);}
            }
            int status=connection.getResponseCode();InputStream stream=status<400?connection.getInputStream():connection.getErrorStream();
            StringBuilder body=new StringBuilder();
            if(stream!=null)try(BufferedReader reader=new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8))){String line;while((line=reader.readLine())!=null)body.append(line);}
            return new Response(status,body.toString());
        }catch(IOException error){throw new IOException("Could not connect to Firebase. Check your internet connection and retry.");}
        finally{connection.disconnect();}
    }
    private static String canonical(Object value)throws JSONException{
        if(value instanceof JSONObject){
            JSONObject object=(JSONObject)value;List<String> keys=new ArrayList<>();Iterator<String> it=object.keys();while(it.hasNext())keys.add(it.next());Collections.sort(keys);
            StringBuilder result=new StringBuilder("{");for(String key:keys)result.append(JSONObject.quote(key)).append(':').append(canonical(object.get(key))).append(',');return result.append('}').toString();
        }
        if(value instanceof JSONArray){StringBuilder result=new StringBuilder("[");JSONArray a=(JSONArray)value;for(int i=0;i<a.length();i++)result.append(canonical(a.get(i))).append(',');return result.append(']').toString();}
        return value instanceof String?JSONObject.quote((String)value):String.valueOf(value);
    }
    private static boolean same(JSONObject a,JSONObject b)throws JSONException{return a!=null&&b!=null&&canonical(a).equals(canonical(b));}
    public static JSONObject publicSnapshot(String uid,JSONObject snapshot)throws JSONException{
        JSONObject result=new JSONObject().put("owner",uid).put("revision",snapshot.getLong("revision")),events=new JSONObject();
        JSONArray originals=snapshot.getJSONArray("events");
        for(int i=0;i<originals.length();i++){
            JSONObject event=new JSONObject(originals.getJSONObject(i).toString());event.remove("email");event.remove("phone");
            JSONArray sessions=event.optJSONArray("sessions");event.remove("sessions");
            if(sessions!=null&&sessions.length()>0){JSONObject mapped=new JSONObject();for(int j=0;j<sessions.length();j++){JSONObject s=sessions.getJSONObject(j);mapped.put(s.getString("id"),s);}event.put("sessions",mapped);}
            events.put(event.getString("id"),event);
        }
        if(events.length()>0)result.put("events",events);return result;
    }
    public static JSONObject privateSnapshot(JSONObject snapshot)throws JSONException{
        JSONObject result=new JSONObject().put("revision",snapshot.getLong("revision")),contacts=new JSONObject();JSONArray events=snapshot.getJSONArray("events");
        for(int i=0;i<events.length();i++){JSONObject e=events.getJSONObject(i);contacts.put(e.getString("id"),new JSONObject().put("email",e.optString("email")).put("phone",e.optString("phone")));}
        if(contacts.length()>0)result.put("contacts",contacts);return result;
    }
    public static void upload(Context context,String base,String password,String source,JSONObject snapshot)throws Exception{
        if(!FirebaseConfig.isDatabase(base))throw new IOException("Enter the Firebase Realtime Database root HTTPS address.");
        android.content.SharedPreferences settings=context.getSharedPreferences("firebase",Context.MODE_PRIVATE);
        String key=settings.getString("apiKey",FirebaseConfig.API_KEY),email=settings.getString("email",FirebaseConfig.ADMIN_EMAIL);
        Response login=request("POST","https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key="+URLEncoder.encode(key,"UTF-8"),new JSONObject().put("email",email).put("password",password).put("returnSecureToken",true));
        if(login.status!=200)throw new IOException("Firebase sign-in failed. Check that Email/Password is enabled and the admin email/password are correct.");
        JSONObject user=login.object();String uid=user.getString("localId"),token=URLEncoder.encode(user.getString("idToken"),"UTF-8");
        String database=base.replaceAll("/+$",""),catalogPath="/catalog/"+source,privatePath="/private/"+uid+"/"+source;
        JSONObject published=publicSnapshot(uid,snapshot),contacts=privateSnapshot(snapshot);
        Response oldPublic=request("GET",database+catalogPath+".json?auth="+token,null),oldPrivate=request("GET",database+privatePath+".json?auth="+token,null);
        if(oldPublic.status!=200||oldPrivate.status!=200)throw new IOException("Firebase access denied. Ask the project owner to grant this account admin access.");
        JSONObject existing=oldPublic.object(),existingPrivate=oldPrivate.object();
        if(same(existing,published)&&same(existingPrivate,contacts))return;
        if(existing!=null&&existing.optLong("revision",-1)>=snapshot.getLong("revision"))throw new IOException("A newer or conflicting Firebase revision exists. Keep this device's database, make your intended changes and upload a new revision.");
        JSONObject updates=new JSONObject().put(catalogPath.substring(1),published).put(privatePath.substring(1),contacts);
        Response saved=request("PATCH",database+"/.json?auth="+token,updates);
        if(saved.status==200)return;
        // A lost response or simultaneous identical retry is safe: compare the committed snapshot.
        Response checkPublic=request("GET",database+catalogPath+".json?auth="+token,null),checkPrivate=request("GET",database+privatePath+".json?auth="+token,null);
        if(checkPublic.status==200&&checkPrivate.status==200&&same(checkPublic.object(),published)&&same(checkPrivate.object(),contacts))return;
        throw new IOException("Firebase refused the upload (HTTP "+saved.status+"). Check admin permissions, rules and snapshot revision.");
    }
}
