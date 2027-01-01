"""Checks firestore.rules against Google's local Firestore emulator. Nothing reaches the real project.

Run from the project folder:  python3 tools/rules_test.py
Needs Java and the emulator, once:
  mkdir -p ~/.cache/firebase/emulators && cd ~/.cache/firebase/emulators && curl -O \\
  https://storage.googleapis.com/firebase-preview-drop/emulator/cloud-firestore-emulator-v1.19.8.jar
"""
import json,base64,time,urllib.request,urllib.error,sys,subprocess,os
ROOT=os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAR=os.path.expanduser('~/.cache/firebase/emulators/cloud-firestore-emulator-v1.19.8.jar')
H='http://127.0.0.1:8787'; P='projects/demo-med/databases/(default)'; D=P+'/documents'
J=os.path.join(os.environ['JAVA_HOME'],'bin/java') if 'JAVA_HOME' in os.environ else 'java'
srv=subprocess.Popen([J,'-jar',JAR,'--host=127.0.0.1','--port=8787','--rules='+ROOT+'/firestore.rules'],stdout=subprocess.DEVNULL,stderr=subprocess.STDOUT)
def tok(u):
    if u=='owner': return 'owner'
    e=lambda o: base64.urlsafe_b64encode(json.dumps(o).encode()).decode().rstrip('=')
    n=int(time.time()); return e({'alg':'none','typ':'JWT'})+'.'+e({'sub':u,'user_id':u,'iss':'https://securetoken.google.com/demo-med','aud':'demo-med','iat':n,'exp':n+3600,'email':u+'@example.com'})+'.'
def call(u,path,body=None,method=None):
    q=urllib.request.Request(H+'/v1/'+path,data=None if body is None else json.dumps(body).encode(),method=method,headers={'Content-Type':'application/json','Authorization':'Bearer '+tok(u)})
    try: return 200,json.load(urllib.request.urlopen(q,timeout=20))
    except urllib.error.HTTPError as e: return e.code,e.read().decode()
def v(x):
    if isinstance(x,bool): return {'booleanValue':x}
    if isinstance(x,int): return {'integerValue':str(x)}
    if isinstance(x,list): return {'arrayValue':{'values':[v(i) for i in x]}}
    if isinstance(x,dict): return {'mapValue':{'fields':{k:v(i) for k,i in x.items()}}}
    if isinstance(x,tuple): return {'timestampValue':x[0]}
    return {'stringValue':x}
def W(path,data,now=(),inc=(),mask=None):
    w={'update':{'name':D+'/'+path,'fields':{k:v(x) for k,x in data.items()}}}
    if mask is not None: w['updateMask']={'fieldPaths':mask}
    t=[{'fieldPath':k,'setToServerValue':'REQUEST_TIME'} for k in now]+[{'fieldPath':k,'increment':v(1)} for k in inc]
    if t: w['updateTransforms']=t
    return w
def X(path): return {'delete':D+'/'+path}
def commit(u,*w): return call(u,D+':commit',{'writes':list(w)})
bad=0;n=0
def ck(name,res,ok):
    global bad,n; n+=1
    got=res[0]==200
    if got!=ok: bad+=1
    print('ok  ' if got==ok else 'FAIL',name,res[0], '' if got==ok else str(res[1])[:600])
def ago(s): return (time.strftime('%Y-%m-%dT%H:%M:%SZ',time.gmtime(time.time()-s)),)
A='MD-2345-6789-F'; B='MD-2345-6789-G'
for i in range(60):
    try: urllib.request.urlopen(H,timeout=1);break
    except urllib.error.HTTPError: break
    except Exception: time.sleep(.5)
def patient(a): return {'fullName':'Test','birthDate':'2010-10-05','province':'P','city':'C','gender':'male','doctorId':'doc'}
def rx(d='doc'): return {'doctorId':d,'status':'active','items':[{'name':'One','quantity':1},{'name':'Two','quantity':2}]}
def guess(u,a,who,pin,first): 
    return commit(u,W(f'tries/{a}/by/{who}',{'uid':u,'pin':pin,**({'count':1} if first else {})},['at'],[] if first else ['count'],['uid','pin']+(['count'] if first else [])))
