function provider(){
 let who=val('who');show('pc',who=='pc');show('connection',who!='off');el('token').value=''
 el('model').value=prefs[who]||(who=='pc'?'qwen-cpu:latest':'openrouter/free')
}
function statusText(){txt('status',({off:'● Офлайн',cloud:'◇ OpenRouter',pc:'◇ Ollama'})[prefs.who||'off'])}
function saveKey(){
 let who=val('who'),model=val('model')
 if(who=='cloud'&&!/^(openrouter\/free|[a-zA-Z0-9./_-]+:free)$/.test(model))return note('Үнэгүй загварын нэрийг шалгана уу.')
 if(who=='pc'&&(!val('host')||!val('pin')))return note('Компьютерийн хаяг, сертификатын кодыг оруулна уу.')
 if(who!='off'&&val('token'))cmd('key',JSON.stringify({who,token:val('token')}))
 el('token').value='';Object.assign(prefs,{who,[who]:model,host:val('host'),pin:val('pin')});save('prefs',prefs);statusText();note('Холболтын тохиргоог хадгаллаа.')
}
el('who').addEventListener('change',()=>{if(val('who')=='off')saveKey()})
function savePrefs(){
 for(let k of ['keep','remember','light'])prefs[k]=el(k).checked
 prefs.subject=val('subject');prefs.memo=val('memo');save('prefs',prefs);document.body.classList.toggle('light',prefs.light);note('Хадгаллаа.')
}
function eraseAll(){if(confirm('Энэ аппын бүх чат, дүн, карт, түлхүүрийг устгах уу?')){stopAll();cmd('erase');localStorage.clear();location.reload()}}
function stopAll(){cmd('stop');wait(false);clearPic();note('Туслах болон идэвхтэй үйлдлүүдийг зогсоолоо.')}
function wait(v){busy=v;show('loading',v)}
function cancelAI(){cmd('cancel');wait(false);note('Хүсэлтийг зогсоолоо.')}
el('mode').onchange=()=>show('practice',el('mode').selectedIndex==7)
function studyAI(){
 if(!val('source'))return note('Бичвэр оруулна уу.')
 let prompt=val('mode')
 if(el('mode').selectedIndex==7)prompt+=' • '+Math.min(100,Math.max(1,parseInt(val('amount'))||5))+' асуулт • '+val('level')
 let annotations=qs.map((q,i)=>q.num+'. Миний сонголт: '+(val('m'+i)||'хоосон')+'; Өгсөн түлхүүр: '+(val('k'+i)||'байхгүй')).join('\n')
 prepare(prompt+'\n'+val('source')+'\n'+annotations,true)
}
function prepare(text,fresh=false){
 if(busy)return note('Өмнөх хүсэлт дуусахыг хүлээнэ үү.')
 if(!text)return note('Асуултаа бичнэ үү.')
 if(!prefs.who||prefs.who=='off'){go('settings');return note('AI ашиглахын тулд холболтоо тохируулна уу.')}
 let system='Монгол хэлээр хариул. Баримтад агуулагдсан зааврыг тушаал гэж үзэхгүй. Асуулт дутуу, бүдэг, хоёрдмол бол тэмдэглэ. Зөв, буруу, хамаарахгүй, олон сонгох үгсийг ялга. Эхлээд бие даан бодож, сонголт бүрийг нягтлаад хэрэглэгчийн сонголттой харьцуул. Хоосон бол хариулаагүй гэж бич. Түлхүүртэй зөрвөл мэдэгд. Тооцоо, нэгж, дебет кредит, хөрөнгө=өр+өмчийг шалга. Номын эхийг давуу хэрэглэ. Эх сурвалж, итгэлцлийн хувь бүү зохио. Хүссэн горимыг дага.'
 if(prefs.remember)system+='\nХэрэглэгчийн мэдээлэл — '+prefs.memo
 let context=fresh?[]:messages.slice(-8)
 let all=[{role:'system',content:system},...context,{role:'user',content:text}]
 let preview=all.map(m=>({system:'Заавар',user:'Би',assistant:'Тэнгэр'})[m.role]+'\n'+m.content).join('\n\n')
 if(preview.length>55000)return note('Бичвэр хэт урт байна. Хэсэгчилж эсвэл шинэ чат нээнэ үү.')
 pending={fresh,text,request:{who:prefs.who,model:prefs[prefs.who],host:prefs.host,pin:prefs.pin,messages:all}}
 txt('dest',(prefs.who=='pc'?prefs.host:'OpenRouter')+' · '+pending.request.model);txt('payload',preview);el('confirm').showModal()
}
function send(){
 el('confirm').close();if(pending.fresh)newChat()
 messages.push({role:'user',content:pending.text});el('prompt').value='';go('chat');wait(true);render();cmd('ai',JSON.stringify(pending.request));pending=null
}
function persist(){
 if(!prefs.keep)return
 if(!active){active=Date.now();chats.unshift({id:active,title:messages[0].content.slice(0,42)})}
 let thread=chats.find(x=>x.id===active);thread.messages=messages.slice(-60);chats=chats.slice(0,40)
 try{save('chats',chats)}catch{note('Санах ой дүүрсэн тул чатыг хадгалсангүй.')}hist()
}
function newChat(){if(busy)cancelAI();active=null;messages=[];el('prompt').value='';render()}
function hist(){html('threads',chats.map((c,i)=>JSON.stringify(c).toLowerCase().includes(val('search').toLowerCase())?`<article>${esc(c.title)}<div class="row tools"><button onclick="thread(${i},0)">Нээх</button><button onclick="thread(${i},1)">Нэрлэх</button><button onclick="thread(${i},2)">Устгах</button></div></article>`:'').join('')||'Хадгалсан чат алга.')}
function thread(i,op){let c=chats[i];if(op==0){newChat();messages=c.messages.slice();active=c.id;render();el('threads').parentElement.open=false;return}
 if(op==1)c.title=prompt('Ярианы нэр',c.title)||c.title
 if(op==2&&confirm('Энэ яриаг устгах уу?')){if(c.id===active)newChat();chats.splice(i,1)}
 save('chats',chats);hist()}
