'use strict'
const el=id=>document.getElementById(id),val=id=>el(id).value.trim(),txt=(id,x)=>el(id).textContent=x,html=(id,x)=>el(id).innerHTML=x,show=(id,v)=>el(id).hidden=!v
if(!String.prototype.replaceAll)String.prototype.replaceAll=function(a,b){return this.split(a).join(b)}
const esc=x=>String(x).replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;').replaceAll('"','&quot;').replaceAll("'","&#39;")
const save=(k,v)=>localStorage.setItem(k,JSON.stringify(v)),get=(k,d)=>JSON.parse(localStorage.getItem(k)||'null')??d
let timer,tab='home',prefs=get('prefs',{}),tests=get('tests',[]),chats=get('chats',[]),cards=get('cards',[]),messages=[],busy=false,active=null,pending,qs=[],page=1,rect=[0,0,1,1],result='',scored=false
const names=['home','chat','study','stats','settings']
document.querySelector('nav').innerHTML=['Нүүр','AI чат','Хичээл','Статистик','Тохиргоо'].map((s,i)=>`<button onclick="go('${names[i]}')"><svg viewBox="0 0 24 24"><path d="${['M3 10 12 3 21 10V21H15V14H9V21H3Z','M4 4H20V17H10L4 21Z M8 9H16M8 13H13','M12 6Q7 3 2 5V19Q7 17 12 20Q17 17 22 19V5Q17 3 12 6V20','M4 20V12H7V20Z M11 20V4H14V20Z M18 20V8H21V20Z','M3 7H9M14 7H21M3 17H14M19 17H21M9 7a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0M14 17a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0'][i]}"/></svg>${s}</button>`).join('')
function go(s){if(!names.includes(s))return;tab=s;names.forEach((x,i)=>{show(x,x==s);document.querySelectorAll('nav button')[i].className=x==s?'on':''});window.scrollTo(0,0);if(s=='stats'||s=='home')stats();if(s=='chat')hist();if(s=='study')deck()}
function back(){if(el('confirm').open)el('confirm').close();else if(tab!='home')go('home');else cmd('hide')}
function note(s){clearTimeout(timer);txt('toast',s);show('toast',true);timer=setTimeout(()=>show('toast',false),4300)}
function cmd(op,arg=''){if(window.Sky)Sky.cmd(op,String(arg));else note('Энэ үйлдэл Android апп дотор ажиллана.')}
function receive(type,data){
 switch(type){
 case 'open':go(data);break
 case 'error':case 'note':note(data);if(type=='error'){wait(false);scanning(false)}break
 case 'image':go('study');el('pic').src='data:image/jpeg;base64,'+data;show('photo',true);resetCrop();break
 case 'page':show('pdf',!!data);page=parseInt(data);txt('pageNo',data);break
 case 'ocr':{let o=JSON.parse(data);scanning(false);html('raw',esc(o.raw).replace(/([0-9]+|[₮%=ӨҮЁөүё])/gu,'<mark>$1</mark>'));show('origin',true);txt('hint',(o.low?'⚠ Зарим үг бүдэг байна. ':'')+'Тоо, %, ₮, = болон сонголтыг эх зурагтай тулгаарай. Тодруулсан тэмдэгтийг нягтална уу.');insert(o.raw);break}
 case 'text':clearPic();show('origin',false);insert(data);break
 case 'voice':el('prompt').value+=' '+data;break
 case 'reply':if(!busy)return;wait(false);messages.push({role:'assistant',content:data});persist();render();txt('status','Хариу ирлээ');break
 }
}
function pick(){cmd('pick')}
function insert(s){go('study');el('source').value=(el('append').checked?val('source')+'\n':'')+s;invalidate();el('source').scrollIntoView({block:'center'})}
function clearPic(){show('photo',false);show('pdf',false);el('pic').removeAttribute('src');cmd('clear')}
function wipe(){clearPic();show('origin',false);txt('raw','');el('source').value='';invalidate()}
function resetCrop(){rect=[0,0,1,1];draw()}
function draw(){let [a,b,c,d]=rect;el('rect').style.inset=`${b*100}% ${100-c*100}% ${100-d*100}% ${a*100}%`}
let start
function point(e){let r=el('pic').getBoundingClientRect();return [(e.clientX-r.left)/r.width,(e.clientY-r.top)/r.height].map(x=>Math.max(0,Math.min(1,x)))}
el('crop').onpointerdown=e=>{start=point(e);el('crop').setPointerCapture(e.pointerId)}
el('crop').onpointermove=e=>{if(start){let [x,y]=point(e),[a,b]=start;rect=[Math.min(x,a),Math.min(y,b),Math.max(x,a),Math.max(y,b)];draw()}}
el('crop').onpointerup=el('crop').onpointercancel=()=>{start=null}
function scanning(v){el('scan').disabled=v;txt('scan',v?'Таньж байна…':'Бичвэр таних')}
function scan(){scanning(true);cmd('ocr',JSON.stringify([...rect,el('dark').checked,el('mixed').checked]))}
function sample(){if(val('source')&&!confirm('Бичвэрийг жишээгээр солих уу?'))return;wipe();el('source').value='1. Хөрөнгө 800, өр төлбөр 300 бол өмч хэд вэ?\nА. 1100\n✓ Б. 500\nВ. 300\n2. Аль нь хөрөнгөд хамаарахгүй вэ?\n✓ A. Бэлэн мөнгө\nB. Өглөг\nC. Авлага';parse();el('k0').value='Б';el('k1').value='B';note('Жишээний түлхүүр бөглөгдсөн. Сонголтоо шалгаарай.')}
function invalidate(){qs=[];result='';scored=false;html('review','')}
el('source').oninput=invalidate
function parse(){
 invalidate();qs=questions(val('source'))
 if(!qs.length)return note('Эхлээд асуултаа оруулна уу.')
 if(qs.length>150){qs=[];return note('150 хүртэлх асуултаар хувааж оруулна уу.')}
 html('review',qs.map((q,i)=>`<article><small>№ ${esc(q.num)} ${q.negative?' • Үгүйсгэсэн утгыг нягтал':''} ${q.multi?' • Олон сонголт':''}</small><h2>${esc(q.text)}</h2>${q.opts.map(o=>`<div>${o.id}. ${esc(o.text)}</div>`).join('')}${q.dup||q.bad?'<p class="unknown">Давхардсан эсвэл дутуу. Эх бичвэрээ шалгана уу.</p>':''}<div class="row"><label>Миний сонголт<input id="m${i}" value="${q.mine.join(',')}" oninput="changed()"></label><label>Зөв түлхүүр<input id="k${i}" placeholder="А,В" oninput="changed()"></label></div><b id="r${i}"></b></article>`).join('')+`<p>Олон сонголтыг таслалаар ялгана. Кирилл, латин үсгийг ижилсүүлэхгүй. Зөвхөн мэдэж буй түлхүүрээ оруулна уу.</p><button id="grade" class="full primary" onclick="check()">Түлхүүртэй тулгах</button><article id="summary" hidden></article>`)
}
const state={good:'✓ Зөв',bad:'✕ Буруу',blank:'○ Хариулаагүй',unknown:'? Тодорхойгүй'}
function changed(){if(!scored)return;scored=false;result='';show('summary',false);qs.forEach((q,i)=>txt('r'+i,''))}
function check(){
 if(scored)return note('Энэ хувилбарыг аль хэдийн шалгасан.')
 let t={good:0,bad:0,blank:0,unknown:0,date:Date.now(),subject:prefs.subject||'Ерөнхий',rows:[]}
 qs.forEach((q,i)=>{let m=val('m'+i),k=val('k'+i),r=grade(q,m,k);t[r]++;txt('r'+i,state[r]);el('r'+i).className=r;t.rows.push(`${q.num}. ${q.text}\n${state[r]} · Минийх — ${m||'—'} · Түлхүүр — ${k||'—'}`)})
 result=summary(t)+'\n'+t.rows.join('\n');scored=true
 if(t.good+t.bad){tests.unshift(t);tests=tests.slice(0,120);if(prefs.keep)save('tests',tests)}
 show('summary',true);html('summary',esc(summary(t))+'<br><button onclick="cmd(\'panel\',result)">Хөвөгч үр дүн</button>');el('summary').scrollIntoView({block:'center'})
}
function summary(t){let n=t.good+t.bad;return `Нийт ${n+t.unknown+t.blank} · Зөв ${t.good} · Буруу ${t.bad} · Тодорхойгүй ${t.unknown} · Хариулаагүй ${t.blank}. ${n?'Шалгасан '+n+' хариултын '+Math.round(t.good/n*100)+'% зөв.':'Тооцох дүн алга.'}`}
function stats(){
 let total={good:0,bad:0,unknown:0,blank:0},by=new Map()
 tests.forEach(t=>{for(let k in total)total[k]+=t[k];let u=by.get(t.subject)||[0,0];u[0]+=t.good;u[1]+=t.good+t.bad;by.set(t.subject,u)})
 let n=total.good+total.bad
 txt('today',n?summary(total):'Эхний тестээ шалгасны дараа энд дүн харагдана.')
 html('report',`<article><strong class="num">${n?Math.round(total.good*100/n)+'%':'—'}</strong><p>${summary(total)}</p>${[...by].map(([s,v])=>esc(s)+' · '+v.join('/')+'<progress value="'+v[0]+'" max="'+v[1]+'"></progress>').join('')}<small>Зөвхөн түлхүүртэй тулгасан хариултаас тооцов. Дахин шалгасан оролдлого бүр тусдаа.</small></article>`+tests.map((t,i)=>`<details><summary>${esc(t.subject)} · ${new Date(t.date).toLocaleDateString()} · ${t.good}/${t.good+t.bad}</summary><div class="out">${esc(t.rows.join('\n'))}</div><button onclick="removeTest(${i})">Устгах</button></details>`).join(''))
}
function removeTest(i){if(confirm('Дүнг устгах уу?')){tests.splice(i,1);save('tests',get('tests',[]).filter(t=>tests.some(x=>x.date==t.date)));stats()}}
el('formula').onchange=()=>{el('expr').placeholder=['120000 × 15%','800;300','500;500','10000;1000;3'][el('formula').selectedIndex]}
function compute(){try{let f=el('formula').selectedIndex,a=val('expr').split(';').map(calculate);if(a.length!=[1,2,2,3][f]||f===3&&a[2]<=0)throw Error();let v=f===0?a[0]:(a[0]-a[1])/(f===3?a[2]:1);txt('sum','Хариу — '+Number(v.toPrecision(14))+(f==2?(Math.abs(v)<1e-9?' · Тэнцсэн':' · Зөрүүтэй'):''))}catch{txt('sum','Утгуудаа жишээний дагуу оруулна уу. Тэгээр хувааж болохгүй.')}}
function card(){if(!val('front')||!val('answer'))return;cards.unshift({q:val('front'),a:val('answer'),due:0,days:0});save('cards',cards);el('front').value=el('answer').value='';deck()}
function deck(){html('cards',cards.map((c,i)=>`<details><summary>${esc(c.q)} · ${c.due>Date.now()?new Date(c.due).toLocaleDateString():'Давтах'}</summary>${esc(c.a)}<div class="row"><button onclick="rate(${i},1)">Мэднэ</button><button onclick="rate(${i},0)">Дахих</button><button onclick="rate(${i},-1)">Устгах</button></div></details>`).join(''))}
function rate(i,v){let c=cards[i];if(v<0)cards.splice(i,1);else{c.days=v?Math.min(90,c.days*2||1):0;c.due=Date.now()+86400000*c.days}save('cards',cards);deck()}


function exportReport(){
 if(!tests.length)return note('Тайлан гаргах дүн алга.')
 cmd('pdf',tests.map(t=>new Date(t.date).toLocaleDateString()+' · '+t.subject+'\n'+summary(t)+'\n'+t.rows.join('\n')).join('\n\n'))
}
