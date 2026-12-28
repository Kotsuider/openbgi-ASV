/* SPDX-License-Identifier: GPL-2.0-only */
package org.openbgi;

import android.app.Instrumentation;
import android.content.Context;
import android.content.SharedPreferences;
import android.media.MediaPlayer;
import android.view.View;
import android.widget.FrameLayout;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

final class ControlsMovieChecks {
    private static void check(boolean ok, String message) { if(!ok) throw new AssertionError(message); }
    private static Field field(Class<?> type, String name) throws Exception { Field f=type.getDeclaredField(name); f.setAccessible(true); return f; }
    static void run(Instrumentation inst) throws Exception {
        Context context=inst.getTargetContext();
        Context isolated = new android.content.ContextWrapper(context) {
            @Override public SharedPreferences getSharedPreferences(String name, int mode) {
                return super.getSharedPreferences("test-" + name, mode);
            }
        };
        SharedPreferences prefs = isolated.getSharedPreferences("gameControls", Context.MODE_PRIVATE);
        try {
            prefs.edit().clear().putBoolean("editableDefaults",true).putBoolean("hide",true)
                    .putInt("style",2).putInt("size",90).putFloat("skipX",0.1f)
                    .putString("keys","[{\"id\":\"custom\",\"label\":\"Test\",\"key\":17,\"icon\":0,\"hold\":true}]").commit();
            inst.runOnMainSync(() -> {
                try {
                    List<String> releases=new ArrayList<>();
                    GameControls controls=new GameControls(isolated,new View(context),key->{},(key,down)->releases.add(key+":"+down));
                    List<?> keys=(List<?>)field(GameControls.class,"keys").get(controls);
                    Object held=keys.get(0); field(held.getClass(),"held").setBoolean(held,true);
                    check(field(held.getClass(),"currentStyle").getInt(held)==2,"Keep saved Outlined style");
                    Method reset=GameControls.class.getDeclaredMethod("resetControls"); reset.setAccessible(true); reset.invoke(controls);
                    check(releases.contains("17:false"),"Reset releases held keys");
                    check(keys.size()==3,"Three default buttons");
                    String[] ids={"escape","menu","skip"}; int[] codes={27,-1,17};
                    for(int i=0;i<3;i++) {
                        Object key=keys.get(i);
                        check(field(key.getClass(),"currentStyle").getInt(key)==1,"Rounded after reset");
                        check(ids[i].equals(field(key.getClass(),"id").get(key)),"Default ID");
                        check(field(key.getClass(),"key").getInt(key)==codes[i],"Default assignment");
                    }
                    check(field(GameControls.class,"size").getInt(controls)==58,"Default size");
                    check(!prefs.contains("skipX")&&!prefs.contains("style")&&!prefs.contains("hide"),"Custom placement/style/visibility cleared");
                    check(new org.json.JSONArray(prefs.getString("keys","[]")).length()==3,"Defaults persist");
                    GameControls restored=new GameControls(isolated,new View(context),key->{},(key,down)->{});
                    List<?> restoredKeys = (List<?>)field(GameControls.class,"keys").get(restored);
                    check(restoredKeys.size()==3,"No duplicate defaults after restart");
                    Object firstKey = restoredKeys.get(0);
                    check(field(firstKey.getClass(),"currentStyle").getInt(firstKey)==1,"Rounded by default");
                } catch(Exception e) { throw new RuntimeException(e); }
            });
        } finally {
            prefs.edit().clear().commit();
        }
        android.app.Activity attached=inst.startActivitySync(new android.content.Intent(context,LibraryActivity.class).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));
        inst.runOnMainSync(() -> {
            MediaPlayer first=null,second=null;
            try {
                android.app.Activity activity=attached;
                // The completion contract is independent of decoding or a Surface.
                FrameLayout parent = new FrameLayout(activity);
                parent.addView(new View(activity));
                AndroidMovie movie=new AndroidMovie(activity,null,parent,(x,y,w,h)->new android.graphics.Rect(x,y,x+w,y+h));
                first=new MediaPlayer(); second=new MediaPlayer();
                field(AndroidMovie.class,"player").set(movie,first);
                Method completed=AndroidMovie.class.getDeclaredMethod("completed",MediaPlayer.class); completed.setAccessible(true);
                completed.invoke(movie,first);
                check(movie.takeCompletion(),"Natural end delivered");
                check(!movie.takeCompletion(),"Completion delivered once");
                field(AndroidMovie.class,"player").set(movie,second);
                completed.invoke(movie,first);
                check(!movie.takeCompletion(),"Old player callback ignored");
                completed.invoke(movie,second);
                check(movie.takeCompletion(),"Next movie completes independently");
                field(AndroidMovie.class,"player").set(movie,null);
                completed.invoke(movie,second);
                check(!movie.takeCompletion(),"Stopped player callback ignored");
            } catch(Exception e) { throw new RuntimeException(e); }
            finally { if(first!=null) first.release(); if(second!=null) second.release(); attached.finish(); }
        });
    }
}
