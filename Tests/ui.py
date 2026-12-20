from pathlib import Path
from playwright.sync_api import sync_playwright
import json
root=Path(__file__).resolve().parents[1]
with sync_playwright() as p:
 b=p.chromium.launch(executable_path=__import__('os').getenv('CHROME'),args=['--no-sandbox'])
 page=b.new_page(viewport={'width':390,'height':830})
 errors=[]
 page.on('pageerror',lambda e:errors.append(str(e)))
 page.add_init_script("window.calls=[];window.Sky={cmd:(op,arg)=>calls.push([op,arg])}")
 page.goto((root/'Source-Code/Android/app/src/main/assets/index.html').as_uri())
 page.set_default_timeout(2400)
 page.screenshot(path='screen.png')
 print(errors, page.locator('body').inner_text()[:300],flush=True)
 page.locator('nav button').nth(2).click()
 page.get_by_text('Жишээ тест',exact=True).click()
 page.locator('#grade').click()
 print(page.locator('#summary').inner_text())
 assert '50%' in page.locator('#summary').inner_text()
 page.locator('#m1').fill('B')
 page.locator('#grade').click()
 assert '100%' in page.locator('#summary').inner_text()
 page.evaluate("go('settings')")
 page.select_option('#who','cloud')
 page.evaluate("saveKey();go('chat')")
 page.fill('#prompt','Өнөөдөр үр дүнгээ шалгая')
 page.evaluate("prepare(val('prompt'))")
 assert page.locator('dialog').is_visible()
 assert not page.evaluate("calls.some(x=>x[0]=='ai')")
 page.evaluate('send()')
 assert page.evaluate("calls.filter(x=>x[0]=='ai').length")==1
 page.evaluate("""receive('reply','<img src=x onerror=alert(1)>')""")
 assert not page.locator('#messages img').count()
 page.evaluate("go('study');receive('ocr',JSON.stringify({raw:'Өвөл Үүл Ёс',low:true}))")
 assert page.locator('#source').input_value()=='Өвөл Үүл Ёс'
 for w in [320,384,480,768]:
  page.set_viewport_size({'width':w,'height':720})
  for s in ['home','chat','study','stats','settings']:
   page.evaluate('(s)=>go(s)',s)
   assert page.evaluate('document.documentElement.scrollWidth<=innerWidth'),(w,s)
 print('UI OK',errors);assert not errors
