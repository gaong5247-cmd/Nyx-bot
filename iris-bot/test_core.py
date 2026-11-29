import unittest
import tempfile
import os
import json
from pathlib import Path
from types import SimpleNamespace
from core import Core
from main import bind, load_config
from elite_levels import getNextExp

class FakeBot:
    def on_event(self,name):
        def deco(fn):
            self.fn=fn;return fn
        return deco

class Tests(unittest.TestCase):
    def setUp(self):
        self.c=Core(":memory:",{"r":{"members":["u","v"],"admins":["u"]},"s":{"members":["u"],"admins":[]}})
        self.n=0
    def tearDown(self):self.c.close()
    def send(self,msg,u="u",r="r",now=1780000000):
        self.n+=1
        return self.c.handle(r,u,str(self.n),msg,now)
    def test_level_formula(self):
        self.assertEqual(getNextExp(1),50)
        self.assertEqual(getNextExp(10),140)
        self.assertEqual(getNextExp(11),280)
    def test_allowlist(self):
        self.assertIsNone(self.send("!출석",r="x"))
        self.assertIsNone(self.send("!출석",u="unknown"))
        self.assertIn("100P",self.send("닉스야 출석해줘"))
        self.assertIn("100P",self.send("포인트 알려줘",now=1780000005))
        self.assertIn("0P",self.send("!포인트",r="s"))
        self.assertIsNone(self.send("포인트 알려줘",u="v"))
        self.assertIsNone(self.send("포인트 알려줘",now=1780000014))
    def test_duplicate(self):
        self.assertIn("100P",self.c.handle("r","u","same","!출석",1780000000))
        self.assertIsNone(self.c.handle("r","u","same","!출석",1780000000))
        self.assertIn("이미",self.send("!ㅊㅊ"))
    def test_admin_and_shop(self):
        self.assertIn("권한",self.send("!상점관리 등록 별 30",u="v"))
        self.assertIn("등록",self.send("!상점관리 등록 별 30"))
        self.send("!출석",u="v")
        self.assertIn("구매 완료",self.send("!상점 구매 별",u="v"))
        self.assertIn("70P",self.send("!포인트",u="v"))
        self.assertIn("이미",self.send("!상점 구매 별",u="v"))
        self.assertIn("1회",self.send("!경고 지급 v"))
        self.assertIn("1회",self.send("!경고확인",u="v"))
        self.assertIn("끄기",self.send("!기능 출첵 끄기"))
        self.assertIn("꺼진",self.send("!출첵"))
        self.assertIn("권한",self.send("!기능 출석 켜기",u="v"))
    def test_consent(self):
        self.send("!설정 채팅경험치 켜기")
        self.send("!기록동의 켜기",u="v")
        self.send("hello",u="v")
        self.assertIn("XP 5",self.send("!레벨",u="v"))
        self.assertIn("XP 0",self.send("!레벨"))
        self.assertIn("삭제",self.send("!내기록삭제 확인",u="v"))
    def test_quiz(self):
        self.assertIn("abandon",self.send("!영어"))
        self.assertIn("정답",self.send("1"))
        self.assertIsNone(self.send("1"))
    def test_adapter_fixture(self):
        bot=FakeBot();bind(bot,self.c);replies=[]
        def chat(room,uid,mid,msg):
            return SimpleNamespace(room=SimpleNamespace(id=room),sender=SimpleNamespace(id=uid),
                message=SimpleNamespace(id=mid,msg=msg),reply=replies.append)
        bot.fn(chat("x","u","1","!출석"))
        bot.fn(chat("r","unknown","2","!출석"))
        bot.fn(chat("r","u","3","!출석"))
        bot.fn(chat("r","u","3","!출석"))
        self.assertEqual(len(replies),1)
        self.assertIn("100P",replies[0])
    def test_config(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d)/'config.json'
            cfg={'endpoint':'127.0.0.1:3000','database':':memory:','rooms':self.c.rooms}
            p.write_text(json.dumps(cfg),encoding='utf-8')
            self.assertEqual(load_config(p)['endpoint'],'127.0.0.1:3000')
            cfg['endpoint']='example.org:3000'
            p.write_text(json.dumps(cfg),encoding='utf-8')
            with self.assertRaises(ValueError):load_config(p)
    def test_persistent(self):
        with tempfile.TemporaryDirectory() as d:
            path=os.path.join(d,"data.db")
            c=Core(path,self.c.rooms)
            c.handle("r","u","1","!출석",1780000000);c.close()
            c=Core(path,self.c.rooms)
            self.assertIn("100P",c.handle("r","u","2","!포인트",1780000000))
            c.close()
if __name__=="__main__":unittest.main()
