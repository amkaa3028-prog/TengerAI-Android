from pathlib import Path
from PIL import Image,ImageFont,ImageDraw
from difflib import SequenceMatcher
import subprocess,tempfile
root=Path(__file__).resolve().parents[1]
data=root/'Source-Code/Android/app/src/main/assets'
cases=['Өр төлбөр ба хөрөнгө','Үйлдвэрийн өртөг','Ёс зүйн зарчим','Зөв хариултыг сонгоно уу.','Аль нь хамаарахгүй вэ?','Өмч = Хөрөнгө − Өр төлбөр','1. Бэлэн мөнгө 150 000 ₮','Үнэн эсвэл худал','Татварын хувь 15%','Өвөл Үүл Ёслол']
with tempfile.TemporaryDirectory() as d:
 for size in [36,19]:
  good=0
  for s in cases:
   f=ImageFont.truetype('DejaVuSans.ttf',size)
   img=Image.new('RGB',(int(f.getlength(s))+50,size*2+15),'white');ImageDraw.Draw(img).text((18,8),s,'black',font=f)
   file=Path(d)/'test.png';img.save(file)
   ans=subprocess.check_output(['tesseract',str(file),'stdout','--tessdata-dir',str(data),'-l','mon+eng','--psm','6']).decode().strip()
   print(size,s,'=>',ans);good+=ans==s
  print('Яг таарсан мөр',size,good,'/',len(cases))
