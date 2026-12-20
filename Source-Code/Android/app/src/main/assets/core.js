'use strict'
function calculate(input){
 let s=input.replace(/\s/g,'').replace(/,/g,'.').replace(/×/g,'*').replace(/÷/g,'/').replace(/−/g,'-'),i=0
 if(!s||s.length>240)throw Error()
 function atom(){
  let n
  if(s[i]=='('){i++;n=add();if(s[i++]!=')')throw Error()}
  else if(s[i]=='-'){i++;return -atom()}
  else{let m=s.slice(i).match(/^(?:\d+(?:\.\d+)?|\.\d+)/);if(!m)throw Error();n=Number(m[0]);i+=m[0].length}
  if(s[i]=='%'){n/=100;i++}return n
 }
 function mul(){let a=atom();while(['*','/'].includes(s[i])){let op=s[i++],b=atom();a=op=='*'?a*b:a/b}return a}
 function add(){let a=mul();while(['+','-'].includes(s[i])){let op=s[i++],b=mul();a=op=='+'?a+b:a-b}return a}
 let a=add();if(i!==s.length||!Number.isFinite(a)||Math.abs(a)>Number.MAX_SAFE_INTEGER)throw Error();return +a.toPrecision(14)
}
const labels='ABCDEАБВГД12345'
function choice(x){
 let v=x.toUpperCase().split(/[,\s+]+/).filter(Boolean)
 if(v.some(a=>a.length!==1||!labels.includes(a)))return null
 return [...new Set(v)].sort().join(',')
}
function questions(src){
 let lines=src.normalize('NFC').split(/\r?\n/).map(x=>x.trim()).filter(Boolean)
 let all=[],q
 for(let line of lines){
  let title=line.match(/^(?:Асуулт\s*№?\s*)?(\d{1,3})[.)、:]\s+(.+)/iu)
  let opt=line.match(/^([✓✔☑☒●✅◉]|\[[xхXХ ]?\]|[○☐])?\s*([ABCDEАБВГД1-5])[.):、]\s*(.+)/iu)
  if(title&&q&&q.text.includes('?')&&!q.opts.length&&title[1]=='1'&&!title[2].includes('?'))title=null
  if(title&&q&&q.opts.length&&/^\d$/.test(q.opts[0].id)&&Number(title[1])===q.opts.length+1&&!title[2].includes('?'))title=null
  if(!q||title){q={num:title?title[1]:String(all.length+1),text:title?title[2]:line,opts:[],mine:[],raw:line};all.push(q);continue}
  q.raw+='\n'+line
  if(opt){let id=opt[2].toUpperCase();q.opts.push({id,text:opt[3]});if(/[✓✔☑☒●✅◉xхXХ]/.test(opt[1]||'')||/[✓✔☑✅]$/u.test(line))q.mine.push(id)}
  else if(q.opts.length)q.opts[q.opts.length-1].text+=' '+line
  else q.text+=' '+line
 }
 let seen=new Set()
 for(let x of all){
  x.negative=/буруу|биш|хамаарахгүй|орохгүй|хамаарахгүйн|тохирохгүй|худлыг/iu.test(x.text)
  x.multi=/олон|хэд хэдэн|бүгдийг|бүх зөв/iu.test(x.text)
  let key=(x.text+x.opts.map(o=>o.id+o.text).join('|')).replace(/\s+/g,' ').trim()
  x.dup=seen.has(key);seen.add(key);x.bad=x.opts.length<2||new Set(x.opts.map(o=>o.id)).size!==x.opts.length||all.filter(y=>y.num===x.num).length>1
 }
 return all
}
function grade(q,mine,key){
 let m=choice(mine),k=choice(key),allowed=x=>x!==null&&(!x||x.split(',').every(a=>q.opts.some(o=>o.id===a)))
 if(q.dup||q.bad||!allowed(m)||!allowed(k)||!k)return 'unknown'
 if(!m)return 'blank'
 return m===k?'good':'bad'
}
if(typeof module!=='undefined')module.exports={calculate,questions,grade}
