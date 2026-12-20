package mn.tenger.ai;
import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;
import java.util.UUID;
/** Аппын түр зурагт камерын апп нэг удаа бичих эрхтэй. */
public class Photo extends ContentProvider {
 static File file(Context c){return new File(c.getCacheDir(),"capture.jpg");}
 static Uri newUri(Context c){
  file(c).delete();return Uri.parse("content://mn.tenger.ai.camera/"+UUID.randomUUID()+"/capture.jpg");
 }
 public boolean onCreate(){return true;}
 public String getType(Uri uri){return "image/jpeg";}
 public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{
  if(!"capture.jpg".equals(u.getLastPathSegment()))throw new FileNotFoundException();
  return ParcelFileDescriptor.open(file(getContext()),ParcelFileDescriptor.parseMode(mode));
 }
 public Cursor query(Uri u,String[] fields,String s,String[] a,String sort){
  if(fields==null)fields=new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE};
  MatrixCursor m=new MatrixCursor(fields);MatrixCursor.RowBuilder r=m.newRow();
  for(String f:fields)r.add(OpenableColumns.DISPLAY_NAME.equals(f)?"capture.jpg":OpenableColumns.SIZE.equals(f)?Long.valueOf(file(getContext()).length()):null);return m;
 }
 public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
 public int update(Uri u,ContentValues v,String s,String[] a){return 0;}
 public int delete(Uri u,String s,String[] a){return 0;}
}
