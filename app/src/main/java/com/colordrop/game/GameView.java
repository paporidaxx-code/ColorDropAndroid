package com.colordrop.game;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

public class GameView extends View {
    private static final int N=8, TYPES=6;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random random=new Random();
    private final int[][] board=new int[N][N];
    private final int[] palette={0xffef6b83,0xffffbd55,0xff72c98b,0xff54b9dc,0xffa78be8,0xfff18fc8};
    private final String[] names={"ROSE","SUN","LEAF","SKY","LILAC","BLOOM"};
    private final ToneGenerator tones;
    private final Vibrator vibrator;
    private final SharedPreferences prefs;
    private int level,score,moves,target,selectedR=-1,selectedC=-1,screen=0,combo=0;
    private float boardLeft,boardTop,cell,downX,downY;
    private long animUntil=0;
    private boolean busy=false,won=false;
    private int[] particlesX=new int[0];
    private final ArrayList<Particle> particles=new ArrayList<>();
    private static class Particle {float x,y,vx,vy,life;int color;Particle(float a,float b,int c){x=a;y=b;color=c;vx=(float)(Math.random()*5-2.5);vy=(float)(-Math.random()*5-1);life=1.0f;}}
    public GameView(Context context){
        super(context);
        setLayerType(View.LAYER_TYPE_SOFTWARE,null);
        prefs=context.getSharedPreferences("bloom_garden",Context.MODE_PRIVATE);
        level=Math.max(1,prefs.getInt("level",1));
        tones=new ToneGenerator(AudioManager.STREAM_MUSIC,65);
        vibrator=(Vibrator)context.getSystemService(Context.VIBRATOR_SERVICE);
        // Start on the title screen; the player begins the first level by tapping PLAY.
    }
    public void release(){try{tones.release();}catch(Exception ignored){}}\n    public void pauseGame(){busy=true;}
    public void resumeGame(){if(screen==1)busy=false;invalidate();}
    private void newLevel(){
        score=0;moves=Math.max(18,25-Math.min(level-1,7));target=500+Math.min(level-1,20)*150;
        selectedR=selectedC=-1;busy=false;screen=1;won=false;particles.clear();
        for(int r=0;r<N;r++)for(int c=0;c<N;c++){
            int v;do{v=random.nextInt(TYPES);}while((c>=2&&board[r][c-1]==v&&board[r][c-2]==v)||(r>=2&&board[r-1][c]==v&&board[r-2][c]==v));
            board[r][c]=v;
        }
        invalidate();
    }
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);float w=getWidth(),h=getHeight();
        p.setShader(new LinearGradient(0,0,w,h,new int[]{0xff102c35,0xff174b48,0xff102b37},null,Shader.TileMode.CLAMP));
        canvas.drawRect(0,0,w,h,p);p.setShader(null);
        drawAmbient(canvas,w,h);
        if(screen==0){drawHome(canvas,w,h);return;}
        layoutBoard(w,h);drawHud(canvas,w);drawBoard(canvas);drawParticles(canvas);
        if(screen==2)drawResult(canvas,w,h,true);
        if(screen==3)drawResult(canvas,w,h,false);
        if(!busy&&screen==1&&!particles.isEmpty()){updateParticles();postInvalidateDelayed(16);}
    }
    private void drawAmbient(Canvas c,float w,float h){p.setColor(0x18ffffff);for(int i=0;i<30;i++)c.drawCircle((i*83)%Math.max(1,(int)w),(i*137)%Math.max(1,(int)h),1.5f,p);}
    private void text(Canvas c,String s,float x,float y,float size,int color,Paint.Align align){p.setTypeface(Typeface.create("sans-serif-rounded",Typeface.BOLD));p.setTextSize(size);p.setTextAlign(align);p.setColor(color);p.clearShadowLayer();c.drawText(s,x,y,p);}
    private void round(Canvas c,float l,float t,float r,float b,float rad,int color){p.setColor(color);p.setStyle(Paint.Style.FILL);p.setShadowLayer(8,0,3,0x55000000);c.drawRoundRect(l,t,r,b,rad,rad,p);p.clearShadowLayer();}
    private void drawHome(Canvas c,float w,float h){
        text(c,"BLOOM",w/2,h*.20f,Math.min(58,w*.15f),0xffffe7a5,Paint.Align.CENTER);
        text(c,"GARDEN",w/2,h*.28f,Math.min(48,w*.13f),0xffb8f2cb,Paint.Align.CENTER);
        drawFlower(c,w/2,h*.43f,Math.min(w,h)*.105f,4,0);
        text(c,"MATCH • GROW • RESTORE",w/2,h*.58f,15,0xffe4f5e9,Paint.Align.CENTER);
        text(c,"Swap 3 or more matching flowers and leaves",w/2,h*.63f,13,0xffb7d8ce,Paint.Align.CENTER);
        round(c,w*.19f,h*.72f,w*.81f,h*.81f,24,0xffd17b55);
        text(c,"PLAY",w/2,h*.778f,24,Color.WHITE,Paint.Align.CENTER);
        text(c,"LEVEL "+level+"  •  A LITTLE GARDEN ADVENTURE",w/2,h*.88f,11,0xffc2e0d2,Paint.Align.CENTER);
    }
    private void layoutBoard(float w,float h){
        float top=h*.205f,available=Math.min(w*.94f,h*.68f);
        cell=available/N;boardLeft=(w-cell*N)/2;boardTop=top+(h*.68f-cell*N)/2;
        if(boardTop<top)boardTop=top;
    }
    private void drawHud(Canvas c,float w){
        text(c,"LEVEL "+level,w*.06f,35,15,0xffe8f4e9,Paint.Align.LEFT);
        text(c,"SCORE  "+score,w*.5f,35,17,0xffffdf9b,Paint.Align.CENTER);
        text(c,"MOVES  "+moves,w*.94f,35,15,0xffe8f4e9,Paint.Align.RIGHT);
        round(c,w*.07f,49,w*.93f,57,4,0x55333333);
        round(c,w*.07f,49,w*.07f+(w*.86f*Math.min(1f,(float)score/target)),57,4,0xffffc66e);
        text(c,"TARGET "+target,w/2,78,11,0xffc2e6d5,Paint.Align.CENTER);
    }
    private void drawBoard(Canvas c){
        round(c,boardLeft-5,boardTop-5,boardLeft+cell*N+5,boardTop+cell*N+5,20,0x663c6f63);
        for(int r=0;r<N;r++)for(int col=0;col<N;col++){
            float x=boardLeft+col*cell,y=boardTop+r*cell;
            round(c,x+2,y+2,x+cell-2,y+cell-2,9,((r+col)%2==0)?0x663e7667:0x55416c64);
            if(board[r][col]>=0)drawFlower(c,x+cell/2,y+cell/2,cell*.34f,board[r][col],(r*7+col)*.1f);
            if(r==selectedR&&col==selectedC){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);p.setColor(0xffffe58c);c.drawRoundRect(x+3,y+3,x+cell-3,y+cell-3,10,10,p);p.setStyle(Paint.Style.FILL);}
        }
    }
    private void drawFlower(Canvas c,float x,float y,float rad,int type,float phase){
        int color=palette[Math.max(0,type)%TYPES];c.save();c.translate(x,y);
        p.setColor(0x55000000);c.drawCircle(1,rad*.12f,rad*1.02f,p);
        if(type==2){ // distinctive leaf
            p.setColor(color);Path leaf=new Path();leaf.moveTo(0,-rad);leaf.cubicTo(rad*1.15f,-rad*.45f,rad*.95f,rad*.8f,0,rad);leaf.cubicTo(-rad*.95f,rad*.8f,-rad*1.15f,-rad*.45f,0,-rad);leaf.close();c.drawPath(leaf,p);
            p.setColor(0x887ffff0);p.setStrokeWidth(2);c.drawLine(0,-rad*.7f,0,rad*.72f,p);c.drawLine(0,0,rad*.42f,-rad*.25f,p);c.drawLine(0,rad*.28f,-rad*.4f,0,p);
        }else{
            p.setColor(color);for(int i=0;i<5;i++){double a=i*Math.PI*2/5;c.drawCircle((float)Math.cos(a)*rad*.57f,(float)Math.sin(a)*rad*.57f,rad*.39f,p);}
            p.setColor(0xffffe9a4);c.drawCircle(0,0,rad*.34f,p);
            p.setColor(0x66ffffff);c.drawCircle(-rad*.1f,-rad*.12f,rad*.11f,p);
        }
        c.restore();
    }
    private Set<Integer> findMatches(){
        Set<Integer> found=new HashSet<>();
        for(int r=0;r<N;r++){int start=0;while(start<N){int v=board[r][start],end=start+1;while(v>=0&&end<N&&board[r][end]==v)end++;if(v>=0&&end-start>=3)for(int c=start;c<end;c++)found.add(r*N+c);start=end;}}
        for(int c=0;c<N;c++){int start=0;while(start<N){int v=board[start][c],end=start+1;while(v>=0&&end<N&&board[end][c]==v)end++;if(v>=0&&end-start>=3)for(int r=start;r<end;r++)found.add(r*N+c);start=end;}}
        return found;
    }
    private void swap(int r1,int c1,int r2,int c2){
        int t=board[r1][c1];board[r1][c1]=board[r2][c2];board[r2][c2]=t;
        Set<Integer> m=findMatches();
        if(m.isEmpty()){t=board[r1][c1];board[r1][c1]=board[r2][c2];board[r2][c2]=t;playTone(ToneGenerator.TONE_PROP_NACK);selectedR=selectedC=-1;invalidate();return;}
        moves--;selectedR=selectedC=-1;busy=true;resolveMatches(m,0);
    }
    private void resolveMatches(Set<Integer> matches,int chain){
        if(matches.isEmpty()){finishTurn();return;}
        combo=chain;
        for(int idx:matches){int r=idx/N,c=idx%N;int v=board[r][c];if(v>=0){score+=10*(chain+1);particles.add(new Particle(boardLeft+c*cell+cell/2,boardTop+r*cell+cell/2,palette[v]));board[r][c]=-1;}}
        playTone(chain>0?ToneGenerator.TONE_PROP_ACK:ToneGenerator.TONE_DTMF_5);vibrate(18);
        animUntil=System.currentTimeMillis()+170;
        postDelayed(()->{
            for(int c=0;c<N;c++){int write=N-1;for(int r=N-1;r>=0;r--)if(board[r][c]>=0){int v=board[r][c];board[r][c]=-1;board[write--][c]=v;}while(write>=0)board[write--][c]=random.nextInt(TYPES);}
            Set<Integer> next=findMatches();invalidate();if(!next.isEmpty())postDelayed(()->resolveMatches(next,chain+1),140);else finishTurn();
        },170);
        invalidate();
    }
    private void finishTurn(){
        busy=false;
        if(score>=target){screen=2;playTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD);}
        else if(moves<=0){screen=3;playTone(ToneGenerator.TONE_PROP_NACK);}
        invalidate();
    }
    private void playTone(int tone){try{tones.startTone(tone,100);}catch(Exception ignored){}}
    private void vibrate(long ms){try{if(vibrator!=null&&vibrator.hasVibrator()){if(Build.VERSION.SDK_INT>=26)vibrator.vibrate(VibrationEffect.createOneShot(ms,VibrationEffect.DEFAULT_AMPLITUDE));else vibrator.vibrate(ms);}}catch(Exception ignored){}}
    private void drawParticles(Canvas c){for(Particle a:particles){p.setColor(a.color);p.setAlpha((int)(255*a.life));c.drawCircle(a.x,a.y,Math.max(1,cell*.045f*a.life),p);p.setAlpha(255);}}
    private void updateParticles(){for(Particle a:particles){a.x+=a.vx;a.y+=a.vy;a.vy+=.18f;a.life-=.045f;}for(int i=particles.size()-1;i>=0;i--)if(particles.get(i).life<=0)particles.remove(i);}
    private void drawResult(Canvas c,float w,float h,boolean success){
        p.setColor(0xaa071b20);c.drawRect(0,0,w,h,p);
        round(c,w*.12f,h*.36f,w*.88f,h*.64f,24,0xff28584c);
        text(c,success?"GARDEN BLOOMED!":"OUT OF MOVES",w/2,h*.43f,23,success?0xffffe49a:0xffffb7a8,Paint.Align.CENTER);
        text(c,"SCORE  "+score,w/2,h*.49f,17,Color.WHITE,Paint.Align.CENTER);
        round(c,w*.22f,h*.53f,w*.78f,h*.60f,18,0xffd17b55);
        text(c,success?"NEXT LEVEL":"TRY AGAIN",w/2,h*.577f,18,Color.WHITE,Paint.Align.CENTER);
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        if(e.getAction()==MotionEvent.ACTION_DOWN){downX=e.getX();downY=e.getY();return true;}
        if(e.getAction()!=MotionEvent.ACTION_UP)return true;
        float x=e.getX(),y=e.getY(),w=getWidth(),h=getHeight();
        if(screen==0){newLevel();return true;}
        if(screen==2){level=Math.min(100,level+1);prefs.edit().putInt("level",level).apply();newLevel();return true;}
        if(screen==3){newLevel();return true;}
        if(busy)return true;
        int c=(int)((x-boardLeft)/cell),r=(int)((y-boardTop)/cell);
        if(Math.abs(x-downX)+Math.abs(y-downY)>18){
            int dr=0,dc=0;if(Math.abs(x-downX)>Math.abs(y-downY))dc=x>downX?1:-1;else dr=y>downY?1:-1;
            int c1=(int)((downX-boardLeft)/cell),r1=(int)((downY-boardTop)/cell);
            if(valid(r1,c1)&&valid(r1+dr,c1+dc)){swap(r1,c1,r1+dr,c1+dc);return true;}
        }
        if(!valid(r,c))return true;
        if(selectedR<0){selectedR=r;selectedC=c;}
        else if(Math.abs(selectedR-r)+Math.abs(selectedC-c)==1){swap(selectedR,selectedC,r,c);}
        else{selectedR=r;selectedC=c;}
        invalidate();return true;
    }
    private boolean valid(int r,int c){return r>=0&&r<N&&c>=0&&c<N;}
}