def ev(t,u,i): return W(f'stats/{t}/events/{i}',{'uid':u},['at'])
def opn(u,a): return commit(u,W(f'access/{a}/pharmacies/{u}',{},['at']),X(f'tries/{a}/by/{u}'))
def lnk(u,a,b='2010-10-05'): return commit(u,W(f'links/{a}',{'uid':u,'birthDate':b},['linkedAt']),X(f'tries/{a}/by/link'))
def q(u,parent,coll,f=None):
    s={'from':[{'collectionId':coll}]}
    if f: s['where']={'fieldFilter':{'field':{'fieldPath':f[0]},'op':'EQUAL','value':v(f[1])}}
    r=call(u,D+parent+':runQuery',{'structuredQuery':s})
    return r
def give(u,a,r,items,done,item,given=True,upd=True,iid='e'):
    w=[]
    if given: w.append(W(f'patients/{a}/given/{r}_{item}',{'prescriptionId':r,'item':item,'pharmacyId':u,'pharmacyName':'Ph'},['givenAt']))
    if upd: w.append(W(f'patients/{a}/prescriptions/{r}',{'givenItems':items,'status':'done' if done else 'active'},mask=['givenItems','status']))
    w.append(ev('given',u,iid+r+str(item)+str(time.time()).replace('.','')))
    return commit(u,*w)
