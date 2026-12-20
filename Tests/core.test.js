const assert=require('node:assert/strict'),{questions,grade,calculate}=require('../Source-Code/Android/app/src/main/assets/core.js')
let n=0
function eq(x,y){assert.deepEqual(x,y);n++}
const raw='1. Аль нь зөв биш вэ?\nА. Өвөл\n✓ Б. Үүл\nВ. Ёс\n2. Олон хариулт сонгоно уу.\n[x] A. Хөрөнгө\nB. Өглөг\n☑ C. Авлага\n3. Хэд вэ?\n1. 120\n2. 150\n4. Хариулт дутуу\nA. 10\n5. Аль нь зөв биш вэ?\nА. Өвөл\n✓ Б. Үүл\nВ. Ёс'
let q=questions(raw)
eq(q.length,5);eq(q[0].negative,true);eq(q[0].mine,['Б']);eq(q[1].multi,true);eq(q[1].mine,['A','C']);eq(q[2].opts.length,2)
eq(grade(q[0],'Б','Б'),'good');eq(grade(q[0],'Б','А'),'bad');eq(grade(q[0],'B','Б'),'unknown')
eq(grade(q[1],'A,C','C,A'),'good');eq(grade(q[1],'','B'),'blank');eq(grade(q[2],'2',''),'unknown');eq(grade(q[3],'A','A'),'unknown');eq(q[4].dup,true)
eq(calculate('120000 × 15%'),18000);eq(calculate('(1000 - 100) ÷ 3'),300);eq(calculate('0,1+0.2'),0.3)
for(const x of ['2/0','1+','foo()', '3.4.3','2(3)']){assert.throws(()=>calculate(x));n++}
console.log(n,'шалгалт амжилттай')
