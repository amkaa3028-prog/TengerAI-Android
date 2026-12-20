package mn.tenger.ai;
import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.webkit.*;
import android.graphics.*;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.provider.*;
import android.speech.*;
import android.speech.tts.*;
import android.widget.Toast;
import com.googlecode.tesseract.android.TessBaseAPI;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

public class Main extends Activity {
 WebView web;
 ExecutorService work=Executors.newSingleThreadExecutor();
 TextToSpeech speech;
 boolean voice;
 volatile boolean ready;
 volatile int serial;
 volatile Net net;
 PdfRenderer pdf;
 Bitmap bitmap;
 Uri camera; String report;
 void emit(String type,String text){
  runOnUiThread(()->{if(!isDestroyed()&&ready)web.evaluateJavascript("receive("+JSONObject.quote(type)+","+JSONObject.quote(text)+")",null);});
 }
 void error(String msg){emit("error",msg);}
 protected void onCreate(Bundle b){
  super.onCreate(b);
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  web=new WebView(this); web.setBackgroundColor(0xff070a12);
  setContentView(web);
  web.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i.consumeSystemWindowInsets();});
  WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowContentAccess(false);s.setAllowFileAccess(false);s.setBlockNetworkLoads(true);
  web.addJavascriptInterface(new Bridge(),"Sky");
  if(b!=null&&b.getString("camera")!=null)camera=Uri.parse(b.getString("camera"));else Photo.file(this).delete();
  web.setWebChromeClient(new WebChromeClient(){
   public boolean onJsConfirm(WebView v,String u,String msg,JsResult r){
    new AlertDialog.Builder(Main.this).setMessage(msg).setPositiveButton("Тийм",(d,w)->r.confirm()).setNegativeButton("Болих",(d,w)->r.cancel()).setOnCancelListener(d->r.cancel()).show();return true;
   }
   public boolean onJsPrompt(WebView v,String u,String msg,String value,JsPromptResult r){
    android.widget.EditText input=new android.widget.EditText(Main.this);input.setText(value);
    new AlertDialog.Builder(Main.this).setTitle(msg).setView(input).setPositiveButton("Хадгалах",(d,w)->r.confirm(input.getText().toString())).setNegativeButton("Болих",(d,w)->r.cancel()).setOnCancelListener(d->r.cancel()).show();return true;
   }
  });
  web.setWebViewClient(new WebViewClient(){
   public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}
   public void onPageFinished(WebView v,String url){ready=true;handle(getIntent());}
  });
  web.loadUrl("file:///android_asset/index.html");
 }
 protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);if(ready)handle(i);}
 void handle(Intent i){
  if(i.getBooleanExtra("shot",false)){
   i.removeExtra("shot");Bitmap x=Shot.take();
   if(x!=null)work.execute(()->preview(x));else error("Дэлгэцийн зураг ирсэнгүй. Дахин оролдоно уу.");
  }
  if(i.hasExtra("open")){emit("open",i.getStringExtra("open"));i.removeExtra("open");}
 }
 public void onBackPressed(){if(ready)web.evaluateJavascript("back()",null);else super.onBackPressed();}
 void preview(Bitmap x){
  if(x==null){error("Зургийг нээж чадсангүй.");return;}
  if(bitmap!=null&&bitmap!=x)bitmap.recycle();bitmap=x;
  double scale=Math.min(1,1100.0/Math.max(x.getWidth(),x.getHeight()));
  Bitmap p=Bitmap.createScaledBitmap(x,(int)Math.max(1,x.getWidth()*scale),(int)Math.max(1,x.getHeight()*scale),true);
  ByteArrayOutputStream o=new ByteArrayOutputStream();p.compress(Bitmap.CompressFormat.JPEG,88,o);
  if(p!=x)p.recycle();
  emit("image",android.util.Base64.encodeToString(o.toByteArray(),2));
 }
 void page(int n){
  if(pdf==null||n<0||n>=pdf.getPageCount()){error("Ийм хуудас алга.");return;}
  try(PdfRenderer.Page p=pdf.openPage(n)){
   float k=2300f/Math.max(p.getWidth(),p.getHeight());
   Bitmap x=Bitmap.createBitmap(Math.max(1,(int)(k*p.getWidth())),Math.max(1,(int)(k*p.getHeight())),Bitmap.Config.ARGB_8888);
   x.eraseColor(Color.WHITE);p.render(x,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);emit("page",(n+1)+"/"+pdf.getPageCount());preview(x);
  }catch(Exception e){error("Хуудсыг уншиж чадсангүй.");}
 }
 void clear(){if(bitmap!=null)bitmap.recycle();bitmap=null;if(pdf!=null)pdf.close();pdf=null;}
 void load(Uri u){
  try{
   clear();emit("page","");ContentResolver cr=getContentResolver();String type=cr.getType(u);
   if("application/pdf".equals(type)){pdf=new PdfRenderer(cr.openFileDescriptor(u,"r"));page(0);}
   else if(type!=null&&type.startsWith("image/")){
    preview(ImageDecoder.decodeBitmap(ImageDecoder.createSource(cr,u),(d,info,src)->{
     d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
     int m=Math.max(info.getSize().getWidth(),info.getSize().getHeight());if(m>2900)d.setTargetSize(Math.max(1,(int)(info.getSize().getWidth()*2900.0/m)),Math.max(1,(int)(info.getSize().getHeight()*2900.0/m)));
    }));
   }else try(InputStream in=cr.openInputStream(u)){emit("text",Office.read(in,type));}
  }catch(Exception|OutOfMemoryError e){error("Файл нээгдсэнгүй. Хэмжээ, төрөл, нууц үгийг шалгана уу.");}
 }
 void read(double a,double b,double c,double d,boolean dark,boolean mixed){
  if(bitmap==null){error("Эхлээд зураг оруулна уу.");return;}
  TessBaseAPI api=null;
  try{
   File dir=new File(getFilesDir(),"tessdata");dir.mkdirs();
   for(String lang:mixed?new String[]{"mon","eng"}:new String[]{"mon"}){File data=new File(dir,lang+".traineddata");
   try(InputStream in=getAssets().open(data.getName())){
    if(data.length()!=in.available())try(OutputStream out=new FileOutputStream(data)){byte[] buf=new byte[16384];int n;while((n=in.read(buf))>0)out.write(buf,0,n);}
   }
   }
   int w=bitmap.getWidth(),h=bitmap.getHeight();
   Rect src=new Rect((int)(w*a),(int)(h*b),(int)(w*c),(int)(h*d));
   if(src.width()<10||src.height()<10)throw new IOException();
   float z=Math.min(2f,2650f/Math.max(src.width(),src.height()));
   Bitmap x=Bitmap.createBitmap((int)(src.width()*z),(int)(src.height()*z),Bitmap.Config.ARGB_8888);
   Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);ColorMatrix grey=new ColorMatrix();grey.setSaturation(0);
   float v=dark?-1.35f:1.35f,k=dark?300:-45;
   grey.postConcat(new ColorMatrix(new float[]{v,0,0,0,k,0,v,0,0,k,0,0,v,0,k,0,0,0,1,0}));
   paint.setColorFilter(new ColorMatrixColorFilter(grey));new Canvas(x).drawBitmap(bitmap,src,new Rect(0,0,x.getWidth(),x.getHeight()),paint);
   api=new TessBaseAPI();if(!api.init(getFilesDir().getAbsolutePath(),mixed?"mon+eng":"mon"))throw new IOException();
   api.setPageSegMode(TessBaseAPI.PageSegMode.PSM_SINGLE_BLOCK);api.setImage(x);String raw=api.getUTF8Text();
   if(raw==null||raw.trim().isEmpty())throw new IOException();
   emit("ocr",new JSONObject().put("raw",raw).put("low",api.meanConfidence()<75).toString());x.recycle();
  }catch(Exception|LinkageError|OutOfMemoryError e){error("Бичвэр танигдсангүй. Зургаа ойртуулж, бараан дэвсгэрийн тохиргоог шалгана уу.");}
  finally{if(api!=null)api.recycle();}
 }
 void say(String s){
  if(speech==null)speech=new TextToSpeech(this,status->{voice=status==0&&speech.setLanguage(Locale.forLanguageTag("mn-MN"))>=0;if(voice)say(s);else error("Монгол дуу хоолой төхөөрөмжид алга.");});
  else if(voice)speech.speak(s.substring(0,Math.min(3900,s.length())),0,null,"mn");else error("Монгол дуу хоолой олдсонгүй.");
 }
 void stopAI(){serial++;if(net!=null)net.cancel();}
 void stopAll(){stopAI();if(speech!=null)speech.stop();stopService(new Intent(this,Bubble.class));stopService(new Intent(this,Shot.class));Shot.discard();work.execute(this::clear);}
 class Bridge {
  @JavascriptInterface public void cmd(String op,String arg){runOnUiThread(()->{
   try{switch(op){
    case "hide":moveTaskToBack(true);break;
    case "pdf":report=arg;startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/pdf").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"Tenger.pdf"),4);break;
    case "pick":startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").putExtra(Intent.EXTRA_MIME_TYPES,Office.types),1);break;
    case "camera":camera=Photo.newUri(Main.this);startActivityForResult(new Intent(MediaStore.ACTION_IMAGE_CAPTURE).putExtra(MediaStore.EXTRA_OUTPUT,camera).addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_READ_URI_PERMISSION),2);break;
    case "voice":startActivityForResult(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE,"mn-MN").putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM),3);break;
    case "read":say(arg);break;
    case "quiet":if(speech!=null)speech.stop();break;
    case "copy":((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Тэнгэр",arg));break;
    case "share":startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,arg),"Хуваалцах"));break;
    case "clear":work.execute(Main.this::clear);break;
    case "page":int n=Integer.parseInt(arg);work.execute(()->page(n));break;
    case "turn":work.execute(()->{if(bitmap!=null){Matrix m=new Matrix();m.postRotate(90);preview(Bitmap.createBitmap(bitmap,0,0,bitmap.getWidth(),bitmap.getHeight(),m,true));}});break;
    case "ocr":JSONArray r=new JSONArray(arg);work.execute(()->read(r.optDouble(0),r.optDouble(1),r.optDouble(2),r.optDouble(3),r.optBoolean(4),r.optBoolean(5)));break;
    case "bubble":
     if(!Settings.canDrawOverlays(Main.this)){startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));error("Давхар харуулахыг зөвшөөрөөд товчийг дахин дарна уу.");break;}
     if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},8);
     startForegroundService(new Intent(Main.this,Bubble.class));break;
    case "panel":if(Bubble.live!=null){Bubble.live.panel(arg);moveTaskToBack(true);}else error("Эхлээд хөвөгч туслахаа асаана уу.");break;
    case "stop":stopAll();break;
    case "cancel":stopAI();break;
    case "erase":Net.erase(Main.this);emit("note","Түлхүүрүүдийг устгалаа.");break;
    case "key":Net.save(Main.this,new JSONObject(arg));emit("note","Түлхүүрийг шифрлэж хадгаллаа.");break;
    case "ai":stopAI();int id=serial;Net call=new Net();net=call;
     new Thread(()->{try{String result=call.run(Main.this,new JSONObject(arg));if(id==serial)emit("reply",result);}
     catch(Exception e){if(id==serial)error(call.reason);}}).start();break;
   }}catch(Exception e){error("Үйлдэл амжилтгүй. Төхөөрөмжийн боломж болон зөвшөөрлөө шалгана уу.");}
  });}
 }
 protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);if(camera!=null)b.putString("camera",camera.toString());}
 protected void onActivityResult(int req,int res,Intent i){
  if(req==2&&camera!=null){
   Uri u=camera;camera=null;revokeUriPermission(u,Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_READ_URI_PERMISSION);
   if(res==RESULT_OK)work.execute(()->{try{load(u);}finally{Photo.file(this).delete();}});else Photo.file(this).delete();return;
  }
  if(res!=RESULT_OK||i==null){emit("note","Үйлдлийг цуцаллаа.");return;}
  if(req==4){String content=report;report=null;work.execute(()->{try(OutputStream out=getContentResolver().openOutputStream(i.getData())){Report.pdf(content,out);emit("note","Тайланг хадгаллаа.");}catch(Exception ex){error("Тайлан хадгалагдсангүй.");}});return;}
  if(req==1)work.execute(()->load(i.getData()));
  if(req==2)work.execute(()->preview(i.getParcelableExtra("data")));
  if(req==3){ArrayList<String> v=i.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);if(v!=null&&!v.isEmpty())emit("voice",v.get(0));}
 }
 protected void onDestroy(){ready=false;stopAI();work.execute(this::clear);work.shutdown();if(speech!=null)speech.shutdown();web.destroy();super.onDestroy();}
}
