package com.olgun.metaldedektoru;
import android.app.*;import android.os.*;import android.graphics.*;import android.view.*;import android.hardware.*;
public class MainActivity extends Activity implements SensorEventListener {
 SensorManager sm; Sensor sensor; Screen screen; float[] base=new float[3], filtered=new float[3], sum=new float[3], rotation=new float[9]; Sensor orientation; boolean oriented; float delta, noise, noiseSum; int samples, shown; boolean ready, detected; long lastTime, aboveSince, belowSince; float display;
 public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(Color.WHITE);getWindow().setNavigationBarColor(Color.WHITE);getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);screen=new Screen();setContentView(screen);sm=(SensorManager)getSystemService(SENSOR_SERVICE);sensor=sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);orientation=sm.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR);screen.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});}
 protected void onResume(){super.onResume();reset();if(orientation!=null)sm.registerListener(this,orientation,SensorManager.SENSOR_DELAY_GAME);if(sensor!=null)sm.registerListener(this,sensor,SensorManager.SENSOR_DELAY_GAME);}
 protected void onPause(){sm.unregisterListener(this);super.onPause();}
 void reset(){ready=false;detected=false;oriented=false;samples=0;noiseSum=0;delta=0;display=0;shown=0;lastTime=0;aboveSince=0;belowSince=0;java.util.Arrays.fill(sum,0);}
 public void onAccuracyChanged(Sensor s,int a){}
 public void onSensorChanged(SensorEvent e){
 if(e.sensor.getType()==Sensor.TYPE_GAME_ROTATION_VECTOR){SensorManager.getRotationMatrixFromVector(rotation,e.values);oriented=true;return;}
 if(orientation!=null&&!oriented)return;
 long now=e.timestamp;float dt=lastTime==0?.02f:Math.max(.005f,Math.min(.2f,(now-lastTime)*1e-9f));lastTime=now;float[] v=e.values;float[] w=new float[3];
 for(int i=0;i<3;i++)w[i]=oriented?rotation[3*i]*v[0]+rotation[3*i+1]*v[1]+rotation[3*i+2]*v[2]:v[i];
 if(!ready){if(samples>0){float q=0;for(int i=0;i<3;i++){float z=w[i]-sum[i]/samples;q+=z*z;}noiseSum+=(float)Math.sqrt(q);}for(int i=0;i<3;i++)sum[i]+=w[i];if(++samples>=60){for(int i=0;i<3;i++)base[i]=filtered[i]=sum[i]/samples;noise=noiseSum/59;ready=true;} }
 else {
 float a=1-(float)Math.exp(-dt/.18f),q=0;
 for(int i=0;i<3;i++){filtered[i]+=a*(w[i]-filtered[i]);float z=filtered[i]-base[i];q+=z*z;}
 delta=(float)Math.sqrt(q);
 float threshold=Math.max(3f,noise*4f), release=threshold*.55f;
 if(!detected){
   if(delta>=threshold){if(aboveSince==0)aboveSince=now;if(now-aboveSince>=350000000L){detected=true;belowSince=0;}}
   else {aboveSince=0;if(delta<release){float k=1-(float)Math.exp(-dt/12f);for(int i=0;i<3;i++)base[i]+=k*(filtered[i]-base[i]);noise+=k*.2f*(delta-noise);}}
 }else{
   if(delta<release){if(belowSince==0)belowSince=now;if(now-belowSince>=600000000L){detected=false;aboveSince=0;display=0;shown=0;}}
   else belowSince=0;
 }
 if(detected){float target=100f*Math.min(1f,(float)(Math.log1p(Math.max(0,delta-release))/Math.log1p(60)));display+=(1-(float)Math.exp(-dt/.3f))*(target-display);int next=Math.max(0,Math.min(100,Math.round(display/5)*5));if(Math.abs(display-shown)>=4||next==100)shown=next;}
 else {display=0;shown=0;}
 }
 screen.invalidate();
 }
 class Screen extends View {Paint p=new Paint(3);Screen(){super(MainActivity.this);setBackgroundColor(Color.WHITE);setOnClickListener(v->{reset();invalidate();});}
 void text(Canvas c,String s,float x,float y,float size,int color){p.setStyle(Paint.Style.FILL);p.setColor(color);p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));p.setTextAlign(Paint.Align.CENTER);p.setTextSize(size);c.drawText(s,x,y-(p.ascent()+p.descent())/2,p);}
 protected void onDraw(Canvas c){super.onDraw(c);float d=getResources().getDisplayMetrics().density;float l=getPaddingLeft()+12*d,r=getWidth()-getPaddingRight()-12*d,t=getPaddingTop()+8*d,b=getHeight()-getPaddingBottom()-12*d,x=(l+r)/2;float h=48*d;p.setColor(Color.BLACK);p.setStyle(Paint.Style.FILL);c.drawRoundRect(l,t,r,t+h,12*d,12*d,p);text(c,"Metal Dedektörü",x,t+h/2,22*d,Color.WHITE);t+=h+12*d;b-=48*d;if(b<=t)return;float y=(t+b)/2;float hw=(r-l)/2,hh=(b-t)/2;float core=Math.min(48*d,Math.min(hw,hh)*.45f);float strength=ready&&detected?shown/100f:0;float step=getResources().getDisplayMetrics().xdpi/5.08f;if(step<d*8||step>d*35)step=19*d;int n=Math.max(1,(int)Math.floor((Math.min(hw,hh)-core)/step));int active=(int)Math.floor(strength*n);p.setColor(Color.RED);p.setStrokeWidth(2*d);p.setStyle(Paint.Style.STROKE);for(int j=1;j<=active;j++){float a=(float)j/n;float w=core+(hw-core)*a,z=core+(hh-core)*a;c.drawRect(x-w,y-z,x+w,y+z,p);}p.setColor(Color.BLACK);c.drawRect(l,t,r,b,p);p.setStyle(Paint.Style.FILL);p.setColor(Color.RED);c.drawRect(x-core,y-core,x+core,y+core,p);String value=sensor==null?"—":!ready?"…":shown+"%";text(c,value,x,y,Math.min(22*d,core*.48f),Color.BLACK);text(c,sensor==null?"Manyetik sensör yok":!ready?"Metalden uzakta kalibre ediliyor":"Göreli sinyal • Dokun: kalibre et",x,b+18*d,12*d,Color.DKGRAY);text(c,ready?(detected?"Manyetik değişim algılandı":"Algılama yok • %0"):"",x,b+36*d,12*d,Color.DKGRAY);}
 }
}