package com.swift.aaplay;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.location.*;
import android.media.*;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.*;
import android.view.*;
import android.widget.EditText;

public class MainActivity extends Activity implements LocationListener {
  final int[] ACCENTS={0xffff2a4b,0xff00d2ff,0xff2ecc88,0xffffb52e,0xff9b6bff,0xff22e0e0,0xffc9ced6};
  final String[] DOCK={"Navigation","Music","Phone","Apps","Dimmer","Settings","Park"};
  SharedPreferences sp; Dash dash; Bitmap car; MediaController mc; MediaPlayer chime;
  float speed,metres; Location last; long start,flash; boolean parked,dim; int page; Bitmap logo; Pages pages; Typeface font;
  final Handler h=new Handler();
  final Runnable tick=new Runnable(){public void run(){findMedia();dash.invalidate();h.postDelayed(this,500);}};
  final BroadcastReceiver off=new BroadcastReceiver(){public void onReceive(Context c,Intent i){parked=true;}};

  protected void onCreate(Bundle b){
    super.onCreate(b); getWindow().setFormat(PixelFormat.RGBA_8888); sp=getSharedPreferences("p",0); start=SystemClock.elapsedRealtime();
    pages=new Pages(this); font=Typeface.createFromAsset(getAssets(),"fonts/Figtree-Regular.ttf");
    try{logo=BitmapFactory.decodeStream(getAssets().open("suzuki.webp"),null,opts(4));}catch(Exception e){}
    loadCar(); dash=new Dash(this); setContentView(dash);
    registerReceiver(off,new IntentFilter(Intent.ACTION_SCREEN_OFF));
    try{chime=new MediaPlayer(); chime.setAudioStreamType(AudioManager.STREAM_NOTIFICATION);
      if(file("welcome").exists())chime.setDataSource(file("welcome").getPath());
      else{android.content.res.AssetFileDescriptor a=getAssets().openFd("welcome.mp3");chime.setDataSource(a.getFileDescriptor(),a.getStartOffset(),a.getLength());a.close();}
      chime.prepare(); chime.start();}catch(Exception e){}
    final String auto=sp.getString("auto",null);
    if(auto!=null&&b==null)h.postDelayed(()->launch(auto),4500);
  }
  protected void onResume(){super.onResume(); h.post(tick);
    try{((LocationManager)getSystemService(LOCATION_SERVICE)).requestLocationUpdates("gps",200,0,this);}catch(Exception e){}}
  protected void onDestroy(){super.onDestroy(); h.removeCallbacksAndMessages(null); pages.close(); unregisterReceiver(off);
    ((LocationManager)getSystemService(LOCATION_SERVICE)).removeUpdates(this); if(chime!=null)chime.release();}
  public void onBackPressed(){parked=false;pages.close();}
  public void onLocationChanged(Location l){
    speed=l.hasSpeed()?l.getSpeed()*3.6f:0;
    if(last!=null&&speed>3)metres+=last.distanceTo(l); last=l; pages.fix();}
  public void onStatusChanged(String p,int s,Bundle b){}
  public void onProviderEnabled(String p){}
  public void onProviderDisabled(String p){speed=0;}

