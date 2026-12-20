package mn.tenger.ai;
import android.content.*;
import android.security.keystore.*;
import android.util.Base64;
import javax.crypto.*;
import javax.crypto.spec.*;
import java.security.*;
import java.security.cert.*;
import javax.net.ssl.*;
import java.net.*;
import java.io.*;
import org.json.*;
import java.nio.charset.StandardCharsets;
class Net {
 volatile HttpsURLConnection con;
 volatile boolean stopped;
 String reason="Холбогдсонгүй. Сүлжээ, серверийн хаяг, загвараа шалгана уу.";
 void cancel(){stopped=true;if(con!=null)new Thread(()->con.disconnect()).start();}
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("auth",0);}
 static KeyStore store()throws Exception{KeyStore s=KeyStore.getInstance("AndroidKeyStore");s.load(null);return s;}
 static void erase(Context c)throws Exception{prefs(c).edit().clear().apply();store().deleteEntry("sky");}
 static void save(Context c,JSONObject data)throws Exception{
  KeyStore s=store();
  if(!s.containsAlias("sky")){
   KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");
   g.init(new KeyGenParameterSpec.Builder("sky",KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());g.generateKey();
  }
  Cipher a=Cipher.getInstance("AES/GCM/NoPadding");a.init(Cipher.ENCRYPT_MODE,store().getKey("sky",null));
  prefs(c).edit().putString(data.getString("who"),Base64.encodeToString(a.getIV(),2)+"."+Base64.encodeToString(a.doFinal(data.getString("token").getBytes("UTF-8")),2)).apply();
 }
 String run(Context ctx,JSONObject o)throws Exception{
  String who=o.getString("who"),model=o.getString("model");boolean pc=who.equals("pc");
  String enc=prefs(ctx).getString(who,null);
  if(enc==null){reason="Тохиргоонд холболтын түлхүүрээ хадгална уу.";throw new IOException();}
  String[] parts=enc.split("[.]");Cipher a=Cipher.getInstance("AES/GCM/NoPadding");
  a.init(Cipher.DECRYPT_MODE,store().getKey("sky",null),new GCMParameterSpec(128,Base64.decode(parts[0],2)));
  String key=new String(a.doFinal(Base64.decode(parts[1],2)),"UTF-8");
  if(!pc&&!model.matches("openrouter/free|[a-zA-Z0-9._/-]+:free")){reason="Зөвхөн үнэгүй загвар сонгоно уу.";throw new IOException();}
  String host=o.optString("host");
  if(pc&&!host.matches("(10[.]|192[.]168[.]|172[.](1[6-9]|2[0-9]|3[01])[.])[0-9.]+:[0-9]{1,5}")){reason="Дотоод сүлжээний IP хаяг, портоо шалгана уу.";throw new IOException();}
  con=(HttpsURLConnection)new URL(pc?"https://"+host+"/chat":"https://openrouter.ai/api/v1/chat/completions").openConnection();
  if(pc){
   byte[] pin=Base64.decode(o.getString("pin"),2);
   SSLContext tls=SSLContext.getInstance("TLS");
   tls.init(null,new TrustManager[]{new X509TrustManager(){
    public void checkClientTrusted(X509Certificate[] c,String s)throws CertificateException{throw new CertificateException();}
    public void checkServerTrusted(X509Certificate[] c,String s)throws CertificateException{
     try{c[0].checkValidity();if(!MessageDigest.isEqual(pin,MessageDigest.getInstance("SHA-256").digest(c[0].getEncoded())))throw new CertificateException();}catch(Exception e){throw new CertificateException(e);}
    }
    public X509Certificate[] getAcceptedIssuers(){return new X509Certificate[0];}
   }},null);con.setSSLSocketFactory(tls.getSocketFactory());
  }
  con.setInstanceFollowRedirects(false);con.setConnectTimeout(15000);con.setReadTimeout(95000);
  con.setRequestMethod("POST");con.setDoOutput(true);con.setRequestProperty("Authorization","Bearer "+key);con.setRequestProperty("Content-Type","application/json");
  byte[] body=new JSONObject().put("model",model).put("messages",o.getJSONArray("messages")).put("stream",false).toString().getBytes(StandardCharsets.UTF_8);
  if(stopped)throw new IOException();
  try{
   try(OutputStream os=con.getOutputStream()){os.write(body);}
   int code=con.getResponseCode();
   if(code!=200){reason=code==429?"Хүсэлтийн хязгаарт хүрлээ. Дараа дахин оролдоно уу.":code==401||code==403?"Түлхүүр эсвэл хандалтын эрх буруу байна.":"Серверийн алдаа ("+code+"). Загвар болон холболтоо шалгана уу.";throw new IOException();}
   try(BufferedReader r=new BufferedReader(new InputStreamReader(con.getInputStream(),"UTF-8"))){
    StringBuilder b=new StringBuilder();String line;while((line=r.readLine())!=null&&b.length()<500000)b.append(line);
    JSONObject result=new JSONObject(b.toString());JSONObject msg=pc?result.getJSONObject("message"):result.getJSONArray("choices").getJSONObject(0).getJSONObject("message");
    if(msg.isNull("content")||msg.getString("content").trim().isEmpty())throw new IOException();return msg.getString("content");
   }
  }finally{con.disconnect();}
 }
}
