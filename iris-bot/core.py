"""Nyx Elite local command handlers, room-isolated SQLite persistence."""
import re
import sqlite3
import threading
import time
import secrets
from datetime import datetime, timezone, timedelta, date
from elite_levels import getNextExp, levelToStr

KST = timezone(timedelta(hours=9))
ALIASES = {"출첵":"출석","ㅊㅊ":"출석","내포인트":"포인트","경고수치":"경고확인","기능관리":"기능","도움말":"명령어","help":"명령어"}
ADMIN = {"경고","상점관리","기능","정보수정","설정","권한","정보확인"}
COMMANDS = set("명령어 출석 내출석 출석랭킹 포인트 포인트순위 정보 레벨 경험치 레벨순위 기록동의 내기록삭제 상점 경고확인 경고 상점관리 기능 정보수정 설정 권한 정보확인 가위 바위 보 가위바위보 홀 짝 수학 영어 한국사 한능검 단어 루틴 기상 취침 봇상태 ping".split())
class Core:
    def __init__(self, path, rooms):
        self.rooms = rooms
        self.lock=threading.RLock()
        self.db=sqlite3.connect(path,check_same_thread=False)
        self.db.execute("PRAGMA foreign_keys=ON")
        self.db.executescript("""
        CREATE TABLE IF NOT EXISTS users(room TEXT, uid TEXT, points INTEGER NOT NULL DEFAULT 0,
            level INTEGER NOT NULL DEFAULT 1,xp INTEGER NOT NULL DEFAULT 0,att INTEGER NOT NULL DEFAULT 0,
            streak INTEGER NOT NULL DEFAULT 0,last_day TEXT NOT NULL DEFAULT '',warn INTEGER NOT NULL DEFAULT 0,
            consent INTEGER NOT NULL DEFAULT 0,last_activity REAL NOT NULL DEFAULT 0,
            wake TEXT NOT NULL DEFAULT '',sleep TEXT NOT NULL DEFAULT '',PRIMARY KEY(room,uid));
        CREATE TABLE IF NOT EXISTS shop(room TEXT,item TEXT,price INTEGER NOT NULL CHECK(price>=0),PRIMARY KEY(room,item));
        CREATE TABLE IF NOT EXISTS owned(room TEXT,uid TEXT,item TEXT,PRIMARY KEY(room,uid,item));
        CREATE TABLE IF NOT EXISTS settings(room TEXT,key TEXT,value TEXT,PRIMARY KEY(room,key));
        CREATE TABLE IF NOT EXISTS seen(room TEXT,mid TEXT,at REAL,PRIMARY KEY(room,mid));
        """)
        self.sessions={}
        self.quiz={}
        self.replies={}
    def close(self):
        with self.lock:self.db.close()
    def allowed(self,r,u):
        return r in self.rooms and u in self.rooms[r].get("members",[])
    def admin(self,r,u):
        return self.allowed(r,u) and u in self.rooms[r].get("admins",[])
    def ensure(self,r,u):
        self.db.execute("INSERT OR IGNORE INTO users(room,uid) VALUES(?,?)",(r,u))
    def user(self,r,u):
        self.ensure(r,u)
        v=self.db.execute("SELECT points,level,xp,att,streak,last_day,warn,consent,last_activity,wake,sleep FROM users WHERE room=? AND uid=?",(r,u)).fetchone()
        return dict(zip(("points","level","xp","att","streak","day","warn","consent","activity","wake","sleep"),v))
    def setting(self,r,k,default):
        v=self.db.execute("SELECT value FROM settings WHERE room=? AND key=?",(r,k)).fetchone()
        return v[0] if v else default
    def set_setting(self,r,k,v):
        self.db.execute("INSERT OR REPLACE INTO settings VALUES(?,?,?)",(r,k,str(v)))
    def xp(self,r,u,amount):
        st=self.user(r,u); level=st["level"]; xp=st["xp"]+amount
        while level<100 and xp>=getNextExp(level):
            xp-=getNextExp(level);level+=1
        if level==100:xp=0
        self.db.execute("UPDATE users SET level=?,xp=? WHERE room=? AND uid=?",(level,xp,r,u))
        return level
    def parse(self,r,u,body,now):
        text=body.strip()
        if text.startswith(("닉스야 ","아리야 ","엘리야 ","타리야 ")):
            text=text.split(" ",1)[1].strip()
            self.sessions[(r,u)]=now+13
        elif not text.startswith("!") and text!="/ping":
            if (r,u) in self.quiz and text.isdecimal():return "퀴즈답",text
            if now>self.sessions.get((r,u),0):return None,None
        if text=="/ping":return "ping",""
        natural={"출석해줘":"출석","포인트 알려줘":"포인트","내 정보 알려줘":"정보","레벨 알려줘":"레벨","수학 문제 내줘":"수학","영어 문제 내줘":"영어","한국사 문제 내줘":"한국사"}
        if not text.startswith("!"):
            if text in natural:text="!"+natural[text]
            elif text.split(" ",1)[0] in COMMANDS or text.split(" ",1)[0] in ALIASES:text="!"+text
            else:return None,None
        cmd,_,arg=text[1:].strip().partition(" ")
        if cmd.isdecimal():return "퀴즈답",cmd
        return ALIASES.get(cmd,cmd),arg.strip()
    def handle(self,r,u,mid,body,now=None):
        if not self.allowed(r,u) or not isinstance(body,str) or not 0<len(body)<=2000 or not mid or len(mid)>128:return None
        now=time.time() if now is None else now
        with self.lock,self.db:
            self.db.execute("DELETE FROM seen WHERE at<?",(now-86400,))
            if self.db.execute("INSERT OR IGNORE INTO seen VALUES(?,?,?)",(r,mid,now)).rowcount==0:return None
            self.sessions={k:v for k,v in self.sessions.items() if v>=now}
            self.replies={k:v for k,v in self.replies.items() if v>=now}
            self.quiz={k:v for k,v in self.quiz.items() if v[2]>=now}
            if (r,body) in self.replies:return None
            st=self.user(r,u)
            cmd,arg=self.parse(r,u,body,now)
            if st["consent"] and self.setting(r,"activity","off")=="on" and now-st["activity"]>=60:
                self.db.execute("UPDATE users SET last_activity=? WHERE room=? AND uid=?",(now,r,u))
                self.xp(r,u,5)
            if cmd is None:return None
            if cmd in ADMIN and not self.admin(r,u):return self.output(r,"관리자 권한 필요",now)
            if cmd not in {"기능","권한","명령어","내기록삭제","기록동의","퀴즈답"} and self.setting(r,"off:"+cmd,"0")=="1":return self.output(r,"이 방에서 꺼진 기능입니다.",now)
            try:out=self.command(r,u,cmd,arg,now)
            except ValueError as exc:out="입력 오류: "+str(exc)
            return self.output(r,out,now)
    def output(self,r,out,now):
        if out:
            self.replies[(r,out)]=now+20
        return out
    @staticmethod
    def integer(s,lo=0,hi=1000000):
        if not re.fullmatch(r"[0-9]{1,9}",s):raise ValueError("정수 필요")
        n=int(s)
        if not lo<=n<=hi:raise ValueError(f"범위 {lo}~{hi}")
        return n
    def target(self,r,u):
        uid=u.lstrip("@")
        if not self.allowed(r,uid):raise ValueError("허용된 사용자 ID만 사용 가능")
        return uid
    def profile(self,r,u):
        st=self.user(r,u)
        items=[x[0] for x in self.db.execute("SELECT item FROM owned WHERE room=? AND uid=? ORDER BY item",(r,u))]
        need="MAX" if st["level"]==100 else str(getNextExp(st["level"]))
        return f"🏷 사용자 정보\n{levelToStr(st['level'])} | XP {st['xp']}/{need}\n💎 {st['points']}P\n출석 {st['att']}일 · 연속 {st['streak']}일\n보유 아이템: {', '.join(items) or '없음'}"
    def command(self,r,u,c,a,now):
        st=self.user(r,u)
        day=datetime.fromtimestamp(now,KST).date()
        p=a.split()
        if c=="명령어":
            names=sorted(COMMANDS|set(ALIASES))
            return "🩵 Nyx Elite\n"+" · ".join("!"+x for x in names if not a or a in x)
        if c in {"봇상태","ping"}:return "Nyx Elite 코어 응답 정상"
        if c=="출석":
            if st["day"]==day.isoformat():return "오늘 이미 출석했어요."
            streak=st["streak"]+1 if st["day"]==(day-timedelta(days=1)).isoformat() else 1
            self.db.execute("UPDATE users SET points=points+100,att=att+1,streak=?,last_day=? WHERE room=? AND uid=?",(streak,day.isoformat(),r,u))
            lv=self.xp(r,u,10)
            return f"✅ 출석 완료 +100P · 연속 {streak}일 · Lv.{lv}"
        if c=="내출석":return f"누적 {st['att']}일 · 연속 {st['streak']}일"
        if c=="정보":return self.profile(r,u)
        if c=="정보확인":return self.profile(r,self.target(r,a))
        if c=="포인트":return f"보유 {st['points']}P"
        if c in {"레벨","경험치"}:return f"{levelToStr(st['level'])} · XP {st['xp']}"
        if c in {"포인트순위","레벨순위","출석랭킹"}:
            column={"포인트순위":"points","레벨순위":"level","출석랭킹":"att"}[c]
            rows=self.db.execute(f"SELECT uid,{column} FROM users WHERE room=? AND consent=1 ORDER BY {column} DESC,uid LIMIT 10",(r,)).fetchall()
            return "참여 동의자 순위\n"+("\n".join(f"{i}. {uid}: {v}" for i,(uid,v) in enumerate(rows,1)) or "기록 없음")
        if c=="기록동의":
            if a not in {"켜기","끄기"}:return "!기록동의 켜기/끄기"
            self.db.execute("UPDATE users SET consent=? WHERE room=? AND uid=?",(int(a=="켜기"),r,u))
            return "기록 참여 "+a
        if c=="내기록삭제":
            if a!="확인":return "!내기록삭제 확인"
            self.db.execute("DELETE FROM owned WHERE room=? AND uid=?",(r,u))
            self.db.execute("DELETE FROM users WHERE room=? AND uid=?",(r,u))
            self.quiz.pop((r,u),None);self.sessions.pop((r,u),None)
            return "개인 게임·출석·루틴 기록 삭제 완료"
        if c=="상점":
            if a in {"","목록"}:
                rows=self.db.execute("SELECT item,price FROM shop WHERE room=? ORDER BY item",(r,)).fetchall()
                return "🛒 상점\n"+("\n".join(f"{x} — {v}P" for x,v in rows) or "등록 상품 없음")
            if len(p)!=2 or p[0]!="구매":return "!상점 구매 상품명"
            item=p[1];row=self.db.execute("SELECT price FROM shop WHERE room=? AND item=?",(r,item)).fetchone()
            if row is None:return "등록 상품 없음"
            if self.db.execute("SELECT 1 FROM owned WHERE room=? AND uid=? AND item=?",(r,u,item)).fetchone():return "이미 소장"
            if st["points"]<row[0]:return "포인트 부족"
            self.db.execute("UPDATE users SET points=points-? WHERE room=? AND uid=?",(row[0],r,u))
            self.db.execute("INSERT INTO owned VALUES(?,?,?)",(r,u,item))
            return f"구매 완료: {item}"
        if c=="상점관리":
            if len(p)==3 and p[0]=="등록" and re.fullmatch(r"[\w-]{1,30}",p[1]):
                price=self.integer(p[2])
                self.db.execute("INSERT OR REPLACE INTO shop VALUES(?,?,?)",(r,p[1],price));return "상품 등록"
            if len(p)==2 and p[0]=="삭제":
                self.db.execute("DELETE FROM shop WHERE room=? AND item=?",(r,p[1]));return "상품 삭제"
            return "!상점관리 등록 상품명 가격 / 삭제 상품명"
        if c=="경고확인":return f"로컬 경고 {st['warn']}회"
        if c=="경고":
            if len(p)<2:return "!경고 지급/확인/초기화/수정 사용자ID [횟수]"
            t=self.target(r,p[1]);v=self.user(r,t)["warn"]
            if p[0]=="확인":return f"{t}: 로컬 경고 {v}회"
            if p[0]=="지급":v+=1
            elif p[0]=="초기화":v=0
            elif p[0]=="수정" and len(p)==3:v=self.integer(p[2],0,1000)
            else:return "경고 명령 형식 확인"
            self.db.execute("UPDATE users SET warn=? WHERE room=? AND uid=?",(v,r,t));return f"로컬 경고 {v}회 (카카오 제재 없음)"
        if c=="권한":return "방 관리자 ID는 로컬 config.json에서만 관리합니다."
        if c=="기능":
            if not p:return "기능 목록\n"+"\n".join(x+(": OFF" if self.setting(r,"off:"+x,"0")=="1" else ": ON") for x in sorted(COMMANDS))
            if len(p)!=2:return "!기능 명령어 켜기/끄기"
            x=ALIASES.get(p[0],p[0])
            if x not in COMMANDS-ADMIN or x in {"명령어","내기록삭제","기록동의"} or p[1] not in {"켜기","끄기"}:return "변경할 수 없는 기능"
            self.set_setting(r,"off:"+x,int(p[1]=="끄기"));return f"{x} {p[1]}"
        if c=="설정":
            if len(p)==2 and p[0]=="채팅경험치" and p[1] in {"켜기","끄기"}:
                self.set_setting(r,"activity","on" if p[1]=="켜기" else "off");return "동의자 한정 60초당 5XP 설정 완료"
            return "!설정 채팅경험치 켜기/끄기"
        if c=="정보수정":
            if len(p)!=4:return "!정보수정 사용자ID 포인트/레벨 설정/추가/삭제 수치"
            t=self.target(r,p[0]);column={"포인트":"points","레벨":"level"}.get(p[1]);op=p[2]
            if column is None or op not in {"설정","추가","삭제"}:return "지원하지 않는 필드/동작"
            v=self.integer(p[3]);old=self.user(r,t)[column];n=v if op=="설정" else old+v if op=="추가" else old-v
            n=max(1,min(100,n)) if column=="level" else max(0,min(1000000,n))
            self.db.execute(f"UPDATE users SET {column}=? WHERE room=? AND uid=?",(n,r,t))
            if column=="level":self.db.execute("UPDATE users SET xp=0 WHERE room=? AND uid=?",(r,t))
            return f"{p[1]} 수정 완료: {n}"
        if c in {"가위","바위","보","가위바위보"}:
            pick=c if c!="가위바위보" else a
            opts=["가위","바위","보"]
            if pick not in opts:return "!가위바위보 가위/바위/보 (판돈 없음)"
            bot=secrets.choice(opts);diff=(opts.index(pick)-opts.index(bot))%3
            return f"Nyx: {bot} · "+["무승부","승리","패배"][diff]+" (판돈 없음)"
        if c in {"홀","짝"}:
            n=secrets.randbelow(10)+1
            return f"숫자 {n} · "+("정답" if (n%2==1)==(c=="홀") else "오답")+" (판돈 없음)"
        if c in {"수학","영어","한국사","한능검","단어"}:
            if c=="수학":
                x=secrets.randbelow(12)+1;b=secrets.randbelow(9)+1;q=f"2x + {b} = {2*x+b}. x는?";ans=str(x)
            elif c in {"영어","단어"}:q="abandon의 뜻? 1 포기하다 / 2 만들다 / 3 걷다";ans="1"
            else:q="훈민정음을 창제한 왕? 1 태조 / 2 세종 / 3 정조";ans="2"
            self.quiz[(r,u)]=(ans,q,now+120);return q+"\n숫자로 답하세요."
        if c=="퀴즈답":
            q=self.quiz.pop((r,u),None)
            return ("정답! +5XP" if self.xp(r,u,5) else "정답!") if q and q[0]==a else f"오답 · 정답 {q[0]}" if q else None
        if c in {"기상","취침"}:
            col="wake" if c=="기상" else "sleep"
            self.db.execute(f"UPDATE users SET {col}=? WHERE room=? AND uid=?",(datetime.fromtimestamp(now,KST).isoformat(timespec="minutes"),r,u));return c+" 기록"
        if c=="루틴":return f"기상 {st['wake'] or '미기록'} / 취침 {st['sleep'] or '미기록'}"
        return "지원하지 않는 명령어 · !명령어"