  java.io.File file(String k){return new java.io.File(Environment.getExternalStorageDirectory(),"AAplay/"+k);}
  BitmapFactory.Options opts(int n){BitmapFactory.Options o=new BitmapFactory.Options();o.inSampleSize=n;return o;}
  java.io.InputStream source()throws java.io.IOException{String n=sp.getString("car","swift_2010");
    return n.equals("custom")?new java.io.FileInputStream(file("car")):getAssets().open(n+".webp");}
  float[] lamps;
  void loadCar(){try{
    BitmapFactory.Options o=opts(1); o.inJustDecodeBounds=true;
    try(java.io.InputStream in=source()){BitmapFactory.decodeStream(in,null,o);}
    int n=1; while(o.outWidth/n>1200||o.outHeight/n>640)n*=2;
    Bitmap b; try(java.io.InputStream in=source()){b=BitmapFactory.decodeStream(in,null,opts(n));}
    float s=Math.min(1,Math.min(600f/b.getWidth(),320f/b.getHeight()));
    car=Bitmap.createScaledBitmap(b,(int)(b.getWidth()*s),(int)(b.getHeight()*s),true);
    lamps=null; if(!sp.getString("car","swift_2010").equals("custom"))try(java.util.Scanner j=new java.util.Scanner(getAssets().open(sp.getString("car","swift_2010")+".json"),"UTF-8")){
      org.json.JSONArray a=new org.json.JSONObject(j.useDelimiter("\\A").next()).getJSONArray("lamps");
      lamps=new float[]{(float)a.getDouble(0),(float)a.getDouble(1),(float)a.getDouble(4),(float)a.getDouble(5)};}
    }catch(Exception|OutOfMemoryError e){}}
  void launch(String pkg){Intent i=getPackageManager().getLaunchIntentForPackage(pkg);if(i!=null)open(i);}
  void media(int i){if(mc==null)return;MediaController.TransportControls t=mc.getTransportControls();
    if(i==0)t.skipToPrevious();else if(i==2)t.skipToNext();else if(playing())t.pause();else t.play();}
  void pick(final String key){
    final java.util.List<android.content.pm.ResolveInfo> l=getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0);
    String[] n=new String[l.size()+1];n[0]="Default";for(int i=0;i<l.size();i++)n[i+1]=l.get(i).loadLabel(getPackageManager()).toString();
    new AlertDialog.Builder(this).setItems(n,(d,i)->{if(i==0)sp.edit().remove(key).apply();else sp.edit().putString(key,l.get(i-1).activityInfo.packageName).apply();}).show();}
  void findMedia(){try{
    java.util.List<MediaController> l=((MediaSessionManager)getSystemService(MEDIA_SESSION_SERVICE)).getActiveSessions(new ComponentName(this,Media.class));
    mc=l.isEmpty()?null:l.get(0);}catch(SecurityException e){mc=null;}}
  boolean playing(){return mc!=null&&mc.getPlaybackState()!=null&&mc.getPlaybackState().getState()==PlaybackState.STATE_PLAYING;}
  String meta(String k,String d){if(mc==null||mc.getMetadata()==null)return d; String s=mc.getMetadata().getString(k); return s==null?d:s;}
  void open(Intent i){try{startActivity(i);}catch(Exception e){android.widget.Toast.makeText(this,"Not available",0).show();}}
  void app(String cat){open(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN,cat));}
  void apps(){
    final java.util.List<android.content.pm.ResolveInfo> l=getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0);
    String[] n=new String[l.size()]; for(int i=0;i<n.length;i++)n[i]=l.get(i).loadLabel(getPackageManager()).toString();
    new AlertDialog.Builder(this).setItems(n,(d,i)->open(new Intent().setClassName(l.get(i).activityInfo.packageName,l.get(i).activityInfo.name))).show();}
  void edit(final String key,String def){
    final EditText e=new EditText(this); e.setText(sp.getString(key,def));
    new AlertDialog.Builder(this).setTitle(key).setView(e).setPositiveButton("Save",(d,w)->sp.edit().putString(key,e.getText().toString()).apply()).show();}
  void settings(){
    String[] n={"Driver name","Car title","Number plate","Next accent colour","Swift 2010 / 2022","Music access","Default launcher","Phone uploader","Auto-start app"};
    new AlertDialog.Builder(this).setItems(n,(d,i)->{
      if(i==0)edit("driver","Driver"); else if(i==1)edit("title","SUZUKI SWIFT 1.3 DLX"); else if(i==2)edit("plate","LEA 1234");
      else if(i==3)sp.edit().putInt("accent",(sp.getInt("accent",0)+1)%7).apply();
      else if(i==4){sp.edit().putString("car",sp.getString("car","swift_2010").equals("swift_2010")?"swift_2022":"swift_2010").apply();loadCar();}
      else if(i==5)open(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
      else if(i==6)open(new Intent("android.settings.HOME_SETTINGS"));else if(i==7)pages.open(4);else pick("auto");}).show();}

  void ico(Canvas c,int res,int x,int y,int size){android.graphics.drawable.Drawable d=getDrawable(res);d.setBounds(x-size/2,y-size/2,x+size/2,y+size/2);d.draw(c);}

  class Dash extends View {
    final Paint p=new Paint(3); float k,ky;
    Dash(Context c){super(c);}
    void box(Canvas c,float x,float y,float r,float b){
      p.setStyle(Paint.Style.FILL);p.setColor(0xff111318);c.drawRoundRect(new RectF(x,y,r,b),21,21,p);
      p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.5f);p.setColor(0xff252834);c.drawRoundRect(new RectF(x,y,r,b),21,21,p);p.setStyle(Paint.Style.FILL);}
    final Paint spot=new Paint(1);
    void pill(Canvas c,String s,float x,int col){
      RectF r=new RectF(x-48,26,x+48,60);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(8);p.setColor(col&0x44ffffff);c.drawRoundRect(r,17,17,p);
      p.setStrokeWidth(2);p.setColor(col);c.drawRoundRect(r,17,17,p);p.setStrokeWidth(1);text(c,s,x,49,17,col);}
    void text(Canvas c,String s,float x,float y,float size,int col){
      p.setStyle(Paint.Style.FILL);p.setColor(col);p.setTextSize(size);p.setTextAlign(Paint.Align.CENTER);
      if(s.length()>30)s=s.substring(0,29)+"…"; c.drawText(s,x,y,p);}
    protected void onDraw(Canvas c){
      k=getWidth()/1024f;ky=getHeight()/600f;c.scale(k,ky);c.drawColor(0xff060709); p.setTypeface(font);
      if(page>0&&!parked){pages.draw(c);if(dim)c.drawColor(0xaa000000);postInvalidateDelayed(33);return;}
      int ac=ACCENTS[sp.getInt("accent",0)];
      long ms=SystemClock.elapsedRealtime()-start;
      String trip=String.format("%d min  •  %.1f km",ms/60000,metres/1000);
      if(parked){car(c,212,120,812,440);text(c,"Goodbye, "+sp.getString("driver","Driver"),512,80,40,-1);
        text(c,trip,512,500,30,ac);text(c,"Tap to return",512,560,18,0xff8891a0);
        if(ms/500%2==0)flash=SystemClock.elapsedRealtime()+100; postInvalidateDelayed(250);return;}
      box(c,8,8,120,592);text(c,android.text.format.DateFormat.format("HH:mm",System.currentTimeMillis()).toString(),64,48,30,-1);
      text(c,last==null?"GPS …":"GPS OK",64,74,14,ac);
      for(int i=0;i<7;i++){pages.icon(c,p,i,47,88+i*70);text(c,DOCK[i],64,140+i*70,14,-1);}
      spot.setShader(new RadialGradient(0,0,260,0xff1e222d,0xff060709,Shader.TileMode.CLAMP));
      c.save();c.translate(396,340);c.scale(1,.34f);c.drawCircle(0,0,260,spot);c.restore();text(c,sp.getString("title","SUZUKI SWIFT 1.3 DLX"),396,50,26,-1);
      car(c,146,100,646,400);
      pill(c,"SPORT",180,0xffff2a4b);pill(c,"ENGINE",612,0xff00d2ff);
      p.setColor(-1);c.drawRoundRect(new RectF(326,412,466,454),7,7,p);
      p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);p.setColor(0xff000000);c.drawRoundRect(new RectF(330,416,462,450),5,5,p);p.setStrokeWidth(1);
      p.setFakeBoldText(true);text(c,sp.getString("plate","LEA 1234"),396,442,24,0xff000000);p.setFakeBoldText(false);
      String[] t={"DRIVE TIME","DISTANCE","KM/H","WEATHER"};
      for(int i=0;i<3;i++){float x=140+i*174;int m=sp.getInt("tile"+i,i==1?3:i);box(c,x,470,x+164,580);text(c,t[m],x+82,500,14,ac);text(c,pages.tile(m),x+82,550,32,-1);}
      box(c,672,8,1016,292); pages.radar(c,p);      text(c,last==null?"Waiting for GPS":String.format("%.5f, %.5f",last.getLatitude(),last.getLongitude()),844,30,16,-1);
      text(c,last==null?"":"Heading "+(int)last.getBearing()+"°",844,143,15,ac);
      box(c,700,150,988,205);text(c,"Android Auto",844,185,22,ac);box(c,700,218,988,273);text(c,"Maps",844,253,22,ac);
      box(c,672,300,1016,592);
      text(c,meta("android.media.metadata.TITLE",mc==null?"No music session":"Unknown"),844,415,22,-1);
      text(c,meta("android.media.metadata.ARTIST",""),844,440,17,0xff8891a0);
      if(mc!=null&&mc.getMetadata()!=null){Bitmap art=mc.getMetadata().getBitmap("android.media.metadata.ALBUM_ART");
        if(art!=null)c.drawBitmap(art,null,new RectF(799,308,889,388),p);
        long d=mc.getMetadata().getLong("android.media.metadata.DURATION"),pos=mc.getPlaybackState()==null?0:mc.getPlaybackState().getPosition();
        p.setColor(0xff333a46);c.drawRect(700,459,988,465,p);p.setColor(ac);if(d>0)c.drawRect(700,459,700+288f*Math.min(pos,d)/d,465,p);}
      ico(c,R.drawable.ic_prev,730,505,46);ico(c,playing()?R.drawable.ic_pause:R.drawable.ic_play,844,505,58);ico(c,R.drawable.ic_next,958,505,46);
      postInvalidateDelayed(100);
      if(dim)c.drawColor(0xaa000000);
      if(ms<3500){p.setColor(Color.argb((int)Math.min(255,(3500-ms)/3),5,6,9));c.drawRect(0,0,1024,600,p);
        if(ms<1500&&logo!=null){p.setColor(Color.argb((int)Math.min(255,ms/4),255,255,255));c.drawBitmap(logo,null,new RectF(432,120,592,280),p);}
        if(ms>900&&ms<2000){float x=(ms-900)*1.1f-100;p.setColor(ac&0x88ffffff);c.drawRect(x,0,x+40,600,p);}
        if(ms>1500&&ms<3000){car(c,212,100,812,420);text(c,"Welcome aboard, "+sp.getString("driver","Driver"),512,500,42,-1);}
        postInvalidateDelayed(16);}
    }
    void car(Canvas c,float x,float y,float r,float b){
      p.setColor(-1);
      if(car==null){float w=r-x,h=b-y;Path q=new Path();
        float[] v={.08f,.68f,.11f,.54f,.27f,.47f,.42f,.3f,.73f,.3f,.9f,.48f,.92f,.68f};
        q.moveTo(x+w*v[0],y+h*v[1]);for(int i=2;i<v.length;i+=2)q.lineTo(x+w*v[i],y+h*v[i+1]);q.close();
        p.setColor(0xffb9bec5);c.drawPath(q,p);
        for(float wx:new float[]{.26f,.74f}){p.setColor(0xff000000);c.drawCircle(x+w*wx,y+h*.68f,h*.11f,p);p.setColor(0xff666d78);c.drawCircle(x+w*wx,y+h*.68f,h*.05f,p);}
        if(SystemClock.elapsedRealtime()<flash){p.setColor(0xccfff2c0);c.drawCircle(x+w*.12f,y+h*.57f,14,p);}
        return;}
      float s=Math.min((r-x)/car.getWidth(),(b-y)/car.getHeight()),w=car.getWidth()*s,hh=car.getHeight()*s,l=(x+r-w)/2,top=(y+b-hh)/2;
      c.drawBitmap(car,null,new RectF(l,top,l+w,top+hh),p);
      if(lamps!=null&&SystemClock.elapsedRealtime()<flash){p.setColor(0x99fff2c0);
        c.drawCircle(l+w*lamps[0],top+hh*lamps[1],20,p);c.drawCircle(l+w*lamps[2],top+hh*lamps[3],14,p);postInvalidateDelayed(150);}}
    public boolean onTouchEvent(MotionEvent e){
      if(e.getAction()!=MotionEvent.ACTION_UP)return true;
      float x=e.getX()/k,y=e.getY()/ky;
      boolean held=e.getEventTime()-e.getDownTime()>600;
      if(parked)parked=false;
      else if(pages.tap(x,y,held)){}
      else if(x<120){int i=(int)((y-85)/70);if(y<85||i>6)return true;
        String own=sp.getString("dock"+i,null);if(own!=null){launch(own);return true;}
        if(i==0)open(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("geo:0,0")));
        else if(i==1)app(Intent.CATEGORY_APP_MUSIC);else if(i==2)open(new Intent(Intent.ACTION_DIAL));
        else if(i==3)apps();else if(i==4)dim=!dim;else if(i==5)settings();else parked=true;}
      else if(x<664){if(y>100&&y<400)flash=SystemClock.elapsedRealtime()+600;}
      else if(y>150&&y<210){Intent i=getPackageManager().getLaunchIntentForPackage("com.andrerinas.headunitrevived");
        if(i==null)android.widget.Toast.makeText(MainActivity.this,"Headunit not installed",0).show();else open(i);}
      else if(y>215&&y<280)open(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("geo:0,0")));
      else if(y>460&&mc!=null){if(x<787)mc.getTransportControls().skipToPrevious();else if(x>901)mc.getTransportControls().skipToNext();
        else if(playing())mc.getTransportControls().pause();else mc.getTransportControls().play();}
      invalidate();return true;}
  }
}
