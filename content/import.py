#!/usr/bin/env python3
import json,sys,pathlib
seed=json.loads(pathlib.Path(sys.argv[1]).read_text().split('window.ADHKAR = ',1)[1].strip().rstrip(';'))
omit={'m1','e1','e17','m23','e21','m24','e22'}
refs={2:'القرآن (البقرة 255)؛ الحاكم 1/562؛ صحيح الترغيب 1/273',3:'القرآن (الإخلاص والفلق والناس)؛ أبو داود 5082؛ الترمذي 3575؛ صحيح الترمذي 3/182',20:'البخاري 3293؛ مسلم 2691'}
virtues={4: 'من قالها ثلاثاً حين يصبح وحين يمسي كفتْه من كل شيء.',
 'm2':'من قالها حين يصبح أُجير من الجن حتى يمسي.', 'e2':'من قالها حين يمسي أُجير من الجن حتى يصبح.',
 'm3':'من قرأها ثلاث مرات حين يصبح وحين يمسي كفته من كل شيء.', 'e3':'من قرأها ثلاث مرات حين يصبح وحين يمسي كفته من كل شيء.',
 'm7':'من قالها أربع مرات حين يصبح أو يمسي أعتقه الله من النار.', 'e7':'من قالها أربع مرات حين يصبح أو يمسي أعتقه الله من النار.',
 'm18':'من قالها مائة مرة حين يصبح وحين يمسي لم يأتِ أحد يوم القيامة بأفضل مما جاء به إلا أحد قال مثل ما قال أو زاد عليه.',
 'm19':'من قالها عشر مرات حين يصبح كُتبت له مائة حسنة، ومُحيت عنه مائة سيئة، وكانت له عدل رقبة، وحُفظ بها يومئذ حتى يمسي.',
 'e19':'ورد مثل فضلها لمن قالها عشر مرات حين يمسي: مائة حسنة، ومحو مائة سيئة، وعدل رقبة، والحفظ حتى يصبح.',
 'm20':'من قالها مائة مرة في يوم كانت له عدل عشر رقاب، وكُتبت له مائة حسنة، ومُحيت عنه مائة سيئة، وكانت له حرزًا من الشيطان يومه ذلك حتى يمسي.'}
virtues['e18']=virtues['m18']
rows=[]
for group in ('morning','evening'):
 for row in seed[group]:
  i=row['id']; n=row['n']
  if i in omit: continue
  ref=row['ref'] or refs[n]
  rows.append(dict(id=i,category=group,text=row['text'],repeat=row['repeat'],virtue=virtues.get(i,row['fadl']),note='تُقرأ كل سورة ثلاث مرات' if n==3 else '',source=ref))
assert len({i['id'] for i in rows})==len(rows)==39 and all(i['source'] and 0<i['repeat']<=100 for i in rows)
root=pathlib.Path(__file__).resolve().parent.parent
for p,r in [(root/'content'/'reviewed-catalog.json',rows),(root/'app'/'src'/'main'/'assets'/'adhkar.json',[{k:v for k,v in i.items() if k!='source'} for i in rows])]:
 p.write_text(json.dumps(r,ensure_ascii=False,indent=2)+'\n')
