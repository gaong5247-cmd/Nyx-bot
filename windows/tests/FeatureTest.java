package com.nyx.bot;
import java.util.*;
public class FeatureTest {
 static int n;static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);n++;}
 static final long T=1780000000000L;
 static String cmd(Engine e,String u,String s){String out=e.reply("A",u,s,T);if(out==null)throw new AssertionError("null "+s);return out;}
 public static void main(String[] args){
  Engine.Memory data=new Engine.Memory();Engine e=new Engine(data,new Random(3));
  check(cmd(e,"me","!기분 4").contains("4/5"),"mood");
  check(cmd(e,"me","!일상평균").contains("4.00"),"average");
  check(cmd(e,"other","!일상평균").contains("없음"),"mood isolation");
  check(cmd(e,"me","!일기 시험기록").contains("저장"),"diary");
  check(cmd(e,"me","!내일기").contains("시험기록"),"diary read");
  check(!cmd(e,"other","!내일기").contains("시험기록"),"diary isolation");
  check(cmd(e,"me","!일기삭제 전체").contains("삭제"),"delete diary");
  check(cmd(e,"me","!내일기").contains("없음"),"deleted");
  check(cmd(e,"me","!홍보 첫 게시물").contains("등록"),"board");
  check(cmd(e,"other","!홍보").contains("첫 게시물"),"board room");
  check(!e.reply("B","other","!홍보",T).contains("첫 게시물"),"board isolation");
  check(cmd(e,"me","!홍보삭제").contains("삭제"),"board delete");
  check(cmd(e,"me","!출석").contains("100P"),"attendance");
  check(cmd(e,"me","!용돈").contains("20P"),"allowance");
  check(cmd(e,"me","!용돈벌이").contains("이미"),"allowance alias");
  cmd(e,"other","!선물허용 켜기");check(cmd(e,"me","!꾸미기선물 1 @other").contains("완료"),"gift");
  check(cmd(e,"other","!내꾸미기").contains("1"),"gift received");
  check(cmd(e,"me","!트리편지 연습").contains("저장"),"tree letter");
  check(cmd(e,"me","!내트리편지").contains("연습"),"tree read");
  check(cmd(e,"me","!조용모드 켜기").contains("켜기"),"preference");
  check(cmd(e,"me","!수학 미적").contains("미분"),"calculus");
  check(cmd(e,"me","!한능검 멀티").contains("고려"),"multiplayer quiz");
  check(cmd(e,"other","2").contains("정답"),"another player answer");
  check(e.reply("A","other","2",T)==null,"only one winner");
  check(cmd(e,"me","!플래피").contains("텍스트"),"flappy start");
  check(cmd(e,"me","!플래피 상승").contains("통과"),"flappy advance");
  check(cmd(e,"me","!아리나이트 시작").contains("발소리"),"night start");
  check(cmd(e,"me","!아리나이트 숨기").contains("생존"),"night advance");
  check(cmd(e,"me","!목요일 1").contains("지도"),"story");
  cmd(e,"me","!리듬게임");String pat=data.get(e.key("A","me")+"rhythmPattern","");check(cmd(e,"me","!리듬 "+pat).contains("정확"),"rhythm answer");
  check(cmd(e,"me","!마피아 시작").contains("추리"),"detective");
  check(cmd(e,"me","!투표 2").contains("정답"),"detective answer");
  check(cmd(e,"me","!지갑").contains("100000C"),"market account");
  check(cmd(e,"me","!매수 ALPHA 10").contains("1000C"),"market buy");
  check(cmd(e,"me","!지갑").contains("99000C"),"cash deducted");
  check(cmd(e,"other","!지갑").contains("100000C"),"market isolation");
  check(cmd(e,"me","!매도 ALPHA 11").contains("부족"),"no oversell");
  check(cmd(e,"me","!지정가매수 ALPHA 96 2").contains("예약"),"limit buy");
  check(cmd(e,"me","!주식 다음").contains("105C"),"first tick");
  check(cmd(e,"me","!주문").contains("LIMIT"),"not yet filled");
  check(cmd(e,"me","!주식 다음").contains("체결"),"limit fill");
  check(cmd(e,"me","!주문").contains("없음"),"filled removed");
  check(cmd(e,"me","!스탑리밋매수 ALPHA 110 108 1").contains("예약"),"stoplimit");
  check(cmd(e,"me","!주식 다음").contains("발동"),"armed not filled");
  check(cmd(e,"me","!주식 다음").contains("체결"),"armed fill");
  check(cmd(e,"me","!익절손절 ALPHA 2 110 80").contains("예약"),"OCO");
  check(cmd(e,"me","!주식 다음").contains("체결"),"OCO fill");
  check(cmd(e,"me","!가격알림 ALPHA 90 하락").contains("등록"),"alert");
  check(cmd(e,"me","!주식 다음").contains("알림"),"alert fired");
  check(cmd(e,"me","!가격알림목록").contains("없음"),"once");
  check(cmd(e,"me","!지정가매수 ALPHA 1 1 당일").contains("예약"),"expiry order");
  cmd(e,"me","!주식 다음");check(cmd(e,"me","!주식 다음").contains("만료"),"expiry");
  check(cmd(e,"me","!지정가매수 ALPHA 1 1").contains("예약"),"cancellable");
  check(cmd(e,"me","!주문취소 전체").contains("1건"),"cancel");
  check(cmd(e,"me","!거래내역").contains("매수"),"history");
  check(cmd(e,"me","!차트 ALPHA 3").contains("T8"),"chart");
  check(cmd(e,"me","!포인트").contains("100P"),"separate practice balance");
  check(cmd(e,"me","!주식 초기화 확인").contains("초기화"),"reset");
  check(cmd(e,"me","!지갑").contains("100000C"),"reset cash");
  for(String c:Catalog.CORE){Engine fresh=new Engine(new Engine.Memory(),new Random(5));String out=fresh.reply("R","user",c.equals("/ping")?c:"!"+c,T);check(out!=null&&!out.contains("이 기능은 아직 구현되지 않았습니다."),"catalog dispatcher "+c);}
  check(cmd(e,"me","!내데이터삭제 확인").contains("삭제"),"delete personal");
  check(cmd(e,"me","!포인트").contains("0P"),"cleared points");
  System.out.println("PASS "+n+" extended feature checks; catalog="+Catalog.GROUP.size()+" core="+Catalog.CORE.size()+" adapted="+Catalog.ADAPTED.size()+" limited="+Catalog.LIMITED.stream().filter(Catalog.CORE::contains).count());
 }
}
