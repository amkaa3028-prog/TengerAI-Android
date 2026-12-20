package mn.tenger.ai;
import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.*;
import android.hardware.display.*;
import android.media.*;
import android.media.projection.*;
import android.view.*;
import android.widget.*;
public class Shot extends Service {
 static Bitmap result;
 static synchronized Bitmap take(){Bitmap x=result;result=null;return x;}
 static synchronized void discard(){if(result!=null)result.recycle();result=null;}
 Handler h=new Handler(Looper.getMainLooper());
 MediaProjection projection;VirtualDisplay display;ImageReader reader;boolean done;
 public IBinder onBind(Intent i){return null;}
 static Notification notification(Service s,String title){
  NotificationManager mgr=s.getSystemService(NotificationManager.class);
  mgr.createNotificationChannel(new NotificationChannel("study","Хичээлийн туслах",NotificationManager.IMPORTANCE_LOW));
  PendingIntent stop=PendingIntent.getService(s,99,new Intent(s,Bubble.class).setAction("end"),PendingIntent.FLAG_IMMUTABLE);
  return new Notification.Builder(s,"study").setSmallIcon(R.drawable.wing).setContentTitle(title).setOngoing(true).addAction(new Notification.Action.Builder(null,"Бүгдийг зогсоох",stop).build()).build();
 }
 public int onStartCommand(Intent i,int flags,int start){
  try{
   startForeground(72,notification(this,"Нэг удаа дэлгэц уншиж байна"));
   projection=getSystemService(MediaProjectionManager.class).getMediaProjection(Activity.RESULT_OK,i.getParcelableExtra("consent"));
   projection.registerCallback(new MediaProjection.Callback(){public void onStop(){if(!done)finish(null);}},h);
   h.postDelayed(this::capture,550);h.postDelayed(()->finish(null),8000);
  }catch(Exception e){finish(null);}return START_NOT_STICKY;
 }
 void capture(){
  if(done)return;
  try{
   android.util.DisplayMetrics m=new android.util.DisplayMetrics();getSystemService(WindowManager.class).getDefaultDisplay().getRealMetrics(m);
   int w=m.widthPixels,y=m.heightPixels;
   reader=ImageReader.newInstance(w,y,PixelFormat.RGBA_8888,2);
   reader.setOnImageAvailableListener(r->{
    if(done)return;
    try(Image img=r.acquireLatestImage()){
     if(img==null)return;Image.Plane plane=img.getPlanes()[0];
     int stride=plane.getRowStride()/plane.getPixelStride();
     Bitmap pad=Bitmap.createBitmap(stride,y,Bitmap.Config.ARGB_8888);pad.copyPixelsFromBuffer(plane.getBuffer());
     Bitmap crop=Bitmap.createBitmap(pad,0,0,w,y);if(crop!=pad)pad.recycle();finish(crop);
    }catch(Exception|OutOfMemoryError e){finish(null);}
   },h);
   display=projection.createVirtualDisplay("Тэнгэр",w,y,m.densityDpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader.getSurface(),null,h);
  }catch(Exception e){finish(null);}
 }
 void finish(Bitmap x){
  if(done)return;done=true;release();
  if(x==null)Toast.makeText(this,"Дэлгэц уншиж чадсангүй.",Toast.LENGTH_SHORT).show();
  else{discard();result=x;new Handler(Looper.getMainLooper()).postDelayed(()->{if(result==x)discard();},30000);
   try{startActivity(new Intent(this,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("shot",true));}catch(Exception e){discard();}
  }
  stopSelf();
 }
 void release(){h.removeCallbacksAndMessages(null);if(display!=null)display.release();display=null;if(reader!=null)reader.close();reader=null;if(projection!=null)projection.stop();projection=null;if(Bubble.live!=null)Bubble.live.show();}
 public void onDestroy(){done=true;release();super.onDestroy();}
}
