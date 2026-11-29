package io.bladeflow.app;
import android.content.*;
public final class Prefs {
 private final SharedPreferences p;
 public Prefs(Context c){p=c.getSharedPreferences("bladeflow",Context.MODE_PRIVATE);}
 public SharedPreferences raw(){return p;}
 public Effect effect(){try{return Effect.fromJson(p.getString("effect",new Effect().json()));}catch(Exception e){return new Effect();}}
 public void effect(Effect e){p.edit().putString("effect",e.json()).apply();}
 public GlobalSettings globals(){return GlobalSettings.parse(p.getString("globalSettings","{}"));}
 public void globals(GlobalSettings g){p.edit().putString("globalSettings",g.json()).apply();}
 public Effect renderedEffect(){return globals().apply(effect());}
 public void removeLegacyAi(){p.edit().remove("secret").remove("base").remove("model").remove("prompt").apply();try{java.security.KeyStore k=java.security.KeyStore.getInstance("AndroidKeyStore");k.load(null);if(k.containsAlias("bladeflow-api"))k.deleteEntry("bladeflow-api");}catch(Exception ignored){}}
}
