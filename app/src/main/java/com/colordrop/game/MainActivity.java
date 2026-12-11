package com.colordrop.game;
import android.app.Activity;
import android.os.Bundle;
import android.view.*;
import android.widget.FrameLayout;
import com.google.android.gms.ads.*;
public class MainActivity extends Activity {
 private GameView game; private AdView banner;
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setFlags(1024,1024);
  FrameLayout root=new FrameLayout(this);root.setBackgroundColor(0xff0d122b);game=new GameView(this);root.addView(game,new FrameLayout.LayoutParams(-1,-1));setContentView(root);
  MobileAds.initialize(this,s->{});
  banner=new AdView(this);banner.setAdSize(AdSize.BANNER);banner.setAdUnitId("ca-app-pub-3940256099942544/6300978111");
  FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);root.addView(banner,lp);banner.loadAd(new AdRequest.Builder().build());
 }
 @Override protected void onPause(){if(game!=null)game.pauseGame();if(banner!=null)banner.pause();super.onPause();}
 @Override protected void onResume(){super.onResume();if(game!=null)game.resumeGame();if(banner!=null)banner.resume();}
 @Override protected void onDestroy(){if(banner!=null)banner.destroy();super.onDestroy();}
}