try:
    ck('seed',commit('owner',W('roles/doc',{'doctor':True,'name':'Doc'}),W('roles/doc2',{'doctor':True}),W('roles/ph',{'pharmacy':True}),W('roles/ph2',{'pharmacy':True}),W('roles/adm',{'admin':True}),W('pharmacies/ph',{'name':'Ph'}),W('pharmacies/ph2',{'name':'Ph'})),True)
    new=[W('patients/'+A,patient(A),['createdAt']),W(f'patients/{A}/prescriptions/r1',rx(),['createdAt']),W('pins/'+A,{'pin':'123456'},['setAt']),W('cards/'+A,{'fullName':'Test'}),ev('patients','doc','p1'),ev('prescriptions','doc','x1')]
    ck('doctor registers patient with PIN',commit('doc',*new),True)
    ck('pharmacy cannot register',commit('ph',W('patients/'+B,patient(B),['createdAt'])),False)
    ck('wrong name on card',commit('doc',W('cards/'+A,{'fullName':'Other'})),False)
    ck('short PIN',commit('doc',W('pins/'+A,{'pin':'1234'},['setAt'])),False)
    ck('PIN without patient',commit('doc',W('pins/'+B,{'pin':'123456'},['setAt'])),False)
    ck('pharmacy sets PIN',commit('ph',W('pins/'+A,{'pin':'111111'},['setAt'])),False)
    for u in ('doc','ph','usr','adm'): ck(u+' reads PIN',call(u,D+'/pins/'+A),False)
    def pub(u,ok,tag):
        ck(tag+' card',call(u,D+'/cards/'+A),ok)
        ck(tag+' active prescriptions',q(u,f'/patients/{A}','prescriptions',('status','active')),ok)
        ck(tag+' all prescriptions',q(u,f'/patients/{A}','prescriptions'),False)
        ck(tag+' patient (birth date)',call(u,D+'/patients/'+A),False)
        ck(tag+' given list',q(u,f'/patients/{A}','given'),False)
    pub('ph',False,'before PIN')
    ck('access without guess',commit('ph',W(f'access/{A}/pharmacies/ph',{},['at'])),False)
    ck('uncounted guess',commit('ph',W(f'tries/{A}/by/ph',{'uid':'ph','pin':'123456'},['at'])),False)
    ck('guess 1 wrong saved',guess('ph',A,'ph','000000',True),True)
    ck('wrong guess opens',opn('ph',A),False)
    ck('restart count refused',guess('ph',A,'ph','000001',True),False)
    ck('wrong guess cannot clear count',commit('ph',X(f'tries/{A}/by/ph')),False)
    for i in range(4): ck(f'guess {i+2} saved',guess('ph',A,'ph','00001%d'%i,False),True)
    ck('6th guess, right, refused',guess('ph',A,'ph','123456',False),False)
    ck('6th restart refused',guess('ph',A,'ph','123456',True),False)
    ck('locked cannot open',opn('ph',A),False)
    ck('other pharmacy not locked',guess('ph2',A,'ph2','123456',True),True)
    ck('cannot use another account\'s guess',opn('ph',A),False)
    ck('cannot count as another',guess('ph',A,'ph2','123456',False),False)
    ck('guess unreadable',call('ph2',D+f'/tries/{A}/by/ph2'),False)
    ck('hour passes',commit('owner',W(f'tries/{A}/by/ph',{'uid':'ph','pin':'000000','count':5,'at':ago(3700)})),True)
    ck('after an hour guess again',guess('ph',A,'ph','123456',True),True)
    ck('right PIN opens',opn('ph',A),True)
    ck('access cannot be renewed without PIN',commit('ph',W(f'access/{A}/pharmacies/ph',{},['at'])),False)
    pub('ph',True,'after PIN')
    ck('sees 1 waiting',(200 if len([x for x in q('ph',f'/patients/{A}','prescriptions',('status','active'))[1] if 'document' in x])==1 else 1,''),True)
    ck('stale right guess',commit('owner',W(f'tries/{A}/by/ph2',{'uid':'ph2','pin':'123456','count':1,'at':ago(400)})),True)
    ck('stale guess opens',opn('ph2',A),False)
    ck('give without access',give('ph2',A,'r1',[0],False,0),False)
    ck('record without prescription update',give('ph',A,'r1',[0],False,0,upd=False),False)
    ck('update without record',give('ph',A,'r1',[0],False,0,given=False),False)
    ck('close too early',give('ph',A,'r1',[0],True,0),False)
    ck('item out of range',give('ph',A,'r1',[7],False,7),False)
    ck('give second medicine',give('ph',A,'r1',[1],False,1),True)
    ck('give it twice',give('ph',A,'r1',[1,1],True,1),False)
    ck('drop earlier item',give('ph',A,'r1',[0],False,0),False)
    ck('last one left open',give('ph',A,'r1',[1,0],False,0),False)
    ck('give last',give('ph',A,'r1',[1,0],True,0),True)
    ck('finished one hidden',call('ph',D+f'/patients/{A}/prescriptions/r1'),False)
    ck('pharmacy edits medicines',commit('ph',W(f'patients/{A}/prescriptions/r1',{'items':[]},mask=['items'])),False)
    ck('access expires',commit('owner',W(f'access/{A}/pharmacies/ph',{'at':ago(3700)})),True)
    pub('ph',False,'after an hour')
    ck('link without guess',lnk('usr',A),False)
    ck('link guess wrong',guess('usr',A,'link','999999',True),True)
    ck('link wrong PIN',lnk('usr',A),False)
    ck('link attacker shares count',guess('evil',A,'link','999998',True),False)
    ck('link guess right',guess('usr',A,'link','123456',False),True)
    ck('link uses other\'s guess',lnk('evil',A),False)
    ck('link wrong birth date',lnk('usr',A,'2010-10-06'),False)
    ck('link',lnk('usr',A),True)
    ck('patient reads own',call('usr',D+'/patients/'+A),True)
    ck('patient history',q('usr',f'/patients/{A}','prescriptions'),True)
    ck('patient given',q('usr',f'/patients/{A}','given'),True)
    ck('patient new PIN',commit('usr',W('pins/'+A,{'pin':'222222'},['setAt']),W('cards/'+A,{'fullName':'Test'})),True)
    ck('stranger new PIN',commit('evil',W('pins/'+A,{'pin':'333333'},['setAt'])),False)
    ck('old PIN guess',guess('ph',A,'ph','123456',True),True)
    ck('old PIN opens',opn('ph',A),False)
    ck('new PIN guess',guess('ph',A,'ph','222222',False),True)
    ck('new PIN opens',opn('ph',A),True)
    ck('doctor reads patient',call('doc',D+'/patients/'+A),True)
    ck('doctor history',q('doc',f'/patients/{A}','prescriptions'),True)
    ck('doctor given',q('doc',f'/patients/{A}','given'),True)
    ck('doctor adds prescription',commit('doc',W(f'patients/{A}/prescriptions/r2',rx(),['createdAt']),ev('prescriptions','doc','x2')),True)
    def named(d,name,i): return commit(d,W(f'patients/{A}/prescriptions/{i}',{**rx(d),'doctorName':name},['createdAt']))
    ck('prescription with own name',named('doc','Doc','r3'),True)
    ck('prescription with another name',named('doc','Other','r4'),False)
    ck('doctor without a name cannot invent one',named('doc2','Doc','r4'),False)
    note={**rx('doc2'),'items':[{'name':'One','quantity':1,'note':'gunde 3 gezek'}]}
    ck('prescription with a note',commit('doc2',W(f'patients/{A}/prescriptions/r5',note,['createdAt'])),True)
    def cancel(u,i,status='cancelled',**more): return commit(u,W(f'patients/{A}/prescriptions/{i}',{'status':status,**more},mask=['status',*more]))
    ck('other doctor cancels',cancel('doc2','r3'),False)
    ck('pharmacy cancels',cancel('ph','r3'),False)
    ck('patient cancels',cancel('usr','r3'),False)
    ck('cancelling cannot change medicines',cancel('doc','r3',items=[]),False)
    ck('doctor marks as done',cancel('doc','r3','done'),False)
    ck('doctor cancels own',cancel('doc','r3'),True)
    ck('cancelled cannot be opened again',cancel('doc','r3','active'),False)
    ck('cancelled cannot be given',give('ph',A,'r3',[0],False,0),False)
    ck('cancelled is hidden from the pharmacy',call('ph',D+f'/patients/{A}/prescriptions/r3'),False)
    ck('give one of r2',give('ph',A,'r2',[0],False,0),True)
    ck('cannot cancel after something was given',cancel('doc','r2'),False)
    prod=lambda q:{'pharmacyId':'ph','name':'Two','nameLower':'two','priceTenge':500,'quantity':q}
    ck('add a product',commit('ph',W('products/s1',prod(9),['updatedAt'])),True)
    def stock(u,q): return W('products/s1',{'quantity':q},['updatedAt'],mask=['quantity'])
    w=[W(f'patients/{A}/given/r2_1',{'prescriptionId':'r2','item':1,'pharmacyId':'ph','pharmacyName':'Ph'},['givenAt']),
       W(f'patients/{A}/prescriptions/r2',{'givenItems':[0,1],'status':'done'},mask=['givenItems','status']),ev('given','ph','stock1')]
    ck('give and take from stock together',commit('ph',*w,stock('ph',7)),True)
    ck('stock is lower',(200 if call('ph',D+'/products/s1')[1]['fields']['quantity']['integerValue']=='7' else 1,''),True)
    ck('stock below zero',commit('ph',stock('ph',-1)),False)
    ck('other pharmacy changes stock',commit('ph2',stock('ph2',1)),False)
    ck('patient sees pharmacies',q('usr','','pharmacies'),True)
    ck('admin reads patient',call('adm',D+'/patients/'+A),False)
    ck('admin unlinks',commit('adm',X('links/'+A)),True)
    print(f'{n-bad} of {n} as expected')
finally: srv.terminate()
sys.exit(1 if bad else 0)
