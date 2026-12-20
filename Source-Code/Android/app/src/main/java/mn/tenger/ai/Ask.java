package mn.tenger.ai;
import android.app.*;
import android.os.*;
import android.content.*;
import android.media.projection.*;
public class Ask extends Activity {
 protected void onCreate(Bundle b){super.onCreate(b);if(b==null)try{startActivityForResult(getSystemService(MediaProjectionManager.class).createScreenCaptureIntent(),12);}catch(Exception e){cancel();}}
 void cancel(){if(Bubble.live!=null)Bubble.live.show();finish();}
 protected void onActivityResult(int code,int result,Intent data){
  if(result==RESULT_OK&&data!=null)try{startForegroundService(new Intent(this,Shot.class).putExtra("consent",data));finish();return;}catch(Exception ignored){}
  cancel();
 }
}
