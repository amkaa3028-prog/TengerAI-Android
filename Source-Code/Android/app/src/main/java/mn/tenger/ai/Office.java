package mn.tenger.ai;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import android.util.Xml;
import org.xmlpull.v1.*;
class Office {
 static String[] types={"image/*","application/pdf","text/plain","application/vnd.openxmlformats-officedocument.wordprocessingml.document","application/vnd.openxmlformats-officedocument.spreadsheetml.sheet","application/vnd.openxmlformats-officedocument.presentationml.presentation"};
 static String read(InputStream in,String type)throws Exception{
  if("text/plain".equals(type)){Reader r=new InputStreamReader(in,"UTF-8");char[] c=new char[60001];int n=0,k;while(n<c.length&&(k=r.read(c,n,c.length-n))>0)n+=k;if(n>60000)throw new IOException();return new String(c,0,n);}
  ZipInputStream zip=new ZipInputStream(in);ZipEntry e;TreeMap<String,byte[]> files=new TreeMap<>();int size=0,count=0;
  while((e=zip.getNextEntry())!=null){
   if(++count>1500)throw new IOException();String name=e.getName();ByteArrayOutputStream buf=new ByteArrayOutputStream();byte[] chunk=new byte[8192];int n;
   while((n=zip.read(chunk))>0){size+=n;if(size>16000000)throw new IOException();buf.write(chunk,0,n);}
   if(name.matches("word/document[.]xml|ppt/slides/slide[0-9]+[.]xml|xl/sharedStrings[.]xml|xl/worksheets/sheet[0-9]+[.]xml"))files.put(name,buf.toByteArray());
  }
  ArrayList<String> shared=new ArrayList<>();StringBuilder out=new StringBuilder();
  for(String name:files.keySet()){
   XmlPullParser p=Xml.newPullParser();p.setInput(new ByteArrayInputStream(files.get(name)),"UTF-8");boolean dict=name.contains("sharedStrings"),ref=false;String val="";
   if(!dict)out.append("\n["+name+"]\n");
   for(int t=p.next();t!=1;t=p.next()){
    String tag=p.getName();
    if(t==2){
     if("c".equals(tag))ref="s".equals(p.getAttributeValue(null,"t"));
     if("t".equals(tag)||"v".equals(tag)||"f".equals(tag)){String s=p.nextText();if(dict)val+=s;else if("v".equals(tag)&&ref)out.append(shared.get(Integer.parseInt(s)));else out.append("f".equals(tag)?"="+s+" ":s);}
    }else if(t==3){
     if("si".equals(tag)){shared.add(val);val="";}
     if("p".equals(tag)||"row".equals(tag))out.append('\n');if("c".equals(tag))out.append('\t');
    }
    if(out.length()>60000)throw new IOException();
   }
  }
  if(out.length()==0)throw new IOException();return out.toString();
 }
}
