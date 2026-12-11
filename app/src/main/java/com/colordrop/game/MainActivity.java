package com.colordrop.game;
import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import com.google.android.gms.ads.*;
public class MainActivity extends Activity {
 private GameView game; private AdView banner;
 @Override public void onCreate(Bundle state){
  super.onCreate(state);getWindow().setFlags(1024,1024);
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(0xff102c35);
  game=new GameView(this);root.addView(game,new LinearLayout.LayoutParams(-1,0,1f));
  banner=new AdView(this);banner.setAdSize(AdSize.BANNER);banner.setAdUnitId("ca-app-pub-3940256099942544/6300978111");
  LinearLayout.LayoutParams ad=new LinearLayout.LayoutParams(-1,-2);ad.gravity=Gravity.CENTER_HORIZONTAL;root.addView(banner,ad);
  setContentView(root);MobileAds.initialize(this,s->{});banner.loadAd(new AdRequest.Builder().build());
 }
 @Override protected void onPause(){if(game!=null)game.pauseGame();if(banner!=null)banner.pause();super.onPause();}
 @Override protected void onResume(){super.onResume();if(game!=null)game.resumeGame();if(banner!=null)banner.resume();}
 @Override protected void onDestroy(){if(banner!=null)banner.destroy();if(game!=null)game.release();super.onDestroy();}
}