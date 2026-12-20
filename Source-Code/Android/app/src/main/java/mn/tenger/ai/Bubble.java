package mn.tenger.ai;
import android.app.*;
import android.content.*;
import android.os.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
public class Bubble extends Service {
 static Bubble live;
 WindowManager wm;WindowManager.LayoutParams pos;LinearLayout box;ImageView icon;
 public IBinder onBind(Intent i){return null;}
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 int width(){return getResources().getDisplayMetrics().widthPixels;}
 int height(){return getResources().getDisplayMetrics().heightPixels;}
 public int onStartCommand(Intent i,int f,int id){
  if(i==null||"end".equals(i.getAction())){stopService(new Intent(this,Shot.class));Shot.discard();stopSelf();return START_NOT_STICKY;}
  try{
   startForeground(71,Shot.notification(this,"Тэнгэр • Хөвөгч туслах"));
   if(box!=null){show();return START_NOT_STICKY;}
   wm=getSystemService(WindowManager.class);
   pos=new WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_SECURE,PixelFormat.TRANSLUCENT);
   pos.gravity=Gravity.TOP|Gravity.LEFT;pos.x=getSharedPreferences("pos",0).getInt("x",width());pos.y=getSharedPreferences("pos",0).getInt("y",height()/3);
   box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);icon=new ImageView(this);icon.setImageResource(R.drawable.wing);icon.setContentDescription("Тэнгэр туслах");icon.setClickable(true);
   icon.setOnClickListener(v->menu());icon.setOnLongClickListener(v->{open("settings");return true;});
   icon.setOnTouchListener(new View.OnTouchListener(){float a,b;int x,y;boolean dragged;
    public boolean onTouch(View v,MotionEvent e){
     if(e.getAction()==0){a=e.getRawX();b=e.getRawY();x=pos.x;y=pos.y;dragged=false;}
     if(e.getAction()==2){int dx=(int)(e.getRawX()-a),dy=(int)(e.getRawY()-b);if(Math.abs(dx)+Math.abs(dy)>dp(6)){dragged=true;v.cancelLongPress();pos.x=Math.min(width()-dp(56),Math.max(0,x+dx));pos.y=Math.min(height()-dp(100),Math.max(0,y+dy));wm.updateViewLayout(box,pos);}}
     if(e.getAction()==1&&dragged){pos.x=pos.x>width()/2?width()-dp(56):0;getSharedPreferences("pos",0).edit().putInt("x",pos.x).putInt("y",pos.y).apply();wm.updateViewLayout(box,pos);v.setPressed(false);return true;}return false;
    }});
   wm.addView(box,pos);live=this;show();
  }catch(Exception e){Toast.makeText(this,"Хөвөгч товчийн зөвшөөрлөө шалгана уу.",Toast.LENGTH_SHORT).show();stopSelf();}
  return START_NOT_STICKY;
 }
 void frame(boolean small){
  box.removeAllViews();box.setVisibility(View.VISIBLE);GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff182c53,0xff101625});bg.setCornerRadius(dp(small?30:18));bg.setStroke(dp(1),0xff4285ff);box.setBackground(bg);
  pos.width=small?dp(56):Math.min(width()-dp(18),dp(296));pos.x=Math.max(0,Math.min(width()-pos.width,getSharedPreferences("pos",0).getInt("x",width())));wm.updateViewLayout(box,pos);
 }
 void show(){frame(true);box.addView(icon,dp(56),dp(56));}
 void item(String s,Runnable action){TextView v=new TextView(this);v.setText(s);v.setTextColor(Color.WHITE);v.setTextSize(16);v.setPadding(dp(18),dp(12),dp(16),dp(12));v.setOnClickListener(t->action.run());box.addView(v,-1,-2);}
 void open(String s){show();startActivity(new Intent(this,Main.class).putExtra("open",s).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}
 void menu(){
  frame(false);item("◎   Дэлгэц унших",()->{box.setVisibility(View.GONE);try{startActivity(new Intent(this,Ask.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}catch(Exception e){show();}});
  item("✓   Тест шалгах",()->open("study"));item("✦   AI чат",()->open("chat"));item("−   Хураах",this::show);item("×   Бүгдийг зогсоох",()->{stopService(new Intent(this,Shot.class));stopSelf();});
 }
 void panel(String s){
  frame(false);ScrollView sc=new ScrollView(this);TextView tv=new TextView(this);tv.setText(s);tv.setTextSize(16);tv.setTextColor(Color.WHITE);tv.setPadding(dp(16),dp(14),dp(16),dp(14));sc.addView(tv);box.addView(sc,-1,Math.min(height()/3,dp(310)));
  item("Хуулах",()->getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Хариу",s)));item("Чат нээх",()->open("chat"));item("Хураах",this::show);item("Хаах",this::stopSelf);
 }
 public void onDestroy(){live=null;if(box!=null&&box.isAttachedToWindow())wm.removeView(box);super.onDestroy();}
}
