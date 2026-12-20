package mn.tenger.ai;
import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import android.text.*;
import java.io.*;
final class Report {
 static void pdf(String text,OutputStream out)throws IOException{
  TextPaint p=new TextPaint(Paint.ANTI_ALIAS_FLAG);p.setTextSize(12);
  PdfDocument pdf=new PdfDocument();try{
   StaticLayout layout=StaticLayout.Builder.obtain(text,0,text.length(),p,505).setLineSpacing(3,1).build();
   int start=0,no=0;
   while(start<layout.getLineCount()){
    int y=layout.getLineTop(start),end=start+1;
    while(end<layout.getLineCount()&&layout.getLineBottom(end)-y<716)end++;
    PdfDocument.Page page=pdf.startPage(new PdfDocument.PageInfo.Builder(595,842,++no).create());
    Canvas c=page.getCanvas();Paint label=new Paint(Paint.ANTI_ALIAS_FLAG);label.setTextSize(14);label.setColor(0xff264a98);
    c.drawText("Тэнгэр AI    /    Хичээлийн дүн",45,44,label);c.drawText(""+no,520,806,label);
    c.save();c.translate(45,75);c.clipRect(0,0,505,layout.getLineTop(end)-y);c.translate(0,-y);layout.draw(c);c.restore();pdf.finishPage(page);start=end;
   }
   pdf.writeTo(out);
  }finally{pdf.close();}
 }
}