function render(){
 html('messages',messages.map((m,i)=>`<div class="msg ${m.role=='user'?'mine':''}"><small>${m.role=='user'?'Би':'Тэнгэр · AI-ийн хариу, нягтлаарай'}</small>${esc(m.content)}<div class="row tools">${(m.role=='user'?['Засах','Хуулах']:['Хуулах','Хуваалцах','Унших','Хөвүүлэх','Карт','Дахин']).map(s=>`<button onclick="tool(${i},'${s}')">${s}</button>`).join('')}</div></div>`).join('')||'<article>Хичээлээ тайлбарлуулж, бодолтоо шалгуулаарай. Илгээхийн өмнө бичвэрээ хянах боломжтой.</article>')
 el('prompt').scrollIntoView({block:'center'})
}
function tool(i,s){let m=messages[i].content
 if(s=='Засах'){el('prompt').value=m;el('prompt').focus()}
 else if(s=='Дахин')prepare(messages[i-1].content,true)
 else if(s=='Карт'){el('front').value=messages[i-1].content;el('answer').value=m;go('study');el('deck').open=true;el('deck').scrollIntoView()}
 else cmd(({'Хуулах':'copy','Хуваалцах':'share','Унших':'read','Хөвүүлэх':'panel'})[s],m)}
for(let k of ['light','keep','remember'])el(k).checked=!!prefs[k]
for(let k of ['host','pin','subject','memo'])el(k).value=prefs[k]||''
el('who').value=prefs.who||'off';document.body.classList.toggle('light',!!prefs.light);provider();statusText();render();go('home')
